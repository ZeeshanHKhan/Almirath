package com.zhk.faraid.core

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.fraction.over
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.LargestRemainderMoneyAllocator
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.core.money.ShareClaim
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MoneyTest {

    private val allocator = LargestRemainderMoneyAllocator()

    @Test
    @DisplayName("amounts parse into exact minor units without passing through a Double")
    fun parsing() {
        assertEquals(125_075L, Money.parse("1,250.75", CurrencyCode.USD).minorUnits)
        assertEquals(100L, Money.parse("1", CurrencyCode.USD).minorUnits)
        assertEquals(10L, Money.parse("0.10", CurrencyCode.USD).minorUnits)
        assertEquals(1L, Money.parse("0.01", CurrencyCode.USD).minorUnits)
    }

    @Test
    @DisplayName("three-decimal and zero-decimal currencies are handled, not assumed to be cents")
    fun currencyExponents() {
        assertEquals(1_250L, Money.parse("1.25", CurrencyCode.KWD).minorUnits)
        assertEquals(1_000L, Money.parse("1", CurrencyCode.KWD).minorUnits)
        assertEquals(500L, Money.parse("500", CurrencyCode.JPY).minorUnits)
        assertEquals("1.250", Money.parse("1.25", CurrencyCode.KWD).toPlainString())
        assertEquals("500", Money.parse("500", CurrencyCode.JPY).toPlainString())
    }

    @Test
    @DisplayName("display strings group thousands and keep every minor unit")
    fun displayGrouping() {
        assertEquals("$35,000.00", Money.parse("35000", CurrencyCode.USD).toDisplayString())
        assertEquals("$350,000.00", Money.parse("350000", CurrencyCode.USD).toDisplayString())
        assertEquals("$0.01", Money.parse("0.01", CurrencyCode.USD).toDisplayString())
        assertEquals("1,250.50 Rs", Money.parse("1250.50", CurrencyCode.PKR).toDisplayString())
        assertEquals("1,250.000 KWD", Money.parse("1250", CurrencyCode.KWD).toDisplayString())
        assertEquals("¥500", Money.parse("500", CurrencyCode.JPY).toDisplayString())
        assertEquals("CA$2,000.00", Money.parse("2000", CurrencyCode.CAD).toDisplayString())
    }

    @Test
    @DisplayName("more decimals than the currency supports are rejected, not silently rounded")
    fun rejectsExcessPrecision() {
        assertThrows<IllegalArgumentException> { Money.parse("1.999", CurrencyCode.USD) }
        assertThrows<IllegalArgumentException> { Money.parse("-5", CurrencyCode.USD) }
        assertThrows<IllegalArgumentException> { Money.parse("abc", CurrencyCode.USD) }
        assertThrows<IllegalArgumentException> { Money(-1, CurrencyCode.USD) }
    }

    @Test
    @DisplayName("mixing currencies is refused")
    fun currencyMismatch() {
        val usd = Money(100, CurrencyCode.USD)
        val eur = Money(100, CurrencyCode.EUR)
        assertThrows<IllegalArgumentException> { usd + eur }
        assertThrows<IllegalArgumentException> { usd.compareTo(eur) }
    }

    @Test
    @DisplayName("an amount that does not divide evenly still allocates every last minor unit")
    fun remainderConservation() {
        val estate = Money(100, CurrencyCode.USD)
        val claims = (1..3).map { ShareClaim("H$it", 1 over 3, it) }
        val result = allocator.allocate(estate, claims)

        assertTrue(result.isConserving)
        assertEquals(100L, result.allocatedMinorUnits)
        assertEquals(listOf(34L, 33L, 33L), result.shares.map { it.amount.minorUnits })
    }

    @Test
    @DisplayName("the extra minor unit goes to the largest remainder, not the first in the list")
    fun largestRemainderWins() {
        val estate = Money(100, CurrencyCode.USD)
        // Of 100 cents: one half is exactly 50 with no remainder, one third floors to 33 leaving 1/3,
        // and one sixth floors to 16 leaving 2/3. The single spare cent must go to the one sixth,
        // which has the largest remainder — not to the first or the largest claim.
        val claims = listOf(
            ShareClaim("HALF", 1 over 2, 1),
            ShareClaim("THIRD", 1 over 3, 2),
            ShareClaim("SIXTH", 1 over 6, 3),
        )
        val result = allocator.allocate(estate, claims)
        assertEquals(100L, result.allocatedMinorUnits)
        assertEquals(50L, result.shares.first { it.key == "HALF" }.amount.minorUnits)
        assertEquals(33L, result.shares.first { it.key == "THIRD" }.amount.minorUnits)
        assertEquals(17L, result.shares.first { it.key == "SIXTH" }.amount.minorUnits)
        assertEquals(1L, result.shares.first { it.key == "SIXTH" }.remainderUnitsAdded)
    }

    @Test
    @DisplayName("allocation does not depend on the order the claims arrive in")
    fun orderInvariance() {
        val estate = Money(1_000_003, CurrencyCode.USD)
        val claims = listOf(
            ShareClaim("A", 3 over 7, 1),
            ShareClaim("B", 2 over 7, 2),
            ShareClaim("C", 2 over 7, 3),
        )
        val forward = allocator.allocate(estate, claims).shares.associate { it.key to it.amount.minorUnits }
        val reversed = allocator.allocate(estate, claims.reversed()).shares.associate { it.key to it.amount.minorUnits }
        assertEquals(forward, reversed)
        assertEquals(1_000_003L, forward.values.sum())
    }

    @Test
    @DisplayName("claims that exceed the estate are refused")
    fun overAllocation() {
        val estate = Money(100, CurrencyCode.USD)
        assertThrows<IllegalArgumentException> {
            allocator.allocate(estate, listOf(ShareClaim("A", 1 over 1, 1), ShareClaim("B", 1 over 2, 2)))
        }
        assertThrows<IllegalArgumentException> {
            allocator.allocate(estate, listOf(ShareClaim("A", 1 over 2, 1), ShareClaim("A", 1 over 2, 2)))
        }
    }

    @Test
    @DisplayName("a zero estate allocates zero to everyone without failing")
    fun zeroEstate() {
        val result = allocator.allocate(Money(0, CurrencyCode.USD), listOf(ShareClaim("A", Fraction.ONE, 1)))
        assertTrue(result.isConserving)
        assertEquals(0L, result.shares.single().amount.minorUnits)
    }

    @Test
    @DisplayName("conservation holds across a wide sweep of awkward estate sizes")
    fun conservationSweep() {
        val claims = listOf(
            ShareClaim("A", 3 over 7, 1),
            ShareClaim("B", 2 over 7, 2),
            ShareClaim("C", 1 over 7, 3),
            ShareClaim("D", 1 over 7, 4),
        )
        for (cents in 1L..2_000L) {
            val result = allocator.allocate(Money(cents, CurrencyCode.USD), claims)
            assertEquals(cents, result.allocatedMinorUnits, "estate of $cents was not fully allocated")
        }
    }
}
