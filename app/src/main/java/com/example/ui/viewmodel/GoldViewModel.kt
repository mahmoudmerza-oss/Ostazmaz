package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alerts.AlertScheduler
import com.example.data.local.GoldDatabase
import com.example.data.local.PreferencesStore
import com.example.data.model.AlertDirection
import com.example.data.model.AlertLogEntity
import com.example.data.model.AlertSettings
import com.example.data.model.BullionBarSpec
import com.example.data.model.CalculatorResult
import com.example.data.model.CalculatorState
import com.example.data.model.GoldSnapshot
import com.example.data.model.KaratType
import com.example.data.model.MarketCalibration
import com.example.data.model.MonitoredKarat
import com.example.data.model.PriceHistoryEntity
import com.example.data.model.StandardBullionCatalog
import com.example.data.model.TargetPriceAlertEntity
import com.example.data.model.VatMode
import com.example.data.repository.GoldRepository
import com.example.data.repository.RefreshResult
import com.example.ui.Formatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GoldUiState(
    val snapshot: GoldSnapshot? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val statusBannerAr: String? = null,
    val errorMessageAr: String? = null,
    val alertSettings: AlertSettings = AlertSettings(),
    val calibration: MarketCalibration = MarketCalibration(),
    val calculator: CalculatorState = CalculatorState(),
    val calculatorResult: CalculatorResult? = null,
    val priceHistory: List<PriceHistoryEntity> = emptyList(),
    val alertLogs: List<AlertLogEntity> = emptyList(),
    val targetAlerts: List<TargetPriceAlertEntity> = emptyList(),
)

class GoldViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesStore(application)
    private val database = GoldDatabase.getInstance(application)
    private val repository = GoldRepository(application, database, prefs)

    private val _snapshot = MutableStateFlow<GoldSnapshot?>(null)
    private val _isLoading = MutableStateFlow(true)
    private val _isRefreshing = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _calculator = MutableStateFlow(CalculatorState())

    private val _toastEvents = MutableSharedFlow<String>()
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var pollingJob: Job? = null

    private data class CoreSnapshotState(
        val snapshot: GoldSnapshot?,
        val isLoading: Boolean,
        val isRefreshing: Boolean,
        val statusBanner: String?,
        val errorMessage: String?,
    )

    private val coreFlow = combine(
        _snapshot,
        _isLoading,
        _isRefreshing,
        _statusBanner,
        _errorMessage,
    ) { snap, loading, refreshing, banner, err ->
        CoreSnapshotState(snap, loading, refreshing, banner, err)
    }

    val uiState: StateFlow<GoldUiState> = combine(
        coreFlow,
        repository.alertSettings,
        repository.calibration,
        _calculator,
        combine(
            repository.priceHistory,
            repository.alertLogs,
            repository.targetAlerts,
        ) { hist, logs, targets -> Triple(hist, logs, targets) },
    ) { core, settings, cal, calc, dbTuple ->
        val (hist, logs, targets) = dbTuple
        val calcResult = core.snapshot?.let { computeCalculator(calc, it) }
            ?: if (calc.useManualGoldPrice) computeCalculator(calc, null) else null
        GoldUiState(
            snapshot = core.snapshot,
            isLoading = core.isLoading,
            isRefreshing = core.isRefreshing,
            statusBannerAr = core.statusBanner,
            errorMessageAr = core.errorMessage,
            alertSettings = settings,
            calibration = cal,
            calculator = calc,
            calculatorResult = calcResult,
            priceHistory = hist,
            alertLogs = logs,
            targetAlerts = targets,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoldUiState(
            alertSettings = prefs.loadAlertSettings(),
            calibration = prefs.loadCalibration(),
        ),
    )

    init {
        if (prefs.loadAlertSettings().alertsEnabled) {
            AlertScheduler.schedulePeriodicCheck(application)
        }
        refreshNow(isInitial = true)
        startPollingLoop()
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalSec = prefs.loadAlertSettings().autoRefreshSeconds.coerceAtLeast(15)
                delay(intervalSec * 1000L)
                refreshNow(isInitial = false, silent = true)
            }
        }
    }

    fun refreshNow(isInitial: Boolean = false, silent: Boolean = false) {
        viewModelScope.launch {
            if (isInitial && _snapshot.value == null) {
                _isLoading.value = true
            } else if (!silent) {
                _isRefreshing.value = true
            }
            when (val result = repository.refreshPrices(allowAlerts = true)) {
                is RefreshResult.Success -> {
                    _snapshot.value = result.snapshot
                    _errorMessage.value = null
                    _statusBanner.value = null
                    if (result.alertsTriggered > 0) {
                        _toastEvents.emit("تم إطلاق ${result.alertsTriggered} تنبيه فوري لتحرك السوق!")
                    } else if (!silent && !isInitial) {
                        _toastEvents.emit("تم تحديث الأسعار لحظياً")
                    }
                }
                is RefreshResult.CachedFallback -> {
                    _snapshot.value = result.snapshot
                    _errorMessage.value = null
                    _statusBanner.value = result.reason
                }
                is RefreshResult.Error -> {
                    if (_snapshot.value == null) {
                        _errorMessage.value = result.messageAr
                    } else {
                        _statusBanner.value = result.messageAr
                    }
                }
            }
            _isLoading.value = false
            _isRefreshing.value = false
        }
    }

    // --- Calculator actions ---

    fun selectCalculatorKarat(karat: KaratType) {
        _calculator.update { current ->
            val weight = Formatters.parsePositiveDouble(current.weightText).takeIf { it > 0 } ?: 10.0
            current.copy(
                karat = karat,
                makingPerGramText = Formatters.formatWeight(
                    StandardBullionCatalog.defaultMakingForKarat(karat, weight)
                ),
                stampPerGramText = Formatters.formatWeight(
                    StandardBullionCatalog.defaultStampForKarat(karat, weight)
                ),
                cashbackPerGramText = Formatters.formatWeight(
                    StandardBullionCatalog.defaultCashbackForKarat(karat, weight)
                ),
                includeCashback = karat == KaratType.BULLION,
            )
        }
    }

    fun selectBullionForCalculator(spec: BullionBarSpec) {
        _calculator.update { current ->
            current.copy(
                karat = KaratType.BULLION,
                weightText = Formatters.formatWeight(spec.weightGrams),
                makingPerGramText = Formatters.formatWeight(spec.defaultMakingPerGram),
                stampPerGramText = Formatters.formatWeight(spec.defaultStampPerGram),
                cashbackPerGramText = Formatters.formatWeight(spec.defaultCashbackPerGram),
                includeCashback = true,
                useManualGoldPrice = false,
            )
        }
    }

    fun updateCalcWeight(text: String) {
        _calculator.update { current ->
            val weight = Formatters.parsePositiveDouble(text)
            if (current.karat == KaratType.BULLION && weight > 0) {
                current.copy(
                    weightText = text,
                    makingPerGramText = Formatters.formatWeight(
                        StandardBullionCatalog.defaultMakingForKarat(KaratType.BULLION, weight)
                    ),
                    stampPerGramText = Formatters.formatWeight(
                        StandardBullionCatalog.defaultStampForKarat(KaratType.BULLION, weight)
                    ),
                    cashbackPerGramText = Formatters.formatWeight(
                        StandardBullionCatalog.defaultCashbackForKarat(KaratType.BULLION, weight)
                    ),
                )
            } else {
                current.copy(weightText = text)
            }
        }
    }

    fun updateCalcMaking(text: String) = _calculator.update { it.copy(makingPerGramText = text) }
    fun updateCalcStamp(text: String) = _calculator.update { it.copy(stampPerGramText = text) }
    fun updateCalcVatEnabled(enabled: Boolean) = _calculator.update { it.copy(vatEnabled = enabled) }
    fun updateCalcVatPercent(text: String) = _calculator.update { it.copy(vatPercentText = text) }
    fun updateCalcVatMode(mode: VatMode) = _calculator.update { it.copy(vatMode = mode) }
    fun updateCalcIncludeCashback(include: Boolean) =
        _calculator.update { it.copy(includeCashback = include) }
    fun updateCalcCashback(text: String) = _calculator.update { it.copy(cashbackPerGramText = text) }

    fun updateUseManualGoldPrice(useManual: Boolean) {
        val livePrice = _snapshot.value?.let { snap ->
            when (_calculator.value.karat) {
                KaratType.K21 -> snap.gram21kBuyEgp
                KaratType.K24, KaratType.BULLION -> snap.gram24kBuyEgp
                KaratType.K18 -> snap.gram18kBuyEgp
            }
        } ?: 0.0
        _calculator.update { current ->
            current.copy(
                useManualGoldPrice = useManual,
                manualGoldPricePerGramText = if (useManual && current.manualGoldPricePerGramText.isBlank() && livePrice > 0) {
                    Formatters.formatEgp(livePrice)
                } else current.manualGoldPricePerGramText,
            )
        }
    }

    fun updateManualGoldPrice(text: String) =
        _calculator.update { it.copy(manualGoldPricePerGramText = text) }

    private fun computeCalculator(state: CalculatorState, snapshot: GoldSnapshot?): CalculatorResult {
        val weight = Formatters.parsePositiveDouble(state.weightText)
        val liveBuy = snapshot?.let {
            when (state.karat) {
                KaratType.K21 -> it.gram21kBuyEgp
                KaratType.K24, KaratType.BULLION -> it.gram24kBuyEgp
                KaratType.K18 -> it.gram18kBuyEgp
            }
        } ?: 0.0
        val liveSell = snapshot?.let {
            when (state.karat) {
                KaratType.K21 -> it.gram21kSellEgp
                KaratType.K24, KaratType.BULLION -> it.gram24kSellEgp
                KaratType.K18 -> it.gram18kSellEgp
            }
        } ?: 0.0

        val manualPrice = Formatters.parsePositiveDouble(state.manualGoldPricePerGramText)
        val pricePerGramBuy = if (state.useManualGoldPrice && manualPrice > 0) manualPrice else liveBuy
        val spread = if (snapshot != null && !state.useManualGoldPrice) {
            (liveBuy - liveSell).coerceAtLeast(0.0)
        } else {
            val baseSpread = prefs.loadCalibration().buySellSpread21kEgp
            when (state.karat) {
                KaratType.K21 -> baseSpread
                KaratType.K24, KaratType.BULLION -> baseSpread * (24.0 / 21.0)
                KaratType.K18 -> baseSpread * (18.0 / 21.0)
            }
        }
        val pricePerGramSell = (pricePerGramBuy - spread).coerceAtLeast(0.0)

        val makingPerG = Formatters.parsePositiveDouble(state.makingPerGramText)
        val stampPerG = Formatters.parsePositiveDouble(state.stampPerGramText)
        val vatPct = if (state.vatEnabled) Formatters.parsePositiveDouble(state.vatPercentText) else 0.0
        val cashbackPerG = if (state.karat == KaratType.BULLION && state.includeCashback) {
            Formatters.parsePositiveDouble(state.cashbackPerGramText)
        } else 0.0

        val pureGoldValue = weight * pricePerGramBuy
        val totalMaking = weight * makingPerG
        val totalStamp = weight * stampPerG
        val vatAmount = when (state.vatMode) {
            VatMode.ON_MAKING_ONLY -> totalMaking * (vatPct / 100.0)
            VatMode.ON_TOTAL -> (pureGoldValue + totalMaking + totalStamp) * (vatPct / 100.0)
        }
        val totalBuyPrice = pureGoldValue + totalMaking + totalStamp + vatAmount
        val cashbackAmount = weight * cashbackPerG
        val totalSellBackPrice = (weight * pricePerGramSell) + cashbackAmount
        val netDiff = totalBuyPrice - totalSellBackPrice
        val feesShare = if (totalBuyPrice > 0.0) {
            ((totalMaking + totalStamp + vatAmount) / totalBuyPrice) * 100.0
        } else 0.0

        return CalculatorResult(
            weightGrams = weight,
            pricePerGramBuy = pricePerGramBuy,
            pricePerGramSell = pricePerGramSell,
            pureGoldValue = pureGoldValue,
            totalMaking = totalMaking,
            totalStamp = totalStamp,
            vatAmount = vatAmount,
            totalBuyPrice = totalBuyPrice,
            totalSellBackPrice = totalSellBackPrice,
            cashbackAmount = cashbackAmount,
            netCostDifference = netDiff,
            feesSharePercent = feesShare,
        )
    }

    // --- Alerts & Settings ---

    fun updateAlertSettings(transform: (AlertSettings) -> AlertSettings) {
        val updated = transform(prefs.loadAlertSettings())
        repository.saveAlertSettings(updated)
        if (updated.alertsEnabled) {
            AlertScheduler.schedulePeriodicCheck(getApplication())
        } else {
            AlertScheduler.cancelPeriodicCheck(getApplication())
        }
        startPollingLoop()
    }

    fun setAlertsEnabled(enabled: Boolean) = updateAlertSettings { it.copy(alertsEnabled = enabled) }
    fun setThresholdPercent(pct: Double) = updateAlertSettings {
        it.copy(thresholdPercent = pct.coerceIn(0.1, 10.0))
    }
    fun setAlertDirection(direction: AlertDirection) = updateAlertSettings {
        it.copy(direction = direction)
    }
    fun setMonitoredKarat(karat: MonitoredKarat) = updateAlertSettings {
        it.copy(monitoredKarat = karat)
    }
    fun setCooldownMinutes(minutes: Int) = updateAlertSettings {
        it.copy(cooldownMinutes = minutes.coerceIn(1, 180))
    }
    fun setAutoRefreshSeconds(seconds: Int) = updateAlertSettings {
        it.copy(autoRefreshSeconds = seconds.coerceIn(15, 300))
    }

    fun resetBaselineToCurrent() {
        val snap = _snapshot.value ?: return
        repository.resetBaselines(snap.gram21kBuyEgp, snap.gram24kBuyEgp)
        _snapshot.value = repository.recomputeSnapshotWithCalibration(snap, prefs.loadCalibration())
        viewModelScope.launch {
            _toastEvents.emit("تم تحديث السعر المرجعي للتنبيهات إلى السعر الحالي")
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            repository.logTestAlert(_snapshot.value?.gram21kBuyEgp ?: 0.0)
            _toastEvents.emit("تم إرسال إشعار تجريبي للتأكد من جاهزية التنبيهات")
        }
    }

    fun addTargetPriceAlert(karat: String, priceText: String, triggerAbove: Boolean) {
        val price = Formatters.parsePositiveDouble(priceText)
        if (price <= 0.0) return
        viewModelScope.launch {
            repository.addTargetAlert(karat, price, triggerAbove)
            _toastEvents.emit("تم إضافة تنبيه السعر المستهدف بنجاح")
        }
    }

    fun toggleTargetAlert(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.toggleTargetAlert(id, enabled) }
    }

    fun deleteTargetAlert(id: Long) {
        viewModelScope.launch { repository.deleteTargetAlert(id) }
    }

    fun clearAlertHistory() {
        viewModelScope.launch { repository.clearAlertLogs() }
    }

    fun saveCalibration(calibration: MarketCalibration) {
        repository.saveCalibration(calibration)
        _snapshot.value?.let { snap ->
            _snapshot.value = repository.recomputeSnapshotWithCalibration(snap, calibration)
        }
        viewModelScope.launch {
            _toastEvents.emit("تم تطبيق إعدادات تسعير الصاغة")
        }
    }

    fun toggleDarkTheme() {
        val current = prefs.loadCalibration()
        saveCalibration(current.copy(darkTheme = !current.darkTheme))
    }
}
