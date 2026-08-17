package com.zhk.faraid.engine

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.RuleSetPolicy
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Each exclusion rule gets three tests: one case where it must fire, one where a key condition stops
 * it, and where relevant one where a stronger rule wins instead. That triple is what catches a
 * condition written with the wrong boolean operator, which a single positive test never would.
 */
class BlockingAndValidationTest {

    private val calculator = DefaultInheritanceCalculator()

    private fun case(
        sex: Sex = Sex.MALE,
        madhhab: Madhhab = Madhhab.HANAFI,
        estate: Long = 120_000L,
        vararg heirs: Pair<HeirType, Int>,
    ) = InheritanceCase(sex, Money(estate, CurrencyCode.USD), heirs.toMap(), RuleSetPolicy.forMadhhab(madhhab))

    private fun completed(case: InheritanceCase): CalculationResult.Completed =
        calculator.calculate(case) as CalculationResult.Completed

    private fun CalculationResult.Completed.blockOf(heir: HeirType) =
        blocked.firstOrNull { it.heir == heir }

    /** JUnit's assertNotNull returns void, so smart-casting needs an explicit helper. */
    private fun CalculationResult.Completed.requireBlock(heir: HeirType) =
        blocked.firstOrNull { it.heir == heir } ?: throw AssertionError("$heir was not excluded")

    private fun CalculationResult.Completed.shareOf(heir: HeirType): Fraction =
        allocations.firstOrNull { it.heir == heir }?.finalShare ?: Fraction.ZERO

    // ------------------------------------------------------------------ son excludes grandchildren

    @Test
    @DisplayName("a son excludes the son's son — fires")
    fun sonBlocksGrandson() {
        val result = completed(case(heirs = arrayOf(HeirType.SON to 1, HeirType.SONS_SON to 1)))
        val block = result.requireBlock(HeirType.SONS_SON)
        assertEquals(HeirType.SON, block.blockedBy)
        assertEquals(RuleCode.BLOCK_SONS_SON_BY_SON, block.ruleCode)
        assertEquals(Fraction.ZERO, result.shareOf(HeirType.SONS_SON))
    }

    @Test
    @DisplayName("a son excludes the son's son — does not fire without a son")
    fun grandsonInheritsWithoutSon() {
        val result = completed(case(heirs = arrayOf(HeirType.SONS_SON to 1)))
        assertTrue(result.blocked.isEmpty())
        assertEquals(Fraction.ONE, result.shareOf(HeirType.SONS_SON))
    }

    @Test
    @DisplayName("a daughter alone does not exclude the son's son")
    fun daughterDoesNotBlockGrandson() {
        val result = completed(case(heirs = arrayOf(HeirType.DAUGHTER to 1, HeirType.SONS_SON to 1)))
        assertTrue(result.blocked.isEmpty())
        assertEquals(Fraction.of(1, 2), result.shareOf(HeirType.DAUGHTER))
        assertEquals(Fraction.of(1, 2), result.shareOf(HeirType.SONS_SON))
    }

    // ------------------------------------------------------------------ maternal siblings

    @Test
    @DisplayName("any descendant excludes the maternal siblings, even a daughter")
    fun daughterBlocksMaternalSiblings() {
        val result = completed(case(heirs = arrayOf(HeirType.DAUGHTER to 1, HeirType.MATERNAL_BROTHER to 2, HeirType.FULL_BROTHER to 1)))
        val block = result.requireBlock(HeirType.MATERNAL_BROTHER)
        assertEquals(RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT, block.ruleCode)
    }

    @Test
    @DisplayName("the father excludes the maternal siblings")
    fun fatherBlocksMaternalSiblings() {
        val result = completed(case(heirs = arrayOf(HeirType.FATHER to 1, HeirType.MATERNAL_SISTER to 1)))
        val block = result.requireBlock(HeirType.MATERNAL_SISTER)
        assertEquals(RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT, block.ruleCode)
        assertEquals(Fraction.ONE, result.shareOf(HeirType.FATHER))
    }

    @Test
    @DisplayName("the mother does not exclude the maternal siblings, though she is reduced by them")
    fun motherDoesNotBlockMaternalSiblings() {
        val result = completed(case(heirs = arrayOf(HeirType.MOTHER to 1, HeirType.MATERNAL_SISTER to 2, HeirType.FULL_BROTHER to 1)))
        assertTrue(result.blocked.isEmpty())
        assertEquals(Fraction.of(1, 6), result.shareOf(HeirType.MOTHER))
        assertEquals(Fraction.of(1, 3), result.shareOf(HeirType.MATERNAL_SISTER))
    }

    // ------------------------------------------------------------------ mother's reduction

    @Test
    @DisplayName("one sibling leaves the mother at one third; two reduce her to one sixth")
    fun motherReductionThreshold() {
        val one = completed(case(heirs = arrayOf(HeirType.MOTHER to 1, HeirType.FULL_BROTHER to 1)))
        assertEquals(Fraction.of(1, 3), one.shareOf(HeirType.MOTHER))

        val two = completed(case(heirs = arrayOf(HeirType.MOTHER to 1, HeirType.FULL_BROTHER to 2)))
        assertEquals(Fraction.of(1, 6), two.shareOf(HeirType.MOTHER))
    }

    @Test
    @DisplayName("siblings reduce the mother even when they are themselves excluded by the father")
    fun excludedSiblingsStillReduceTheMother() {
        val result = completed(
            case(heirs = arrayOf(HeirType.MOTHER to 1, HeirType.FATHER to 1, HeirType.FULL_BROTHER to 2)),
        )
        result.requireBlock(HeirType.FULL_BROTHER)
        assertEquals(Fraction.of(1, 6), result.shareOf(HeirType.MOTHER))
        assertEquals(Fraction.of(5, 6), result.shareOf(HeirType.FATHER))
    }

    // ------------------------------------------------------------------ school divergence

    @Test
    @DisplayName("the father excludes his own mother in three schools but not the Hanbali")
    fun fatherAndPaternalGrandmother() {
        val heirs = arrayOf(HeirType.FATHER to 1, HeirType.PATERNAL_GRANDMOTHER to 1)
        listOf(Madhhab.HANAFI, Madhhab.MALIKI, Madhhab.SHAFII).forEach { m ->
            val result = completed(case(madhhab = m, heirs = heirs))
            assertTrue(result.blockOf(HeirType.PATERNAL_GRANDMOTHER) != null, "$m should exclude her")
        }
        val hanbali = completed(case(madhhab = Madhhab.HANBALI, heirs = heirs))
        assertTrue(hanbali.blocked.isEmpty(), "the Hanbali school should let her inherit")
        assertEquals(Fraction.of(1, 6), hanbali.shareOf(HeirType.PATERNAL_GRANDMOTHER))
    }

    @Test
    @DisplayName("the grandfather excludes siblings only under the Hanafi school")
    fun grandfatherAndSiblings() {
        val heirs = arrayOf(HeirType.PATERNAL_GRANDFATHER to 1, HeirType.FULL_BROTHER to 1)
        val hanafi = completed(case(madhhab = Madhhab.HANAFI, heirs = heirs))
        assertEquals(RuleCode.BLOCK_SIBLINGS_BY_GRANDFATHER, hanafi.requireBlock(HeirType.FULL_BROTHER).ruleCode)
        assertEquals(Fraction.ONE, hanafi.shareOf(HeirType.PATERNAL_GRANDFATHER))

        listOf(Madhhab.MALIKI, Madhhab.SHAFII, Madhhab.HANBALI).forEach { m ->
            val result = completed(case(madhhab = m, heirs = heirs))
            assertTrue(result.blocked.isEmpty(), "$m should let the brother share")
            assertEquals(Fraction.of(1, 2), result.shareOf(HeirType.PATERNAL_GRANDFATHER), "$m muqāsamah")
            assertEquals(Fraction.of(1, 2), result.shareOf(HeirType.FULL_BROTHER), "$m muqāsamah")
        }
    }

    // ------------------------------------------------------------------ agnatic chain

    @Test
    @DisplayName("a full brother excludes the paternal siblings, who otherwise inherit")
    fun fullBrotherBeatsPaternal() {
        val blocked = completed(case(heirs = arrayOf(HeirType.FULL_BROTHER to 1, HeirType.PATERNAL_BROTHER to 1)))
        assertEquals(RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER, blocked.requireBlock(HeirType.PATERNAL_BROTHER).ruleCode)

        val alone = completed(case(heirs = arrayOf(HeirType.PATERNAL_BROTHER to 1)))
        assertEquals(Fraction.ONE, alone.shareOf(HeirType.PATERNAL_BROTHER))
    }

    @Test
    @DisplayName("the nearest agnate takes everything and excludes the rest of the chain")
    fun nearestAgnateWins() {
        val result = completed(
            case(
                heirs = arrayOf(
                    HeirType.FULL_BROTHERS_SON to 1,
                    HeirType.FULL_PATERNAL_UNCLE to 1,
                    HeirType.PATERNAL_UNCLES_SON to 2,
                ),
            ),
        )
        assertEquals(Fraction.ONE, result.shareOf(HeirType.FULL_BROTHERS_SON))
        assertEquals(2, result.blocked.size)
        assertTrue(result.blocked.all { it.blockedBy == HeirType.FULL_BROTHERS_SON })
    }

    // ------------------------------------------------------------------ validation

    @Test
    @DisplayName("a husband surviving a male deceased is rejected")
    fun spouseSexMismatch() {
        val result = calculator.calculate(case(sex = Sex.MALE, heirs = arrayOf(HeirType.HUSBAND to 1)))
        val invalid = result as CalculationResult.InvalidInput
        assertTrue(invalid.errors.any { it.code == RuleCode.INVALID_SPOUSE_FOR_SEX })
    }

    @Test
    @DisplayName("a case with no relatives at all is rejected")
    fun noHeirs() {
        val result = calculator.calculate(case(heirs = arrayOf()))
        assertTrue((result as CalculationResult.InvalidInput).errors.any { it.code == RuleCode.NO_ELIGIBLE_HEIRS })
    }

    @Test
    @DisplayName("more than one mother, or more than four wives, is rejected")
    fun impossibleCounts() {
        val twoMothers = calculator.calculate(case(heirs = arrayOf(HeirType.MOTHER to 2)))
        assertTrue((twoMothers as CalculationResult.InvalidInput).errors.any { it.code == RuleCode.IMPOSSIBLE_ASCENDANT_COMBINATION })

        val fiveWives = calculator.calculate(case(heirs = arrayOf(HeirType.WIFE to 5)))
        assertTrue((fiveWives as CalculationResult.InvalidInput).errors.any { it.code == RuleCode.INVALID_HEIR_COUNT })
    }

    // ------------------------------------------------------------------ trace quality

    @Test
    @DisplayName("the trace names a rule for every exclusion and every allocation")
    fun traceIsComplete() {
        val result = completed(
            case(
                sex = Sex.FEMALE,
                heirs = arrayOf(
                    HeirType.HUSBAND to 1, HeirType.MOTHER to 1,
                    HeirType.FULL_SISTER to 2, HeirType.PATERNAL_SISTER to 1,
                ),
            ),
        )
        assertTrue(result.trace.steps.isNotEmpty())
        assertTrue(result.trace.ruleCodesFired.contains(RuleCode.AWL_APPLIED))
        result.blocked.forEach { blockedHeir ->
            assertTrue(
                result.trace.steps.any { it.heir == blockedHeir.heir && it.ruleCode == blockedHeir.ruleCode },
                "no trace step explains why ${blockedHeir.heir} was excluded",
            )
        }
        result.allocations.forEach { assertFalse(it.explanation.isBlank(), "${it.heir} has no explanation") }
    }

    @Test
    @DisplayName("a zero estate still produces correct fractions and no money")
    fun zeroEstate() {
        val result = completed(case(estate = 0L, heirs = arrayOf(HeirType.SON to 1, HeirType.DAUGHTER to 1)))
        assertEquals(Fraction.of(2, 3), result.shareOf(HeirType.SON))
        assertEquals(0L, result.totalAllocatedMinorUnits)
    }
}
