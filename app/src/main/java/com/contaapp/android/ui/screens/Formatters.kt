package com.contaapp.android.ui.screens

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Currency
import java.util.Locale

private val SpanishLocale = Locale("es", "ES")

private fun spanishNumberFormat(): DecimalFormat {
    val symbols = DecimalFormatSymbols(SpanishLocale).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }
    return DecimalFormat("#,##0.00", symbols)
}

fun money(value: Double, hidden: Boolean, currency: String = "EUR"): String {
    val code = currency.trim().uppercase(Locale.ROOT).ifBlank { "EUR" }
    val unit = runCatching { Currency.getInstance(code) }.getOrNull()
    val symbol = unit?.getSymbol(SpanishLocale) ?: code
    if (hidden) return "•••• $symbol"
    return "${spanishNumberFormat().format(value)} $symbol"
}

/** Importe con signo explícito: «+» en positivos (el «-» ya lo pone el formato), para no depender solo del color. */
fun signedMoney(value: Double, hidden: Boolean, currency: String = "EUR"): String {
    val text = money(value, hidden, currency)
    return if (!hidden && value > 0.0) "+$text" else text
}

fun percent(value: Double): String = "${value.toInt()}%"
