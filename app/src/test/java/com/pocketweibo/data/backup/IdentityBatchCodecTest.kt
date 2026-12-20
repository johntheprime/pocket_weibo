package com.pocketweibo.data.backup

import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.app.Application

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class IdentityBatchCodecTest {

    @Test
    fun avatarIdsCoverNeutralFiguresAndDefault() {
        assertEquals(1, AvatarCatalog.avatarIdForResName("avatar_neutral_01"))
        assertEquals(12, AvatarCatalog.avatarIdForResName("avatar_neutral_12"))
        assertEquals(13, AvatarCatalog.avatarIdForResName("avatar_figure_confucius"))
        assertEquals(22, AvatarCatalog.avatarIdForResName("avatar_figure_caoxueqin"))
        assertEquals(0, AvatarCatalog.avatarIdForResName("avatar_default"))
        assertEquals(0, AvatarCatalog.avatarIdForResName("missing"))
        assertEquals("avatar_neutral_01", AvatarCatalog.resNameForAvatarId(1))
        assertEquals("avatar_neutral_12", AvatarCatalog.resNameForAvatarId(12))
        assertEquals("avatar_figure_confucius", AvatarCatalog.resNameForAvatarId(13))
        assertEquals("avatar_figure_caoxueqin", AvatarCatalog.resNameForAvatarId(22))
        assertEquals("avatar_default", AvatarCatalog.resNameForAvatarId(0))
        assertEquals("avatar_default", AvatarCatalog.resNameForAvatarId(99))
        assertEquals("avatar_default", AvatarCatalog.normalizeResName(null))
        assertEquals("avatar_neutral_05", AvatarCatalog.normalizeResName(" avatar_neutral_05 "))
    }

    @Test
    fun encodeDecodeRoundTripsEveryFieldWithAvatarId() {
        val entities = listOf(
            IdentityEntity(
                id = 7,
                name = "孔子",
                avatarResName = "avatar_figure_confucius",
                nationality = "中国",
                gender = Gender.MALE,
                birthYear = -551,
                deathYear = -479,
                occupation = "思想家",
                motto = "学而时习之",
                famousWork = "论语",
                bio = "春秋时期思想家、教育家",
                isActive = true
            ),
            IdentityEntity(
                id = 9,
                name = "Ada",
                avatarResName = "avatar_neutral_03",
                nationality = "UK",
                gender = Gender.FEMALE,
                occupation = "Mathematician"
            ),
        )
        val json = IdentityBatchCodec.encode(entities)
        val root = JSONObject(json)
        assertEquals(IdentityBatchCodec.VERSION, root.getInt("version"))
        val first = root.getJSONArray("identities").getJSONObject(0)
        assertEquals(13, first.getInt("avatarId"))
        assertTrue(!first.has("id"))

        val parsed = IdentityBatchCodec.decode(json)
        assertNotNull(parsed)
        assertEquals(0, parsed!!.skipped)
        assertEquals(2, parsed.identities.size)
        val firstDecoded = parsed.identities[0]
        assertEquals("孔子", firstDecoded.name)
        assertEquals("avatar_figure_confucius", firstDecoded.avatarResName)
        assertEquals(Gender.MALE, firstDecoded.gender)
        assertEquals(-551, firstDecoded.birthYear)
        assertEquals(-479, firstDecoded.deathYear)
        assertEquals("思想家", firstDecoded.occupation)
        assertEquals("学而时习之", firstDecoded.motto)
        assertEquals("论语", firstDecoded.famousWork)
        assertEquals("春秋时期思想家、教育家", firstDecoded.bio)
        assertEquals(0L, firstDecoded.id)
        val second = parsed.identities[1]
        assertEquals("avatar_neutral_03", second.avatarResName)
        assertEquals(Gender.FEMALE, second.gender)
        assertNull(second.birthYear)
    }

    @Test
    fun bareArrayAndStringFieldsAreAcceptedAndInvalidRowsSkipped() {
        val array = JSONArray().apply {
            put(JSONObject().apply {
                put("name", "  Socrates  ")
                put("avatarId", "14")
                put("gender", "male")
                put("birthYear", "-470")
            })
            put(JSONObject().put("name", "   "))
            put(JSONObject().put("avatarId", 3))
            put(JSONObject().apply {
                put("name", "Default")
                put("avatarResName", "not-a-real-avatar")
            })
        }
        val parsed = IdentityBatchCodec.decode(array.toString())
        assertNotNull(parsed)
        assertEquals(2, parsed!!.identities.size)
        assertEquals(2, parsed.skipped)
        assertEquals("Socrates", parsed.identities[0].name)
        assertEquals("avatar_figure_socrates", parsed.identities[0].avatarResName)
        assertEquals(Gender.MALE, parsed.identities[0].gender)
        assertEquals(-470, parsed.identities[0].birthYear)
        assertEquals("avatar_default", parsed.identities[1].avatarResName)
    }

    @Test
    fun malformedInputReturnsNull() {
        assertNull(IdentityBatchCodec.decode(""))
        assertNull(IdentityBatchCodec.decode("   "))
        assertNull(IdentityBatchCodec.decode("not json"))
        assertNull(IdentityBatchCodec.decode("{\"version\":1}"))
        assertNull(IdentityBatchCodec.decode("{\"identities\": \"oops\"}"))
    }
}
