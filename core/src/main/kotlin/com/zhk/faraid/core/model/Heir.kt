package com.zhk.faraid.core.model

enum class Sex { MALE, FEMALE }

enum class HeirCategory { SPOUSE, ASCENDANT, DESCENDANT, COLLATERAL }

/**
 * Every relative the engine can reason about, matching the relationship boxes on the inheritance
 * chart.
 *
 * Deliberately a closed enum rather than a free-form relationship string: a typo in a `String`
 * relationship is a runtime misallocation of someone's estate, whereas a missing enum branch is a
 * compile error. Depth is capped at grandchildren through sons and at cousins, which covers the
 * relationships drawn on the chart; anything deeper is routed to
 * [DisputedIssueCode.DEEPER_AGNATIC_DESCENDANT] rather than guessed.
 *
 * @property agnaticRank position in the residuary (ʿaṣabah bi-nafsihi) priority chain, lower is
 *   stronger. `null` means this heir is never a residuary in their own right.
 */
enum class HeirType(
    val sex: Sex,
    val category: HeirCategory,
    val maxCount: Int,
    val agnaticRank: Int?,
    /**
     * The label shown to users. Deliberately not the transliteration: a wireframe review made it
     * obvious that a results screen reading "Ibn 7/10, Bint 7/40" is unreadable to most of the
     * people who need this app. The transliteration stays available for users who know the
     * vocabulary, and the Arabic sits underneath, but the plain description leads.
     */
    val englishName: String,
    val arabicName: String,
    val transliteration: String,
) {
    HUSBAND(Sex.MALE, HeirCategory.SPOUSE, 1, null, "Husband", "زوج", "Zawj"),
    WIFE(Sex.FEMALE, HeirCategory.SPOUSE, 4, null, "Wife", "زوجة", "Zawjah"),

    FATHER(Sex.MALE, HeirCategory.ASCENDANT, 1, 3, "Father", "أب", "Ab"),
    MOTHER(Sex.FEMALE, HeirCategory.ASCENDANT, 1, null, "Mother", "أم", "Umm"),
    PATERNAL_GRANDFATHER(Sex.MALE, HeirCategory.ASCENDANT, 1, 4, "Father's father", "جد لأب", "Jadd"),
    PATERNAL_GRANDMOTHER(Sex.FEMALE, HeirCategory.ASCENDANT, 1, null, "Father's mother", "جدة لأب", "Jaddah li-ab"),
    MATERNAL_GRANDMOTHER(Sex.FEMALE, HeirCategory.ASCENDANT, 1, null, "Mother's mother", "جدة لأم", "Jaddah li-umm"),

    SON(Sex.MALE, HeirCategory.DESCENDANT, 30, 1, "Son", "ابن", "Ibn"),
    DAUGHTER(Sex.FEMALE, HeirCategory.DESCENDANT, 30, null, "Daughter", "بنت", "Bint"),
    SONS_SON(Sex.MALE, HeirCategory.DESCENDANT, 30, 2, "Son's son", "ابن الابن", "Ibn al-ibn"),
    SONS_DAUGHTER(Sex.FEMALE, HeirCategory.DESCENDANT, 30, null, "Son's daughter", "بنت الابن", "Bint al-ibn"),

    MATERNAL_BROTHER(Sex.MALE, HeirCategory.COLLATERAL, 30, null, "Half-brother (same mother)", "أخ لأم", "Akh li-umm"),
    MATERNAL_SISTER(Sex.FEMALE, HeirCategory.COLLATERAL, 30, null, "Half-sister (same mother)", "أخت لأم", "Ukht li-umm"),
    FULL_BROTHER(Sex.MALE, HeirCategory.COLLATERAL, 30, 5, "Full brother", "أخ شقيق", "Akh shaqiq"),
    FULL_SISTER(Sex.FEMALE, HeirCategory.COLLATERAL, 30, null, "Full sister", "أخت شقيقة", "Ukht shaqiqah"),
    PATERNAL_BROTHER(Sex.MALE, HeirCategory.COLLATERAL, 30, 6, "Half-brother (same father)", "أخ لأب", "Akh li-ab"),
    PATERNAL_SISTER(Sex.FEMALE, HeirCategory.COLLATERAL, 30, null, "Half-sister (same father)", "أخت لأب", "Ukht li-ab"),

    FULL_BROTHERS_SON(Sex.MALE, HeirCategory.COLLATERAL, 30, 7, "Full brother's son", "ابن الأخ الشقيق", "Ibn al-akh al-shaqiq"),
    PATERNAL_BROTHERS_SON(Sex.MALE, HeirCategory.COLLATERAL, 30, 8, "Half-brother's son (same father)", "ابن الأخ لأب", "Ibn al-akh li-ab"),
    FULL_PATERNAL_UNCLE(Sex.MALE, HeirCategory.COLLATERAL, 30, 9, "Father's full brother", "عم شقيق", "ʿAmm shaqiq"),
    PATERNAL_UNCLE(Sex.MALE, HeirCategory.COLLATERAL, 30, 10, "Father's half-brother", "عم لأب", "ʿAmm li-ab"),
    FULL_PATERNAL_UNCLES_SON(Sex.MALE, HeirCategory.COLLATERAL, 30, 11, "Son of father's full brother", "ابن العم الشقيق", "Ibn al-ʿamm al-shaqiq"),
    PATERNAL_UNCLES_SON(Sex.MALE, HeirCategory.COLLATERAL, 30, 12, "Son of father's half-brother", "ابن العم لأب", "Ibn al-ʿamm li-ab"),
    ;

    val isMale: Boolean get() = sex == Sex.MALE

    companion object {
        /** ʿAṣabah bi-nafsihi priority chain, strongest first. */
        val AGNATIC_CHAIN: List<HeirType> =
            entries.filter { it.agnaticRank != null }.sortedBy { it.agnaticRank }

        /**
         * *Farʿ wārith* — inheriting descendants. Their presence is the single most consequential
         * fact in the whole calculation: it halves both spouse shares, reduces the mother to 1/6,
         * gives the father a fixed 1/6, and wipes out every maternal sibling.
         */
        val INHERITING_DESCENDANTS: Set<HeirType> = setOf(SON, DAUGHTER, SONS_SON, SONS_DAUGHTER)

        val MALE_DESCENDANTS: Set<HeirType> = setOf(SON, SONS_SON)
        val FEMALE_DESCENDANTS: Set<HeirType> = setOf(DAUGHTER, SONS_DAUGHTER)
        val MATERNAL_SIBLINGS: Set<HeirType> = setOf(MATERNAL_BROTHER, MATERNAL_SISTER)
        val FULL_SIBLINGS: Set<HeirType> = setOf(FULL_BROTHER, FULL_SISTER)
        val PATERNAL_SIBLINGS: Set<HeirType> = setOf(PATERNAL_BROTHER, PATERNAL_SISTER)

        /** All siblings of every kind — the set counted for the mother's 1/6 reduction. */
        val ALL_SIBLINGS: Set<HeirType> =
            MATERNAL_SIBLINGS + FULL_SIBLINGS + PATERNAL_SIBLINGS
    }
}

/** How an heir ends up related to the estate once the engine has run. */
enum class HeirStatus {
    /** Receives a Qur'anically prescribed fraction only. */
    ELIGIBLE_FIXED,

    /** Receives the residue only. */
    ELIGIBLE_RESIDUARY,

    /** Receives a prescribed fraction *and* the residue — classically the father with daughters. */
    ELIGIBLE_FIXED_AND_RESIDUARY,

    /** Present in the family but excluded by a nearer heir; always receives exactly zero. */
    BLOCKED,

    /** Present, entitled in principle, but nothing is left after stronger heirs took the estate. */
    EXCLUDED_NO_RESIDUE,
}

/** How a residuary heir acquired that status. Mirrors the "T" markers on the chart. */
enum class ResiduaryKind {
    /** ʿAṣabah bi-nafsihi — a male in the agnatic chain, residuary in his own right. */
    BY_SELF,

    /** ʿAṣabah bi'l-ghayr — a female made residuary by her brother, taking half his share. */
    BY_OTHER,

    /** ʿAṣabah maʿa al-ghayr — sisters made residuary alongside daughters, taking the remainder. */
    WITH_OTHER,
}
