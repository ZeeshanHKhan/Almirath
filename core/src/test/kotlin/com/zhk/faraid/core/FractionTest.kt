package com.zhk.faraid.core

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.fraction.over
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigInteger

class FractionTest {

    @Test
    @DisplayName("equal values are equal regardless of how they were written")
    fun normalisation() {
        assertEquals(1 over 2, 2 over 4)
        assertEquals(1 over 2, 50 over 100)
        assertEquals(Fraction.ONE, 7 over 7)
        assertEquals(Fraction.ZERO, 0 over 9)
        assertEquals((1 over 2).hashCode(), (3 over 6).hashCode())
    }

    @Test
    @DisplayName("the sign always lives on the numerator")
    fun signNormalisation() {
        val negative = Fraction.of(1, -2)
        assertEquals(BigInteger.valueOf(-1), negative.numerator)
        assertEquals(BigInteger.TWO, negative.denominator)
        assertEquals(negative, Fraction.of(-1, 2))
        assertEquals(Fraction.of(-2, 4), Fraction.of(1, -2))
        assertTrue(negative.isNegative)
        assertFalse(negative.isPositive)
    }

    @Test
    @DisplayName("addition and subtraction across unlike denominators stay exact")
    fun addition() {
        assertEquals(5 over 6, (1 over 2) + (1 over 3))
        assertEquals(1 over 6, (1 over 2) - (1 over 3))
        assertEquals(Fraction.ONE, (1 over 2) + (1 over 3) + (1 over 6))
        // The classic case a Double gets wrong: three thirds must be exactly one.
        assertEquals(Fraction.ONE, Fraction.sum(List(3) { 1 over 3 }))
        assertEquals(Fraction.ONE, Fraction.sum(List(6) { 1 over 6 }))
    }

    @Test
    @DisplayName("multiplication, division and integer scaling")
    fun multiplicationAndDivision() {
        assertEquals(1 over 6, (1 over 2) * (1 over 3))
        assertEquals(3 over 2, (1 over 2) / (1 over 3))
        assertEquals(2 over 3, (1 over 3) * 2)
        assertEquals(1 over 9, (1 over 3) / 3)
        assertEquals(Fraction.ONE, (2 over 3) / (2 over 3))
    }

    @Test
    @DisplayName("comparison never converts to floating point")
    fun comparison() {
        assertTrue((1 over 3) < (1 over 2))
        assertTrue((2 over 3) > (1 over 2))
        assertEquals(0, (1 over 2).compareTo(3 over 6))
        // 1/3 and 33333333/100000000 are indistinguishable as Doubles at low precision but must not be equal.
        assertNotEquals(1 over 3, Fraction.of(33_333_333L, 100_000_000L))
        assertTrue(Fraction.of(33_333_333L, 100_000_000L) < (1 over 3))
    }

    @Test
    @DisplayName("a zero denominator is rejected rather than producing infinity")
    fun zeroDenominator() {
        assertThrows<ArithmeticException> { Fraction.of(1, 0) }
        assertThrows<ArithmeticException> { (1 over 2) / Fraction.ZERO }
        assertThrows<ArithmeticException> { (1 over 2) / 0 }
    }

    @Test
    @DisplayName("very large values remain exact where a Long would overflow")
    fun bigValues() {
        val huge = Fraction.of(BigInteger.valueOf(Long.MAX_VALUE), BigInteger.valueOf(3))
        val doubled = huge + huge
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE) * BigInteger.TWO, doubled.numerator)
        assertEquals(BigInteger.valueOf(3), doubled.denominator)
    }

    @Test
    @DisplayName("the common denominator reproduces the classical base of the problem")
    fun commonDenominator() {
        // Husband 1/4, two daughters 2/3, mother 1/6, father 1/6 — the books give a base of twelve.
        val shares = listOf(1 over 4, 2 over 3, 1 over 6, 1 over 6)
        assertEquals(BigInteger.valueOf(12), Fraction.commonDenominator(shares))
        assertEquals(BigInteger.valueOf(6), Fraction.commonDenominator(listOf(1 over 2, 1 over 3, 1 over 6)))
    }

    @Test
    @DisplayName("rendering is readable and never used as a calculation input")
    fun rendering() {
        assertEquals("1/2", (1 over 2).toString())
        assertEquals("1", Fraction.ONE.toString())
        assertEquals("0", Fraction.ZERO.toString())
        assertEquals("12.5", (1 over 8).toPercentDisplay())
        assertEquals("33.33", (1 over 3).toPercentDisplay())
    }
}
