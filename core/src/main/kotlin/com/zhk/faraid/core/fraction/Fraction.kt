package com.zhk.faraid.core.fraction

import java.math.BigInteger

/**
 * An exact rational number backed by [BigInteger].
 *
 * Islamic inheritance shares are rational numbers (1/2, 1/6, 2/3, 13/27 ...). IEEE-754 binary
 * floating point cannot represent 1/3 or 1/6 exactly, so a `Double`-based engine will eventually
 * produce a total such as 0.9999999999999998 and silently misallocate money. Every share in this
 * engine stays an exact [Fraction] until the single, deliberate conversion to currency minor units
 * in `MoneyAllocator`.
 *
 * Invariants, enforced by the private constructor and [normalize]:
 *  - [denominator] is always strictly positive (sign lives on the numerator),
 *  - the pair is always in lowest terms (divided by gcd),
 *  - zero is always exactly `0/1`.
 *
 * Because of those invariants, structural `equals`/`hashCode` from `data class` are also
 * mathematical equality: `Fraction.of(2, 4) == Fraction.of(1, 2)` is true.
 */
data class Fraction private constructor(
    val numerator: BigInteger,
    val denominator: BigInteger,
) : Comparable<Fraction> {

    val isZero: Boolean get() = numerator.signum() == 0
    val isPositive: Boolean get() = numerator.signum() > 0
    val isNegative: Boolean get() = numerator.signum() < 0

    operator fun plus(other: Fraction): Fraction = of(
        numerator * other.denominator + other.numerator * denominator,
        denominator * other.denominator,
    )

    operator fun minus(other: Fraction): Fraction = of(
        numerator * other.denominator - other.numerator * denominator,
        denominator * other.denominator,
    )

    operator fun times(other: Fraction): Fraction = of(
        numerator * other.numerator,
        denominator * other.denominator,
    )

    operator fun times(scalar: Int): Fraction = of(numerator * BigInteger.valueOf(scalar.toLong()), denominator)

    /** @throws ArithmeticException if [other] is zero. */
    operator fun div(other: Fraction): Fraction {
        if (other.isZero) throw ArithmeticException("Division by zero fraction")
        return of(numerator * other.denominator, denominator * other.numerator)
    }

    operator fun div(scalar: Int): Fraction {
        if (scalar == 0) throw ArithmeticException("Division by zero")
        return of(numerator, denominator * BigInteger.valueOf(scalar.toLong()))
    }

    operator fun unaryMinus(): Fraction = of(numerator.negate(), denominator)

    /** Compares exactly, without ever converting to floating point. */
    override fun compareTo(other: Fraction): Int =
        (numerator * other.denominator).compareTo(other.numerator * denominator)

    /**
     * Renders as `a/b`, or as a bare integer when the denominator is 1.
     * Used in reports and the audit trace; never used as a calculation input.
     */
    override fun toString(): String =
        if (denominator == BigInteger.ONE) numerator.toString() else "$numerator/$denominator"

    /**
     * Lossy, presentation-only conversion. Never call this from rule logic — it exists so the UI can
     * render "12.5%". The engine has no API that accepts a Double.
     */
    fun toPercentDisplay(decimals: Int = 2): String {
        val scaled = java.math.BigDecimal(numerator)
            .multiply(java.math.BigDecimal(100))
            .divide(java.math.BigDecimal(denominator), decimals, java.math.RoundingMode.HALF_UP)
        return scaled.stripTrailingZeros().toPlainString()
    }

    companion object {
        val ZERO: Fraction = Fraction(BigInteger.ZERO, BigInteger.ONE)
        val ONE: Fraction = Fraction(BigInteger.ONE, BigInteger.ONE)

        val ONE_HALF: Fraction = of(1, 2)
        val ONE_THIRD: Fraction = of(1, 3)
        val TWO_THIRDS: Fraction = of(2, 3)
        val ONE_QUARTER: Fraction = of(1, 4)
        val ONE_SIXTH: Fraction = of(1, 6)
        val ONE_EIGHTH: Fraction = of(1, 8)

        fun of(numerator: Long, denominator: Long): Fraction =
            of(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator))

        fun of(numerator: BigInteger, denominator: BigInteger): Fraction {
            if (denominator.signum() == 0) throw ArithmeticException("Fraction denominator must not be zero")
            var n = numerator
            var d = denominator
            if (d.signum() < 0) {
                n = n.negate()
                d = d.negate()
            }
            if (n.signum() == 0) return ZERO
            val gcd = n.gcd(d)
            return Fraction(n / gcd, d / gcd)
        }

        fun ofInt(value: Long): Fraction = of(value, 1L)

        /** Exact sum of a collection, with an empty collection summing to [ZERO]. */
        fun sum(values: Iterable<Fraction>): Fraction = values.fold(ZERO) { acc, f -> acc + f }

        /**
         * Least common multiple of the denominators — the classic *asl al-mas'ala*
         * (base of the problem) used to present shares over a common denominator.
         */
        fun commonDenominator(values: Iterable<Fraction>): BigInteger =
            values.fold(BigInteger.ONE) { acc, f -> acc / acc.gcd(f.denominator) * f.denominator }
    }
}

/** Convenience so rule code reads like the fiqh text: `1 over 6`. */
infix fun Int.over(denominator: Int): Fraction = Fraction.of(this.toLong(), denominator.toLong())
