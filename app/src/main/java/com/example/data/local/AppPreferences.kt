package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "schoolsphere_prefs")

data class UserPreferencesState(
    val darkTheme: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val soundsEnabled: Boolean = true,
    val notifAbsence: Boolean = true,
    val notifDiscipline: Boolean = true,
    val notifHomework: Boolean = true,
    val notifLowMarks: Boolean = true,
    val notifFeeDue: Boolean = true,
    val sessionSchoolId: String? = null,
    val sessionUserId: String? = null,
    val sessionRole: String? = null
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val NOTIF_ABSENCE = booleanPreferencesKey("notif_absence")
        val NOTIF_DISCIPLINE = booleanPreferencesKey("notif_discipline")
        val NOTIF_HOMEWORK = booleanPreferencesKey("notif_homework")
        val NOTIF_LOW_MARKS = booleanPreferencesKey("notif_low_marks")
        val NOTIF_FEE_DUE = booleanPreferencesKey("notif_fee_due")
        val SESSION_SCHOOL_ID = stringPreferencesKey("session_school_id")
        val SESSION_USER_ID = stringPreferencesKey("session_user_id")
        val SESSION_ROLE = stringPreferencesKey("session_role")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        UserPreferencesState(
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            language = if (prefs[Keys.LANGUAGE] == "hi") AppLanguage.HI else AppLanguage.EN,
            soundsEnabled = prefs[Keys.SOUNDS_ENABLED] ?: true,
            notifAbsence = prefs[Keys.NOTIF_ABSENCE] ?: true,
            notifDiscipline = prefs[Keys.NOTIF_DISCIPLINE] ?: true,
            notifHomework = prefs[Keys.NOTIF_HOMEWORK] ?: true,
            notifLowMarks = prefs[Keys.NOTIF_LOW_MARKS] ?: true,
            notifFeeDue = prefs[Keys.NOTIF_FEE_DUE] ?: true,
            sessionSchoolId = prefs[Keys.SESSION_SCHOOL_ID],
            sessionUserId = prefs[Keys.SESSION_USER_ID],
            sessionRole = prefs[Keys.SESSION_ROLE]
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSoundsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUNDS_ENABLED] = enabled }
    }

    suspend fun setNotifPreference(keyName: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            when (keyName) {
                "absence" -> prefs[Keys.NOTIF_ABSENCE] = enabled
                "discipline" -> prefs[Keys.NOTIF_DISCIPLINE] = enabled
                "homework" -> prefs[Keys.NOTIF_HOMEWORK] = enabled
                "low_marks" -> prefs[Keys.NOTIF_LOW_MARKS] = enabled
                "fee_due" -> prefs[Keys.NOTIF_FEE_DUE] = enabled
            }
        }
    }

    suspend fun saveSession(schoolId: String, userId: String, role: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SESSION_SCHOOL_ID] = schoolId
            prefs[Keys.SESSION_USER_ID] = userId
            prefs[Keys.SESSION_ROLE] = role
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SESSION_SCHOOL_ID)
            prefs.remove(Keys.SESSION_USER_ID)
            prefs.remove(Keys.SESSION_ROLE)
        }
    }
}
