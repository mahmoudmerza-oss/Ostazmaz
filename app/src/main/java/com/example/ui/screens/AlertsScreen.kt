package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alerts.NotificationHelper
import com.example.data.model.AlertDirection
import com.example.data.model.AlertLogEntity
import com.example.data.model.MonitoredKarat
import com.example.data.model.TargetPriceAlertEntity
import com.example.ui.Formatters
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DhahabTheme
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GoldUiState
import com.example.ui.viewmodel.GoldViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsScreen(
    uiState: GoldUiState,
    viewModel: GoldViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val market = DhahabTheme.market
    val settings = uiState.alertSettings
    val snapshot = uiState.snapshot

    var hasPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var showAddTargetDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = "التنبيهات الفورية",
                subtitle = "إشعارات تلقائية عند تحرك السوق المصري بأكثر من النسبة المحددة",
            )
        }

        // Notification Permission Banner (Android 13+)
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = market.bearishContainer),
                    border = BorderStroke(1.dp, market.bearish.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = market.bearish,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الإشعارات غير مفعّلة",
                                style = MaterialTheme.typography.titleSmall,
                                color = market.bearish,
                            )
                            Text(
                                text = "اسمح بالتنبيهات لتصلك إشعارات فورية فور تغير الأسعار.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.testTag("grant_notifications_button"),
                        ) {
                            Text("تفعيل")
                        }
                    }
                }
            }
        }

        // Main Percentage Threshold Push Alert Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, market.goldBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "تنبيه النسبة المئوية",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "فحص لحظي داخل التطبيق وكل 15 دقيقة بالخلفية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = settings.alertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setAlertsEnabled(enabled)
                            },
                            modifier = Modifier.testTag("alerts_master_switch"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Threshold value & Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "نسبة التغير المطلوبة لإرسال الإشعار",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "±${String.format(java.util.Locale.US, "%.2f", settings.thresholdPercent)}%",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Slider(
                        value = settings.thresholdPercent.toFloat().coerceIn(0.2f, 5.0f),
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20.0 // 0.05% steps
                            viewModel.setThresholdPercent(snapped)
                        },
                        valueRange = 0.2f..5.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("alerts_threshold_slider"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0.25, 0.5, 1.0, 1.5, 2.0, 3.0, 5.0).forEach { pct ->
                            val selected = kotlin.math.abs(settings.thresholdPercent - pct) < 0.02
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setThresholdPercent(pct) },
                                label = { Text("${Formatters.formatWeight(pct)}%") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }

                    // Live Trigger Preview Box
                    val baseline21 = settings.baseline21kEgp.takeIf { it > 0 } ?: snapshot?.gram21kBuyEgp ?: 0.0
                    val baseline24 = settings.baseline24kEgp.takeIf { it > 0 } ?: snapshot?.gram24kBuyEgp ?: 0.0
                    val previewBase = if (settings.monitoredKarat == MonitoredKarat.K24) baseline24 else baseline21
                    val previewLabel = if (settings.monitoredKarat == MonitoredKarat.K24) "عيار 24" else "عيار 21"
                    if (previewBase > 0) {
                        val upper = previewBase * (1.0 + settings.thresholdPercent / 100.0)
                        val lower = previewBase * (1.0 - settings.thresholdPercent / 100.0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "نطاق التنبيه الحالي ($previewLabel • المرجع ${Formatters.formatEgp(previewBase)} ج.م):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "صعود فوق: ${Formatters.formatEgp(upper)} ج.م",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = NumericFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = market.bullish,
                                    )
                                    Text(
                                        text = "هبوط دون: ${Formatters.formatEgp(lower)} ج.م",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = NumericFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = market.bearish,
                                    )
                                }
                            }
                        }
                    }

                    // Monitored Karat
                    Text(
                        text = "العيار المراقَب",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MonitoredKarat.entries.forEach { mk ->
                            FilterChip(
                                selected = settings.monitoredKarat == mk,
                                onClick = { viewModel.setMonitoredKarat(mk) },
                                label = { Text(mk.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Direction
                    Text(
                        text = "اتجاه التحرك",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AlertDirection.entries.forEach { dir ->
                            FilterChip(
                                selected = settings.direction == dir,
                                onClick = { viewModel.setAlertDirection(dir) },
                                label = { Text(dir.labelAr, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Cooldown between alerts
                    Text(
                        text = "أقل فترة بين تنبيهين متتاليين",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 15, 30, 60).forEach { min ->
                            FilterChip(
                                selected = settings.cooldownMinutes == min,
                                onClick = { viewModel.setCooldownMinutes(min) },
                                label = { Text("$min د") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }

                    // Test & Reset Baseline buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestNotification()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_button"),
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إشعار تجريبي")
                        }
                        OutlinedButton(
                            onClick = viewModel::resetBaselineToCurrent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_baseline_button"),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحديث المرجع")
                        }
                    }
                }
            }
        }

        // Custom Target Price Alerts
        item {
            SectionHeader(
                title = "تنبيهات السعر المستهدف",
                subtitle = "إشعار عند وصول الجرام لسعر محدد",
                trailing = {
                    Button(
                        onClick = { showAddTargetDialog = true },
                        modifier = Modifier.testTag("add_target_alert_button"),
                    ) {
                        Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة")
                    }
                },
            )
        }

        if (uiState.targetAlerts.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "لا توجد تنبيهات أسعار مستهدفة بعد. اضغط \"إضافة\" لتحديد سعر شراء أو بيع مناسب.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(uiState.targetAlerts, key = { it.id }) { target ->
                TargetPriceAlertRow(
                    alert = target,
                    onToggle = { enabled -> viewModel.toggleTargetAlert(target.id, enabled) },
                    onDelete = { viewModel.deleteTargetAlert(target.id) },
                )
            }
        }

        // Alert History Log
        item {
            SectionHeader(
                title = "سجل الإشعارات المُرسلة",
                trailing = {
                    if (uiState.alertLogs.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearAlertHistory) {
                            Text("مسح السجل")
                        }
                    }
                },
            )
        }

        if (uiState.alertLogs.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "ستظهر هنا كل الإشعارات الفورية الصادرة عند تحرك السوق أو تجربة التنبيه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(uiState.alertLogs, key = { it.id }) { log ->
                AlertLogCard(log = log)
            }
        }

        // General App Preferences
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "إعدادات التحديث والمظهر",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "سرعة التحديث التلقائي داخل التطبيق",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 120).forEach { sec ->
                            FilterChip(
                                selected = settings.autoRefreshSeconds == sec,
                                onClick = { viewModel.setAutoRefreshSeconds(sec) },
                                label = { Text("$sec ث") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                if (uiState.calibration.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (uiState.calibration.darkTheme) "المظهر الداكن الفاخر" else "المظهر الفاتح الدافئ",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Switch(
                            checked = uiState.calibration.darkTheme,
                            onCheckedChange = { viewModel.toggleDarkTheme() },
                            modifier = Modifier.testTag("theme_toggle_switch"),
                        )
                    }
                }
            }
        }
    }

    if (showAddTargetDialog) {
        AddTargetAlertDialog(
            suggested21k = snapshot?.gram21kBuyEgp ?: 0.0,
            suggested24k = snapshot?.gram24kBuyEgp ?: 0.0,
            onDismiss = { showAddTargetDialog = false },
            onConfirm = { karat, priceText, above ->
                viewModel.addTargetPriceAlert(karat, priceText, above)
                showAddTargetDialog = false
            },
        )
    }
}

@Composable
private fun TargetPriceAlertRow(
    alert: TargetPriceAlertEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val market = DhahabTheme.market
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (alert.triggerAbove) Icons.AutoMirrored.Rounded.TrendingUp
                else Icons.AutoMirrored.Rounded.TrendingDown,
                contentDescription = null,
                tint = if (alert.triggerAbove) market.bullish else market.bearish,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "عيار ${alert.karat} • ${if (alert.triggerAbove) "عند الصعود فوق" else "عند الهبوط دون"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${Formatters.formatEgp(alert.targetPriceEgp)} ج.م / جم",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = NumericFontFamily,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Switch(checked = alert.isEnabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف التنبيه",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AlertLogCard(log: AlertLogEntity) {
    val market = DhahabTheme.market
    val accent = if (log.isPositive) market.bullish else market.bearish
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = Formatters.formatShortDateTime(log.timestampMillis),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = NumericFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = log.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AddTargetAlertDialog(
    suggested21k: Double,
    suggested24k: Double,
    onDismiss: () -> Unit,
    onConfirm: (karat: String, priceText: String, above: Boolean) -> Unit,
) {
    var selectedKarat by remember { mutableStateOf("21") }
    var triggerAbove by remember { mutableStateOf(true) }
    var priceText by remember {
        mutableStateOf(if (suggested21k > 0) Formatters.formatEgp(suggested21k * 1.01) else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة تنبيه سعر مستهدف") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("21" to "عيار 21", "24" to "عيار 24").forEach { (k, label) ->
                        FilterChip(
                            selected = selectedKarat == k,
                            onClick = {
                                selectedKarat = k
                                val base = if (k == "24") suggested24k else suggested21k
                                if (base > 0) {
                                    priceText = Formatters.formatEgp(if (triggerAbove) base * 1.01 else base * 0.99)
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = triggerAbove,
                        onClick = { triggerAbove = true },
                        label = { Text("صعود فوق") },
                    )
                    FilterChip(
                        selected = !triggerAbove,
                        onClick = { triggerAbove = false },
                        label = { Text("هبوط دون") },
                    )
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("السعر المستهدف (ج.م/جم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedKarat, priceText, triggerAbove) },
                enabled = Formatters.parsePositiveDouble(priceText) > 0,
            ) {
                Text("حفظ التنبيه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}
