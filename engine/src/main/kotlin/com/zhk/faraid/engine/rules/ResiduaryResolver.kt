package com.zhk.faraid.engine.rules

import com.zhk.faraid.core.model.CaseFacts
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.ResiduaryKind
import com.zhk.faraid.core.model.RuleCode

data class ResiduaryMember(
    val heir: HeirType,
    val count: Int,
    /** Relative weight of a single member. Two for a male sharing with his sister, one for her. */
    val weightPerPerson: Int,
    val kind: ResiduaryKind,
) {
    val totalWeight: Int get() = count * weightPerPerson
}

data class ResiduaryPlan(
    val members: List<ResiduaryMember>,
    val ruleCode: RuleCode,
    val explanation: String,
) {
    val totalWeight: Int get() = members.sumOf { it.totalWeight }
}

/**
 * Selects the ʿaṣabah — the heirs who take whatever remains after the prescribed shares.
 *
 * The priority chain is written out explicitly and traversed in order. It is deliberately not
 * "the first surviving heir in some list", because the strength ordering here is the substance of
 * the rule, not an implementation detail: son, then son's son, then father, then grandfather, then
 * full brother, then paternal brother, then their sons, then paternal uncles, then their sons.
 *
 * Returns `null` when nobody is entitled to the residue, which is what triggers radd or the
 * treasury path in [SettlementResolver].
 */
class ResiduaryResolver {

    fun resolve(facts: CaseFacts, blocking: BlockingOutcome, jaddWaIkhwahActive: Boolean): ResiduaryPlan? {
        fun n(type: HeirType) = blocking.countOf(type)

        // 1 & 2 — descendants through sons.
        if (n(HeirType.SON) > 0) {
            val daughters = n(HeirType.DAUGHTER)
            return if (daughters > 0) {
                ResiduaryPlan(
                    listOf(
                        ResiduaryMember(HeirType.SON, n(HeirType.SON), 2, ResiduaryKind.BY_SELF),
                        ResiduaryMember(HeirType.DAUGHTER, daughters, 1, ResiduaryKind.BY_OTHER),
                    ),
                    RuleCode.CHILDREN_RESIDUARY_TWO_TO_ONE,
                    "The sons and daughters take the remainder together, each son receiving the share of two daughters.",
                )
            } else {
                ResiduaryPlan(
                    listOf(ResiduaryMember(HeirType.SON, n(HeirType.SON), 1, ResiduaryKind.BY_SELF)),
                    RuleCode.SON_RESIDUARY,
                    "The sons take the whole remainder, divided equally between them.",
                )
            }
        }

        if (n(HeirType.SONS_SON) > 0) {
            val sonsDaughters = n(HeirType.SONS_DAUGHTER)
            return if (sonsDaughters > 0) {
                ResiduaryPlan(
                    listOf(
                        ResiduaryMember(HeirType.SONS_SON, n(HeirType.SONS_SON), 2, ResiduaryKind.BY_SELF),
                        ResiduaryMember(HeirType.SONS_DAUGHTER, sonsDaughters, 1, ResiduaryKind.BY_OTHER),
                    ),
                    RuleCode.SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE,
                    "The son's sons and son's daughters take the remainder together at two to one. The " +
                        "son's daughters inherit here through their brothers rather than by a prescribed share.",
                )
            } else {
                ResiduaryPlan(
                    listOf(ResiduaryMember(HeirType.SONS_SON, n(HeirType.SONS_SON), 1, ResiduaryKind.BY_SELF)),
                    RuleCode.SONS_SON_RESIDUARY,
                    "The son's sons take the whole remainder, divided equally between them.",
                )
            }
        }

        // 3 & 4 — male ascendants.
        if (n(HeirType.FATHER) > 0) {
            return ResiduaryPlan(
                listOf(ResiduaryMember(HeirType.FATHER, 1, 1, ResiduaryKind.BY_SELF)),
                RuleCode.FATHER_RESIDUARY_NO_DESCENDANT,
                if (facts.hasFemaleDescendant) {
                    "After the prescribed shares, what is left returns to the father in addition to his one sixth."
                } else {
                    "No descendant survives, so the father takes the whole remainder as the nearest male relative."
                },
            )
        }

        if (n(HeirType.PATERNAL_GRANDFATHER) > 0 && !jaddWaIkhwahActive) {
            return ResiduaryPlan(
                listOf(ResiduaryMember(HeirType.PATERNAL_GRANDFATHER, 1, 1, ResiduaryKind.BY_SELF)),
                RuleCode.GRANDFATHER_RESIDUARY_NO_DESCENDANT,
                "The paternal grandfather stands in the father's place and takes the remainder.",
            )
        }

        // When the grandfather competes with the siblings, their joint entitlement is settled by
        // GrandfatherSiblingResolver and must not be assigned again here.
        if (jaddWaIkhwahActive) return null

        // 5 & 6 — full siblings.
        if (n(HeirType.FULL_BROTHER) > 0) {
            val sisters = n(HeirType.FULL_SISTER)
            return if (sisters > 0) {
                ResiduaryPlan(
                    listOf(
                        ResiduaryMember(HeirType.FULL_BROTHER, n(HeirType.FULL_BROTHER), 2, ResiduaryKind.BY_SELF),
                        ResiduaryMember(HeirType.FULL_SISTER, sisters, 1, ResiduaryKind.BY_OTHER),
                    ),
                    RuleCode.FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE,
                    "The full brothers and sisters take the remainder together, each brother receiving " +
                        "the share of two sisters.",
                )
            } else {
                ResiduaryPlan(
                    listOf(ResiduaryMember(HeirType.FULL_BROTHER, n(HeirType.FULL_BROTHER), 1, ResiduaryKind.BY_SELF)),
                    RuleCode.FULL_BROTHER_RESIDUARY,
                    "The full brothers take the whole remainder, divided equally between them.",
                )
            }
        }

        if (blocking.fullSisterIsResiduaryWithDescendants && n(HeirType.FULL_SISTER) > 0) {
            return ResiduaryPlan(
                listOf(ResiduaryMember(HeirType.FULL_SISTER, n(HeirType.FULL_SISTER), 1, ResiduaryKind.WITH_OTHER)),
                RuleCode.FULL_SISTER_RESIDUARY_WITH_DESCENDANTS,
                "Alongside the deceased's female descendants the full sisters become residuaries rather " +
                    "than prescribed-share heirs, and take whatever remains, divided equally.",
            )
        }

        // 7 & 8 — paternal siblings.
        if (n(HeirType.PATERNAL_BROTHER) > 0) {
            val sisters = n(HeirType.PATERNAL_SISTER)
            return if (sisters > 0) {
                ResiduaryPlan(
                    listOf(
                        ResiduaryMember(HeirType.PATERNAL_BROTHER, n(HeirType.PATERNAL_BROTHER), 2, ResiduaryKind.BY_SELF),
                        ResiduaryMember(HeirType.PATERNAL_SISTER, sisters, 1, ResiduaryKind.BY_OTHER),
                    ),
                    RuleCode.PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE,
                    "The paternal brothers and sisters take the remainder together at two to one.",
                )
            } else {
                ResiduaryPlan(
                    listOf(ResiduaryMember(HeirType.PATERNAL_BROTHER, n(HeirType.PATERNAL_BROTHER), 1, ResiduaryKind.BY_SELF)),
                    RuleCode.PATERNAL_BROTHER_RESIDUARY,
                    "The paternal brothers take the whole remainder, divided equally between them.",
                )
            }
        }

        if (blocking.paternalSisterIsResiduaryWithDescendants && n(HeirType.PATERNAL_SISTER) > 0) {
            return ResiduaryPlan(
                listOf(ResiduaryMember(HeirType.PATERNAL_SISTER, n(HeirType.PATERNAL_SISTER), 1, ResiduaryKind.WITH_OTHER)),
                RuleCode.PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS,
                "Alongside the deceased's female descendants the paternal sisters become residuaries and " +
                    "take whatever remains, divided equally.",
            )
        }

        // 9 — remote agnates, nearest first.
        val remote = listOf(
            HeirType.FULL_BROTHERS_SON to RuleCode.NEPHEW_RESIDUARY,
            HeirType.PATERNAL_BROTHERS_SON to RuleCode.NEPHEW_RESIDUARY,
            HeirType.FULL_PATERNAL_UNCLE to RuleCode.UNCLE_RESIDUARY,
            HeirType.PATERNAL_UNCLE to RuleCode.UNCLE_RESIDUARY,
            HeirType.FULL_PATERNAL_UNCLES_SON to RuleCode.COUSIN_RESIDUARY,
            HeirType.PATERNAL_UNCLES_SON to RuleCode.COUSIN_RESIDUARY,
        )
        for ((type, code) in remote) {
            val count = n(type)
            if (count > 0) {
                return ResiduaryPlan(
                    listOf(ResiduaryMember(type, count, 1, ResiduaryKind.BY_SELF)),
                    code,
                    "No nearer agnate survives, so the remainder passes to the ${type.transliteration} " +
                        (if (count > 1) "($count of them, sharing equally)." else "."),
                )
            }
        }

        return null
    }
}
