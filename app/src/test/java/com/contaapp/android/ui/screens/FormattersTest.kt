package com.contaapp.android.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {
    @Test
    fun moneyAlwaysUsesSpanishCommaDecimalAndDotGrouping() {
        assertEquals("6.685,61 €", money(6685.61, hidden = false, currency = "EUR"))
        assertEquals("-34,65 €", money(-34.65, hidden = false, currency = "EUR"))
        assertEquals("0,00 €", money(0.0, hidden = false, currency = "EUR"))
    }

    @Test
    fun signedMoneyAddsPlusOnlyForPositiveVisibleAmounts() {
        assertEquals("+120,50 €", signedMoney(120.5, hidden = false, currency = "EUR"))
        assertEquals("-34,65 €", signedMoney(-34.65, hidden = false, currency = "EUR"))
        assertEquals("0,00 €", signedMoney(0.0, hidden = false, currency = "EUR"))
        assertEquals("•••• €", signedMoney(120.5, hidden = true, currency = "EUR"))
    }

    @Test
    fun moneyHandlesNonEuroAndUnknownCurrencies() {
        assertTrue(money(10.5, hidden = false, currency = "USD").startsWith("10,50 "))
        assertEquals("10,50 XYZ", money(10.5, hidden = false, currency = "xyz"))
        assertEquals("•••• XYZ", money(10.5, hidden = true, currency = "xyz"))
    }
}
