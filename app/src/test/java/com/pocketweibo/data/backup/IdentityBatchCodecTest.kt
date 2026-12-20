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
    fun avatarIdsCoverThreePresetsAndLegacyNames() {
        assertEquals(1, AvatarCatalog.avatarIdForResName("avatar_male"))
        assertEquals(2, AvatarCatalog.avatarIdForResName("avatar_female"))
        assertEquals(3, AvatarCatalog.avatarIdForResName("avatar_unknown"))
        // Legacy names normalize into the 3 presets.
        assertEquals(1, AvatarCatalog.avatarIdForResName("avatar_figure_confucius"))
        assertEquals(2, AvatarCatalog.avatarIdForResName("avatar_figure_curie"))
        assertEquals(3, AvatarCatalog.avatarIdForResName("avatar_neutral_01"))
        assertEquals(3, AvatarCatalog.avatarIdForResName("avatar_default"))
        assertEquals(3, AvatarCatalog.avatarIdForResName("missing"))
        assertEquals("avatar_male", AvatarCatalog.resNameForAvatarId(1))
        assertEquals("avatar_female", AvatarCatalog.resNameForAvatarId(2))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForAvatarId(3))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForAvatarId(0))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForAvatarId(99))
        assertEquals("avatar_unknown", AvatarCatalog.normalizeResName(null))
        assertEquals("avatar_male", AvatarCatalog.normalizeResName(" avatar_figure_confucius "))
        assertEquals("avatar_female", AvatarCatalog.normalizeResName("avatar_female_scholar"))
        assertEquals("avatar_unknown", AvatarCatalog.normalizeResName(" avatar_neutral_05 "))
        // Legacy v1 numeric ids.
        assertEquals("avatar_unknown", AvatarCatalog.resNameForLegacyAvatarId(0))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForLegacyAvatarId(3))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForLegacyAvatarId(12))
        assertEquals("avatar_male", AvatarCatalog.resNameForLegacyAvatarId(13))
        assertEquals("avatar_female", AvatarCatalog.resNameForLegacyAvatarId(19))
        assertEquals("avatar_male", AvatarCatalog.resNameForLegacyAvatarId(22))
        // Untagged files (bare arrays / no version) use current ids and still accept legacy figures.
        assertEquals("avatar_male", AvatarCatalog.resNameForUntaggedAvatarId(1))
        assertEquals("avatar_female", AvatarCatalog.resNameForUntaggedAvatarId(2))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForUntaggedAvatarId(3))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForUntaggedAvatarId(0))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForUntaggedAvatarId(null))
        assertEquals("avatar_unknown", AvatarCatalog.resNameForUntaggedAvatarId(5))
        assertEquals("avatar_male", AvatarCatalog.resNameForUntaggedAvatarId(13))
        assertEquals("avatar_female", AvatarCatalog.resNameForUntaggedAvatarId(19))
        assertEquals("avatar_male", AvatarCatalog.resNameForUntaggedAvatarId(22))
    }

    @Test
    fun presetAvatarNamesResolveToDrawableResources() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        AvatarCatalog.presets.forEach { resName ->
            val id = context.resources.getIdentifier(resName, "drawable", context.packageName)
            assertTrue("missing drawable for $resName", id != 0)
        }
    }

    @Test
    fun encodeDecodeRoundTripsEveryFieldWithAvatarId() {
        val entities = listOf(
            IdentityEntity(
                id = 7,
                name = "孔子",
                avatarResName = "avatar_male",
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
                avatarResName = "avatar_female",
                nationality = "UK",
                gender = Gender.FEMALE,
                occupation = "Mathematician"
            ),
            IdentityEntity(
                id = 10,
                name = "Anon",
                avatarResName = "avatar_unknown",
                gender = Gender.OTHER
            ),
        )
        val json = IdentityBatchCodec.encode(entities)
        val root = JSONObject(json)
        assertEquals(IdentityBatchCodec.VERSION, root.getInt("version"))
        assertEquals(2, root.getInt("version"))
        val array = root.getJSONArray("identities")
        val first = array.getJSONObject(0)
        assertEquals(1, first.getInt("avatarId"))
        assertEquals(2, array.getJSONObject(1).getInt("avatarId"))
        assertEquals(3, array.getJSONObject(2).getInt("avatarId"))
        assertTrue(!first.has("id"))

        val parsed = IdentityBatchCodec.decode(json)
        assertNotNull(parsed)
        assertEquals(0, parsed!!.skipped)
        assertEquals(3, parsed.identities.size)
        val firstDecoded = parsed.identities[0]
        assertEquals("孔子", firstDecoded.name)
        assertEquals("avatar_male", firstDecoded.avatarResName)
        assertEquals(Gender.MALE, firstDecoded.gender)
        assertEquals(-551, firstDecoded.birthYear)
        assertEquals(-479, firstDecoded.deathYear)
        assertEquals("思想家", firstDecoded.occupation)
        assertEquals("学而时习之", firstDecoded.motto)
        assertEquals("论语", firstDecoded.famousWork)
        assertEquals("春秋时期思想家、教育家", firstDecoded.bio)
        assertEquals(0L, firstDecoded.id)
        val second = parsed.identities[1]
        assertEquals("avatar_female", second.avatarResName)
        assertEquals(Gender.FEMALE, second.gender)
        assertNull(second.birthYear)
        assertEquals("avatar_unknown", parsed.identities[2].avatarResName)
    }

    @Test
    fun legacyVersionOneIdsStillDecodeToThreePresets() {
        val legacy = """
            {"version":1,"identities":[
              {"name":"Socrates","avatarId":14},
              {"name":"Curie","avatarId":19},
              {"name":"Neutral","avatarId":5},
              {"name":"Default","avatarId":0}
            ]}
        """.trimIndent()
        val parsed = IdentityBatchCodec.decode(legacy)
        assertNotNull(parsed)
        assertEquals(0, parsed!!.skipped)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown", "avatar_unknown"),
            parsed.identities.map { it.avatarResName }
        )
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
        assertEquals("avatar_male", parsed.identities[0].avatarResName)
        assertEquals(Gender.MALE, parsed.identities[0].gender)
        assertEquals(-470, parsed.identities[0].birthYear)
        assertEquals("avatar_unknown", parsed.identities[1].avatarResName)
    }

    @Test
    fun documentedBareArrayAndUntaggedObjectApplyCurrentAvatarIds() {
        val documented = """
            [
              {"name":"孔子","avatarId":1,"nationality":"中国","occupation":"思想家"},
              {"name":"居里夫人","avatarId":2,"gender":"FEMALE"},
              {"name":"无名氏","avatarId":3},
              {"name":"没有头像"}
            ]
        """.trimIndent()
        val parsed = IdentityBatchCodec.decode(documented)
        assertNotNull(parsed)
        assertEquals(0, parsed!!.skipped)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown", "avatar_unknown"),
            parsed.identities.map { it.avatarResName }
        )

        val untagged = """
            {"identities":[
              {"name":"A","avatarId":"1"},
              {"name":"B","avatarId":2},
              {"name":"C"},
              {"name":"D","avatarId":99}
            ]}
        """.trimIndent()
        val untaggedParsed = IdentityBatchCodec.decode(untagged)
        assertNotNull(untaggedParsed)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown", "avatar_unknown"),
            untaggedParsed!!.identities.map { it.avatarResName }
        )
    }

    @Test
    fun explicitVersionTwoKeepsUnknownFallbackForMissingIds() {
        val current = """
            {"version":2,"identities":[
              {"name":"M","avatarId":1},
              {"name":"F","avatarId":2},
              {"name":"U"},
              {"name":"OldFigureId","avatarId":14}
            ]}
        """.trimIndent()
        val parsed = IdentityBatchCodec.decode(current)
        assertNotNull(parsed)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown", "avatar_unknown"),
            parsed!!.identities.map { it.avatarResName }
        )
    }

    @Test
    fun importExampleJsonInResourcesParsesToThreeIdentities() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val raw = context.getString(com.pocketweibo.R.string.identity_import_example)
        val parsed = IdentityBatchCodec.decode(raw)
        assertNotNull(parsed)
        assertEquals(0, parsed!!.skipped)
        assertEquals(3, parsed.identities.size)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown"),
            parsed.identities.map { it.avatarResName }
        )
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
