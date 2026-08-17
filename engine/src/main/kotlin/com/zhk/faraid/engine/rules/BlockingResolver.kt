package com.zhk.faraid.engine.rules

import com.zhk.faraid.core.model.BlockedHeir
import com.zhk.faraid.core.model.CaseFacts
import com.zhk.faraid.core.model.GrandfatherSiblingPolicy
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.RuleCode

/**
 * Outcome of the exclusion stage.
 *
 * @property eligible heirs that survived exclusion, with their counts
 * @property blocked every excluded relative, each carrying its blocker and rule code
 * @property fullSisterIsResiduaryWithDescendants full sisters became ʿaṣabah maʿa al-ghayr
 * @property paternalSisterIsResiduaryWithDescendants paternal sisters became ʿaṣabah maʿa al-ghayr
 */
data class BlockingOutcome(
    val eligible: Map<HeirType, Int>,
    val blocked: List<BlockedHeir>,
    val fullSisterIsResiduaryWithDescendants: Boolean,
    val paternalSisterIsResiduaryWithDescendants: Boolean,
) {
    fun isEligible(type: HeirType): Boolean = (eligible[type] ?: 0) > 0
    fun countOf(type: HeirType): Int = eligible[type] ?: 0
}

/**
 * Ḥajb ḥirmān — total exclusion — computed as its own stage before any share is assigned.
 *
 * Running exclusion separately is what makes the results screen able to say "your brother receives
 * nothing *because* your son survives" instead of silently omitting him. Every entry produced here
 * names both the blocker and the rule.
 *
 * Order matters. Exclusions cascade: the father excludes the siblings, so a sibling excluded by the
 * father can no longer exclude anyone further down the agnatic chain. The passes below run
 * strongest-first for that reason.
 */
class BlockingResolver {

    fun resolve(facts: CaseFacts): BlockingOutcome {
        val present = facts.case.presentHeirs
        val blocked = mutableListOf<BlockedHeir>()
        val excluded = mutableSetOf<HeirType>()

        fun block(heir: HeirType, by: HeirType, code: RuleCode, why: String) {
            if (heir in excluded) return
            val count = present[heir] ?: return
            if (count <= 0) return
            excluded += heir
            blocked += BlockedHeir(heir, count, by, code, why)
        }

        // ---- Pass 1: descendants exclude more remote descendants -------------------------------
        if (facts.sonCount > 0) {
            block(
                HeirType.SONS_SON, HeirType.SON, RuleCode.BLOCK_SONS_SON_BY_SON,
                "A son of the deceased survives, and the nearer descendant excludes the more remote.",
            )
            block(
                HeirType.SONS_DAUGHTER, HeirType.SON, RuleCode.BLOCK_SONS_DAUGHTER_BY_SON,
                "A son of the deceased survives, and the nearer descendant excludes the more remote.",
            )
        }

        // Two or more daughters already take the full two thirds reserved for female descendants,
        // leaving nothing for son's daughters — unless a son's son survives, who pulls them back in
        // as residuaries alongside him.
        if (facts.sonCount == 0 && facts.daughterCount >= 2 && facts.sonsSonCount == 0) {
            block(
                HeirType.SONS_DAUGHTER, HeirType.DAUGHTER, RuleCode.BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS,
                "${facts.daughterCount} daughters already take the two thirds reserved for female " +
                    "descendants, and no son's son survives to make the son's daughters residuaries.",
            )
        }

        // ---- Pass 2: ascendants ----------------------------------------------------------------
        if (facts.hasFather) {
            block(
                HeirType.PATERNAL_GRANDFATHER, HeirType.FATHER, RuleCode.BLOCK_GRANDFATHER_BY_FATHER,
                "The father survives, and the nearer ascendant excludes the more remote.",
            )
        }
        if (facts.hasMother) {
            block(
                HeirType.PATERNAL_GRANDMOTHER, HeirType.MOTHER, RuleCode.BLOCK_GRANDMOTHER_BY_MOTHER,
                "The mother survives and excludes every grandmother.",
            )
            block(
                HeirType.MATERNAL_GRANDMOTHER, HeirType.MOTHER, RuleCode.BLOCK_GRANDMOTHER_BY_MOTHER,
                "The mother survives and excludes every grandmother.",
            )
        }
        if (facts.hasFather && facts.policy.fatherBlocksPaternalGrandmother) {
            block(
                HeirType.PATERNAL_GRANDMOTHER, HeirType.FATHER, RuleCode.BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER,
                "The father survives and excludes his own mother under the ${facts.policy.id.madhhab.displayName} school.",
            )
        }

        // ---- Pass 3: maternal siblings ---------------------------------------------------------
        // They inherit only in kalālah — where the deceased left neither descendant nor male ascendant.
        if (facts.hasInheritingDescendant) {
            val blocker = firstPresent(present, HeirType.SON, HeirType.DAUGHTER, HeirType.SONS_SON, HeirType.SONS_DAUGHTER)
            HeirType.MATERNAL_SIBLINGS.forEach {
                block(
                    it, blocker!!, RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT,
                    "Maternal siblings inherit only when the deceased left no descendant, and a descendant survives.",
                )
            }
        }
        if (facts.hasEffectiveMaleAscendant) {
            val blocker = if (facts.hasFather) HeirType.FATHER else HeirType.PATERNAL_GRANDFATHER
            HeirType.MATERNAL_SIBLINGS.forEach {
                block(
                    it, blocker, RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT,
                    "Maternal siblings inherit only when the deceased left no male ascendant, and the " +
                        "${if (facts.hasFather) "father" else "paternal grandfather"} survives.",
                )
            }
        }

        // ---- Pass 4: full and paternal siblings ------------------------------------------------
        val siblings = HeirType.FULL_SIBLINGS + HeirType.PATERNAL_SIBLINGS
        if (facts.hasMaleDescendant) {
            val blocker = if (facts.sonCount > 0) HeirType.SON else HeirType.SONS_SON
            siblings.forEach {
                block(
                    it, blocker, RuleCode.BLOCK_SIBLINGS_BY_MALE_DESCENDANT,
                    "Siblings inherit only in kalālah, and a male descendant survives.",
                )
            }
        }
        if (facts.hasFather) {
            siblings.forEach {
                block(
                    it, HeirType.FATHER, RuleCode.BLOCK_SIBLINGS_BY_FATHER,
                    "The father survives and excludes all siblings.",
                )
            }
        }
        if (facts.grandfatherActsAsAscendant &&
            facts.policy.grandfatherWithSiblings == GrandfatherSiblingPolicy.GRANDFATHER_BLOCKS_SIBLINGS
        ) {
            siblings.forEach {
                block(
                    it, HeirType.PATERNAL_GRANDFATHER, RuleCode.BLOCK_SIBLINGS_BY_GRANDFATHER,
                    "Under the ${facts.policy.id.madhhab.displayName} school the paternal grandfather " +
                        "stands entirely in the father's place and excludes full and paternal siblings.",
                )
            }
        }

        // ---- Pass 5: stronger sibling tie excludes the weaker ----------------------------------
        val fullBrotherSurvives = HeirType.FULL_BROTHER !in excluded && facts.fullBrotherCount > 0
        val fullSisterSurvives = HeirType.FULL_SISTER !in excluded && facts.fullSisterCount > 0

        // A full sister with daughters or son's daughters becomes ʿaṣabah maʿa al-ghayr: she takes
        // the residue and, standing in a full brother's place, excludes the paternal side.
        val fullSisterResiduary = fullSisterSurvives && !fullBrotherSurvives && facts.hasFemaleDescendant

        if (fullBrotherSurvives) {
            HeirType.PATERNAL_SIBLINGS.forEach {
                block(
                    it, HeirType.FULL_BROTHER, RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER,
                    "A full brother survives; the full agnatic tie excludes the paternal-only tie.",
                )
            }
        } else if (fullSisterResiduary) {
            HeirType.PATERNAL_SIBLINGS.forEach {
                block(
                    it, HeirType.FULL_SISTER, RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY,
                    "The full sister has become a residuary alongside the female descendants and, " +
                        "standing in a full brother's place, excludes the paternal siblings.",
                )
            }
        } else if (fullSisterSurvives && facts.fullSisterCount >= 2 && facts.paternalBrotherCount == 0) {
            // Two or more full sisters take the whole two thirds, leaving no completion share.
            // A paternal brother would still pull his sisters in as residuaries, so only exclude
            // the paternal sisters when no paternal brother survives.
            block(
                HeirType.PATERNAL_SISTER, HeirType.FULL_SISTER, RuleCode.BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS,
                "${facts.fullSisterCount} full sisters already take the two thirds, and no paternal " +
                    "brother survives to make the paternal sisters residuaries.",
            )
        }

        val paternalSisterSurvives = HeirType.PATERNAL_SISTER !in excluded && facts.paternalSisterCount > 0
        val paternalBrotherSurvives = HeirType.PATERNAL_BROTHER !in excluded && facts.paternalBrotherCount > 0
        val paternalSisterResiduary = paternalSisterSurvives && !paternalBrotherSurvives &&
            !fullSisterResiduary && !fullBrotherSurvives && facts.hasFemaleDescendant

        // ---- Pass 6: remote agnates ------------------------------------------------------------
        val remoteAgnates = listOf(
            HeirType.FULL_BROTHERS_SON, HeirType.PATERNAL_BROTHERS_SON,
            HeirType.FULL_PATERNAL_UNCLE, HeirType.PATERNAL_UNCLE,
            HeirType.FULL_PATERNAL_UNCLES_SON, HeirType.PATERNAL_UNCLES_SON,
        )
        if (facts.hasMaleDescendant) {
            val blocker = if (facts.sonCount > 0) HeirType.SON else HeirType.SONS_SON
            remoteAgnates.forEach {
                block(it, blocker, RuleCode.BLOCK_COLLATERAL_BY_MALE_DESCENDANT, "A male descendant survives and is a nearer agnate.")
            }
        }
        if (facts.hasEffectiveMaleAscendant) {
            val blocker = if (facts.hasFather) HeirType.FATHER else HeirType.PATERNAL_GRANDFATHER
            remoteAgnates.forEach {
                block(it, blocker, RuleCode.BLOCK_COLLATERAL_BY_MALE_ASCENDANT, "The ${if (facts.hasFather) "father" else "paternal grandfather"} survives and is a nearer agnate.")
            }
        }
        if (fullBrotherSurvives || paternalBrotherSurvives || fullSisterResiduary || paternalSisterResiduary) {
            val blocker = when {
                fullBrotherSurvives -> HeirType.FULL_BROTHER
                fullSisterResiduary -> HeirType.FULL_SISTER
                paternalBrotherSurvives -> HeirType.PATERNAL_BROTHER
                else -> HeirType.PATERNAL_SISTER
            }
            remoteAgnates.forEach {
                block(it, blocker, RuleCode.BLOCK_AGNATE_BY_NEARER_AGNATE, "A nearer agnate survives and takes the residue first.")
            }
        }

        // Among the remaining remote agnates, only the nearest in the chain inherits.
        val survivingRemote = remoteAgnates.filter { it !in excluded && (present[it] ?: 0) > 0 }
        if (survivingRemote.size > 1) {
            val nearest = survivingRemote.minByOrNull { it.agnaticRank!! }!!
            survivingRemote.filter { it != nearest }.forEach {
                block(
                    it, nearest, RuleCode.BLOCK_AGNATE_BY_NEARER_AGNATE,
                    "The ${nearest.transliteration} is a nearer agnate and takes the whole residue.",
                )
            }
        }

        val eligible = present.filterKeys { it !in excluded }
        return BlockingOutcome(
            eligible = eligible,
            blocked = blocked.sortedBy { it.heir.ordinal },
            fullSisterIsResiduaryWithDescendants = fullSisterResiduary,
            paternalSisterIsResiduaryWithDescendants = paternalSisterResiduary,
        )
    }

    private fun firstPresent(present: Map<HeirType, Int>, vararg candidates: HeirType): HeirType? =
        candidates.firstOrNull { (present[it] ?: 0) > 0 }
}
