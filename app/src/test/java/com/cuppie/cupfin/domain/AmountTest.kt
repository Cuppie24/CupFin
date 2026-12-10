package com.cuppie.cupfin.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountTest {
    private fun s(x: String) = x.replace(' ', NBSP)

    @Test fun moneyShowsDecimalsOnlyWhenThere() {
        assertEquals(s("1 250 050"), money(125_005_000))
        assertEquals(s("1 250 050,50"), money(125_005_050))
        assertEquals("0,05", money(5))
        assertEquals(s("${MINUS}12,30"), money(-1230))
    }

    @Test fun parsesBothSeparators() {
        assertEquals(123_450L, parseAmount("1234,5"))
        assertEquals(123_405L, parseAmount("1234.05"))
        assertEquals(123_400L, parseAmount("1234"))
        assertEquals(0L, parseAmount(""))
        assertEquals(0L, parseAmount("0,"))
    }

    @Test fun inputRoundTrips() {
        assertEquals("1234,50", amountInput(123_450))
        assertEquals("1234", amountInput(123_400))
        assertEquals("", amountInput(0))
        assertEquals(123_450L, parseAmount(amountInput(123_450)))
    }

    @Test fun typingRules() {
        assertEquals("0,", typeAmount("", ","))
        assertEquals("0,", typeAmount("", "."))
        assertEquals("12,", typeAmount("12", "."))
        assertEquals("12,", typeAmount("12,", ","))
        assertEquals("12,5", typeAmount("12,", "5"))
        assertEquals("12,55", typeAmount("12,5", "5"))
        assertEquals("12,55", typeAmount("12,55", "7"))
        assertEquals("12,00", typeAmount("12,", "000"))
        assertEquals("", typeAmount("", "000"))
        assertEquals("123456780", typeAmount("12345678", "000"))
        assertEquals("", backspaceAmount("0,"))
        assertEquals("12", backspaceAmount("12,"))
        assertEquals(s("1 234,5"), typedAmountLabel("1234,5"))
        assertEquals("0", typedAmountLabel(""))
    }
}
