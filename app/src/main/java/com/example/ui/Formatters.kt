package com.example.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)

    private val egpFormat = DecimalFormat("#,##0", usSymbols)
    private val egpDecimalsFormat = DecimalFormat("#,##0.00", usSymbols)
    private val fxFormat = DecimalFormat("#,##0.00", usSymbols)
    private val weightFormat = DecimalFormat("#,##0.##", usSymbols)

    fun formatEgp(value: Double, decimals: Boolean = false): String {
        return if (decimals) egpDecimalsFormat.format(value) else egpFormat.format(value)
    }

    fun formatUsd(value: Double): String = "$${egpDecimalsFormat.format(value)}"

    fun formatRate(value: Double): String = fxFormat.format(value)

    fun formatWeight(grams: Double): String = weightFormat.format(grams)

    fun formatPercent(pct: Double): String {
        val sign = when {
            pct > 0.0001 -> "+"
            pct < -0.0001 -> "-"
            else -> ""
        }
        return "$sign${String.format(Locale.US, "%.2f", abs(pct))}%"
    }

    fun formatSignedEgp(value: Double): String {
        val sign = when {
            value > 0.01 -> "+"
            value < -0.01 -> "-"
            else -> ""
        }
        return "$sign${egpFormat.format(abs(value))} ج.م"
    }

    fun formatTime(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "--:--"
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale("en", "US"))
        return sdf.format(Date(timestampMillis))
    }

    fun formatShortDateTime(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return ""
        val sdf = SimpleDateFormat("dd/MM hh:mm a", Locale("en", "US"))
        return sdf.format(Date(timestampMillis))
    }

    fun parsePositiveDouble(text: String): Double {
        val normalized = text
            .replace('٠', '0').replace('١', '1').replace('٢', '2')
            .replace('٣', '3').replace('٤', '4').replace('٥', '5')
            .replace('٦', '6').replace('٧', '7').replace('٨', '8')
            .replace('٩', '9').replace('٫', '.').replace(',', '.')
            .trim()
        return normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }
}
