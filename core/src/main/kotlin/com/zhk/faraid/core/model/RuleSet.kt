package com.zhk.faraid.core.model

/**
 * The four Sunni schools of jurisprudence.
 *
 * They agree on roughly 90% of the rule surface — every prescribed fraction, the blocking chain,
 * ʿawl, and the 2:1 residuary weighting are identical. Rather than four parallel engines, this
 * project implements one shared rule set plus a [RuleSetPolicy] describing the small number of
 * genuine divergence points. See `docs/madhhab-divergence.md`.
 */
enum class Madhhab(val displayName: String, val arabicName: String) {
    HANAFI("Hanafi", "حنفي"),
    MALIKI("Maliki", "مالكي"),
    SHAFII("Shafi'i", "شافعي"),
    HANBALI("Hanbali", "حنبلي"),
}

/** Identifies both the school and the reviewed revision of its encoded rules. */
data class RuleSetId(
    val madhhab: Madhhab,
    val version: String,
) {
    val id: String get() = "${madhhab.name}_$version"
    override fun toString(): String = id
}

/**
 * Treatment of the paternal grandfather when he coexists with full or paternal siblings —
 * the single largest divergence between the schools, and the one the chart flags in red.
 */
enum class GrandfatherSiblingPolicy {
    /**
     * Abu Hanifa's position: the grandfather stands entirely in the father's place and excludes
     * every full and paternal sibling.
     */
    GRANDFATHER_BLOCKS_SIBLINGS,

    /**
     * Position of Maliki, Shafi'i and Hanbali (and of Abu Yusuf and Muhammad within the Hanafi
     * school): the grandfather shares with the siblings, taking whichever of muqāsamah (counting
     * as a brother), one third of the estate, or one sixth of the estate yields him the most.
     */
    GRANDFATHER_SHARES_WITH_SIBLINGS,
}

/** What happens when the prescribed shares total less than one and there is no residuary heir. */
enum class RaddPolicy {
    /** Hanafi and Hanbali: the surplus returns proportionally to the fixed-share heirs, never to a spouse. */
    RETURN_TO_FIXED_HEIRS_EXCLUDING_SPOUSE,

    /** Classical Maliki and Shafi'i: no return; the surplus passes to the public treasury (bayt al-māl). */
    NO_RADD_SURPLUS_TO_TREASURY,
}

/**
 * Treatment of al-Mushtarakah (also al-Ḥimāriyyah, "the donkey case"): husband + mother/grandmother
 * + two or more maternal siblings + full brother(s). The prescribed shares consume the whole estate,
 * so the full brothers — the closest male relatives — would otherwise receive nothing.
 */
enum class MushtarakaPolicy {
    /** Hanafi and Hanbali: the rule is applied as written; the full brothers receive nothing. */
    FULL_SIBLINGS_RECEIVE_NOTHING,

    /** Maliki and Shafi'i: the full brothers join the maternal siblings in their one third, shared equally. */
    FULL_SIBLINGS_SHARE_MATERNAL_THIRD,
}

/**
 * The configurable divergence points. Everything not represented here is agreed among the four
 * schools and is implemented once in the shared rule catalog.
 */
data class RuleSetPolicy(
    val id: RuleSetId,
    val grandfatherWithSiblings: GrandfatherSiblingPolicy,
    val radd: RaddPolicy,
    /**
     * Whether a surviving spouse may take the surplus by radd when they are the only heir.
     * Later Hanafi practice (and the codified law of several Muslim-majority states) allows it;
     * the Hanbali school does not.
     */
    val raddToSpouseWhenSoleHeir: Boolean,
    val mushtaraka: MushtarakaPolicy,
    /**
     * Whether the father excludes his own mother (the paternal grandmother). Three schools say yes;
     * the Hanbali school lets her take her one sixth alongside him. This is the dashed line drawn
     * between FATHER and GRANDMOTHER PATERNAL on the chart.
     */
    val fatherBlocksPaternalGrandmother: Boolean,
    /**
     * Whether *dhawū al-arḥām* (relatives not in the prescribed or agnatic lists — maternal uncles,
     * daughters' children, paternal aunts) inherit when no other heir exists. Hanafi and Hanbali
     * say yes; classical Maliki and Shafi'i pass the estate to the treasury instead.
     */
    val distantKindredInherit: Boolean,
    /**
     * In the two ʿUmariyyatayn cases, whether the mother's "one third of the remainder" rule still
     * applies when the paternal grandfather stands in for an absent father.
     */
    val umariyyatainAppliesToGrandfather: Boolean,
) {
    companion object {
        private const val V = "1.0.0"

        val HANAFI = RuleSetPolicy(
            id = RuleSetId(Madhhab.HANAFI, V),
            grandfatherWithSiblings = GrandfatherSiblingPolicy.GRANDFATHER_BLOCKS_SIBLINGS,
            radd = RaddPolicy.RETURN_TO_FIXED_HEIRS_EXCLUDING_SPOUSE,
            raddToSpouseWhenSoleHeir = true,
            mushtaraka = MushtarakaPolicy.FULL_SIBLINGS_RECEIVE_NOTHING,
            fatherBlocksPaternalGrandmother = true,
            distantKindredInherit = true,
            umariyyatainAppliesToGrandfather = false,
        )

        val MALIKI = RuleSetPolicy(
            id = RuleSetId(Madhhab.MALIKI, V),
            grandfatherWithSiblings = GrandfatherSiblingPolicy.GRANDFATHER_SHARES_WITH_SIBLINGS,
            radd = RaddPolicy.NO_RADD_SURPLUS_TO_TREASURY,
            raddToSpouseWhenSoleHeir = false,
            mushtaraka = MushtarakaPolicy.FULL_SIBLINGS_SHARE_MATERNAL_THIRD,
            fatherBlocksPaternalGrandmother = true,
            distantKindredInherit = false,
            umariyyatainAppliesToGrandfather = true,
        )

        val SHAFII = RuleSetPolicy(
            id = RuleSetId(Madhhab.SHAFII, V),
            grandfatherWithSiblings = GrandfatherSiblingPolicy.GRANDFATHER_SHARES_WITH_SIBLINGS,
            radd = RaddPolicy.NO_RADD_SURPLUS_TO_TREASURY,
            raddToSpouseWhenSoleHeir = false,
            mushtaraka = MushtarakaPolicy.FULL_SIBLINGS_SHARE_MATERNAL_THIRD,
            fatherBlocksPaternalGrandmother = true,
            distantKindredInherit = false,
            umariyyatainAppliesToGrandfather = true,
        )

        val HANBALI = RuleSetPolicy(
            id = RuleSetId(Madhhab.HANBALI, V),
            grandfatherWithSiblings = GrandfatherSiblingPolicy.GRANDFATHER_SHARES_WITH_SIBLINGS,
            radd = RaddPolicy.RETURN_TO_FIXED_HEIRS_EXCLUDING_SPOUSE,
            raddToSpouseWhenSoleHeir = false,
            mushtaraka = MushtarakaPolicy.FULL_SIBLINGS_RECEIVE_NOTHING,
            fatherBlocksPaternalGrandmother = false,
            distantKindredInherit = true,
            umariyyatainAppliesToGrandfather = true,
        )

        val ALL: List<RuleSetPolicy> = listOf(HANAFI, MALIKI, SHAFII, HANBALI)

        fun forMadhhab(madhhab: Madhhab): RuleSetPolicy =
            ALL.first { it.id.madhhab == madhhab }
    }
}
