package com.zhk.faraid.engine

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.RuleSetPolicy
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.fixtures.Expectation
import com.zhk.faraid.fixtures.GoldenCase
import com.zhk.faraid.fixtures.GoldenCorpus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Runs every case in the scholar-review corpus against every school it applies to.
 *
 * Failures are collected and reported together rather than stopping at the first one, because when
 * a rule changes it is far more useful to see the twelve cases it moved than the first of them.
 */
class GoldenCorpusTest {

    private val calculator = DefaultInheritanceCalculator()

    @Test
    @DisplayName("every golden case produces exactly the reviewed distribution")
    fun goldenCorpus() {
        val failures = mutableListOf<String>()
        var assertionsRun = 0

        GoldenCorpus.cases.forEach { golden ->
            golden.madhhabs.forEach { madhhab ->
                assertionsRun++
                runCatching { check(golden, madhhab) }
                    .onFailure { failures += "${golden.id} [${madhhab.displayName}] — ${it.message}" }
            }
        }

        if (failures.isNotEmpty()) {
            fail<Unit>(
                "${failures.size} of $assertionsRun golden assertions failed:\n" +
                    failures.joinToString("\n") { "  • $it" },
            )
        }
        assertTrue(assertionsRun >= 60, "expected a substantial corpus, ran only $assertionsRun assertions")
    }

    private fun check(golden: GoldenCase, madhhab: Madhhab) {
        val case = golden.toCase(madhhab)
        val result = calculator.calculate(case)

        when (val expected = golden.expectation) {
            is Expectation.ScholarReview -> {
                val review = result as? CalculationResult.RequiresScholarReview
                    ?: error("expected RequiresScholarReview but got ${result::class.simpleName}")
                assertEquals(
                    expected.code, review.issues.first().code,
                    "wrong disputed-issue code",
                )
            }

            is Expectation.Shares -> {
                val completed = result as? CalculationResult.Completed
                    ?: error("expected Completed but got $result")

                // Every expected heir receives exactly the reviewed fraction.
                expected.shares.forEach { (heir, share) ->
                    val actual = completed.allocations.firstOrNull { it.heir == heir }?.finalShare
                        ?: error("$heir received no allocation at all")
                    assertEquals(share, actual, "$heir expected $share but received $actual")
                }

                // Nobody outside the reviewed list receives anything.
                completed.allocations.filter { it.finalShare.isPositive }.forEach {
                    if (it.heir !in expected.shares) {
                        error("${it.heir} unexpectedly received ${it.finalShare}")
                    }
                }

                assertEquals(
                    expected.blocked, completed.blocked.map { it.heir }.toSet(),
                    "the set of excluded relatives differs",
                )
                assertEquals(expected.settlement, completed.settlement.kind, "wrong settlement kind")
                assertEquals(expected.treasury, completed.settlement.treasuryShare, "wrong treasury share")

                // Universal invariants, re-asserted on every single case.
                assertEquals(Fraction.ONE, completed.totalShare, "shares do not sum to one")
                assertEquals(
                    case.netEstate.minorUnits, completed.totalAllocatedMinorUnits,
                    "money allocated does not equal the estate",
                )
                completed.blocked.forEach { blockedHeir ->
                    val allocated = completed.allocations.firstOrNull { it.heir == blockedHeir.heir }
                    assertTrue(
                        allocated == null || allocated.finalShare.isZero,
                        "${blockedHeir.heir} was excluded but still received something",
                    )
                }
            }
        }
    }

    @Test
    @DisplayName("every case in the corpus has a unique identifier")
    fun uniqueIds() {
        val ids = GoldenCorpus.cases.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "duplicate golden case ids: ${ids.groupBy { it }.filterValues { it.size > 1 }.keys}")
    }

    @Test
    @DisplayName("the corpus covers all four schools and every settlement kind")
    fun coverage() {
        val schools = GoldenCorpus.cases.flatMap { it.madhhabs }.toSet()
        assertEquals(Madhhab.entries.toSet(), schools, "not every school appears in the corpus")

        val settlements = GoldenCorpus.cases
            .mapNotNull { (it.expectation as? Expectation.Shares)?.settlement }
            .toSet()
        assertEquals(
            com.zhk.faraid.core.model.SettlementKind.entries.toSet(), settlements,
            "not every settlement kind is exercised",
        )
    }
}

internal fun GoldenCase.toCase(madhhab: Madhhab): InheritanceCase = InheritanceCase(
    deceasedSex = deceasedSex,
    netEstate = Money(estateMinorUnits, CurrencyCode.USD),
    heirs = heirs,
    ruleSet = RuleSetPolicy.forMadhhab(madhhab),
)
