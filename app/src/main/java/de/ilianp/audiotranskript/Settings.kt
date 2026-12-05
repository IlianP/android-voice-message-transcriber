package de.ilianp.audiotranskript

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** A selectable transcription language. An empty [code] means "auto-detect". */
data class LanguageOption(val label: String, val code: String)

val LANGUAGE_OPTIONS = listOf(
    LanguageOption("Automatisch erkennen", ""),
    LanguageOption("Deutsch", "de"),
    LanguageOption("Englisch", "en"),
)

/**
 * Persisted settings. API keys are stored in an [EncryptedSharedPreferences] file; if the
 * keystore-backed store cannot be created (rare, older/broken devices) we fall back to plain
 * preferences so the app keeps working. Values from the legacy plaintext "settings" file are
 * migrated on first run.
 */
class Settings(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context).also { securePrefs ->
        migrateLegacy(context, securePrefs)
        dropObsoleteKeys(securePrefs)
    }

    var openRouterApiKey: String
        get() = prefs.getString(KEY_OPENROUTER, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_OPENROUTER, value.trim()).apply()
        }

    var languageCode: String
        get() = prefs.getString(KEY_LANG, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LANG, value).apply()
        }

    /** Last chosen playback speed factor (1.0, 1.5, 2.0, 2.5). */
    var playbackSpeedFactor: Float
        get() = prefs.getFloat(KEY_SPEED, 1.0f)
        set(value) {
            prefs.edit().putFloat(KEY_SPEED, value).apply()
        }

    /** How much of the history to keep - see [TranscriptHistory]. */
    var historyLimits: HistoryLimits
        get() = HistoryLimits(
            maxEntries = prefs.getInt(KEY_HISTORY_ENTRIES, HistoryLimits.DEFAULT_MAX_ENTRIES),
            maxAgeDays = prefs.getInt(KEY_HISTORY_DAYS, HistoryLimits.DEFAULT_MAX_AGE_DAYS),
        )
        set(value) {
            prefs.edit()
                .putInt(KEY_HISTORY_ENTRIES, value.maxEntries)
                .putInt(KEY_HISTORY_DAYS, value.maxAgeDays)
                .apply()
        }

    companion object {
        private const val SECURE_FILE = "settings_secure"
        private const val LEGACY_FILE = "settings"
        private const val PROBE_FILE = "settings_encryption_probe"
        private const val KEY_OPENROUTER = "openrouter_api_key"

        /** Keys of providers the app no longer uses (fal.ai, Groq, Soniox). */
        private val OBSOLETE_KEYS = listOf("fal_api_key", "api_key", "soniox_api_key")
        private const val KEY_LANG = "language"
        private const val KEY_SPEED = "playback_speed"
        private const val KEY_HISTORY_ENTRIES = "history_max_entries"
        private const val KEY_HISTORY_DAYS = "history_max_days"

        /**
         * Opens the encrypted store, and recreates it if — and only if — the existing file is
         * the thing that is broken.
         *
         * The master key lives in the Android Keystore, which no backup or device transfer
         * carries along and which the system can also drop on its own (some lock-screen
         * changes invalidate keys). Next to a surviving [SECURE_FILE] that leaves ciphertext
         * nobody can read any more, this app included. Falling straight through to plain
         * preferences would keep using that same file name and write every newly entered API
         * key into it in cleartext, permanently and silently.
         *
         * Recreating the store is only the right answer when encryption itself works here,
         * though. On a device that can never build a keystore-backed store, every single
         * construction would otherwise delete the user's keys — so [canEncrypt] probes with a
         * throwaway file first, and a failing probe means the stored values are kept and used
         * as they are.
         */
        private fun createPrefs(context: Context): SharedPreferences = try {
            openEncrypted(context, SECURE_FILE)
        } catch (first: Exception) {
            if (canEncrypt(context)) {
                Log.w("AudioTranskript", "Encrypted store unreadable, recreating it", first)
                context.deleteSharedPreferences(SECURE_FILE)
                try {
                    openEncrypted(context, SECURE_FILE)
                } catch (second: Exception) {
                    Log.w("AudioTranskript", "Recreating the store failed, using plain prefs", second)
                    context.getSharedPreferences(SECURE_FILE, Context.MODE_PRIVATE)
                }
            } else {
                Log.w("AudioTranskript", "Encryption unavailable, using plain prefs", first)
                context.getSharedPreferences(SECURE_FILE, Context.MODE_PRIVATE)
            }
        }

        /**
         * Whether a keystore-backed store can be created at all, checked on a throwaway file so
         * the answer says nothing about the state of [SECURE_FILE].
         */
        private fun canEncrypt(context: Context): Boolean = try {
            openEncrypted(context, PROBE_FILE)
            context.deleteSharedPreferences(PROBE_FILE)
            true
        } catch (e: Exception) {
            false
        }

        private fun openEncrypted(context: Context, fileName: String): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                fileName,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        /**
         * The very first versions kept their settings in a plaintext file. Of those only the
         * language is still worth carrying over: the API key in it was a Groq key, which the
         * app no longer uses. The file is cleared either way, so no key stays behind in it.
         */
        private fun migrateLegacy(context: Context, securePrefs: SharedPreferences) {
            val legacy = context.getSharedPreferences(LEGACY_FILE, Context.MODE_PRIVATE)
            if (legacy.all.isEmpty()) return
            if (legacy.contains(KEY_LANG) && !securePrefs.contains(KEY_LANG)) {
                securePrefs.edit().putString(KEY_LANG, legacy.getString(KEY_LANG, "") ?: "").apply()
            }
            legacy.edit().clear().apply()
        }

        /** A stored key for a provider the app dropped is dead weight - and still a secret. */
        private fun dropObsoleteKeys(securePrefs: SharedPreferences) {
            val stale = OBSOLETE_KEYS.filter { securePrefs.contains(it) }
            if (stale.isEmpty()) return
            securePrefs.edit().apply { stale.forEach { remove(it) } }.apply()
        }
    }
}
