package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AlertDirection
import com.example.data.model.AlertSettings
import com.example.data.model.MarketCalibration
import com.example.data.model.MonitoredKarat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("dhahab_masr_prefs", Context.MODE_PRIVATE)

    private val _alertSettings = MutableStateFlow(loadAlertSettings())
    val alertSettings: StateFlow<AlertSettings> = _alertSettings.asStateFlow()

    private val _calibration = MutableStateFlow(loadCalibration())
    val calibration: StateFlow<MarketCalibration> = _calibration.asStateFlow()

    fun loadAlertSettings(): AlertSettings {
        val dirName = prefs.getString(KEY_ALERT_DIRECTION, AlertDirection.BOTH.name)
        val karatName = prefs.getString(KEY_MONITORED_KARAT, MonitoredKarat.K21.name)
        return AlertSettings(
            alertsEnabled = prefs.getBoolean(KEY_ALERTS_ENABLED, true),
            thresholdPercent = prefs.getFloat(KEY_THRESHOLD_PCT, 0.5f).toDouble(),
            direction = runCatching { AlertDirection.valueOf(dirName ?: "") }
                .getOrDefault(AlertDirection.BOTH),
            monitoredKarat = runCatching { MonitoredKarat.valueOf(karatName ?: "") }
                .getOrDefault(MonitoredKarat.K21),
            baseline21kEgp = prefs.getFloat(KEY_BASELINE_21K, 0f).toDouble(),
            baseline24kEgp = prefs.getFloat(KEY_BASELINE_24K, 0f).toDouble(),
            cooldownMinutes = prefs.getInt(KEY_COOLDOWN_MIN, 15),
            lastAlertTimestampMillis = prefs.getLong(KEY_LAST_ALERT_TS, 0L),
            autoRefreshSeconds = prefs.getInt(KEY_AUTO_REFRESH_SEC, 30),
        )
    }

    fun loadCalibration(): MarketCalibration = MarketCalibration(
        useCustomUsdRate = prefs.getBoolean(KEY_USE_CUSTOM_USD, false),
        customUsdToEgp = prefs.getFloat(KEY_CUSTOM_USD_RATE, 50.0f).toDouble(),
        saghaPremiumPercent = prefs.getFloat(KEY_SAGHA_PREMIUM_PCT, 0.0f).toDouble(),
        buySellSpread21kEgp = prefs.getFloat(KEY_SPREAD_21K, 25.0f).toDouble(),
        darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
    )

    fun saveAlertSettings(settings: AlertSettings) {
        prefs.edit()
            .putBoolean(KEY_ALERTS_ENABLED, settings.alertsEnabled)
            .putFloat(KEY_THRESHOLD_PCT, settings.thresholdPercent.toFloat())
            .putString(KEY_ALERT_DIRECTION, settings.direction.name)
            .putString(KEY_MONITORED_KARAT, settings.monitoredKarat.name)
            .putFloat(KEY_BASELINE_21K, settings.baseline21kEgp.toFloat())
            .putFloat(KEY_BASELINE_24K, settings.baseline24kEgp.toFloat())
            .putInt(KEY_COOLDOWN_MIN, settings.cooldownMinutes)
            .putLong(KEY_LAST_ALERT_TS, settings.lastAlertTimestampMillis)
            .putInt(KEY_AUTO_REFRESH_SEC, settings.autoRefreshSeconds)
            .apply()
        _alertSettings.value = settings
    }

    fun updateBaselines(price21k: Double, price24k: Double, alertTimestamp: Long? = null) {
        val current = loadAlertSettings()
        val updated = current.copy(
            baseline21kEgp = price21k,
            baseline24kEgp = price24k,
            lastAlertTimestampMillis = alertTimestamp ?: current.lastAlertTimestampMillis,
        )
        saveAlertSettings(updated)
    }

    fun saveCalibration(calibration: MarketCalibration) {
        prefs.edit()
            .putBoolean(KEY_USE_CUSTOM_USD, calibration.useCustomUsdRate)
            .putFloat(KEY_CUSTOM_USD_RATE, calibration.customUsdToEgp.toFloat())
            .putFloat(KEY_SAGHA_PREMIUM_PCT, calibration.saghaPremiumPercent.toFloat())
            .putFloat(KEY_SPREAD_21K, calibration.buySellSpread21kEgp.toFloat())
            .putBoolean(KEY_DARK_THEME, calibration.darkTheme)
            .apply()
        _calibration.value = calibration
    }

    fun saveLastKnownQuotes(xauUsd: Double, usdEgp: Double) {
        prefs.edit()
            .putFloat(KEY_LAST_XAU_USD, xauUsd.toFloat())
            .putFloat(KEY_LAST_USD_EGP, usdEgp.toFloat())
            .putLong(KEY_LAST_QUOTE_TS, System.currentTimeMillis())
            .apply()
    }

    fun getLastKnownXauUsd(): Double = prefs.getFloat(KEY_LAST_XAU_USD, 0f).toDouble()
    fun getLastKnownUsdEgp(): Double = prefs.getFloat(KEY_LAST_USD_EGP, 0f).toDouble()
    fun getLastQuoteTimestamp(): Long = prefs.getLong(KEY_LAST_QUOTE_TS, 0L)

    companion object {
        private const val KEY_ALERTS_ENABLED = "alerts_enabled"
        private const val KEY_THRESHOLD_PCT = "threshold_pct"
        private const val KEY_ALERT_DIRECTION = "alert_direction"
        private const val KEY_MONITORED_KARAT = "monitored_karat"
        private const val KEY_BASELINE_21K = "baseline_21k"
        private const val KEY_BASELINE_24K = "baseline_24k"
        private const val KEY_COOLDOWN_MIN = "cooldown_min"
        private const val KEY_LAST_ALERT_TS = "last_alert_ts"
        private const val KEY_AUTO_REFRESH_SEC = "auto_refresh_sec"

        private const val KEY_USE_CUSTOM_USD = "use_custom_usd"
        private const val KEY_CUSTOM_USD_RATE = "custom_usd_rate"
        private const val KEY_SAGHA_PREMIUM_PCT = "sagha_premium_pct"
        private const val KEY_SPREAD_21K = "spread_21k"
        private const val KEY_DARK_THEME = "dark_theme"

        private const val KEY_LAST_XAU_USD = "last_xau_usd"
        private const val KEY_LAST_USD_EGP = "last_usd_egp"
        private const val KEY_LAST_QUOTE_TS = "last_quote_ts"
    }
}
