package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.pdf.ReaderColorMode
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monkDataStore by preferencesDataStore(name = "pdf_monk_prefs")

enum class PagePreset(val label: String) {
    A4("A4 (210 x 297 mm)"),
    LETTER("US Letter (8.5 x 11 in)"),
    FIT("Fit to Content")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeSkin: ThemeSkin = ThemeSkin.CALM_SAFFRON,
    val defaultPagePreset: PagePreset = PagePreset.A4,
    val compressionQuality: Int = 78,
    val keepOriginalOnEdit: Boolean = true,
    val readerNightInvert: Boolean = false,
    val readerColorMode: ReaderColorMode = ReaderColorMode.LIGHT,
    val stylusOnlyInk: Boolean = false,
    val customFolders: Set<String> = emptySet(),
    val protectedFolders: Set<String> = emptySet(),
    val folderPinHash: String = "",
    val biometricUnlockEnabled: Boolean = true,
    val includeBrandFooter: Boolean = true
)

class MonkPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_SKIN = stringPreferencesKey("theme_skin")
        val PAGE_PRESET = stringPreferencesKey("page_preset")
        val COMPRESSION_QUALITY = intPreferencesKey("compression_quality")
        val KEEP_ORIGINAL = booleanPreferencesKey("keep_original")
        val READER_INVERT = booleanPreferencesKey("reader_invert")
        val READER_COLOR_MODE = stringPreferencesKey("reader_color_mode")
        val STYLUS_ONLY_INK = booleanPreferencesKey("stylus_only_ink")
        val CUSTOM_FOLDERS = stringSetPreferencesKey("custom_folders")
        val PROTECTED_FOLDERS = stringSetPreferencesKey("protected_folders")
        val FOLDER_PIN_HASH = stringPreferencesKey("folder_pin_hash")
        val BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock")
        val INCLUDE_BRAND_FOOTER = booleanPreferencesKey("include_brand_footer")
    }

    val preferencesFlow: Flow<UserPreferences> = context.monkDataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val skin = runCatching {
            ThemeSkin.valueOf(prefs[Keys.THEME_SKIN] ?: ThemeSkin.CALM_SAFFRON.name)
        }.getOrDefault(ThemeSkin.CALM_SAFFRON)
        val preset = runCatching {
            PagePreset.valueOf(prefs[Keys.PAGE_PRESET] ?: PagePreset.A4.name)
        }.getOrDefault(PagePreset.A4)
        val legacyInvert = prefs[Keys.READER_INVERT] ?: false
        val colorMode = runCatching {
            val saved = prefs[Keys.READER_COLOR_MODE]
            if (saved != null) ReaderColorMode.valueOf(saved)
            else if (legacyInvert) ReaderColorMode.SMART_DARK else ReaderColorMode.LIGHT
        }.getOrDefault(if (legacyInvert) ReaderColorMode.SMART_DARK else ReaderColorMode.LIGHT)

        UserPreferences(
            themeMode = theme,
            themeSkin = skin,
            defaultPagePreset = preset,
            compressionQuality = prefs[Keys.COMPRESSION_QUALITY] ?: 78,
            keepOriginalOnEdit = prefs[Keys.KEEP_ORIGINAL] ?: true,
            readerNightInvert = colorMode == ReaderColorMode.SMART_DARK,
            readerColorMode = colorMode,
            stylusOnlyInk = prefs[Keys.STYLUS_ONLY_INK] ?: false,
            customFolders = prefs[Keys.CUSTOM_FOLDERS] ?: emptySet(),
            protectedFolders = prefs[Keys.PROTECTED_FOLDERS] ?: emptySet(),
            folderPinHash = prefs[Keys.FOLDER_PIN_HASH] ?: "",
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK] ?: true,
            includeBrandFooter = prefs[Keys.INCLUDE_BRAND_FOOTER] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.monkDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemeSkin(skin: ThemeSkin) {
        context.monkDataStore.edit { it[Keys.THEME_SKIN] = skin.name }
    }

    suspend fun setDefaultPagePreset(preset: PagePreset) {
        context.monkDataStore.edit { it[Keys.PAGE_PRESET] = preset.name }
    }

    suspend fun setCompressionQuality(quality: Int) {
        context.monkDataStore.edit { it[Keys.COMPRESSION_QUALITY] = quality.coerceIn(20, 100) }
    }

    suspend fun setReaderNightInvert(enabled: Boolean) {
        val nextMode = if (enabled) ReaderColorMode.SMART_DARK else ReaderColorMode.LIGHT
        context.monkDataStore.edit {
            it[Keys.READER_INVERT] = enabled
            it[Keys.READER_COLOR_MODE] = nextMode.name
        }
    }

    suspend fun setReaderColorMode(mode: ReaderColorMode) {
        context.monkDataStore.edit {
            it[Keys.READER_COLOR_MODE] = mode.name
            it[Keys.READER_INVERT] = mode == ReaderColorMode.SMART_DARK
        }
    }

    suspend fun setStylusOnlyInk(enabled: Boolean) {
        context.monkDataStore.edit { it[Keys.STYLUS_ONLY_INK] = enabled }
    }

    suspend fun addCustomFolder(folderName: String) {
        val clean = folderName.trim()
        if (clean.isEmpty()) return
        context.monkDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_FOLDERS].orEmpty()
            prefs[Keys.CUSTOM_FOLDERS] = current + clean
        }
    }

    suspend fun setFolderProtected(folderName: String, isProtected: Boolean) {
        val clean = folderName.trim()
        if (clean.isEmpty()) return
        context.monkDataStore.edit { prefs ->
            val current = prefs[Keys.PROTECTED_FOLDERS].orEmpty()
            prefs[Keys.PROTECTED_FOLDERS] = if (isProtected) current + clean else current.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        }
    }

    suspend fun setFolderPinHash(saltedHash: String) {
        context.monkDataStore.edit { it[Keys.FOLDER_PIN_HASH] = saltedHash }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.monkDataStore.edit { it[Keys.BIOMETRIC_UNLOCK] = enabled }
    }

    suspend fun setIncludeBrandFooter(enabled: Boolean) {
        context.monkDataStore.edit { it[Keys.INCLUDE_BRAND_FOOTER] = enabled }
    }
}
