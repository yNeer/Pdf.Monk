package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class UserPresetScope(val label: String) {
    PERSONAL("Personal"),
    ORGANIZATION("Organization")
}

enum class UserPresetCategory(val label: String) {
    SIGNER("Signature"),
    HEADER("Header"),
    FOOTER("Footer"),
    WATERMARK("Watermark"),
    ADDRESS("Address"),
    CUSTOM("Custom")
}

data class UserPreset(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String,
    val category: UserPresetCategory = UserPresetCategory.CUSTOM,
    val scope: UserPresetScope = UserPresetScope.PERSONAL,
    val ownerName: String = ""
) {
    val groupTitle: String
        get() {
            val cleanOwner = ownerName.trim()
            return if (cleanOwner.isNotEmpty()) "${scope.label} + $cleanOwner" else scope.label
        }
}

data class UserProfileData(
    val displayName: String = "",
    val email: String = "",
    val organization: String = "",
    val city: String = "",
    val presets: List<UserPreset> = emptyList()
) {
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "PM"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts[0].take(1) + parts.last().take(1)).uppercase()
            }
        }
}

/**
 * 100% offline local profile & reusable presets store backed by a JSON file in app-private storage.
 */
class UserProfileStore(private val file: File) {

    suspend fun load(): UserProfileData = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext UserProfileData()
        runCatching {
            val root = JSONObject(file.readText())
            val presetsJson = root.optJSONArray("presets") ?: JSONArray()
            val presets = buildList {
                for (i in 0 until presetsJson.length()) {
                    val obj = presetsJson.optJSONObject(i) ?: continue
                    val label = obj.optString("label").trim()
                    val value = obj.optString("value").trim()
                    if (label.isEmpty() || value.isEmpty()) continue
                    val catName = obj.optString("category", UserPresetCategory.CUSTOM.name)
                    val category = runCatching { UserPresetCategory.valueOf(catName) }
                        .getOrDefault(UserPresetCategory.CUSTOM)
                    val scopeName = obj.optString("scope", UserPresetScope.PERSONAL.name)
                    val scope = runCatching { UserPresetScope.valueOf(scopeName) }
                        .getOrDefault(UserPresetScope.PERSONAL)
                    add(
                        UserPreset(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            label = label,
                            value = value,
                            category = category,
                            scope = scope,
                            ownerName = obj.optString("ownerName").trim()
                        )
                    )
                }
            }
            UserProfileData(
                displayName = root.optString("displayName"),
                email = root.optString("email"),
                organization = root.optString("organization"),
                city = root.optString("city"),
                presets = presets
            )
        }.getOrDefault(UserProfileData())
    }

    suspend fun save(profile: UserProfileData): Unit = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        val arr = JSONArray()
        profile.presets.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("label", preset.label.trim())
                    put("value", preset.value.trim())
                    put("category", preset.category.name)
                    put("scope", preset.scope.name)
                    put("ownerName", preset.ownerName.trim())
                }
            )
        }
        val root = JSONObject().apply {
            put("displayName", profile.displayName.trim())
            put("email", profile.email.trim())
            put("organization", profile.organization.trim())
            put("city", profile.city.trim())
            put("presets", arr)
        }
        file.writeText(root.toString(2))
    }
}
