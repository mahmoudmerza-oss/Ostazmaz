package com.example.data.repository

import android.content.Context
import com.example.alerts.NotificationHelper
import com.example.data.local.GoldDatabase
import com.example.data.local.PreferencesStore
import com.example.data.model.AlertDirection
import com.example.data.model.AlertLogEntity
import com.example.data.model.AlertSettings
import com.example.data.model.BullionBarPrice
import com.example.data.model.GoldSnapshot
import com.example.data.model.MarketCalibration
import com.example.data.model.MonitoredKarat
import com.example.data.model.PriceHistoryEntity
import com.example.data.model.StandardBullionCatalog
import com.example.data.model.TargetPriceAlertEntity
import com.example.data.remote.GoldApiClient
import com.example.ui.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

sealed interface RefreshResult {
    data class Success(val snapshot: GoldSnapshot, val alertsTriggered: Int) : RefreshResult
    data class CachedFallback(val snapshot: GoldSnapshot, val reason: String) : RefreshResult
    data class Error(val messageAr: String) : RefreshResult
}

class GoldRepository(
    private val context: Context,
    private val database: GoldDatabase,
    private val prefs: PreferencesStore,
) {
    private val priceHistoryDao = database.priceHistoryDao()
    private val alertLogDao = database.alertLogDao()
    private val targetAlertDao = database.targetPriceAlertDao()

    val priceHistory: Flow<List<PriceHistoryEntity>> = priceHistoryDao.observeRecent()
    val alertLogs: Flow<List<AlertLogEntity>> = alertLogDao.observeAll()
    val targetAlerts: Flow<List<TargetPriceAlertEntity>> = targetAlertDao.observeAll()
    val alertSettings = prefs.alertSettings
    val calibration = prefs.calibration

    suspend fun refreshPrices(allowAlerts: Boolean = true): RefreshResult = coroutineScope {
        val spotDeferred = async { GoldApiClient.fetchGoldSpotUsd() }
        val fxDeferred = async { GoldApiClient.fetchUsdToEgp() }

        val spotPair = spotDeferred.await()
        val liveFx = fxDeferred.await()

        val lastXau = prefs.getLastKnownXauUsd()
        val lastFx = prefs.getLastKnownUsdEgp()
        val cal = prefs.loadCalibration()

        val isBothLive = spotPair != null && liveFx != null
        val xauUsd = spotPair?.first ?: lastXau
        val officialFx = liveFx ?: lastFx

        if (xauUsd <= 0.0 || officialFx <= 0.0) {
            return@coroutineScope RefreshResult.Error(
                "تعذّر الاتصال بخادم أسعار الذهب العالمية حالياً. تحقق من اتصال الإنترنت وأعد المحاولة."
            )
        }

        if (spotPair != null && liveFx != null) {
            prefs.saveLastKnownQuotes(xauUsd, officialFx)
        }

        val sourceLabel = when {
            spotPair != null && liveFx != null -> "${spotPair.second} • FX Live"
            spotPair != null -> "${spotPair.second} • آخر سعر دولار"
            liveFx != null -> "آخر سعر أونصة • FX Live"
            else -> "بيانات محفوظة مؤقتاً"
        }

        val snapshot = buildSnapshot(
            xauUsd = xauUsd,
            officialUsdToEgp = officialFx,
            calibration = cal,
            sourceLabel = sourceLabel,
            isLiveNetwork = isBothLive,
            updatedAtMillis = if (isBothLive) System.currentTimeMillis()
            else prefs.getLastQuoteTimestamp().takeIf { it > 0 } ?: System.currentTimeMillis(),
        )

        // Initialize baseline on very first valid fetch
        val settings = prefs.loadAlertSettings()
        if (settings.baseline21kEgp <= 0.0 || settings.baseline24kEgp <= 0.0) {
            prefs.updateBaselines(snapshot.gram21kBuyEgp, snapshot.gram24kBuyEgp)
        }

        // Persist history point (avoid flooding identical entries within 15 seconds)
        val latestHistory = priceHistoryDao.getLatest()
        val now = System.currentTimeMillis()
        val shouldInsertHistory = latestHistory == null ||
            (now - latestHistory.timestampMillis >= 15_000L) ||
            abs(latestHistory.gram21kEgp - snapshot.gram21kBuyEgp) >= 0.5
        if (shouldInsertHistory) {
            priceHistoryDao.insert(
                PriceHistoryEntity(
                    timestampMillis = now,
                    gram21kEgp = snapshot.gram21kBuyEgp,
                    gram24kEgp = snapshot.gram24kBuyEgp,
                    xauUsd = xauUsd,
                    usdEgp = snapshot.effectiveUsdToEgp,
                )
            )
            priceHistoryDao.trimOld()
        }

        var triggeredCount = 0
        if (allowAlerts) {
            triggeredCount += evaluatePercentageAlerts(snapshot)
            triggeredCount += evaluateTargetPriceAlerts(snapshot)
        }

        return@coroutineScope if (isBothLive) {
            RefreshResult.Success(snapshot, triggeredCount)
        } else {
            RefreshResult.CachedFallback(
                snapshot = snapshot,
                reason = "يتم عرض آخر أسعار حقيقية تم تحميلها لحين استقرار الاتصال.",
            )
        }
    }

    fun recomputeSnapshotWithCalibration(
        current: GoldSnapshot,
        calibration: MarketCalibration,
    ): GoldSnapshot = buildSnapshot(
        xauUsd = current.xauUsdPerOunce,
        officialUsdToEgp = current.officialUsdToEgp,
        calibration = calibration,
        sourceLabel = current.sourceLabel,
        isLiveNetwork = current.isLiveNetwork,
        updatedAtMillis = current.updatedAtMillis,
    )

    private fun buildSnapshot(
        xauUsd: Double,
        officialUsdToEgp: Double,
        calibration: MarketCalibration,
        sourceLabel: String,
        isLiveNetwork: Boolean,
        updatedAtMillis: Long,
    ): GoldSnapshot {
        val baseFx = if (calibration.useCustomUsdRate && calibration.customUsdToEgp > 10.0) {
            calibration.customUsdToEgp
        } else {
            officialUsdToEgp
        }
        val effectiveFx = baseFx * (1.0 + calibration.saghaPremiumPercent / 100.0)
        val gram24kBuy = (xauUsd / TROY_OUNCE_GRAMS) * effectiveFx
        val gram21kBuy = gram24kBuy * (21.0 / 24.0)
        val gram18kBuy = gram24kBuy * (18.0 / 24.0)

        val spread21k = calibration.buySellSpread21kEgp.coerceAtLeast(0.0)
        val spread24k = spread21k * (24.0 / 21.0)
        val spread18k = spread21k * (18.0 / 21.0)

        val gram24kSell = (gram24kBuy - spread24k).coerceAtLeast(0.0)
        val gram21kSell = (gram21kBuy - spread21k).coerceAtLeast(0.0)
        val gram18kSell = (gram18kBuy - spread18k).coerceAtLeast(0.0)

        val goldPoundBuy = gram21kBuy * 8.0
        val goldPoundSell = gram21kSell * 8.0

        val settings = prefs.loadAlertSettings()
        val base21 = settings.baseline21kEgp.takeIf { it > 0.0 } ?: gram21kBuy
        val base24 = settings.baseline24kEgp.takeIf { it > 0.0 } ?: gram24kBuy

        val change21Egp = gram21kBuy - base21
        val change21Pct = if (base21 > 0) (change21Egp / base21) * 100.0 else 0.0
        val change24Egp = gram24kBuy - base24
        val change24Pct = if (base24 > 0) (change24Egp / base24) * 100.0 else 0.0

        val bullionBars = StandardBullionCatalog.items.map { spec ->
            val pureValue = gram24kBuy * spec.weightGrams
            val making = spec.defaultMakingPerGram * spec.weightGrams
            val stamp = spec.defaultStampPerGram * spec.weightGrams
            val vatOnMaking = making * 0.14
            val totalBuy = pureValue + making + stamp + vatOnMaking
            val cashback = spec.defaultCashbackPerGram * spec.weightGrams
            val sellBack = (gram24kSell * spec.weightGrams) + cashback
            BullionBarPrice(
                spec = spec,
                pureGoldValueEgp = pureValue,
                makingAndStampEgp = making + stamp,
                vatOnMakingEgp = vatOnMaking,
                totalBuyWithFeesEgp = totalBuy,
                sellBackValueEgp = sellBack,
                cashbackEgp = cashback,
            )
        }

        return GoldSnapshot(
            xauUsdPerOunce = xauUsd,
            officialUsdToEgp = officialUsdToEgp,
            effectiveUsdToEgp = effectiveFx,
            saghaPremiumPercent = calibration.saghaPremiumPercent,
            useCustomUsdRate = calibration.useCustomUsdRate,
            gram24kBuyEgp = gram24kBuy,
            gram24kSellEgp = gram24kSell,
            gram21kBuyEgp = gram21kBuy,
            gram21kSellEgp = gram21kSell,
            gram18kBuyEgp = gram18kBuy,
            gram18kSellEgp = gram18kSell,
            goldPoundBuyEgp = goldPoundBuy,
            goldPoundSellEgp = goldPoundSell,
            change21kEgp = change21Egp,
            change21kPercent = change21Pct,
            change24kEgp = change24Egp,
            change24kPercent = change24Pct,
            buySellSpread21kEgp = spread21k,
            bullionBars = bullionBars,
            updatedAtMillis = updatedAtMillis,
            sourceLabel = sourceLabel,
            isLiveNetwork = isLiveNetwork,
        )
    }

    private suspend fun evaluatePercentageAlerts(snapshot: GoldSnapshot): Int {
        val settings = prefs.loadAlertSettings()
        if (!settings.alertsEnabled) return 0
        val now = System.currentTimeMillis()
        val cooldownMs = settings.cooldownMinutes * 60_000L
        if (settings.lastAlertTimestampMillis > 0 && now - settings.lastAlertTimestampMillis < cooldownMs) {
            return 0
        }

        val checks = mutableListOf<Triple<String, Double, Double>>()
        if (settings.monitoredKarat == MonitoredKarat.K21 || settings.monitoredKarat == MonitoredKarat.BOTH) {
            if (settings.baseline21kEgp > 0) {
                checks += Triple("عيار 21", settings.baseline21kEgp, snapshot.gram21kBuyEgp)
            }
        }
        if (settings.monitoredKarat == MonitoredKarat.K24 || settings.monitoredKarat == MonitoredKarat.BOTH) {
            if (settings.baseline24kEgp > 0) {
                checks += Triple("عيار 24", settings.baseline24kEgp, snapshot.gram24kBuyEgp)
            }
        }

        var fired = 0
        for ((karatLabel, oldPrice, newPrice) in checks) {
            val pct = ((newPrice - oldPrice) / oldPrice) * 100.0
            val meetsThreshold = abs(pct) >= settings.thresholdPercent
            val matchesDirection = when (settings.direction) {
                AlertDirection.BOTH -> true
                AlertDirection.UP_ONLY -> pct > 0
                AlertDirection.DOWN_ONLY -> pct < 0
            }
            if (meetsThreshold && matchesDirection) {
                val isUp = pct > 0
                val dirWord = if (isUp) "ارتفع" else "انخفض"
                val title = if (isUp) "صعود قوي في الذهب ($karatLabel)" else "تراجع في سعر الذهب ($karatLabel)"
                val body = "$dirWord السعر بنسبة ${Formatters.formatPercent(pct)} " +
                    "من ${Formatters.formatEgp(oldPrice)} إلى ${Formatters.formatEgp(newPrice)} ج.م/جم"

                NotificationHelper.sendMarketAlert(
                    context = context,
                    title = title,
                    body = body,
                    notificationOffsetId = 10 + fired,
                )
                alertLogDao.insert(
                    AlertLogEntity(
                        timestampMillis = now,
                        title = title,
                        message = body,
                        karatLabel = karatLabel,
                        oldPriceEgp = oldPrice,
                        newPriceEgp = newPrice,
                        changePercent = pct,
                        isPositive = isUp,
                    )
                )
                fired++
            }
        }

        if (fired > 0) {
            prefs.updateBaselines(
                price21k = snapshot.gram21kBuyEgp,
                price24k = snapshot.gram24kBuyEgp,
                alertTimestamp = now,
            )
        }
        return fired
    }

    private suspend fun evaluateTargetPriceAlerts(snapshot: GoldSnapshot): Int {
        val enabledTargets = targetAlertDao.getEnabledOnce()
        var fired = 0
        val now = System.currentTimeMillis()
        for (target in enabledTargets) {
            val currentPrice = if (target.karat == "24") snapshot.gram24kBuyEgp else snapshot.gram21kBuyEgp
            val hit = if (target.triggerAbove) {
                currentPrice >= target.targetPriceEgp
            } else {
                currentPrice <= target.targetPriceEgp
            }
            if (hit) {
                val karatLabel = "عيار ${target.karat}"
                val conditionText = if (target.triggerAbove) "تجاوز" else "هبط دون"
                val title = "تحقق السعر المستهدف • $karatLabel"
                val body = "$conditionText سعر $karatLabel حاجز ${Formatters.formatEgp(target.targetPriceEgp)} " +
                    "ج.م (السعر الحالي: ${Formatters.formatEgp(currentPrice)} ج.م/جم)"

                NotificationHelper.sendMarketAlert(
                    context = context,
                    title = title,
                    body = body,
                    notificationOffsetId = 100 + target.id.toInt(),
                )
                alertLogDao.insert(
                    AlertLogEntity(
                        timestampMillis = now,
                        title = title,
                        message = body,
                        karatLabel = karatLabel,
                        oldPriceEgp = target.targetPriceEgp,
                        newPriceEgp = currentPrice,
                        changePercent = if (target.targetPriceEgp > 0) {
                            ((currentPrice - target.targetPriceEgp) / target.targetPriceEgp) * 100.0
                        } else 0.0,
                        isPositive = target.triggerAbove,
                    )
                )
                targetAlertDao.setEnabled(target.id, false)
                fired++
            }
        }
        return fired
    }

    suspend fun logTestAlert(currentPrice21k: Double) {
        val title = "إشعار تجريبي • ذهب مصر"
        val samplePct = 0.85
        val oldPrice = if (currentPrice21k > 0) currentPrice21k / (1.0 + samplePct / 100.0) else 4500.0
        val newPrice = if (currentPrice21k > 0) currentPrice21k else 4538.25
        val body = "نظام التنبيهات الفورية يعمل بنجاح! مثال: ارتفع عيار 21 بنسبة +0.85% " +
            "من ${Formatters.formatEgp(oldPrice)} إلى ${Formatters.formatEgp(newPrice)} ج.م/جم."

        NotificationHelper.sendMarketAlert(
            context = context,
            title = title,
            body = body,
            notificationOffsetId = 999,
        )
        alertLogDao.insert(
            AlertLogEntity(
                timestampMillis = System.currentTimeMillis(),
                title = title,
                message = body,
                karatLabel = "عيار 21",
                oldPriceEgp = oldPrice,
                newPriceEgp = newPrice,
                changePercent = samplePct,
                isPositive = true,
                isTest = true,
            )
        )
    }

    suspend fun addTargetAlert(karat: String, targetPrice: Double, triggerAbove: Boolean) {
        targetAlertDao.insert(
            TargetPriceAlertEntity(
                karat = karat,
                targetPriceEgp = targetPrice,
                triggerAbove = triggerAbove,
                isEnabled = true,
            )
        )
    }

    suspend fun toggleTargetAlert(id: Long, enabled: Boolean) =
        targetAlertDao.setEnabled(id, enabled)

    suspend fun deleteTargetAlert(id: Long) = targetAlertDao.deleteById(id)

    suspend fun clearAlertLogs() = alertLogDao.clearAll()

    fun saveAlertSettings(settings: AlertSettings) = prefs.saveAlertSettings(settings)

    fun saveCalibration(calibration: MarketCalibration) = prefs.saveCalibration(calibration)

    fun resetBaselines(price21k: Double, price24k: Double) =
        prefs.updateBaselines(price21k, price24k, alertTimestamp = 0L)

    companion object {
        const val TROY_OUNCE_GRAMS = 31.1034768
    }
}
