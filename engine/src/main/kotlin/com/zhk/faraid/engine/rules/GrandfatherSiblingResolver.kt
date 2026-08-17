package com.zhk.faraid.engine.rules

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.CaseFacts
import com.zhk.faraid.core.model.DisputedIssue
import com.zhk.faraid.core.model.DisputedIssueCode
import com.zhk.faraid.core.model.GrandfatherSiblingPolicy
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.RuleCode

/** One heir's share produced by the grandfather-with-siblings calculation. */
data class JaddShare(
    val heir: HeirType,
    val share: Fraction,
    val ruleCode: RuleCode,
    val explanation: String,
)

sealed interface JaddOutcome {
    /** Shares that replace the ordinary fixed and residuary treatment for these heirs. */
    data class Resolved(val shares: List<JaddShare>, val consumesEntireRemainder: Boolean) : JaddOutcome

    /** Fully overrides the whole case — used by al-Akdariyyah, which rewrites every share. */
    data class OverridesWholeCase(val shares: List<JaddShare>) : JaddOutcome

    data class Unsupported(val issue: DisputedIssue) : JaddOutcome
}

/**
 * Al-Jadd maʿa al-Ikhwah — the paternal grandfather competing with siblings.
 *
 * This is the deepest disagreement between the schools and the one the chart calls out in red.
 * Abu Hanifa treats the grandfather as a complete substitute for the father, so he excludes the
 * siblings outright; that path never reaches this class, because [BlockingResolver] has already
 * excluded them. The other three schools let him share, and this class implements that.
 *
 * Under the sharing view the grandfather takes whichever of three options leaves him best off:
 *
 *  1. **Muqāsamah** — divide the remainder with the siblings as though he were one more brother,
 *     counting each brother as two and each sister as one.
 *  2. **One third of the remainder** left after the prescribed shares.
 *  3. **One sixth of the whole estate**, which acts as a floor he never drops below.
 *
 * Taking the maximum of the three reproduces the classical answers, including the way the one-third
 * option naturally caps the sisters at their two-thirds ceiling once there are five or more of them.
 */
class GrandfatherSiblingResolver {

    fun isActive(facts: CaseFacts, blocking: BlockingOutcome): Boolean {
        if (facts.policy.grandfatherWithSiblings != GrandfatherSiblingPolicy.GRANDFATHER_SHARES_WITH_SIBLINGS) return false
        if (!blocking.isEligible(HeirType.PATERNAL_GRANDFATHER)) return false
        return SIBLING_TYPES.any { blocking.isEligible(it) }
    }

    /**
     * @param remainder what is left of the estate after every prescribed share other than the
     *   grandfather's and the siblings'.
     */
    fun resolve(facts: CaseFacts, blocking: BlockingOutcome, remainder: Fraction): JaddOutcome {
        // Configurations this version deliberately refuses rather than guesses.
        //
        // Note these look at who *survives*, not at who survived exclusion. Under al-muʿāddah the
        // paternal siblings are counted against the grandfather in the division even though the full
        // brother then takes their portion, so a paternal brother changes the grandfather's share
        // despite being excluded. Treating him as simply absent would produce a confident wrong
        // answer: for a grandfather with one full and one paternal brother, ignoring muʿāddah gives
        // the grandfather one half where counting him gives one third.
        val hasFull = facts.fullBrotherCount > 0 || facts.fullSisterCount > 0
        val hasPaternal = facts.paternalBrotherCount > 0 || facts.paternalSisterCount > 0
        if (hasFull && hasPaternal) {
            return JaddOutcome.Unsupported(
                DisputedIssue(
                    DisputedIssueCode.GRANDFATHER_WITH_MIXED_SIBLINGS,
                    DisputedIssueCode.GRANDFATHER_WITH_MIXED_SIBLINGS.guidance,
                    listOf(HeirType.PATERNAL_GRANDFATHER, HeirType.FULL_BROTHER, HeirType.PATERNAL_BROTHER),
                ),
            )
        }
        if (facts.hasInheritingDescendant) {
            return JaddOutcome.Unsupported(
                DisputedIssue(
                    DisputedIssueCode.GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT,
                    DisputedIssueCode.GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT.guidance,
                    listOf(HeirType.PATERNAL_GRANDFATHER),
                ),
            )
        }

        akdariyya(facts, blocking)?.let { return it }

        val brotherType = if (hasFull) HeirType.FULL_BROTHER else HeirType.PATERNAL_BROTHER
        val sisterType = if (hasFull) HeirType.FULL_SISTER else HeirType.PATERNAL_SISTER
        val brothers = blocking.countOf(brotherType)
        val sisters = blocking.countOf(sisterType)
        val siblingWeight = brothers * 2 + sisters

        val muqasama = remainder * Fraction.of(2, (2 + siblingWeight).toLong())
        val thirdOfRemainder = remainder * Fraction.ONE_THIRD
        val sixthOfEstate = Fraction.ONE_SIXTH

        val best = listOf(
            Triple(muqasama, RuleCode.GRANDFATHER_MUQASAMA, "dividing with the siblings as though he were a brother"),
            Triple(thirdOfRemainder, RuleCode.GRANDFATHER_THIRD_WITH_SIBLINGS, "taking one third of the remainder"),
            Triple(sixthOfEstate, RuleCode.GRANDFATHER_SIXTH_WITH_SIBLINGS, "taking one sixth of the whole estate"),
        ).maxWithOrNull(compareBy { it.first })!!

        val grandfatherShare = best.first
        val siblingsPool = (remainder - grandfatherShare).let { if (it.isNegative) Fraction.ZERO else it }

        val shares = mutableListOf(
            JaddShare(
                HeirType.PATERNAL_GRANDFATHER, grandfatherShare, best.second,
                "The paternal grandfather is compared against the siblings on three options: " +
                    "muqāsamah would give him $muqasama, one third of the remainder $thirdOfRemainder, " +
                    "and one sixth of the estate $sixthOfEstate. He takes the most favourable, " +
                    "$grandfatherShare, by ${best.third}.",
            ),
        )

        if (siblingWeight > 0 && siblingsPool.isPositive) {
            val perWeight = siblingsPool / siblingWeight
            if (brothers > 0) {
                shares += JaddShare(
                    brotherType, perWeight * (brothers * 2), RuleCode.SIBLINGS_RESIDUE_WITH_GRANDFATHER,
                    "The siblings divide the $siblingsPool left after the grandfather's option, each " +
                        "brother counting as two shares and each sister as one.",
                )
            }
            if (sisters > 0) {
                shares += JaddShare(
                    sisterType, perWeight * sisters, RuleCode.SIBLINGS_RESIDUE_WITH_GRANDFATHER,
                    "The siblings divide the $siblingsPool left after the grandfather's option, each " +
                        "brother counting as two shares and each sister as one.",
                )
            }
        }

        return JaddOutcome.Resolved(shares, consumesEntireRemainder = siblingsPool.isPositive || grandfatherShare >= remainder)
    }

    /**
     * Al-Akdariyyah — husband, mother, paternal grandfather and one sister, and nothing else.
     *
     * Handled apart from the general rule because the sister is uniquely given her prescribed one
     * half here rather than being treated as a residuary. The prescribed shares then total three
     * halves, the base of six is raised to nine by ʿawl, and finally the grandfather and sister pool
     * their two portions and split them two to one — reaching the classical base of twenty-seven:
     * husband 9, mother 6, grandfather 8, sister 4.
     */
    private fun akdariyya(facts: CaseFacts, blocking: BlockingOutcome): JaddOutcome? {
        if (!facts.hasHusband || !facts.hasMother) return null
        val sisterType = when {
            blocking.countOf(HeirType.FULL_SISTER) == 1 -> HeirType.FULL_SISTER
            blocking.countOf(HeirType.PATERNAL_SISTER) == 1 -> HeirType.PATERNAL_SISTER
            else -> return null
        }
        val expected = setOf(HeirType.HUSBAND, HeirType.MOTHER, HeirType.PATERNAL_GRANDFATHER, sisterType)
        if (blocking.eligible.keys != expected) return null
        if (blocking.eligible.values.any { it != 1 }) return null

        return JaddOutcome.OverridesWholeCase(
            listOf(
                JaddShare(
                    HeirType.HUSBAND, Fraction.of(9, 27), RuleCode.AKDARIYYA_APPLIED,
                    "Al-Akdariyyah. The husband's one half is preserved through the adjustment and " +
                        "becomes nine parts of twenty-seven.",
                ),
                JaddShare(
                    HeirType.MOTHER, Fraction.of(6, 27), RuleCode.AKDARIYYA_APPLIED,
                    "Al-Akdariyyah. The mother's one third becomes six parts of twenty-seven.",
                ),
                JaddShare(
                    HeirType.PATERNAL_GRANDFATHER, Fraction.of(8, 27), RuleCode.AKDARIYYA_APPLIED,
                    "Al-Akdariyyah. The sister is first given her prescribed one half, the base of six " +
                        "is raised to nine, and the grandfather and sister then pool their four ninths " +
                        "and divide it two to one. The grandfather takes eight parts of twenty-seven.",
                ),
                JaddShare(
                    sisterType, Fraction.of(4, 27), RuleCode.AKDARIYYA_APPLIED,
                    "Al-Akdariyyah. After pooling with the grandfather and dividing two to one, the " +
                        "sister takes four parts of twenty-seven.",
                ),
            ),
        )
    }

    private companion object {
        val SIBLING_TYPES = listOf(
            HeirType.FULL_BROTHER, HeirType.FULL_SISTER,
            HeirType.PATERNAL_BROTHER, HeirType.PATERNAL_SISTER,
        )
    }
}
