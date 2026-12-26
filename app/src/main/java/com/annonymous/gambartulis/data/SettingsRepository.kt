package com.annonymous.gambartulis.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.annonymous.gambartulis.model.CameraFacing
import com.annonymous.gambartulis.model.CameraSettings
import com.annonymous.gambartulis.model.FlashSetting
import com.annonymous.gambartulis.model.LogoPosition
import com.annonymous.gambartulis.model.ThemeMode
import com.annonymous.gambartulis.model.TimeFormat
import com.annonymous.gambartulis.model.TimerDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gps_camera_settings"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val LOGO_POSITION = stringPreferencesKey("logo_position")
        val FLASH = stringPreferencesKey("flash")
        val FACING = stringPreferencesKey("facing")
        val MIRROR_IMAGE = booleanPreferencesKey("mirror_image")
        val TIMER_DURATION = intPreferencesKey("timer_duration")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
    }

    val settingsFlow: Flow<CameraSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            CameraSettings(
                timeFormat = TimeFormat.fromKey(prefs[Keys.TIME_FORMAT]),
                logoPosition = LogoPosition.fromKey(prefs[Keys.LOGO_POSITION]),
                flash = FlashSetting.fromKey(prefs[Keys.FLASH]),
                facing = CameraFacing.fromKey(prefs[Keys.FACING]),
                mirrorImage = prefs[Keys.MIRROR_IMAGE] ?: false,
                timerDuration = TimerDuration.fromSeconds(prefs[Keys.TIMER_DURATION] ?: 0),
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                showGrid = prefs[Keys.SHOW_GRID] ?: false
            )
        }

    suspend fun setTimeFormat(format: TimeFormat) {
        context.settingsDataStore.edit { it[Keys.TIME_FORMAT] = format.key }
    }

    suspend fun setLogoPosition(position: LogoPosition) {
        context.settingsDataStore.edit { it[Keys.LOGO_POSITION] = position.key }
    }

    suspend fun setFlash(flash: FlashSetting) {
        context.settingsDataStore.edit { it[Keys.FLASH] = flash.key }
    }

    suspend fun setFacing(facing: CameraFacing) {
        context.settingsDataStore.edit { it[Keys.FACING] = facing.key }
    }

    suspend fun setMirrorImage(mirror: Boolean) {
        context.settingsDataStore.edit { it[Keys.MIRROR_IMAGE] = mirror }
    }

    suspend fun setTimerDuration(duration: TimerDuration) {
        context.settingsDataStore.edit { it[Keys.TIMER_DURATION] = duration.seconds }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setShowGrid(showGrid: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_GRID] = showGrid }
    }
}
