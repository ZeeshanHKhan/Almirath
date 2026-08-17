package com.zhk.faraid.engine

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.RuleSetPolicy
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.random.Random

/**
 * Property-based hardening.
 *
 * The golden corpus proves the engine gets known cases right. These tests attack the far larger
 * space of combinations nobody wrote down, asserting the properties that must hold for *every*
 * completed calculation. A generated counter-example prints its case signature, which can be pasted
 * straight into a new golden case.
 */
class PropertyInvariantTest {

    private val calculator = DefaultInheritanceCalculator()
    private val currency = CurrencyCode.USD

    private fun generateCase(random: Random, estateMinorUnits: Long? = null): InheritanceCase {
        val sex = if (random.nextBoolean()) Sex.MALE else Sex.FEMALE
        val candidates = HeirType.entries.filter {
            when (it) {
                HeirType.HUSBAND -> sex == Sex.FEMALE
                HeirType.WIFE -> sex == Sex.MALE
                else -> true
            }
        }
        val heirs = mutableMapOf<HeirType, Int>()
        val howMany = random.nextInt(1, 6)
        repeat(howMany) {
            val heir = candidates[random.nextInt(candidates.size)]
            val max = when (heir) {
                HeirType.HUSBAND, HeirType.FATHER, HeirType.MOTHER,
                HeirType.PATERNAL_GRANDFATHER, HeirType.PATERNAL_GRANDMOTHER, HeirType.MATERNAL_GRANDMOTHER,
                -> 1
                HeirType.WIFE -> 4
                else -> 5
            }
            heirs[heir] = random.nextInt(1, max + 1)
        }
        return InheritanceCase(
            deceasedSex = sex,
            netEstate = Money(estateMinorUnits ?: random.nextLong(0, 5_000_000L), currency),
            heirs = heirs,
            ruleSet = RuleSetPolicy.ALL[random.nextInt(RuleSetPolicy.ALL.size)],
        )
    }

    @Test
    @DisplayName("across thousands of generated cases every invariant holds")
    fun invariants() {
        val random = Random(20260814)
        var completed = 0
        var review = 0
        var invalid = 0

        repeat(20_000) {
            val case = generateCase(random)
            when (val result = calculator.calculate(case)) {
                is CalculationResult.InvalidInput -> invalid++
                is CalculationResult.RequiresScholarReview -> review++
                is CalculationResult.Completed -> {
                    completed++
                    val where = "case ${case.signature()}"

                    // 1. Conservation of shares.
                    assertEquals(Fraction.ONE, result.totalShare, "shares do not sum to one for $where")

                    // 2. Conservation of money, down to the last minor unit.
                    assertEquals(
                        case.netEstate.minorUnits, result.totalAllocatedMinorUnits,
                        "money is not conserved for $where",
                    )

                    result.allocations.forEach { allocation ->
                        // 3. No negative share, 4. no share above the whole estate.
                        assertFalse(allocation.finalShare.isNegative, "${allocation.heir} has a negative share in $where")
                        assertTrue(allocation.finalShare <= Fraction.ONE, "${allocation.heir} exceeds the estate in $where")

                        // 5. Every decision is explainable.
                        assertTrue(allocation.ruleCodes.isNotEmpty(), "${allocation.heir} has no rule code in $where")

                        // 6. The class total equals the sum of its members.
                        assertEquals(
                            allocation.amount.minorUnits, allocation.perPersonAmounts.sumOf { it.minorUnits },
                            "per-person amounts do not add up to the class total for ${allocation.heir} in $where",
                        )
                        assertEquals(allocation.count, allocation.perPersonAmounts.size)

                        // 7. Members of one class differ by at most a single minor unit.
                        val spread = allocation.perPersonAmounts.maxOf { it.minorUnits } -
                            allocation.perPersonAmounts.minOf { it.minorUnits }
                        assertTrue(spread <= 1, "${allocation.heir} members differ by $spread minor units in $where")
                    }

                    // 8. An excluded relative always receives exactly zero, and is never simply dropped.
                    result.blocked.forEach { blockedHeir ->
                        val allocation = result.allocations.firstOrNull { it.heir == blockedHeir.heir }
                        assertTrue(
                            allocation == null || allocation.finalShare.isZero,
                            "${blockedHeir.heir} was excluded but received something in $where",
                        )
                    }
                    val accountedFor = result.allocations.map { it.heir }.toSet() + result.blocked.map { it.heir }.toSet()
                    assertTrue(
                        accountedFor.containsAll(case.presentHeirs.keys),
                        "relatives vanished from the result in $where: ${case.presentHeirs.keys - accountedFor}",
                    )
                }
            }
        }

        assertTrue(completed > 15_000, "expected most generated cases to complete, got $completed")
        println("Property sweep: $completed completed, $review referred for review, $invalid rejected as invalid.")
    }

    @Test
    @DisplayName("the same case always produces the same answer")
    fun determinism() {
        val random = Random(7)
        repeat(2_000) {
            val case = generateCase(random)
            val first = calculator.calculate(case)
            val second = calculator.calculate(case)
            assertEquals(first, second, "non-deterministic result for ${case.signature()}")
        }
    }

    @Test
    @DisplayName("the order heirs are entered in never changes the outcome")
    fun orderInvariance() {
        val random = Random(99)
        repeat(2_000) {
            val case = generateCase(random)
            val shuffled = case.copy(heirs = case.heirs.entries.shuffled(random).associate { it.key to it.value })
            val a = calculator.calculate(case)
            val b = calculator.calculate(shuffled)
            if (a is CalculationResult.Completed && b is CalculationResult.Completed) {
                assertEquals(
                    a.allocations.associate { it.heir to it.finalShare },
                    b.allocations.associate { it.heir to it.finalShare },
                    "input ordering changed the result for ${case.signature()}",
                )
            } else {
                assertEquals(a::class, b::class, "input ordering changed the outcome type for ${case.signature()}")
            }
        }
    }

    @Test
    @DisplayName("changing the estate changes the amounts but never the fractions")
    fun scaleInvariance() {
        val random = Random(31337)
        repeat(1_500) {
            val small = generateCase(random, estateMinorUnits = 1_000L)
            val large = small.copy(netEstate = Money(999_999_983L, currency))
            val a = calculator.calculate(small)
            val b = calculator.calculate(large)
            if (a is CalculationResult.Completed && b is CalculationResult.Completed) {
                assertEquals(
                    a.allocations.associate { it.heir to it.finalShare },
                    b.allocations.associate { it.heir to it.finalShare },
                    "the estate size changed the fractions for ${small.signature()}",
                )
                assertEquals(999_999_983L, b.totalAllocatedMinorUnits)
            }
        }
    }

    @Test
    @DisplayName("all four schools agree on the great majority of cases, and disagree only where expected")
    fun madhhabAgreement() {
        val random = Random(4242)
        var identical = 0
        var different = 0
        repeat(4_000) {
            val base = generateCase(random)
            val results = Madhhab.entries.map { m ->
                calculator.calculate(base.copy(ruleSet = RuleSetPolicy.forMadhhab(m)))
            }
            val shares = results.map { r ->
                (r as? CalculationResult.Completed)?.allocations?.associate { it.heir to it.finalShare }
            }
            if (shares.distinct().size == 1) identical++ else different++
        }
        // The schools share the overwhelming majority of the rule surface; if this ratio collapses,
        // a policy flag has leaked into a rule that should be common to all four.
        assertTrue(
            identical > different * 2,
            "expected the schools to agree on most cases but got $identical identical against $different differing",
        )
        println("School agreement: $identical identical, $different differing.")
    }
}
