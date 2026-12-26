package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatorResult
import com.example.data.model.CalculatorState
import com.example.data.model.KaratType
import com.example.data.model.StandardBullionCatalog
import com.example.data.model.VatMode
import com.example.ui.Formatters
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DhahabTheme
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GoldUiState
import com.example.ui.viewmodel.GoldViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    uiState: GoldUiState,
    viewModel: GoldViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val market = DhahabTheme.market
    val calc = uiState.calculator
    val result = uiState.calculatorResult

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = "حاسبة الذهب التفاعلية",
                subtitle = "احسب السعر النهائي شاملاً المصنعية والدمغة وضريبة القيمة المضافة",
            )
        }

        // Karat / Bullion Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(KaratType.K21, KaratType.K24, KaratType.BULLION, KaratType.K18).forEach { karat ->
                    val selected = calc.karat == karat
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCalculatorKarat(karat) },
                        label = {
                            Text(
                                text = when (karat) {
                                    KaratType.BULLION -> "سبائك"
                                    else -> karat.labelAr
                                },
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calc_karat_${karat.name.lowercase()}"),
                    )
                }
            }
        }

        // Receipt / Live Result Hero Card
        item {
            if (result != null) {
                CalculatorResultCard(
                    state = calc,
                    result = result,
                    onShareClick = {
                        val shareText = buildShareSummary(calc, result)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة حساب الذهب"))
                    },
                )
            } else {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "أدخل سعراً يدوياً أو انتظر تحميل السعر اللحظي لبدء الحساب.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }

        // Weight Input & Quick Presets
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "الوزن بالجرام",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                val current = Formatters.parsePositiveDouble(calc.weightText)
                                val next = (current - 1.0).coerceAtLeast(0.5)
                                viewModel.updateCalcWeight(Formatters.formatWeight(next))
                            },
                            modifier = Modifier.testTag("calc_weight_minus"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الوزن")
                        }
                        OutlinedTextField(
                            value = calc.weightText,
                            onValueChange = viewModel::updateCalcWeight,
                            label = { Text("الوزن (جرام)") },
                            suffix = { Text("جم") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_weight_input"),
                        )
                        IconButton(
                            onClick = {
                                val current = Formatters.parsePositiveDouble(calc.weightText)
                                viewModel.updateCalcWeight(Formatters.formatWeight(current + 1.0))
                            },
                            modifier = Modifier.testTag("calc_weight_plus"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "زيادة الوزن")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val presets = if (calc.karat == KaratType.BULLION) {
                            StandardBullionCatalog.items.map { it.weightGrams to Formatters.formatWeight(it.weightGrams) }
                        } else {
                            listOf(
                                1.0 to "1 جم",
                                5.0 to "5 جم",
                                8.0 to "8 جم (جنيه)",
                                10.0 to "10 جم",
                                20.0 to "20 جم",
                                50.0 to "50 جم",
                                100.0 to "100 جم",
                            )
                        }
                        presets.forEach { (grams, label) ->
                            val isSelected = kotlin.math.abs(
                                Formatters.parsePositiveDouble(calc.weightText) - grams
                            ) < 0.01
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateCalcWeight(Formatters.formatWeight(grams)) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Making, Stamp & VAT Card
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
                        text = "المصنعية والدمغة والضريبة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = calc.makingPerGramText,
                            onValueChange = viewModel::updateCalcMaking,
                            label = { Text("المصنعية / جم") },
                            suffix = { Text("ج.م") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_making_input"),
                        )
                        OutlinedTextField(
                            value = calc.stampPerGramText,
                            onValueChange = viewModel::updateCalcStamp,
                            label = { Text("الدمغة / جم") },
                            suffix = { Text("ج.م") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_stamp_input"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ضريبة القيمة المضافة (VAT)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = calc.vatMode.descAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = calc.vatEnabled,
                            onCheckedChange = viewModel::updateCalcVatEnabled,
                            modifier = Modifier.testTag("calc_vat_switch"),
                        )
                    }

                    AnimatedVisibility(visible = calc.vatEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VatMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = calc.vatMode == mode,
                                        onClick = { viewModel.updateCalcVatMode(mode) },
                                        label = { Text(mode.labelAr) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("calc_vat_mode_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = calc.vatPercentText,
                                onValueChange = viewModel::updateCalcVatPercent,
                                label = { Text("نسبة ضريبة القيمة المضافة") },
                                suffix = { Text("%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_vat_percent_input"),
                            )
                        }
                    }

                    // Cashback option for sealed bullion bars
                    AnimatedVisibility(visible = calc.karat == KaratType.BULLION) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "استرداد مصنعية السبيكة (Cashback)",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "المبلغ المسترد عند إعادة بيع السبيكة مغلفة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = calc.includeCashback,
                                    onCheckedChange = viewModel::updateCalcIncludeCashback,
                                )
                            }
                            if (calc.includeCashback) {
                                OutlinedTextField(
                                    value = calc.cashbackPerGramText,
                                    onValueChange = viewModel::updateCalcCashback,
                                    label = { Text("قيمة الاسترداد لكل جرام") },
                                    suffix = { Text("ج.م") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Optional manual price override
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إدخال سعر الجرام يدوياً",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (calc.useManualGoldPrice) "يستخدم سعرك المخصص"
                                else "يستخدم السعر المباشر تلقائياً",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = calc.useManualGoldPrice,
                            onCheckedChange = viewModel::updateUseManualGoldPrice,
                            modifier = Modifier.testTag("calc_manual_price_switch"),
                        )
                    }
                    AnimatedVisibility(visible = calc.useManualGoldPrice) {
                        OutlinedTextField(
                            value = calc.manualGoldPricePerGramText,
                            onValueChange = viewModel::updateManualGoldPrice,
                            label = { Text("سعر جرام ${calc.karat.labelAr} (ج.م)") },
                            suffix = { Text("ج.م") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calc_manual_price_input"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorResultCard(
    state: CalculatorState,
    result: CalculatorResult,
    onShareClick: () -> Unit,
) {
    val market = DhahabTheme.market
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, market.goldBorder),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calc_result_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.surface,
                        )
                    )
                ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "إجمالي الشراء النهائي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${state.karat.labelAr} • ${Formatters.formatWeight(result.weightGrams)} جم",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = Formatters.formatEgp(result.totalBuyPrice, decimals = true),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 36.sp,
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "ج.م",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                // Stacked proportion bar: Pure Gold vs Fees (Making + Stamp + VAT)
                if (result.totalBuyPrice > 0.0) {
                    val pureWeight = (result.pureGoldValue / result.totalBuyPrice).toFloat().coerceIn(0.01f, 1f)
                    val makingWeight = (result.totalMaking / result.totalBuyPrice).toFloat().coerceAtLeast(0f)
                    val stampVatWeight = ((result.totalStamp + result.vatAmount) / result.totalBuyPrice)
                        .toFloat().coerceAtLeast(0f)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(pureWeight)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            if (makingWeight > 0.001f) {
                                Box(
                                    modifier = Modifier
                                        .weight(makingWeight)
                                        .fillMaxHeight()
                                        .background(market.bullish),
                                )
                            }
                            if (stampVatWeight > 0.001f) {
                                Box(
                                    modifier = Modifier
                                        .weight(stampVatWeight)
                                        .fillMaxHeight()
                                        .background(market.bearish),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "صافي الذهب ${(pureWeight * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "إجمالي الرسوم ${Formatters.formatPercent(result.feesSharePercent).removePrefix("+")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                HorizontalDivider(color = market.goldBorder.copy(alpha = 0.6f))

                ReceiptRow(
                    label = "قيمة الذهب الصافي (${Formatters.formatEgp(result.pricePerGramBuy)} × ${Formatters.formatWeight(result.weightGrams)})",
                    value = "${Formatters.formatEgp(result.pureGoldValue, decimals = true)} ج.م",
                )
                ReceiptRow(
                    label = "إجمالي المصنعية",
                    value = "${Formatters.formatEgp(result.totalMaking, decimals = true)} ج.م",
                    valueColor = market.bullish,
                )
                ReceiptRow(
                    label = "إجمالي الدمغة",
                    value = "${Formatters.formatEgp(result.totalStamp, decimals = true)} ج.م",
                )
                ReceiptRow(
                    label = if (state.vatEnabled) {
                        "ضريبة القيمة المضافة (${Formatters.formatWeight(Formatters.parsePositiveDouble(state.vatPercentText))}%)"
                    } else {
                        "ضريبة القيمة المضافة (معطّلة)"
                    },
                    value = "${Formatters.formatEgp(result.vatAmount, decimals = true)} ج.م",
                    valueColor = if (result.vatAmount > 0) market.bearish else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ReceiptRow(
                    label = if (result.cashbackAmount > 0) {
                        "سعر إعادة البيع (شامل استرداد ${Formatters.formatEgp(result.cashbackAmount)})"
                    } else {
                        "سعر إعادة البيع المتوقع حالياً"
                    },
                    value = "${Formatters.formatEgp(result.totalSellBackPrice, decimals = true)} ج.م",
                    bold = true,
                )
                ReceiptRow(
                    label = "صافي فرق التكلفة (شراء مقابل بيع)",
                    value = "${Formatters.formatEgp(result.netCostDifference, decimals = true)} ج.م",
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onShareClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مشاركة تفاصيل الحساب")
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = NumericFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
        )
    }
}

private fun buildShareSummary(state: CalculatorState, result: CalculatorResult): String {
    return buildString {
        appendLine("حساب سعر الذهب في مصر • تطبيق ذهب مصر")
        appendLine("————————————")
        appendLine("النوع: ${state.karat.labelAr}")
        appendLine("الوزن: ${Formatters.formatWeight(result.weightGrams)} جرام")
        appendLine("سعر الجرام الصافي: ${Formatters.formatEgp(result.pricePerGramBuy, decimals = true)} ج.م")
        appendLine("قيمة الذهب الصافي: ${Formatters.formatEgp(result.pureGoldValue, decimals = true)} ج.م")
        appendLine("المصنعية: ${Formatters.formatEgp(result.totalMaking, decimals = true)} ج.م")
        appendLine("الدمغة: ${Formatters.formatEgp(result.totalStamp, decimals = true)} ج.م")
        appendLine("ضريبة القيمة المضافة: ${Formatters.formatEgp(result.vatAmount, decimals = true)} ج.م")
        appendLine("————————————")
        appendLine("الإجمالي النهائي للشراء: ${Formatters.formatEgp(result.totalBuyPrice, decimals = true)} ج.م")
        appendLine("إعادة البيع المتوقعة: ${Formatters.formatEgp(result.totalSellBackPrice, decimals = true)} ج.م")
    }
}
