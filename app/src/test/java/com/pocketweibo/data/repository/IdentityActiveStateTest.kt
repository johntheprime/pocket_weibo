package com.pocketweibo.data.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.PostEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guards F-132's zen sentinel against ever becoming (or hiding) the user's active identity. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class IdentityActiveStateTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: WeiboRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = WeiboRepository(
            db,
            db.identityDao(),
            db.identityScheduleDao(),
            db.postDao(),
            db.commentDao(),
            db.postReminderDao(),
            db.postReminderFiringDao(),
            db.topicDao(),
            ctx
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seedThreeIdentities(): Triple<Long, Long, Long> {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val bob = db.identityDao().insert(IdentityEntity(name = "Bob"))
        val anon = repo.ensureAnonymousIdentity()
        return Triple(alice, bob, anon)
    }

    @Test
    fun setActiveIdentityRefusesAnonymousSentinel() = runBlocking {
        val (alice, _, anon) = seedThreeIdentities()
        repo.setActiveIdentity(anon)
        assertEquals(alice, repo.activeIdentity.first()?.id)
        assertNull(db.identityDao().getIdentityById(anon)?.let { if (it.isActive) it.id else null })
    }

    @Test
    fun activeIdentityFlowIgnoresSentinelEvenIfActiveFlagIsSet() = runBlocking {
        val (_, _, anon) = seedThreeIdentities()
        db.identityDao().deactivateAll()
        db.identityDao().activate(anon, AnonymousIdentity.NAME_KEY)
        // Simulates a legacy/broken row where only the sentinel has isActive = 1.
        assertNull(repo.activeIdentity.first())
    }

    @Test
    fun ensureHealthyActiveIdentityRestoresLastUsedIdentity() = runBlocking {
        val (alice, bob, anon) = seedThreeIdentities()
        db.postDao().insert(PostEntity(identityId = alice, content = "older", createdAt = 100L))
        db.postDao().insert(PostEntity(identityId = bob, content = "newer", createdAt = 200L))
        db.identityDao().deactivateAll()
        db.identityDao().activate(anon, AnonymousIdentity.NAME_KEY)

        repo.ensureHealthyActiveIdentity()

        assertFalse(db.identityDao().getIdentityById(anon)!!.isActive)
        assertEquals(bob, repo.activeIdentity.first()?.id)
        assertEquals(1, db.identityDao().getAllIdentities().first().count { it.isActive })
    }

    @Test
    fun ensureHealthyActiveIdentityFallsBackToNewestUserIdentity() = runBlocking {
        val (_, bob, anon) = seedThreeIdentities()
        db.identityDao().deactivateAll()
        db.identityDao().activate(anon, AnonymousIdentity.NAME_KEY)

        repo.ensureHealthyActiveIdentity()

        assertEquals(bob, repo.activeIdentity.first()?.id)
        assertFalse(db.identityDao().getIdentityById(anon)!!.isActive)
    }

    @Test
    fun daoActivateNeverActivatesSentinel() = runBlocking {
        val (alice, _, anon) = seedThreeIdentities()
        db.identityDao().deactivateAll()
        db.identityDao().activate(anon, AnonymousIdentity.NAME_KEY)
        assertFalse(db.identityDao().getIdentityById(anon)!!.isActive)
        db.identityDao().activate(alice, AnonymousIdentity.NAME_KEY)
        assertEquals(alice, repo.activeIdentity.first()?.id)
    }

    @Test
    fun activeOrAnonymousIdentityFallsBackToSentinelWithoutDuplicates() = runBlocking {
        val first = repo.activeOrAnonymousIdentity()
        val second = repo.activeOrAnonymousIdentity()
        assertEquals(first?.id, second?.id)
        assertEquals(AnonymousIdentity.NAME_KEY, first?.name)
        assertFalse(first!!.isActive)
        assertNull(repo.activeIdentity.first())
        assertEquals(
            1,
            db.identityDao().getAllIdentities().first()
                .count { AnonymousIdentity.isAnonymous(it.name) }
        )
    }

    @Test
    fun activeOrAnonymousIdentityPrefersActiveUserIdentity() = runBlocking {
        val (alice, _, _) = seedThreeIdentities()
        assertEquals(alice, repo.activeOrAnonymousIdentity()?.id)
    }

    @Test
    fun importBackupNeverActivatesSentinel() = runBlocking {
        val (alice, _, anon) = seedThreeIdentities()
        val json = """
            {"identities":[
              {"id":$anon,"name":"${AnonymousIdentity.NAME_KEY}","avatarResName":"avatar_unknown",
               "nationality":"","gender":"OTHER","occupation":"","motto":"","famousWork":"","bio":"",
               "createdAt":1,"isActive":true},
              {"id":$alice,"name":"Alice","avatarResName":"avatar_male",
               "nationality":"","gender":"MALE","occupation":"","motto":"","famousWork":"","bio":"",
               "createdAt":2,"isActive":true}
            ]}
        """.trimIndent()
        assertTrue(repo.importData(json, override = true))
        assertFalse(db.identityDao().getIdentityById(anon)!!.isActive)
        assertEquals(alice, repo.activeIdentity.first()?.id)
    }
}
