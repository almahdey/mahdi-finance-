package com.mahdi.finance

import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.security.PinThrottle
import com.mahdi.finance.ui.Fmt
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FmtTest {
    @After
    fun reset() {
        Fmt.arabicDigits = false
        Fmt.arabicLayout = false
    }

    @Test
    fun iqdIsWholeDinars() {
        assertEquals("1,250,000", Fmt.number(1_250_000, CurrencyUnit.IQD.exponent))
        assertEquals("-7", Fmt.number(-7, 0))
        assertEquals("0", Fmt.number(0, 0))
    }

    @Test
    fun usdHasTwoDecimals() {
        assertEquals("1,234.05", Fmt.number(123_405, CurrencyUnit.USD.exponent))
        assertEquals("0.07", Fmt.number(7, 2))
        assertEquals("-0.50", Fmt.number(-50, 2))
        assertEquals("92,233,720,368,547,758.07", Fmt.number(Long.MAX_VALUE, 2))
        assertEquals("-92,233,720,368,547,758.08", Fmt.number(Long.MIN_VALUE, 2))
    }

    @Test
    fun arabicIndicDigits() {
        Fmt.arabicDigits = true
        assertEquals("١٬٢٣٤٫٠٥", Fmt.number(123_405, 2))
    }

    @Test
    fun parseFollowsRecordingUnit() {
        assertEquals(Fmt.Parsed.Ok(1500), Fmt.parse("1,500", CurrencyUnit.IQD))
        assertEquals(Fmt.Parsed.Ok(1999), Fmt.parse("19.99", CurrencyUnit.USD))
        assertEquals(Fmt.Parsed.Ok(250000), Fmt.parse("٢٥٠٬٠٠٠", CurrencyUnit.IQD))
        assertEquals(Fmt.Parsed.Err("PRECISION"), Fmt.parse("1.5", CurrencyUnit.IQD))
        assertEquals(Fmt.Parsed.Err("PRECISION"), Fmt.parse("1.005", CurrencyUnit.USD))
        assertEquals(Fmt.Parsed.Empty, Fmt.parse("  ", CurrencyUnit.USD))
        assertTrue(Fmt.parse("abc", CurrencyUnit.USD) is Fmt.Parsed.Err)
    }

    @Test
    fun editableRoundTrips() {
        listOf(0L, 7L, 100L, 123_405L, 99_999_999L).forEach { m ->
            assertEquals(Fmt.Parsed.Ok(m), Fmt.parse(Fmt.editable(m, 2), CurrencyUnit.USD))
        }
        assertEquals("1500", Fmt.editable(1500, 0))
    }

    @Test
    fun maskedNeverShowsDigits() {
        val s = Fmt.money(123_456, CurrencyUnit.USD, masked = true)
        assertTrue(s.none { it.isDigit() })
    }

    @Test
    fun pinDelaysIncreaseAndCap() {
        (0..4).forEach { assertEquals(0L, PinThrottle.delayFor(it)) }
        assertEquals(30_000L, PinThrottle.delayFor(5))
        assertEquals(60_000L, PinThrottle.delayFor(6))
        assertEquals(1_920_000L, PinThrottle.delayFor(11))
        assertEquals(3_600_000L, PinThrottle.delayFor(12))
        assertEquals(3_600_000L, PinThrottle.delayFor(500))
    }
}
