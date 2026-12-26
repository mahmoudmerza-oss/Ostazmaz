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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BullionBarPrice
import com.example.data.model.BullionBarSpec
import com.example.ui.Formatters
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatLabelValue
import com.example.ui.theme.DhahabTheme
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GoldUiState

@Composable
fun BullionScreen(
    uiState: GoldUiState,
    onSelectBarForCalculator: (BullionBarSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = uiState.snapshot
    val market = DhahabTheme.market
    var includeFees by remember { mutableStateOf(true) }

    if (snapshot == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Featured Bullion Header Banner
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, market.goldBorder),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gold_bar_card),
                        contentDescription = "سبائك الذهب عيار 24",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE60B0E11),
                                        Color(0x990B0E11),
                                        Color(0x550B0E11),
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xCC2D2411),
                                border = BorderStroke(1.dp, Color(0xFFE5B84B).copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = Color(0xFFF6DC8D),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "نقاء 999.9 • عيار 24",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF6DC8D),
                                    )
                                }
                            }
                            LivePulseBadge(isLive = snapshot.isLiveNetwork)
                        }
                        Column {
                            Text(
                                text = "سبائك الذهب في مصر",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF4F6F9),
                            )
                            Text(
                                text = "سعر الجرام الصافي 24: ${Formatters.formatEgp(snapshot.gram24kBuyEgp, decimals = true)} ج.م",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = NumericFontFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color(0xFFF6DC8D),
                            )
                        }
                    }
                }
            }
        }

        // Toggle Include Making & VAT
        item {
            SectionHeader(
                title = "الأوزان القياسية المتاحة",
                subtitle = "اضغط على أي سبيكة لفتحها في الحاسبة وتعديل المصنعية",
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = includeFees,
                    onClick = { includeFees = true },
                    label = { Text("شامل المصنعية والدمغة والضريبة") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("bullion_filter_with_fees"),
                )
                FilterChip(
                    selected = !includeFees,
                    onClick = { includeFees = false },
                    label = { Text("صافي الذهب فقط") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("bullion_filter_pure"),
                )
            }
        }

        items(snapshot.bullionBars, key = { it.spec.id }) { bar ->
            BullionBarItemCard(
                bar = bar,
                includeFees = includeFees,
                onClick = { onSelectBarForCalculator(bar.spec) },
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "ملاحظة: يتم احتساب ضريبة القيمة المضافة 14% على قيمة المصنعية فقط وفقاً لقانون الضرائب المصري. قيمة الاسترداد (Cashback) التقديرية تسري على السبائك المغلفة غير المفتوحة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun BullionBarItemCard(
    bar: BullionBarPrice,
    includeFees: Boolean,
    onClick: () -> Unit,
) {
    val market = DhahabTheme.market
    val displayPrice = if (includeFees) bar.totalBuyWithFeesEgp else bar.pureGoldValueEgp

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (bar.spec.badgeAr != null) market.goldBorder.copy(alpha = 0.8f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bullion_item_${bar.spec.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, market.goldBorder),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = Formatters.formatWeight(bar.spec.weightGrams),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = bar.spec.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (bar.spec.badgeAr != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = bar.spec.badgeAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (includeFees) {
                                "مصنعية ودمغة: ${Formatters.formatEgp(bar.makingAndStampEgp)} + ضريبة ${Formatters.formatEgp(bar.vatOnMakingEgp)}"
                            } else {
                                "ذهب صافي 999.9 بدون أي رسوم"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatEgp(displayPrice),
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

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatLabelValue(
                    label = "سعر إعادة البيع (مع الاسترداد)",
                    value = "${Formatters.formatEgp(bar.sellBackValueEgp)} ج.م",
                    valueColor = market.bullish,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "احسب بدقة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
