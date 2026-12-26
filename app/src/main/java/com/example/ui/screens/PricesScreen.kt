package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GoldSnapshot
import com.example.data.model.KaratType
import com.example.data.model.MarketCalibration
import com.example.ui.Formatters
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PriceChangeChip
import com.example.ui.components.PriceSparklineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatLabelValue
import com.example.ui.theme.DhahabTheme
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GoldUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PricesScreen(
    uiState: GoldUiState,
    onRefresh: () -> Unit,
    onNavigateToCalculator: (KaratType) -> Unit,
    onNavigateToAlerts: () -> Unit,
    onSaveCalibration: (MarketCalibration) -> Unit,
    modifier: Modifier = Modifier,
) {
    val market = DhahabTheme.market
    var selectedChart24k by remember { mutableStateOf(false) }
    var showCalibrationSheet by remember { mutableStateOf(false) }

    val snapshot = uiState.snapshot

    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.isLoading && snapshot == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "جاري جلب أسعار الذهب العالمية والمصرية لحظياً…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else if (snapshot == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = market.bearish,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = uiState.errorMessageAr ?: "تعذّر تحميل أسعار الذهب الآن",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("retry_fetch_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إعادة المحاولة")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.statusBannerAr != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, market.goldBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = uiState.statusBannerAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Hero Card — 21K Benchmark
                item {
                    HeroGold21kCard(
                        snapshot = snapshot,
                        onCalculateClick = { onNavigateToCalculator(KaratType.K21) },
                    )
                }

                // Quick Karat Grid — 24K & 18K
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KaratCompactCard(
                            title = "عيار 24",
                            subtitle = "نقاء 999.9",
                            buyPrice = snapshot.gram24kBuyEgp,
                            sellPrice = snapshot.gram24kSellEgp,
                            changePercent = snapshot.change24kPercent,
                            onClick = { onNavigateToCalculator(KaratType.K24) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_karat_24"),
                        )
                        KaratCompactCard(
                            title = "عيار 18",
                            subtitle = "نقاء 750",
                            buyPrice = snapshot.gram18kBuyEgp,
                            sellPrice = snapshot.gram18kSellEgp,
                            changePercent = snapshot.change21kPercent,
                            onClick = { onNavigateToCalculator(KaratType.K18) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("card_karat_18"),
                        )
                    }
                }

                // Gold Pound Spotlight
                item {
                    GoldPoundCard(
                        snapshot = snapshot,
                        onClick = { onNavigateToCalculator(KaratType.K21) },
                    )
                }

                // Interactive Price Movement Chart
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "مؤشر الحركة اللحظية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = !selectedChart24k,
                                        onClick = { selectedChart24k = false },
                                        label = { Text("21") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.testTag("chart_chip_21"),
                                    )
                                    FilterChip(
                                        selected = selectedChart24k,
                                        onClick = { selectedChart24k = true },
                                        label = { Text("24") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.testTag("chart_chip_24"),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            val pct = if (selectedChart24k) snapshot.change24kPercent else snapshot.change21kPercent
                            val lineColor = when {
                                pct > 0.01 -> market.bullish
                                pct < -0.01 -> market.bearish
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val basePrice = if (selectedChart24k) {
                                uiState.alertSettings.baseline24kEgp
                            } else {
                                uiState.alertSettings.baseline21kEgp
                            }
                            PriceSparklineChart(
                                history = uiState.priceHistory,
                                currentPrice = if (selectedChart24k) snapshot.gram24kBuyEgp else snapshot.gram21kBuyEgp,
                                baselinePrice = basePrice,
                                lineColor = lineColor,
                                use24k = selectedChart24k,
                            )
                        }
                    }
                }

                // Global Spot & USD/EGP Market Card
                item {
                    GlobalMarketCard(
                        snapshot = snapshot,
                        onOpenCalibration = { showCalibrationSheet = true },
                    )
                }

                // Quick Actions Row
                item {
                    SectionHeader(title = "أدوات سريعة")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.Calculate,
                            title = "حاسبة المصنعية",
                            subtitle = "دمغة وضريبة 14%",
                            onClick = { onNavigateToCalculator(KaratType.K21) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_calc_button"),
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "تنبيهات السوق",
                            subtitle = "عند تغير ±${Formatters.formatWeight(uiState.alertSettings.thresholdPercent)}%",
                            onClick = onNavigateToAlerts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_alerts_button"),
                        )
                    }
                }

                item {
                    Text(
                        text = "المصدر: ${snapshot.sourceLabel} • آخر تحديث ${Formatters.formatTime(snapshot.updatedAtMillis)}\nالأسعار محسوبة لحظياً من الأونصة العالمية وسعر الصرف، وقد تختلف طفيفاً بين محلات الصاغة حسب العرض والطلب.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }

    if (showCalibrationSheet && snapshot != null) {
        CalibrationBottomSheet(
            officialUsdRate = snapshot.officialUsdToEgp,
            current = uiState.calibration,
            onDismiss = { showCalibrationSheet = false },
            onSave = { updated ->
                onSaveCalibration(updated)
                showCalibrationSheet = false
            },
        )
    }
}

@Composable
private fun HeroGold21kCard(
    snapshot: GoldSnapshot,
    onCalculateClick: () -> Unit,
) {
    val market = DhahabTheme.market
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, market.goldBorder),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCalculateClick)
            .testTag("hero_karat_21_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_gold_hero_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (market.isDark) 0.55f else 0.12f,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            )
                        )
                    ),
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "سعر جرام الذهب عيار 21",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "العيار القياسي الأكثر تداولاً في مصر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LivePulseBadge(isLive = snapshot.isLiveNetwork)
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = Formatters.formatEgp(snapshot.gram21kBuyEgp, decimals = true),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "ج.م / جم",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PriceChangeChip(
                        changePercent = snapshot.change21kPercent,
                        changeEgp = snapshot.change21kEgp,
                    )
                    Text(
                        text = Formatters.formatTime(snapshot.updatedAtMillis),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = NumericFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = market.goldBorder.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatLabelValue(
                        label = "شراء (من الصاغة)",
                        value = "${Formatters.formatEgp(snapshot.gram21kBuyEgp)} ج.م",
                        valueColor = market.bullish,
                    )
                    StatLabelValue(
                        label = "بيع (للصاغة)",
                        value = "${Formatters.formatEgp(snapshot.gram21kSellEgp)} ج.م",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        alignment = Alignment.CenterHorizontally,
                    )
                    StatLabelValue(
                        label = "الفرق (Spread)",
                        value = "${Formatters.formatEgp(snapshot.buySellSpread21kEgp)} ج.م",
                        valueColor = MaterialTheme.colorScheme.primary,
                        alignment = Alignment.End,
                    )
                }
            }
        }
    }
}

@Composable
private fun KaratCompactCard(
    title: String,
    subtitle: String,
    buyPrice: Double,
    sellPrice: Double,
    changePercent: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = Formatters.formatEgp(buyPrice, decimals = true),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "ج.م / جم (بيع: ${Formatters.formatEgp(sellPrice)})",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            PriceChangeChip(changePercent = changePercent)
        }
    }
}

@Composable
private fun GoldPoundCard(
    snapshot: GoldSnapshot,
    onClick: () -> Unit,
) {
    val market = DhahabTheme.market
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, market.goldBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("gold_pound_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_gold_coin),
                contentDescription = "الجنيه الذهب",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الجنيه الذهب (8 جم عيار 21)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "بيع: ${Formatters.formatEgp(snapshot.goldPoundSellEgp)} ج.م • بدون مصنعية",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatEgp(snapshot.goldPoundBuyEgp),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "ج.م",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GlobalMarketCard(
    snapshot: GoldSnapshot,
    onOpenCalibration: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "المؤشرات العالمية وسعر الصرف",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                TextButton(
                    onClick = onOpenCalibration,
                    modifier = Modifier.testTag("open_calibration_button"),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("معايرة الصاغة")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "الأونصة العالمية (XAU)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatUsd(snapshot.xauUsdPerOunce),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = NumericFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CurrencyExchange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (snapshot.useCustomUsdRate || snapshot.saghaPremiumPercent != 0.0) {
                                    "دولار الصاغة المعايَر"
                                } else {
                                    "سعر الدولار (USD/EGP)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${Formatters.formatRate(snapshot.effectiveUsdToEgp)} ج.م",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = NumericFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, DhahabTheme.market.goldBorder.copy(alpha = 0.55f)),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationBottomSheet(
    officialUsdRate: Double,
    current: MarketCalibration,
    onDismiss: () -> Unit,
    onSave: (MarketCalibration) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useCustom by remember { mutableStateOf(current.useCustomUsdRate) }
    var customUsdText by remember {
        mutableStateOf(Formatters.formatRate(if (current.useCustomUsdRate) current.customUsdToEgp else officialUsdRate))
    }
    var premiumText by remember { mutableStateOf(Formatters.formatWeight(current.saghaPremiumPercent)) }
    var spreadText by remember { mutableStateOf(Formatters.formatWeight(current.buySellSpread21kEgp)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "معايرة سعر الصاغة المحلي",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "يُحسب السعر تلقائياً من السعر الرسمي (${Formatters.formatRate(officialUsdRate)} ج.م/$). يمكنك تعديل دولار الصاغة أو هامش العرض والطلب ليطابق التسعير المحلي لديك.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "استخدام سعر دولار مخصص للصاغة",
                    style = MaterialTheme.typography.titleSmall,
                )
                Switch(checked = useCustom, onCheckedChange = { useCustom = it })
            }
            if (useCustom) {
                OutlinedTextField(
                    value = customUsdText,
                    onValueChange = { customUsdText = it },
                    label = { Text("سعر الدولار (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = premiumText,
                onValueChange = { premiumText = it },
                label = { Text("هامش/علاوة السوق المحلي (%)") },
                supportingText = { Text("مثال: 0 للسعر العالمي الصافي، أو 1.5 لإضافة علاوة محلية") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = spreadText,
                onValueChange = { spreadText = it },
                label = { Text("فرق الشراء والبيع لعيار 21 (ج.م)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onSave(
                            current.copy(
                                useCustomUsdRate = false,
                                saghaPremiumPercent = 0.0,
                                buySellSpread21kEgp = 25.0,
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("إعادة الافتراضي")
                }
                Button(
                    onClick = {
                        onSave(
                            current.copy(
                                useCustomUsdRate = useCustom,
                                customUsdToEgp = Formatters.parsePositiveDouble(customUsdText)
                                    .takeIf { it > 10.0 } ?: officialUsdRate,
                                saghaPremiumPercent = Formatters.parsePositiveDouble(premiumText),
                                buySellSpread21kEgp = Formatters.parsePositiveDouble(spreadText),
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_calibration_button"),
                ) {
                    Text("تطبيق")
                }
            }
        }
    }
}
