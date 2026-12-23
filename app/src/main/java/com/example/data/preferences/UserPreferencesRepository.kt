package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FontSizeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sainygic_prefs")

data class UserSettings(
    val isLightTheme: Boolean = false,
    val fontSizeOption: FontSizeOption = FontSizeOption.MEDIUM,
    val isHomeGrid: Boolean = false,
    val isPinEnabled: Boolean = false,
    val isVaultPinConfigured: Boolean = false,
    val vaultSecurityQuestion: String? = null,
    val isAdminCodeConfigured: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val hasSeeded: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_LIGHT_THEME = booleanPreferencesKey("is_light_theme")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val IS_HOME_GRID = booleanPreferencesKey("is_home_grid")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val VAULT_SEC_QUESTION = stringPreferencesKey("vault_sec_question")
        val VAULT_SEC_ANSWER_HASH = stringPreferencesKey("vault_sec_answer_hash")
        val VAULT_SEC_ANSWER_SALT = stringPreferencesKey("vault_sec_answer_salt")
        val ADMIN_CODE_HASH = stringPreferencesKey("admin_code_hash")
        val ADMIN_CODE_SALT = stringPreferencesKey("admin_code_salt")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val HAS_SEEDED = booleanPreferencesKey("has_seeded")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val fontOption = prefs[Keys.FONT_SIZE]?.let {
            runCatching { FontSizeOption.valueOf(it) }.getOrDefault(FontSizeOption.MEDIUM)
        } ?: FontSizeOption.MEDIUM

        val recent = parseSearches(prefs[Keys.RECENT_SEARCHES])

        UserSettings(
            isLightTheme = prefs[Keys.IS_LIGHT_THEME] ?: false,
            fontSizeOption = fontOption,
            isHomeGrid = prefs[Keys.IS_HOME_GRID] ?: false,
            isPinEnabled = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            isVaultPinConfigured = !prefs[Keys.VAULT_PIN_HASH].isNullOrBlank(),
            vaultSecurityQuestion = prefs[Keys.VAULT_SEC_QUESTION]?.takeIf { it.isNotBlank() },
            isAdminCodeConfigured = !prefs[Keys.ADMIN_CODE_HASH].isNullOrBlank(),
            recentSearches = recent,
            hasSeeded = prefs[Keys.HAS_SEEDED] ?: false
        )
    }

    suspend fun getSnapshot(): UserSettings = settingsFlow.first()

    suspend fun setLightTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_LIGHT_THEME] = enabled }
    }

    suspend fun setFontSize(option: FontSizeOption) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = option.name }
    }

    suspend fun setHomeGrid(isGrid: Boolean) {
        context.dataStore.edit { it[Keys.IS_HOME_GRID] = isGrid }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.HAS_SEEDED] = true }
    }

    suspend fun setPin(pin: String) {
        val salt = generateSalt()
        val hash = sha256(salt + pin)
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val expected = prefs[Keys.PIN_HASH] ?: return false
        return sha256(salt + pin) == expected
    }

    suspend fun disablePin() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setVaultPin(
        pin: String,
        securityQuestion: String? = null,
        securityAnswer: String? = null
    ) {
        val pinSalt = generateSalt()
        val pinHash = sha256(pinSalt + pin)
        context.dataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN_SALT] = pinSalt
            prefs[Keys.VAULT_PIN_HASH] = pinHash
            val q = securityQuestion?.trim().orEmpty()
            val a = securityAnswer?.trim()?.lowercase().orEmpty()
            if (q.isNotEmpty() && a.isNotEmpty()) {
                val aSalt = generateSalt()
                prefs[Keys.VAULT_SEC_QUESTION] = q
                prefs[Keys.VAULT_SEC_ANSWER_SALT] = aSalt
                prefs[Keys.VAULT_SEC_ANSWER_HASH] = sha256(aSalt + a)
            } else if (securityQuestion != null && q.isEmpty()) {
                prefs.remove(Keys.VAULT_SEC_QUESTION)
                prefs.remove(Keys.VAULT_SEC_ANSWER_SALT)
                prefs.remove(Keys.VAULT_SEC_ANSWER_HASH)
            }
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return false
        val expected = prefs[Keys.VAULT_PIN_HASH] ?: return false
        return sha256(salt + pin) == expected
    }

    suspend fun verifyVaultRecoveryAnswer(answer: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.VAULT_SEC_ANSWER_SALT] ?: return false
        val expected = prefs[Keys.VAULT_SEC_ANSWER_HASH] ?: return false
        return sha256(salt + answer.trim().lowercase()) == expected
    }

    suspend fun setAdminAccessCode(code: String) {
        val trimmed = code.trim()
        val salt = generateSalt()
        val hash = sha256(salt + trimmed)
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_CODE_SALT] = salt
            prefs[Keys.ADMIN_CODE_HASH] = hash
        }
    }

    suspend fun verifyAdminAccessCode(code: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.ADMIN_CODE_SALT] ?: return false
        val expected = prefs[Keys.ADMIN_CODE_HASH] ?: return false
        return sha256(salt + code.trim()) == expected
    }

    suspend fun disableAdminAccessCode() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ADMIN_CODE_HASH)
            prefs.remove(Keys.ADMIN_CODE_SALT)
        }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseSearches(prefs[Keys.RECENT_SEARCHES]).toMutableList()
            current.removeAll { it.equals(trimmed, ignoreCase = true) }
            current.add(0, trimmed)
            val capped = current.take(8)
            prefs[Keys.RECENT_SEARCHES] = JSONArray(capped).toString()
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    private fun parseSearches(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun generateSalt(): String {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        return saltBytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
