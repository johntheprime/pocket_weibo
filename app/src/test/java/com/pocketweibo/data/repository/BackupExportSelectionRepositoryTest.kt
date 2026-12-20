package com.pocketweibo.data.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.R
import com.pocketweibo.data.backup.BackupExportSelection
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.entity.CommentEntity
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.prefs.UiConfigBackupCodec
import com.pocketweibo.data.prefs.UiConfigSnapshot
import com.pocketweibo.data.prefs.UiPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class BackupExportSelectionRepositoryTest {

    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: WeiboRepository
    private var identityId = 0L
    private var postId = 0L

    @Before
    fun setUp() = runBlocking {
        ctx = ApplicationProvider.getApplicationContext()
        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = WeiboRepository(
            db, db.identityDao(), db.identityScheduleDao(), db.postDao(), db.commentDao(),
            db.postReminderDao(), db.postReminderFiringDao(), db.topicDao(), ctx
        )
        identityId = repo.insertIdentity(
            IdentityEntity(name = "孔子", avatarResName = "avatar_figure_confucius")
        )
        postId = repo.insertPost(PostEntity(identityId = identityId, content = "学而时习之"))
        repo.insertComment(
            CommentEntity(postId = postId, identityId = identityId, content = "不亦说乎")
        )
        Unit
    }

    @After
    fun tearDown() = runBlocking {
        db.close()
        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
    }

    @Test
    fun partialSelectionExportsOnlyChosenSectionsAndMarksPartial() = runBlocking {
        val json = repo.exportAllData(
            BackupExportSelection(
                posts = true,
                comments = false,
                identities = false,
                reminders = false,
                settings = true
            )
        )
        val root = JSONObject(json)
        assertEquals(7, root.getInt("version"))
        assertTrue(root.getBoolean("partial"))
        assertTrue(root.has("posts"))
        assertFalse(root.has("identities"))
        assertFalse(root.has("comments"))
        assertFalse(root.has("postReminders"))
        assertTrue(root.has(UiConfigBackupCodec.JSON_KEY))
        val included = root.getJSONArray("included")
        val names = (0 until included.length()).map { included.getString(it) }
        assertEquals(listOf("posts", "settings"), names)
    }

    @Test
    fun partialImportMergesInsteadOfWipingOmittedData() = runBlocking {
        val partial = repo.exportAllData(
            BackupExportSelection(
                posts = true,
                comments = false,
                identities = false,
                reminders = false,
                settings = false
            )
        )
        // Even with override = true, a partial backup must not clear the existing identity/comment.
        assertTrue(repo.importData(partial, override = true))
        assertEquals(1, db.identityDao().getAllIdentities().first().size)
        assertEquals(1, db.commentDao().listAllForBackup().size)
        // Posts are merged (new ids), so the original post plus the imported copy exist.
        assertEquals(2, db.postDao().getAllPosts().first().size)
    }

    @Test
    fun fullExportCarriesAllSettingsIncludingAdvancedAndExport() = runBlocking {
        UiPreferences.setExportHeaderAppName(ctx, false)
        UiPreferences.setExportFooterAppName(ctx, true)
        UiPreferences.setExportPngResolution(ctx, PngResolution.HIGH)
        UiPreferences.setExportShowAuthor(ctx, false)
        UiPreferences.setExportTimeFormat(ctx, ExportTimeFormat.TIME_ONLY)
        UiPreferences.setCalendarSyncEnabled(ctx, true)
        val root = JSONObject(repo.exportAllData())
        assertEquals(7, root.getInt("version"))
        assertFalse(root.has("partial"))
        val prefs = root.getJSONObject(UiConfigBackupCodec.JSON_KEY)
        val export = prefs.getJSONObject("exportSettings")
        assertFalse(export.getBoolean("headerAppName"))
        assertTrue(export.getBoolean("footerAppName"))
        assertEquals("1620", export.getString("pngResolution"))
        assertFalse(export.getBoolean("showAuthor"))
        assertEquals("time", export.getString("timeFormat"))
        assertTrue(prefs.getBoolean("calendarSyncEnabled"))
        assertTrue(prefs.getJSONObject("uiStyle").has("surface"))
    }

    @Test
    fun markdownHonorsContentSelectionAndIncludesCommentsAndSettings() = runBlocking {
        val all = repo.exportAllDataToMarkdown(BackupExportSelection.All)
        assertTrue(all.contains("学而时习之"))
        assertTrue(all.contains("不亦说乎"))
        assertTrue(all.contains(ctx.getString(R.string.md_section_comments)))
        assertTrue(all.contains(ctx.getString(R.string.md_section_settings)))

        val withoutComments = repo.exportAllDataToMarkdown(
            BackupExportSelection(comments = false, settings = false, reminders = false)
        )
        assertTrue(withoutComments.contains("学而时习之"))
        assertFalse(withoutComments.contains("不亦说乎"))
        assertFalse(withoutComments.contains(ctx.getString(R.string.md_section_settings)))
    }

    @Test
    fun identityBatchExportImportMapsAvatarIdsAndSkipsDuplicates() = runBlocking {
        val exported = repo.exportIdentitiesJson()
        assertTrue(JSONObject(exported).getJSONArray("identities").getJSONObject(0)
            .getInt("avatarId") == 1)

        val incoming = """
            {"version":1,"identities":[
              {"name":"苏格拉底","avatarId":14,"gender":"MALE","occupation":"哲学家"},
              {"name":"孔子","avatarId":13},
              {"name":"Curie","avatarId":19,"gender":"FEMALE"},
              {"name":""}
            ]}
        """.trimIndent()
        val outcome = repo.importIdentitiesFromJson(incoming)
        assertEquals(2, outcome.imported)
        assertEquals(2, outcome.skipped)
        val names = db.identityDao().getAllIdentities().first().map { it.name }.toSet()
        assertEquals(setOf("孔子", "苏格拉底", "Curie"), names)
        val curie = db.identityDao().getAllIdentities().first().first { it.name == "Curie" }
        assertEquals("avatar_female", curie.avatarResName)
        assertEquals(Gender.FEMALE, curie.gender)
        // Duplicate second import imports nothing new.
        val again = repo.importIdentitiesFromJson(incoming)
        assertEquals(0, again.imported)
        assertEquals(4, again.skipped)
    }

    @Test
    fun identityBatchImportAcceptsDocumentedArrayWithCurrentAvatarIdsAndUnknownFallback() =
        runBlocking {
            val incoming = """
                [
                  {"name":"鲁迅","avatarId":1,"occupation":"作家"},
                  {"name":"张爱玲","avatarId":2},
                  {"name":"匿名","avatarId":3},
                  {"name":"未指定头像"}
                ]
            """.trimIndent()
            val outcome = repo.importIdentitiesFromJson(incoming)
            assertEquals(4, outcome.imported)
            assertEquals(0, outcome.skipped)
            val imported = db.identityDao().getAllIdentities().first().associateBy { it.name }
            assertEquals("avatar_male", imported.getValue("鲁迅").avatarResName)
            assertEquals("avatar_female", imported.getValue("张爱玲").avatarResName)
            assertEquals("avatar_unknown", imported.getValue("匿名").avatarResName)
            assertEquals("avatar_unknown", imported.getValue("未指定头像").avatarResName)
        }
}
