package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class KaratType(
    val labelAr: String,
    val shortLabelAr: String,
    val purityFactor: Double,
    val purityStamp: String,
) {
    K21("عيار 21", "21", 21.0 / 24.0, "875"),
    K24("عيار 24", "24", 1.0, "999.9"),
    K18("عيار 18", "18", 18.0 / 24.0, "750"),
    BULLION("سبائك 999.9", "سبيكة", 1.0, "999.9"),
}

enum class AlertDirection(val labelAr: String) {
    BOTH("صعود أو هبوط"),
    UP_ONLY("صعود فقط"),
    DOWN_ONLY("هبوط فقط"),
}

enum class MonitoredKarat(val labelAr: String) {
    K21("عيار 21"),
    K24("عيار 24"),
    BOTH("21 و 24"),
}

enum class VatMode(val labelAr: String, val descAr: String) {
    ON_MAKING_ONLY("على المصنعية فقط", "وفقاً لضريبة القيمة المضافة في مصر (14% على المصنعية)"),
    ON_TOTAL("على الإجمالي الكلي", "تُحتسب على سعر الذهب والمصنعية والدمغة معاً"),
}

data class BullionBarSpec(
    val id: String,
    val nameAr: String,
    val weightGrams: Double,
    val defaultMakingPerGram: Double,
    val defaultStampPerGram: Double,
    val defaultCashbackPerGram: Double,
    val badgeAr: String? = null,
)

object StandardBullionCatalog {
    val items: List<BullionBarSpec> = listOf(
        BullionBarSpec("bar_1g", "سبيكة 1 جرام", 1.0, 120.0, 15.0, 26.0, "الأكثر طلباً"),
        BullionBarSpec("bar_2_5g", "سبيكة 2.5 جرام", 2.5, 95.0, 15.0, 26.0),
        BullionBarSpec("bar_5g", "سبيكة 5 جرام", 5.0, 72.0, 12.0, 26.0, "شائعة للادخار"),
        BullionBarSpec("bar_10g", "سبيكة 10 جرام", 10.0, 62.0, 10.0, 26.0),
        BullionBarSpec("bar_20g", "سبيكة 20 جرام", 20.0, 56.0, 10.0, 26.0),
        BullionBarSpec("bar_31_1g", "أونصة ذهب (31.1 جم)", 31.1035, 52.0, 8.0, 26.0, "معيار عالمي"),
        BullionBarSpec("bar_50g", "سبيكة 50 جرام", 50.0, 46.0, 8.0, 24.0),
        BullionBarSpec("bar_100g", "سبيكة 100 جرام", 100.0, 42.0, 6.0, 22.0, "أقل مصنعية"),
        BullionBarSpec("bar_1000g", "سبيكة 1 كيلو (1000 جم)", 1000.0, 28.0, 4.0, 18.0, "استثمار مؤسسي"),
    )

    fun defaultMakingForKarat(karat: KaratType, weightGrams: Double): Double = when (karat) {
        KaratType.K21 -> 125.0
        KaratType.K24 -> 90.0
        KaratType.K18 -> 165.0
        KaratType.BULLION -> items.minByOrNull { kotlin.math.abs(it.weightGrams - weightGrams) }
            ?.defaultMakingPerGram ?: 56.0
    }

    fun defaultStampForKarat(karat: KaratType, weightGrams: Double): Double = when (karat) {
        KaratType.K21 -> 12.0
        KaratType.K24 -> 10.0
        KaratType.K18 -> 14.0
        KaratType.BULLION -> items.minByOrNull { kotlin.math.abs(it.weightGrams - weightGrams) }
            ?.defaultStampPerGram ?: 10.0
    }

    fun defaultCashbackForKarat(karat: KaratType, weightGrams: Double): Double = when (karat) {
        KaratType.BULLION -> items.minByOrNull { kotlin.math.abs(it.weightGrams - weightGrams) }
            ?.defaultCashbackPerGram ?: 26.0
        else -> 0.0
    }
}

data class BullionBarPrice(
    val spec: BullionBarSpec,
    val pureGoldValueEgp: Double,
    val makingAndStampEgp: Double,
    val vatOnMakingEgp: Double,
    val totalBuyWithFeesEgp: Double,
    val sellBackValueEgp: Double,
    val cashbackEgp: Double,
)

data class GoldSnapshot(
    val xauUsdPerOunce: Double,
    val officialUsdToEgp: Double,
    val effectiveUsdToEgp: Double,
    val saghaPremiumPercent: Double,
    val useCustomUsdRate: Boolean,
    val gram24kBuyEgp: Double,
    val gram24kSellEgp: Double,
    val gram21kBuyEgp: Double,
    val gram21kSellEgp: Double,
    val gram18kBuyEgp: Double,
    val gram18kSellEgp: Double,
    val goldPoundBuyEgp: Double,
    val goldPoundSellEgp: Double,
    val change21kEgp: Double,
    val change21kPercent: Double,
    val change24kEgp: Double,
    val change24kPercent: Double,
    val buySellSpread21kEgp: Double,
    val bullionBars: List<BullionBarPrice>,
    val updatedAtMillis: Long,
    val sourceLabel: String,
    val isLiveNetwork: Boolean,
)

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val gram21kEgp: Double,
    val gram24kEgp: Double,
    val xauUsd: Double,
    val usdEgp: Double,
)

@Entity(tableName = "alert_logs")
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val title: String,
    val message: String,
    val karatLabel: String,
    val oldPriceEgp: Double,
    val newPriceEgp: Double,
    val changePercent: Double,
    val isPositive: Boolean,
    val isTest: Boolean = false,
)

@Entity(tableName = "target_price_alerts")
data class TargetPriceAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val karat: String, // "21" or "24"
    val targetPriceEgp: Double,
    val triggerAbove: Boolean,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class AlertSettings(
    val alertsEnabled: Boolean = true,
    val thresholdPercent: Double = 0.5,
    val direction: AlertDirection = AlertDirection.BOTH,
    val monitoredKarat: MonitoredKarat = MonitoredKarat.K21,
    val baseline21kEgp: Double = 0.0,
    val baseline24kEgp: Double = 0.0,
    val cooldownMinutes: Int = 15,
    val lastAlertTimestampMillis: Long = 0L,
    val autoRefreshSeconds: Int = 30,
)

data class MarketCalibration(
    val useCustomUsdRate: Boolean = false,
    val customUsdToEgp: Double = 50.0,
    val saghaPremiumPercent: Double = 0.0,
    val buySellSpread21kEgp: Double = 25.0,
    val darkTheme: Boolean = true,
)

data class CalculatorState(
    val karat: KaratType = KaratType.K21,
    val weightText: String = "10",
    val makingPerGramText: String = "125",
    val stampPerGramText: String = "12",
    val vatEnabled: Boolean = true,
    val vatPercentText: String = "14",
    val vatMode: VatMode = VatMode.ON_MAKING_ONLY,
    val includeCashback: Boolean = true,
    val cashbackPerGramText: String = "26",
    val useManualGoldPrice: Boolean = false,
    val manualGoldPricePerGramText: String = "",
)

data class CalculatorResult(
    val weightGrams: Double,
    val pricePerGramBuy: Double,
    val pricePerGramSell: Double,
    val pureGoldValue: Double,
    val totalMaking: Double,
    val totalStamp: Double,
    val vatAmount: Double,
    val totalBuyPrice: Double,
    val totalSellBackPrice: Double,
    val cashbackAmount: Double,
    val netCostDifference: Double,
    val feesSharePercent: Double,
)
