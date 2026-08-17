package com.zhk.faraid.engine.rules

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.CaseFacts
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.RuleCode

/** A prescribed share assigned to a class of heirs, before ʿawl or radd adjust it. */
data class PreliminaryShare(
    val heir: HeirType,
    val share: Fraction,
    val ruleCode: RuleCode,
    val explanation: String,
)

/**
 * Assigns the *furūḍ* — the fixed fractions named in Qur'an 4:11, 4:12 and 4:176 — to the heirs that
 * survived exclusion.
 *
 * Shares are assigned at class level ("the daughters take two thirds"), not per person. Splitting a
 * class share across its members happens once, at the end, so that a class of three daughters and a
 * class of one daughter go through identical arithmetic.
 *
 * The paternal grandfather is deliberately absent from this stage whenever he is competing with
 * siblings under a school that lets him share; his entitlement is then a joint fixed-and-residuary
 * calculation handled by [GrandfatherSiblingResolver].
 */
class FixedShareResolver {

    fun resolve(facts: CaseFacts, blocking: BlockingOutcome, jaddWaIkhwahActive: Boolean): List<PreliminaryShare> {
        val shares = mutableListOf<PreliminaryShare>()
        val hasDescendant = facts.hasInheritingDescendant

        // ---- Spouses ---------------------------------------------------------------------------
        var spouseShare = Fraction.ZERO
        if (blocking.isEligible(HeirType.HUSBAND)) {
            val share = if (hasDescendant) Fraction.ONE_QUARTER else Fraction.ONE_HALF
            spouseShare = share
            shares += PreliminaryShare(
                HeirType.HUSBAND, share,
                if (hasDescendant) RuleCode.HUSBAND_QUARTER_WITH_DESCENDANT else RuleCode.HUSBAND_HALF_NO_DESCENDANT,
                if (hasDescendant) {
                    "The deceased left an inheriting descendant, so the husband takes one quarter."
                } else {
                    "The deceased left no inheriting descendant, so the husband takes one half."
                },
            )
        }
        val wives = blocking.countOf(HeirType.WIFE)
        if (wives > 0) {
            val share = if (hasDescendant) Fraction.ONE_EIGHTH else Fraction.ONE_QUARTER
            spouseShare = share
            val plural = if (wives > 1) "The $wives wives share" else "The wife takes"
            shares += PreliminaryShare(
                HeirType.WIFE, share,
                if (hasDescendant) RuleCode.WIFE_EIGHTH_WITH_DESCENDANT else RuleCode.WIFE_QUARTER_NO_DESCENDANT,
                if (hasDescendant) {
                    "$plural one eighth, because the deceased left an inheriting descendant."
                } else {
                    "$plural one quarter, because the deceased left no inheriting descendant."
                },
            )
        }

        // ---- Mother ----------------------------------------------------------------------------
        if (blocking.isEligible(HeirType.MOTHER)) {
            when {
                facts.isUmariyyatain -> {
                    val remainder = Fraction.ONE - spouseShare
                    val share = remainder * Fraction.ONE_THIRD
                    shares += PreliminaryShare(
                        HeirType.MOTHER, share, RuleCode.MOTHER_THIRD_OF_REMAINDER,
                        "Only a spouse, the mother and the father survive. Taking a plain one third " +
                            "would leave the mother with more than the father, so under the ruling of " +
                            "ʿUmar she takes one third of the $remainder that remains after the " +
                            "spouse's share, which is $share.",
                    )
                }

                hasDescendant -> shares += PreliminaryShare(
                    HeirType.MOTHER, Fraction.ONE_SIXTH, RuleCode.MOTHER_SIXTH_WITH_DESCENDANT,
                    "The deceased left an inheriting descendant, so the mother takes one sixth.",
                )

                facts.siblingCountForMotherReduction >= 2 -> shares += PreliminaryShare(
                    HeirType.MOTHER, Fraction.ONE_SIXTH, RuleCode.MOTHER_SIXTH_WITH_SIBLINGS,
                    "${facts.siblingCountForMotherReduction} siblings of the deceased survive, which " +
                        "reduces the mother from one third to one sixth. Siblings count here even when " +
                        "they are themselves excluded from inheriting.",
                )

                else -> shares += PreliminaryShare(
                    HeirType.MOTHER, Fraction.ONE_THIRD, RuleCode.MOTHER_THIRD,
                    "No descendant and fewer than two siblings survive, so the mother takes one third.",
                )
            }
        }

        // ---- Grandmothers ----------------------------------------------------------------------
        val grandmothers = listOf(HeirType.PATERNAL_GRANDMOTHER, HeirType.MATERNAL_GRANDMOTHER)
            .filter { blocking.isEligible(it) }
        if (grandmothers.size == 1) {
            shares += PreliminaryShare(
                grandmothers.single(), Fraction.ONE_SIXTH, RuleCode.GRANDMOTHER_SIXTH,
                "A surviving grandmother takes one sixth.",
            )
        } else if (grandmothers.size == 2) {
            grandmothers.forEach {
                shares += PreliminaryShare(
                    it, Fraction.of(1, 12), RuleCode.GRANDMOTHERS_SHARE_SIXTH,
                    "Both grandmothers survive and share the single one sixth equally, one twelfth each.",
                )
            }
        }

        // ---- Father ----------------------------------------------------------------------------
        if (blocking.isEligible(HeirType.FATHER)) {
            when {
                facts.hasMaleDescendant -> shares += PreliminaryShare(
                    HeirType.FATHER, Fraction.ONE_SIXTH, RuleCode.FATHER_SIXTH_WITH_MALE_DESCENDANT,
                    "A male descendant survives and takes the residue, so the father's entitlement is " +
                        "his prescribed one sixth.",
                )

                facts.hasFemaleDescendant -> shares += PreliminaryShare(
                    HeirType.FATHER, Fraction.ONE_SIXTH, RuleCode.FATHER_SIXTH_PLUS_RESIDUE,
                    "Only female descendants survive, so the father takes his prescribed one sixth and " +
                        "also whatever remains after the other prescribed shares.",
                )
                // No descendant: the father is a pure residuary and takes no prescribed share.
            }
        }

        // ---- Paternal grandfather (when not competing with siblings) ---------------------------
        if (blocking.isEligible(HeirType.PATERNAL_GRANDFATHER) && !jaddWaIkhwahActive) {
            when {
                facts.hasMaleDescendant -> shares += PreliminaryShare(
                    HeirType.PATERNAL_GRANDFATHER, Fraction.ONE_SIXTH, RuleCode.GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT,
                    "The father has predeceased, so the paternal grandfather stands in his place and " +
                        "takes one sixth alongside the surviving male descendant.",
                )

                facts.hasFemaleDescendant -> shares += PreliminaryShare(
                    HeirType.PATERNAL_GRANDFATHER, Fraction.ONE_SIXTH, RuleCode.GRANDFATHER_SIXTH_PLUS_RESIDUE,
                    "The paternal grandfather takes one sixth and also whatever remains after the other " +
                        "prescribed shares, because only female descendants survive.",
                )
            }
        }

        // ---- Daughters -------------------------------------------------------------------------
        val daughters = blocking.countOf(HeirType.DAUGHTER)
        if (daughters > 0 && facts.sonCount == 0) {
            if (daughters == 1) {
                shares += PreliminaryShare(
                    HeirType.DAUGHTER, Fraction.ONE_HALF, RuleCode.DAUGHTER_HALF_SINGLE,
                    "One daughter survives with no son, so she takes one half.",
                )
            } else {
                shares += PreliminaryShare(
                    HeirType.DAUGHTER, Fraction.TWO_THIRDS, RuleCode.DAUGHTERS_TWO_THIRDS,
                    "$daughters daughters survive with no son, so they share two thirds.",
                )
            }
        }

        // ---- Son's daughters -------------------------------------------------------------------
        val sonsDaughters = blocking.countOf(HeirType.SONS_DAUGHTER)
        if (sonsDaughters > 0 && facts.sonsSonCount == 0) {
            when {
                daughters == 0 && facts.sonCount == 0 -> {
                    if (sonsDaughters == 1) {
                        shares += PreliminaryShare(
                            HeirType.SONS_DAUGHTER, Fraction.ONE_HALF, RuleCode.SONS_DAUGHTER_HALF_SINGLE,
                            "No child of the deceased survives, so the single son's daughter takes the " +
                                "daughter's one half.",
                        )
                    } else {
                        shares += PreliminaryShare(
                            HeirType.SONS_DAUGHTER, Fraction.TWO_THIRDS, RuleCode.SONS_DAUGHTERS_TWO_THIRDS,
                            "No child of the deceased survives, so the $sonsDaughters son's daughters " +
                                "share the two thirds.",
                        )
                    }
                }

                daughters == 1 -> shares += PreliminaryShare(
                    HeirType.SONS_DAUGHTER, Fraction.ONE_SIXTH, RuleCode.SONS_DAUGHTER_SIXTH_COMPLETION,
                    "One daughter takes one half. The son's daughters take one sixth, which completes " +
                        "the two thirds reserved for female descendants.",
                )
            }
        }

        // ---- Maternal siblings -------------------------------------------------------------------
        val maternalBrothers = blocking.countOf(HeirType.MATERNAL_BROTHER)
        val maternalSisters = blocking.countOf(HeirType.MATERNAL_SISTER)
        val maternalTotal = maternalBrothers + maternalSisters
        if (maternalTotal > 0) {
            val classShare = if (maternalTotal == 1) Fraction.ONE_SIXTH else Fraction.ONE_THIRD
            val code = if (maternalTotal == 1) RuleCode.MATERNAL_SIBLING_SIXTH else RuleCode.MATERNAL_SIBLINGS_THIRD
            val note = if (maternalTotal == 1) {
                "One maternal sibling survives and takes one sixth."
            } else {
                "$maternalTotal maternal siblings survive and share one third equally; unlike other " +
                    "heirs, brothers and sisters on the mother's side take the same amount."
            }
            // Split the class share strictly by head count, since males and females take equally here.
            listOf(HeirType.MATERNAL_BROTHER to maternalBrothers, HeirType.MATERNAL_SISTER to maternalSisters)
                .filter { it.second > 0 }
                .forEach { (type, n) ->
                    shares += PreliminaryShare(type, classShare * Fraction.of(n.toLong(), maternalTotal.toLong()), code, note)
                }
        }

        // ---- Full sisters ------------------------------------------------------------------------
        val fullSisters = blocking.countOf(HeirType.FULL_SISTER)
        // When the grandfather is competing with the siblings, the sisters are drawn into that
        // calculation as residuaries instead of taking a prescribed share.
        val takesFullSisterFard = fullSisters > 0 &&
            !jaddWaIkhwahActive &&
            blocking.countOf(HeirType.FULL_BROTHER) == 0 &&
            !blocking.fullSisterIsResiduaryWithDescendants
        if (takesFullSisterFard) {
            if (fullSisters == 1) {
                shares += PreliminaryShare(
                    HeirType.FULL_SISTER, Fraction.ONE_HALF, RuleCode.FULL_SISTER_HALF_SINGLE,
                    "One full sister survives in kalālah with no full brother, so she takes one half.",
                )
            } else {
                shares += PreliminaryShare(
                    HeirType.FULL_SISTER, Fraction.TWO_THIRDS, RuleCode.FULL_SISTERS_TWO_THIRDS,
                    "$fullSisters full sisters survive in kalālah with no full brother, so they share two thirds.",
                )
            }
        }

        // ---- Paternal sisters --------------------------------------------------------------------
        val paternalSisters = blocking.countOf(HeirType.PATERNAL_SISTER)
        if (paternalSisters > 0 &&
            !jaddWaIkhwahActive &&
            blocking.countOf(HeirType.PATERNAL_BROTHER) == 0 &&
            !blocking.paternalSisterIsResiduaryWithDescendants
        ) {
            when {
                takesFullSisterFard && fullSisters == 1 -> shares += PreliminaryShare(
                    HeirType.PATERNAL_SISTER, Fraction.ONE_SIXTH, RuleCode.PATERNAL_SISTER_SIXTH_COMPLETION,
                    "One full sister takes one half. The paternal sisters take one sixth, which completes " +
                        "the two thirds available to sisters.",
                )

                !takesFullSisterFard && fullSisters == 0 -> {
                    if (paternalSisters == 1) {
                        shares += PreliminaryShare(
                            HeirType.PATERNAL_SISTER, Fraction.ONE_HALF, RuleCode.PATERNAL_SISTER_HALF_SINGLE,
                            "No full sibling survives, so the single paternal sister takes one half.",
                        )
                    } else {
                        shares += PreliminaryShare(
                            HeirType.PATERNAL_SISTER, Fraction.TWO_THIRDS, RuleCode.PATERNAL_SISTERS_TWO_THIRDS,
                            "No full sibling survives, so the $paternalSisters paternal sisters share two thirds.",
                        )
                    }
                }
            }
        }

        return shares
    }
}
