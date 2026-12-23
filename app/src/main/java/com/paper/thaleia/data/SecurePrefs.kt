package com.paper.thaleia.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

/**
 * Encrypted SharedPreferences backed by a non-exportable Android Keystore key.
 * Old plaintext preference files are copied into the encrypted file, then deleted.
 */
object SecurePrefs {
    private const val MASTER_KEY_ALIAS = "thaleia_master_key"
    private const val SETTINGS_FILE = "thaleia_settings_secure"
    private const val WIDGET_FILE = "widget_category_pages_secure"
    private const val LEGACY_SETTINGS_FILE = "thaleia_settings"
    private const val LEGACY_WIDGET_FILE = "widget_category_pages"
    private const val KEY_DB_PASSPHRASE = "db_passphrase"

    @Volatile
    private var settingsPrefs: SharedPreferences? = null

    @Volatile
    private var widgetPrefs: SharedPreferences? = null

    @Volatile
    private var cachedPassphrase: String? = null

    fun settings(context: Context): SharedPreferences =
        settingsPrefs ?: synchronized(this) {
            settingsPrefs ?: open(
                context,
                SETTINGS_FILE,
                LEGACY_SETTINGS_FILE,
            ).also { settingsPrefs = it }
        }

    fun widget(context: Context): SharedPreferences =
        widgetPrefs ?: synchronized(this) {
            widgetPrefs ?: open(
                context,
                WIDGET_FILE,
                LEGACY_WIDGET_FILE,
            ).also { widgetPrefs = it }
        }

    /**
     * Random 256-bit passphrase for the encrypted database, kept only in encrypted
     * preferences so the Keystore key protects it.
     */
    fun databasePassphrase(context: Context): String {
        cachedPassphrase?.let { return it }
        return synchronized(this) {
            cachedPassphrase ?: run {
                val prefs = settings(context)
                val existing = prefs.getString(KEY_DB_PASSPHRASE, null)
                val passphrase = if (existing != null) {
                    existing
                } else {
                    val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    if (!prefs.edit().putString(KEY_DB_PASSPHRASE, encoded).commit()) {
                        throw IllegalStateException("Could not store database key")
                    }
                    encoded
                }
                cachedPassphrase = passphrase
                passphrase
            }
        }
    }

    private fun open(context: Context, secureName: String, legacyName: String): SharedPreferences {
        val appContext = context.applicationContext
        val masterKey = MasterKey.Builder(appContext, MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val secure = EncryptedSharedPreferences.create(
            appContext,
            secureName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        migrateLegacy(appContext, legacyName, secure)
        return secure
    }

    @Suppress("UNCHECKED_CAST")
    private fun migrateLegacy(
        context: Context,
        legacyName: String,
        secure: SharedPreferences,
    ) {
        val legacy = context.getSharedPreferences(legacyName, Context.MODE_PRIVATE)
        val values = legacy.all
        if (values.isEmpty()) return
        val editor = secure.edit()
        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Set<*> -> editor.putStringSet(key, (value as Set<String>).toSet())
                else -> Unit
            }
        }
        if (editor.commit()) {
            legacy.edit().clear().commit()
            context.deleteSharedPreferences(legacyName)
        }
    }
}
