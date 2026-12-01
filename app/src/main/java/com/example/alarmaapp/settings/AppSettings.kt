package com.example.alarmaapp.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias de funcionamiento en segundo plano y ahorro de energia del ESP32.
 *
 * Se guardan en el mismo archivo que usa BleRepository ("AlarmaAppPrefs"),
 * pero con claves propias para no mezclarlas con la configuracion del
 * dispositivo ni con la clave AES.
 */
class AppSettings(context: Context) {

    data class Values(
        val backgroundServiceEnabled: Boolean = true,
        val reconnectEnabled: Boolean = true,
        val autoConnectEnabled: Boolean = true,
        val autoStartEnabled: Boolean = false,
        val deepSleepIdleMinutes: Int = 15,
        val powerOffIdleHours: Int = 24,
        val sleepScheduleEnabled: Boolean = false,
        val sleepScheduleDaysMask: Int = ALL_DAYS_MASK,
        val sleepStartMinutes: Int = 23 * 60,
        val sleepEndMinutes: Int = 6 * 60,
        val deepSleepWakeIntervalSec: Int = 60,
        val deepSleepBleWaitSec: Int = 10
    )

    private val prefs: SharedPreferences =
        context.getSharedPreferences("AlarmaAppPrefs", Context.MODE_PRIVATE)

    private val _values = MutableStateFlow(load())
    val values: StateFlow<Values> = _values.asStateFlow()

    fun setBackgroundServiceEnabled(enabled: Boolean) =
        update { it.copy(backgroundServiceEnabled = enabled) }

    fun setReconnectEnabled(enabled: Boolean) =
        update { it.copy(reconnectEnabled = enabled) }

    fun setAutoConnectEnabled(enabled: Boolean) =
        update { it.copy(autoConnectEnabled = enabled) }

    fun setAutoStartEnabled(enabled: Boolean) =
        update { it.copy(autoStartEnabled = enabled) }

    fun updatePowerConfig(
        deepSleepIdleMinutes: Int,
        powerOffIdleHours: Int,
        sleepScheduleEnabled: Boolean,
        sleepScheduleDaysMask: Int,
        sleepStartMinutes: Int,
        sleepEndMinutes: Int,
        deepSleepWakeIntervalSec: Int,
        deepSleepBleWaitSec: Int
    ) = update {
        it.copy(
            deepSleepIdleMinutes = deepSleepIdleMinutes.coerceAtLeast(0),
            powerOffIdleHours = powerOffIdleHours.coerceAtLeast(0),
            sleepScheduleEnabled = sleepScheduleEnabled,
            sleepScheduleDaysMask = sleepScheduleDaysMask and ALL_DAYS_MASK,
            sleepStartMinutes = sleepStartMinutes.coerceIn(0, 1439),
            sleepEndMinutes = sleepEndMinutes.coerceIn(0, 1439),
            deepSleepWakeIntervalSec = deepSleepWakeIntervalSec.coerceAtLeast(0),
            deepSleepBleWaitSec = deepSleepBleWaitSec.coerceAtLeast(1)
        )
    }

    fun wasNotificationPermissionAsked(): Boolean =
        prefs.getBoolean(KEY_NOTIFICATION_ASKED, false)

    fun markNotificationPermissionAsked() {
        prefs.edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
    }

    /**
     * Indica si el servicio debe seguir vivo. Se guarda aparte de los ajustes
     * porque sobrevive al reinicio del proceso: START_STICKY lo consulta para
     * saber si debe reconectar o detenerse.
     */
    fun isServiceDesired(): Boolean = prefs.getBoolean(KEY_SERVICE_DESIRED, false)

    fun setServiceDesired(desired: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_DESIRED, desired).apply()
    }

    private fun update(transform: (Values) -> Values) {
        val newValues = transform(_values.value)
        prefs.edit()
            .putBoolean(KEY_BACKGROUND_SERVICE, newValues.backgroundServiceEnabled)
            .putBoolean(KEY_RECONNECT, newValues.reconnectEnabled)
            .putBoolean(KEY_AUTO_CONNECT, newValues.autoConnectEnabled)
            .putBoolean(KEY_AUTO_START, newValues.autoStartEnabled)
            .putInt(KEY_DEEP_SLEEP_MINUTES, newValues.deepSleepIdleMinutes)
            .putInt(KEY_POWER_OFF_HOURS, newValues.powerOffIdleHours)
            .putBoolean(KEY_SLEEP_SCHEDULE_ENABLED, newValues.sleepScheduleEnabled)
            .putInt(KEY_SLEEP_SCHEDULE_DAYS, newValues.sleepScheduleDaysMask)
            .putInt(KEY_SLEEP_START_MINUTES, newValues.sleepStartMinutes)
            .putInt(KEY_SLEEP_END_MINUTES, newValues.sleepEndMinutes)
            .putInt(KEY_WAKE_INTERVAL_SEC, newValues.deepSleepWakeIntervalSec)
            .putInt(KEY_BLE_WAIT_SEC, newValues.deepSleepBleWaitSec)
            .apply()
        _values.value = newValues
    }

    private fun load(): Values = Values(
        backgroundServiceEnabled = prefs.getBoolean(KEY_BACKGROUND_SERVICE, true),
        reconnectEnabled = prefs.getBoolean(KEY_RECONNECT, true),
        autoConnectEnabled = prefs.getBoolean(KEY_AUTO_CONNECT, true),
        autoStartEnabled = prefs.getBoolean(KEY_AUTO_START, false),
        deepSleepIdleMinutes = prefs.getInt(KEY_DEEP_SLEEP_MINUTES, 15),
        powerOffIdleHours = prefs.getInt(KEY_POWER_OFF_HOURS, 24),
        sleepScheduleEnabled = prefs.getBoolean(KEY_SLEEP_SCHEDULE_ENABLED, false),
        sleepScheduleDaysMask = prefs.getInt(KEY_SLEEP_SCHEDULE_DAYS, ALL_DAYS_MASK),
        sleepStartMinutes = prefs.getInt(KEY_SLEEP_START_MINUTES, 23 * 60),
        sleepEndMinutes = prefs.getInt(KEY_SLEEP_END_MINUTES, 6 * 60),
        deepSleepWakeIntervalSec = prefs.getInt(KEY_WAKE_INTERVAL_SEC, 60),
        deepSleepBleWaitSec = prefs.getInt(KEY_BLE_WAIT_SEC, 10)
    )

    companion object {
        const val ALL_DAYS_MASK = 0b1111111

        private const val KEY_BACKGROUND_SERVICE = "background_service_enabled"
        private const val KEY_RECONNECT = "reconnect_enabled"
        private const val KEY_AUTO_CONNECT = "auto_connect_enabled"
        private const val KEY_AUTO_START = "auto_start_enabled"
        private const val KEY_DEEP_SLEEP_MINUTES = "deep_sleep_idle_minutes"
        private const val KEY_POWER_OFF_HOURS = "power_off_idle_hours"
        private const val KEY_SLEEP_SCHEDULE_ENABLED = "sleep_schedule_enabled"
        private const val KEY_SLEEP_SCHEDULE_DAYS = "sleep_schedule_days_mask"
        private const val KEY_SLEEP_START_MINUTES = "sleep_start_minutes"
        private const val KEY_SLEEP_END_MINUTES = "sleep_end_minutes"
        private const val KEY_WAKE_INTERVAL_SEC = "deep_sleep_wake_interval_sec"
        private const val KEY_BLE_WAIT_SEC = "deep_sleep_ble_wait_sec"
        private const val KEY_NOTIFICATION_ASKED = "notification_permission_asked"
        private const val KEY_SERVICE_DESIRED = "service_desired"
    }
}
