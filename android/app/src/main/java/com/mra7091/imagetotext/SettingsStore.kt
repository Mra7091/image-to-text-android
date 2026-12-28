package com.mra7091.imagetotext

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

data class AppSettings(
    val apiKey: String,
    val model: String,
    val historyLimit: Int,
    val normalizePersian: Boolean,
)

object SettingsStore {
    private const val PREF_FILE = "i2t_secure_settings"
    private const val KEY_API = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_LIMIT = "history_limit"
    private const val KEY_NORMALIZE = "normalize_persian"

    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    const val DEFAULT_LIMIT = 100

    private fun prefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context.applicationContext,
            PREF_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun load(context: Context): AppSettings {
        val p = prefs(context)
        return AppSettings(
            apiKey = p.getString(KEY_API, "")?.trim().orEmpty(),
            model = p.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty().ifEmpty { DEFAULT_MODEL },
            historyLimit = p.getInt(KEY_LIMIT, DEFAULT_LIMIT).coerceIn(0, 1000),
            normalizePersian = p.getBoolean(KEY_NORMALIZE, true),
        )
    }

    fun save(context: Context, settings: AppSettings) {
        prefs(context).edit()
            .putString(KEY_API, settings.apiKey.trim())
            .putString(KEY_MODEL, settings.model.trim().ifEmpty { DEFAULT_MODEL })
            .putInt(KEY_LIMIT, settings.historyLimit.coerceIn(0, 1000))
            .putBoolean(KEY_NORMALIZE, settings.normalizePersian)
            .apply()
    }
}
