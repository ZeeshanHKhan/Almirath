package com.zhk.faraid.core.model

import com.zhk.faraid.core.money.Money

/**
 * The complete input to a calculation.
 *
 * Deliberately immutable and free of any Android type, so the whole engine runs on the JVM in
 * milliseconds and can be exercised by tens of thousands of generated cases in a normal unit test
 * run.
 *
 * [netEstate] is the *distributable* estate — after funeral expenses, debts and any bequest have
 * already been deducted. Those deductions are a separate, legally sensitive step handled in the
 * estate screen, not inside the share engine.
 */
data class InheritanceCase(
    val deceasedSex: Sex,
    val netEstate: Money,
    val heirs: Map<HeirType, Int>,
    val ruleSet: RuleSetPolicy,
) {
    /** Present heirs only, with zero and negative counts dropped. */
    val presentHeirs: Map<HeirType, Int> = heirs.filterValues { it > 0 }

    fun count(type: HeirType): Int = presentHeirs[type] ?: 0
    fun has(type: HeirType): Boolean = count(type) > 0
    fun hasAny(types: Collection<HeirType>): Boolean = types.any { has(it) }
    fun countOf(types: Collection<HeirType>): Int = types.sumOf { count(it) }

    /**
     * A canonical key covering everything that can affect the outcome. Two cases with the same
     * signature must produce logically identical results — this is what the determinism and
     * order-invariance property tests assert against.
     */
    fun signature(): String = buildString {
        append(deceasedSex.name).append('|')
        append(ruleSet.id.id).append('|')
        append(netEstate.minorUnits).append(netEstate.currency.code).append('|')
        presentHeirs.entries.sortedBy { it.key.name }
            .joinTo(this, ",") { "${it.key.name}=${it.value}" }
    }
}

data class ValidationError(
    val code: RuleCode,
    val heir: HeirType?,
    val message: String,
)

/**
 * Facts derived once from the case and then read by every rule.
 *
 * Rules must not recompute conditions like "is there an inheriting descendant" inline. Deriving
 * them once, in one reviewed place, is what stops two rules from disagreeing about the same
 * question — the classic source of shares that fail to sum to one.
 */
data class CaseFacts(
    val case: InheritanceCase,

    // Descendants
    val sonCount: Int,
    val daughterCount: Int,
    val sonsSonCount: Int,
    val sonsDaughterCount: Int,

    // Ascendants
    val hasFather: Boolean,
    val hasMother: Boolean,
    val hasPaternalGrandfather: Boolean,
    val hasPaternalGrandmother: Boolean,
    val hasMaternalGrandmother: Boolean,

    // Collaterals
    val fullBrotherCount: Int,
    val fullSisterCount: Int,
    val paternalBrotherCount: Int,
    val paternalSisterCount: Int,
    val maternalSiblingCount: Int,

    // Spouses
    val hasHusband: Boolean,
    val wifeCount: Int,
) {
    val policy: RuleSetPolicy get() = case.ruleSet

    /** A male descendant through sons — the strongest blocker in the system. */
    val hasMaleDescendant: Boolean get() = sonCount > 0 || sonsSonCount > 0

    val hasFemaleDescendant: Boolean get() = daughterCount > 0 || sonsDaughterCount > 0

    /** *Farʿ wārith*: any inheriting descendant, male or female. */
    val hasInheritingDescendant: Boolean get() = hasMaleDescendant || hasFemaleDescendant

    /**
     * Whether an *effective* male ascendant survives. Note the grandfather only counts once the
     * father is absent, because the father excludes him outright.
     */
    val hasEffectiveMaleAscendant: Boolean get() = hasFather || hasPaternalGrandfather

    /** The grandfather only acts as an heir when the father is gone. */
    val grandfatherActsAsAscendant: Boolean get() = !hasFather && hasPaternalGrandfather

    val hasSpouse: Boolean get() = hasHusband || wifeCount > 0

    /**
     * Siblings counted for the mother's reduction to one sixth. All four schools count siblings of
     * every kind here, and count them even when they are themselves excluded from inheriting —
     * their mere existence reduces the mother.
     */
    val siblingCountForMotherReduction: Int
        get() = fullBrotherCount + fullSisterCount +
            paternalBrotherCount + paternalSisterCount + maternalSiblingCount

    /**
     * ʿUmariyyatayn ("the two cases of ʿUmar"): exactly a spouse, the mother and the father, with
     * no descendant and no counted siblings. Applying the plain "mother takes one third" would give
     * the mother more than the father, which the four schools resolve by giving her one third of
     * what remains after the spouse instead.
     */
    val isUmariyyatain: Boolean
        get() {
            val ascendantPresent = hasFather ||
                (grandfatherActsAsAscendant && policy.umariyyatainAppliesToGrandfather)
            return hasSpouse &&
                hasMother &&
                ascendantPresent &&
                !hasInheritingDescendant &&
                siblingCountForMotherReduction < 2 &&
                case.presentHeirs.keys.none {
                    it !in UMARIYYATAIN_ALLOWED
                }
        }

    /**
     * Al-Mushtarakah / al-Ḥimāriyyah: husband, mother or grandmother, two or more maternal siblings
     * and at least one full brother. The prescribed shares alone consume the whole estate.
     */
    val isMushtarakaShape: Boolean
        get() = hasHusband &&
            (hasMother || hasPaternalGrandmother || hasMaternalGrandmother) &&
            maternalSiblingCount >= 2 &&
            fullBrotherCount > 0 &&
            !hasInheritingDescendant &&
            !hasFather &&
            !hasPaternalGrandfather

    companion object {
        private val UMARIYYATAIN_ALLOWED = setOf(
            HeirType.HUSBAND, HeirType.WIFE, HeirType.MOTHER,
            HeirType.FATHER, HeirType.PATERNAL_GRANDFATHER,
        )

        fun from(case: InheritanceCase): CaseFacts = CaseFacts(
            case = case,
            sonCount = case.count(HeirType.SON),
            daughterCount = case.count(HeirType.DAUGHTER),
            sonsSonCount = case.count(HeirType.SONS_SON),
            sonsDaughterCount = case.count(HeirType.SONS_DAUGHTER),
            hasFather = case.has(HeirType.FATHER),
            hasMother = case.has(HeirType.MOTHER),
            hasPaternalGrandfather = case.has(HeirType.PATERNAL_GRANDFATHER),
            hasPaternalGrandmother = case.has(HeirType.PATERNAL_GRANDMOTHER),
            hasMaternalGrandmother = case.has(HeirType.MATERNAL_GRANDMOTHER),
            fullBrotherCount = case.count(HeirType.FULL_BROTHER),
            fullSisterCount = case.count(HeirType.FULL_SISTER),
            paternalBrotherCount = case.count(HeirType.PATERNAL_BROTHER),
            paternalSisterCount = case.count(HeirType.PATERNAL_SISTER),
            maternalSiblingCount = case.count(HeirType.MATERNAL_BROTHER) + case.count(HeirType.MATERNAL_SISTER),
            hasHusband = case.has(HeirType.HUSBAND),
            wifeCount = case.count(HeirType.WIFE),
        )
    }
}
