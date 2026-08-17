package com.zhk.faraid.core.money

import com.zhk.faraid.core.fraction.Fraction
import java.math.BigInteger

/**
 * An ISO-4217-style currency code plus the number of decimal digits it uses.
 *
 * The exponent matters: USD has 2 (cents), JOD and KWD have 3 (fils), JPY has 0. Hard-coding "100"
 * anywhere in the money path would misallocate every Gulf-currency estate by a factor of ten.
 */
data class CurrencyCode(
    val code: String,
    val defaultFractionDigits: Int,
) {
    init {
        require(code.length == 3 && code.all { it.isLetter() && it.isUpperCase() }) {
            "Currency code must be 3 uppercase letters, was '$code'"
        }
        require(defaultFractionDigits in 0..4) {
            "Unsupported fraction digits $defaultFractionDigits for $code"
        }
    }

    val minorUnitsPerMajor: Long get() = MULTIPLIERS[defaultFractionDigits]

    companion object {
        private val MULTIPLIERS = longArrayOf(1L, 10L, 100L, 1_000L, 10_000L)

        val USD = CurrencyCode("USD", 2)
        val EUR = CurrencyCode("EUR", 2)
        val GBP = CurrencyCode("GBP", 2)
        val PKR = CurrencyCode("PKR", 2)
        val INR = CurrencyCode("INR", 2)
        val SAR = CurrencyCode("SAR", 2)
        val AED = CurrencyCode("AED", 2)
        val EGP = CurrencyCode("EGP", 2)
        val MYR = CurrencyCode("MYR", 2)
        val IDR = CurrencyCode("IDR", 2)
        val TRY = CurrencyCode("TRY", 2)
        val BDT = CurrencyCode("BDT", 2)
        val NGN = CurrencyCode("NGN", 2)
        val ZAR = CurrencyCode("ZAR", 2)
        val CAD = CurrencyCode("CAD", 2)
        val AUD = CurrencyCode("AUD", 2)

        /** Three-decimal currencies — the reason [defaultFractionDigits] is not assumed to be 2. */
        val KWD = CurrencyCode("KWD", 3)
        val BHD = CurrencyCode("BHD", 3)
        val OMR = CurrencyCode("OMR", 3)
        val JOD = CurrencyCode("JOD", 3)
        val TND = CurrencyCode("TND", 3)

        /** Zero-decimal currencies. */
        val JPY = CurrencyCode("JPY", 0)

        val SUPPORTED: List<CurrencyCode> = listOf(
            USD, EUR, GBP, PKR, INR, SAR, AED, EGP, MYR, IDR, TRY, BDT, NGN, ZAR, CAD, AUD,
            KWD, BHD, OMR, JOD, TND, JPY,
        )

        fun fromCode(code: String): CurrencyCode =
            SUPPORTED.firstOrNull { it.code == code }
                ?: throw IllegalArgumentException("Unsupported currency code '$code'")
    }
}

internal data class CurrencySymbol(val text: String, val prefix: Boolean)

internal fun CurrencyCode.displaySymbol(): CurrencySymbol = when (code) {
    "USD" -> CurrencySymbol("$", prefix = true)
    "EUR" -> CurrencySymbol("€", prefix = true)
    "GBP" -> CurrencySymbol("£", prefix = true)
    "JPY" -> CurrencySymbol("¥", prefix = true)
    "INR" -> CurrencySymbol("₹", prefix = true)
    "CAD" -> CurrencySymbol("CA$", prefix = true)
    "AUD" -> CurrencySymbol("A$", prefix = true)
    "PKR" -> CurrencySymbol("Rs", prefix = false)
    else -> CurrencySymbol(code, prefix = false)
}

internal fun groupThousands(value: Long): String {
    val raw = value.toString()
    val grouped = StringBuilder()
    var digits = 0
    for (i in raw.lastIndex downTo 0) {
        if (digits > 0 && digits % 3 == 0) grouped.append(',')
        grouped.append(raw[i])
        digits++
    }
    return grouped.reverse().toString()
}

/**
 * A monetary amount held as an exact integer count of minor units (cents, fils, ...).
 *
 * There is deliberately no `Double`/`Float` constructor and no arithmetic that could introduce
 * a rounding error. Division happens only inside [MoneyAllocator], which is required to conserve
 * every minor unit.
 */
data class Money(
    val minorUnits: Long,
    val currency: CurrencyCode,
) : Comparable<Money> {

    init {
        require(minorUnits >= 0) { "Money must not be negative, was $minorUnits ${currency.code}" }
    }

    val isZero: Boolean get() = minorUnits == 0L

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.addExact(minorUnits, other.minorUnits), currency)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.subtractExact(minorUnits, other.minorUnits), currency)
    }

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return minorUnits.compareTo(other.minorUnits)
    }

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) {
            "Currency mismatch: ${currency.code} vs ${other.currency.code}"
        }
    }

    /** Plain, locale-independent rendering such as `1234.50`. Locale formatting belongs in the UI. */
    fun toPlainString(): String {
        val digits = currency.defaultFractionDigits
        if (digits == 0) return minorUnits.toString()
        val major = minorUnits / currency.minorUnitsPerMajor
        val minor = minorUnits % currency.minorUnitsPerMajor
        return "$major.${minor.toString().padStart(digits, '0')}"
    }

    /**
     * Grouped display such as `$35,000.00` or `Rs 1,250.50`.
     *
     * Built from integer minor units so a large estate is never rounded by floating point.
     * Western digits and a comma grouping separator stay LTR for every language.
     */
    fun toDisplayString(): String {
        val digits = currency.defaultFractionDigits
        val major = minorUnits / currency.minorUnitsPerMajor
        val minor = minorUnits % currency.minorUnitsPerMajor
        val grouped = groupThousands(major)
        val number = if (digits == 0) grouped else "$grouped.${minor.toString().padStart(digits, '0')}"
        val symbol = currency.displaySymbol()
        return if (symbol.prefix) "${symbol.text}$number" else "$number ${symbol.text}"
    }

    override fun toString(): String = "${toPlainString()} ${currency.code}"

    companion object {
        fun zero(currency: CurrencyCode) = Money(0L, currency)

        fun ofMinorUnits(minorUnits: Long, currency: CurrencyCode) = Money(minorUnits, currency)

        /**
         * Parses user input such as `"1,250.75"` into exact minor units without going through a
         * Double. Rejects more decimal places than the currency supports rather than silently
         * rounding a user's estate.
         */
        fun parse(input: String, currency: CurrencyCode): Money {
            val cleaned = input.trim().replace(",", "").replace("٫", ".").replace("٬", "")
            require(cleaned.isNotEmpty()) { "Empty amount" }
            require(cleaned.matches(Regex("^\\d+(\\.\\d+)?$"))) { "Invalid amount '$input'" }

            val parts = cleaned.split(".")
            val majorPart = parts[0]
            val minorPart = if (parts.size > 1) parts[1] else ""
            require(minorPart.length <= currency.defaultFractionDigits) {
                "${currency.code} supports at most ${currency.defaultFractionDigits} decimal places"
            }
            val paddedMinor = minorPart.padEnd(currency.defaultFractionDigits, '0')

            val major = BigInteger(majorPart)
            val total = major
                .multiply(BigInteger.valueOf(currency.minorUnitsPerMajor))
                .add(if (paddedMinor.isEmpty()) BigInteger.ZERO else BigInteger(paddedMinor))

            require(total.bitLength() < 63) { "Amount too large to represent exactly" }
            return Money(total.toLong(), currency)
        }
    }
}

/** A single party's exact fractional claim on the estate, with a stable identity for tie-breaking. */
data class ShareClaim(
    val key: String,
    val share: Fraction,
    /** Deterministic ordering used to break remainder ties; lower wins the extra minor unit. */
    val tieBreakRank: Int,
)

/** One party's resolved monetary entitlement. */
data class MoneyShare(
    val key: String,
    val share: Fraction,
    val amount: Money,
    /** Minor units added by remainder distribution beyond the exact floor. Audit-visible. */
    val remainderUnitsAdded: Long,
)

data class MonetaryAllocation(
    val estate: Money,
    val shares: List<MoneyShare>,
) {
    val allocatedMinorUnits: Long get() = shares.sumOf { it.amount.minorUnits }
    val isConserving: Boolean get() = allocatedMinorUnits == estate.minorUnits
}

interface MoneyAllocator {
    fun allocate(estate: Money, claims: List<ShareClaim>): MonetaryAllocation
}

/**
 * Largest-remainder (Hamilton) allocation.
 *
 * Each claim first receives `floor(estate * share)` minor units. The undistributed remainder — at
 * most `claims.size - 1` minor units — is then handed out one unit at a time to the claims with the
 * largest fractional remainder. Ties are broken by [ShareClaim.tieBreakRank], then by key, so the
 * result is fully deterministic and independent of input ordering.
 *
 * Why not "round each share and hope": rounding independently can allocate more or less than the
 * estate. Largest-remainder guarantees `sum(allocated) == estate` exactly, which is asserted as a
 * property test on every case in the golden corpus.
 */
class LargestRemainderMoneyAllocator : MoneyAllocator {

    override fun allocate(estate: Money, claims: List<ShareClaim>): MonetaryAllocation {
        if (claims.isEmpty()) return MonetaryAllocation(estate, emptyList())

        val total = Fraction.sum(claims.map { it.share })
        require(total <= Fraction.ONE) { "Claims sum to $total which exceeds the estate" }
        require(claims.none { it.share.isNegative }) { "Negative share in claims" }
        require(claims.map { it.key }.toSet().size == claims.size) { "Duplicate claim keys" }

        val estateUnits = BigInteger.valueOf(estate.minorUnits)

        data class Working(
            val claim: ShareClaim,
            val floorUnits: BigInteger,
            val remainderNumerator: BigInteger,
            val remainderDenominator: BigInteger,
        )

        val working = claims.map { claim ->
            val exactNumerator = estateUnits * claim.share.numerator
            val denominator = claim.share.denominator
            val floorUnits = exactNumerator / denominator
            Working(claim, floorUnits, exactNumerator - floorUnits * denominator, denominator)
        }

        val distributed = working.fold(BigInteger.ZERO) { acc, w -> acc + w.floorUnits }
        val exactTotal = estateUnits * total.numerator / total.denominator
        var leftover = exactTotal - distributed

        // Rank by remainder descending, comparing r1/d1 vs r2/d2 exactly via cross-multiplication.
        val ranked = working.sortedWith(
            compareByDescending<Working> { it.remainderNumerator * BigInteger.ONE }
                .let { _ ->
                    Comparator { a: Working, b: Working ->
                        val cmp = (b.remainderNumerator * a.remainderDenominator)
                            .compareTo(a.remainderNumerator * b.remainderDenominator)
                        if (cmp != 0) cmp
                        else {
                            val rank = a.claim.tieBreakRank.compareTo(b.claim.tieBreakRank)
                            if (rank != 0) rank else a.claim.key.compareTo(b.claim.key)
                        }
                    }
                },
        )

        val bonus = HashMap<String, Long>()
        var index = 0
        while (leftover > BigInteger.ZERO && index < ranked.size) {
            bonus[ranked[index].claim.key] = 1L
            leftover -= BigInteger.ONE
            index++
        }

        val shares = working.map { w ->
            val extra = bonus[w.claim.key] ?: 0L
            val units = w.floorUnits.toLong() + extra
            MoneyShare(
                key = w.claim.key,
                share = w.claim.share,
                amount = Money(units, estate.currency),
                remainderUnitsAdded = extra,
            )
        }

        return MonetaryAllocation(estate, shares)
    }
}
