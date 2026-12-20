package com.pocketweibo.data.backup

import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import org.json.JSONArray
import org.json.JSONObject

data class IdentityBatchParseResult(
    val identities: List<IdentityEntity>,
    val skipped: Int,
)

data class IdentityBatchImportOutcome(
    val imported: Int,
    val skipped: Int,
    val valid: Boolean = true,
)

/**
 * F-111 / F-127: portable batch format for Identity Management import/export.
 * JSON: { "version": 2, "identities": [ { "name": "...", "avatarId": 1, ... } ] }
 * `avatarId`: 1 male, 2 female, 3 unknown/default. Export always writes the wrapper with
 * `version: 2`; import also accepts a bare array or an object without `version`, where 1/2/3
 * are the current ids and legacy 13–22 figure ids still map. Explicit version 1 files keep the
 * legacy mapping (1–12 neutral line art, 13–22 historical figures, 0 default). Missing or
 * unrecognised avatar ids fall back to the unknown preset.
 */
object IdentityBatchCodec {
    const val VERSION = 2

    private enum class AvatarIdScheme { CURRENT, LEGACY, UNTAGGED }

    fun encode(identities: List<IdentityEntity>): String {
        val array = JSONArray()
        identities.forEach { identity ->
            array.put(
                JSONObject().apply {
                    put("name", identity.name)
                    put("avatarId", AvatarCatalog.avatarIdForResName(identity.avatarResName))
                    put("nationality", identity.nationality)
                    put("gender", identity.gender.name)
                    if (identity.birthYear != null) put("birthYear", identity.birthYear)
                    if (identity.deathYear != null) put("deathYear", identity.deathYear)
                    put("occupation", identity.occupation)
                    put("motto", identity.motto)
                    put("famousWork", identity.famousWork)
                    put("bio", identity.bio)
                }
            )
        }
        return JSONObject().apply {
            put("version", VERSION)
            put("identities", array)
        }.toString(2)
    }

    /**
     * Accepts either the wrapper object above or a bare JSON array. Invalid entries are skipped
     * and counted; a malformed root returns null so callers can show an import failure.
     */
    fun decode(raw: String): IdentityBatchParseResult? {
        val text = raw.trim().trimStart('\uFEFF')
        if (text.isEmpty()) return null
        val (array, scheme) = runCatching {
            if (text.startsWith("[")) {
                JSONArray(text) to AvatarIdScheme.UNTAGGED
            } else {
                val root = JSONObject(text)
                val identities = root.optJSONArray("identities")
                    ?: throw IllegalArgumentException("missing identities")
                val scheme = if (!root.has("version") || root.isNull("version")) {
                    AvatarIdScheme.UNTAGGED
                } else if (parseInt(root.opt("version")) >= 2) {
                    AvatarIdScheme.CURRENT
                } else {
                    AvatarIdScheme.LEGACY
                }
                identities to scheme
            }
        }.getOrNull() ?: return null

        val identities = mutableListOf<IdentityEntity>()
        var skipped = 0
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            val identity = obj?.let { parseIdentity(it, scheme) }
            if (identity == null) skipped++ else identities.add(identity)
        }
        return IdentityBatchParseResult(identities, skipped)
    }

    private fun parseIdentity(obj: JSONObject, scheme: AvatarIdScheme): IdentityEntity? {
        val name = obj.optString("name", "").trim()
        if (name.isEmpty()) return null
        val avatarResName = when {
            obj.has("avatarId") -> {
                val id = parseInt(obj.opt("avatarId"))
                when (scheme) {
                    AvatarIdScheme.CURRENT -> AvatarCatalog.resNameForAvatarId(id)
                    AvatarIdScheme.LEGACY -> AvatarCatalog.resNameForLegacyAvatarId(id)
                    AvatarIdScheme.UNTAGGED -> AvatarCatalog.resNameForUntaggedAvatarId(id)
                }
            }
            obj.has("avatarResName") -> AvatarCatalog.normalizeResName(
                obj.optString("avatarResName", "")
            )
            else -> AvatarCatalog.DEFAULT_AVATAR_RES
        }
        return IdentityEntity(
            id = 0,
            name = name,
            avatarResName = avatarResName,
            customAvatarUri = null,
            nationality = obj.optString("nationality", "").trim(),
            gender = parseGender(obj.optString("gender", "")),
            birthYear = optNullableInt(obj, "birthYear"),
            deathYear = optNullableInt(obj, "deathYear"),
            occupation = obj.optString("occupation", "").trim(),
            motto = obj.optString("motto", "").trim(),
            famousWork = obj.optString("famousWork", "").trim(),
            bio = obj.optString("bio", "").trim(),
            createdAt = System.currentTimeMillis(),
            isActive = false,
        )
    }

    private fun parseGender(raw: String): Gender = when (raw.trim().uppercase()) {
        "MALE", "M", "男" -> Gender.MALE
        "FEMALE", "F", "女" -> Gender.FEMALE
        else -> Gender.OTHER
    }

    private fun optNullableInt(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return parseInt(obj.opt(key))
    }

    private fun parseInt(raw: Any?): Int = when (raw) {
        is Number -> raw.toInt()
        is String -> raw.trim().toIntOrNull() ?: 0
        else -> 0
    }
}
