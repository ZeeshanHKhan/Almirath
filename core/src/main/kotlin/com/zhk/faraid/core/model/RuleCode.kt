package com.zhk.faraid.core.model

enum class RuleCategory { VALIDATION, BLOCKING, FIXED_SHARE, RESIDUARY, SETTLEMENT, SPECIAL_CASE }

/** A citation attached to a rule so a reviewer can check it without reading Kotlin. */
data class SourceReference(val citation: String) {
    override fun toString(): String = citation
}

/**
 * Every decision the engine can make has a code.
 *
 * This is the audit backbone. If a user reports "the father's share looks wrong", the trace names
 * the exact [RuleCode] that fired and the exact one that did not, so the disagreement can be
 * resolved at the level of fiqh rather than by reading a stack trace. No allocation and no exclusion
 * may be produced without one — `FinalShareValidator` fails the calculation if any is missing.
 *
 * Qur'anic references given here are the primary verses of inheritance: 4:11 (children and parents),
 * 4:12 (spouses and maternal siblings) and 4:176 (the kalālah verse, full and paternal siblings).
 * Rules resting on juristic reasoning rather than an explicit verse are marked as such and must be
 * confirmed in the scholar review packet before being enabled in production.
 */
enum class RuleCode(
    val category: RuleCategory,
    val title: String,
    val sources: List<String>,
) {
    // ---------------------------------------------------------------- validation
    INVALID_HEIR_COUNT(RuleCategory.VALIDATION, "Heir count out of range", listOf("Engineering invariant")),
    INVALID_SPOUSE_FOR_SEX(RuleCategory.VALIDATION, "Spouse type contradicts the deceased's sex", listOf("Engineering invariant")),
    INVALID_ESTATE(RuleCategory.VALIDATION, "Estate value invalid", listOf("Engineering invariant")),
    NO_ELIGIBLE_HEIRS(RuleCategory.VALIDATION, "No eligible heirs supplied", listOf("Engineering invariant")),
    IMPOSSIBLE_ASCENDANT_COMBINATION(RuleCategory.VALIDATION, "Ascendant combination cannot exist", listOf("Engineering invariant")),

    // ---------------------------------------------------------------- spouses
    HUSBAND_HALF_NO_DESCENDANT(RuleCategory.FIXED_SHARE, "Husband takes one half when there is no inheriting descendant", listOf("Qur'an 4:12")),
    HUSBAND_QUARTER_WITH_DESCENDANT(RuleCategory.FIXED_SHARE, "Husband takes one quarter when an inheriting descendant survives", listOf("Qur'an 4:12")),
    WIFE_QUARTER_NO_DESCENDANT(RuleCategory.FIXED_SHARE, "Wife or wives take one quarter collectively when there is no inheriting descendant", listOf("Qur'an 4:12")),
    WIFE_EIGHTH_WITH_DESCENDANT(RuleCategory.FIXED_SHARE, "Wife or wives take one eighth collectively when an inheriting descendant survives", listOf("Qur'an 4:12")),

    // ---------------------------------------------------------------- parents
    FATHER_SIXTH_WITH_MALE_DESCENDANT(RuleCategory.FIXED_SHARE, "Father takes one sixth when a male descendant survives", listOf("Qur'an 4:11")),
    FATHER_SIXTH_PLUS_RESIDUE(RuleCategory.FIXED_SHARE, "Father takes one sixth as a prescribed share and also any residue when only female descendants survive", listOf("Qur'an 4:11", "Consensus of the four schools")),
    FATHER_RESIDUARY_NO_DESCENDANT(RuleCategory.RESIDUARY, "Father takes the residue when no descendant survives", listOf("Qur'an 4:11")),
    MOTHER_SIXTH_WITH_DESCENDANT(RuleCategory.FIXED_SHARE, "Mother takes one sixth when an inheriting descendant survives", listOf("Qur'an 4:11")),
    MOTHER_SIXTH_WITH_SIBLINGS(RuleCategory.FIXED_SHARE, "Mother takes one sixth when two or more siblings of the deceased survive", listOf("Qur'an 4:11", "Consensus of the four schools on 'two or more'")),
    MOTHER_THIRD(RuleCategory.FIXED_SHARE, "Mother takes one third when no descendant and fewer than two siblings survive", listOf("Qur'an 4:11")),
    MOTHER_THIRD_OF_REMAINDER(RuleCategory.SPECIAL_CASE, "ʿUmariyyatayn: mother takes one third of what remains after the spouse's share", listOf("Qur'an 4:11", "Ruling of ʿUmar ibn al-Khaṭṭāb, adopted by the four schools")),

    // ---------------------------------------------------------------- grandparents
    GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT(RuleCategory.FIXED_SHARE, "Paternal grandfather takes one sixth when a male descendant survives", listOf("Juristic reasoning: grandfather stands in the father's place")),
    GRANDFATHER_SIXTH_PLUS_RESIDUE(RuleCategory.FIXED_SHARE, "Paternal grandfather takes one sixth and any residue when only female descendants survive", listOf("Juristic reasoning: grandfather stands in the father's place")),
    GRANDFATHER_RESIDUARY_NO_DESCENDANT(RuleCategory.RESIDUARY, "Paternal grandfather takes the residue when no descendant survives", listOf("Juristic reasoning: grandfather stands in the father's place")),
    GRANDMOTHER_SIXTH(RuleCategory.FIXED_SHARE, "A surviving grandmother takes one sixth", listOf("Sunnah: report of al-Mughīrah ibn Shuʿbah")),
    GRANDMOTHERS_SHARE_SIXTH(RuleCategory.FIXED_SHARE, "Two surviving grandmothers share one sixth equally", listOf("Sunnah: report of al-Mughīrah ibn Shuʿbah")),

    // ---------------------------------------------------------------- daughters and son's daughters
    DAUGHTER_HALF_SINGLE(RuleCategory.FIXED_SHARE, "A single daughter with no son takes one half", listOf("Qur'an 4:11")),
    DAUGHTERS_TWO_THIRDS(RuleCategory.FIXED_SHARE, "Two or more daughters with no son take two thirds collectively", listOf("Qur'an 4:11")),
    SONS_DAUGHTER_HALF_SINGLE(RuleCategory.FIXED_SHARE, "A single son's daughter takes one half when no child of the deceased survives", listOf("Juristic reasoning by analogy to the daughter")),
    SONS_DAUGHTERS_TWO_THIRDS(RuleCategory.FIXED_SHARE, "Two or more son's daughters take two thirds collectively when no child of the deceased survives", listOf("Juristic reasoning by analogy to the daughter")),
    SONS_DAUGHTER_SIXTH_COMPLETION(RuleCategory.FIXED_SHARE, "Son's daughters take one sixth to complete two thirds alongside a single daughter", listOf("Sunnah: ruling of Ibn Masʿūd, adopted by the four schools")),

    // ---------------------------------------------------------------- siblings
    MATERNAL_SIBLING_SIXTH(RuleCategory.FIXED_SHARE, "A single maternal sibling takes one sixth", listOf("Qur'an 4:12")),
    MATERNAL_SIBLINGS_THIRD(RuleCategory.FIXED_SHARE, "Two or more maternal siblings share one third equally, male and female alike", listOf("Qur'an 4:12")),
    FULL_SISTER_HALF_SINGLE(RuleCategory.FIXED_SHARE, "A single full sister takes one half in kalālah", listOf("Qur'an 4:176")),
    FULL_SISTERS_TWO_THIRDS(RuleCategory.FIXED_SHARE, "Two or more full sisters take two thirds collectively in kalālah", listOf("Qur'an 4:176")),
    PATERNAL_SISTER_HALF_SINGLE(RuleCategory.FIXED_SHARE, "A single paternal sister takes one half when no full sibling survives", listOf("Qur'an 4:176", "Juristic reasoning by analogy to the full sister")),
    PATERNAL_SISTERS_TWO_THIRDS(RuleCategory.FIXED_SHARE, "Two or more paternal sisters take two thirds collectively when no full sibling survives", listOf("Qur'an 4:176", "Juristic reasoning by analogy to the full sister")),
    PATERNAL_SISTER_SIXTH_COMPLETION(RuleCategory.FIXED_SHARE, "Paternal sisters take one sixth to complete two thirds alongside a single full sister", listOf("Juristic reasoning by analogy to the son's daughter with a daughter")),

    // ---------------------------------------------------------------- residuary
    SON_RESIDUARY(RuleCategory.RESIDUARY, "Sons take the residue as ʿaṣabah by themselves", listOf("Qur'an 4:11")),
    CHILDREN_RESIDUARY_TWO_TO_ONE(RuleCategory.RESIDUARY, "Sons and daughters take the residue together, the male receiving the share of two females", listOf("Qur'an 4:11")),
    SONS_SON_RESIDUARY(RuleCategory.RESIDUARY, "Son's sons take the residue as ʿaṣabah by themselves", listOf("Juristic reasoning by analogy to the son")),
    SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE(RuleCategory.RESIDUARY, "Son's sons and son's daughters take the residue together at two to one", listOf("Juristic reasoning by analogy to the son and daughter")),
    FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE(RuleCategory.RESIDUARY, "Full brothers and sisters take the residue together at two to one", listOf("Qur'an 4:176")),
    FULL_BROTHER_RESIDUARY(RuleCategory.RESIDUARY, "Full brothers take the residue as ʿaṣabah by themselves", listOf("Qur'an 4:176")),
    FULL_SISTER_RESIDUARY_WITH_DESCENDANTS(RuleCategory.RESIDUARY, "Full sisters become ʿaṣabah alongside daughters or son's daughters and take the residue", listOf("Sunnah: ruling of Ibn Masʿūd; consensus of the four schools")),
    PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE(RuleCategory.RESIDUARY, "Paternal brothers and sisters take the residue together at two to one", listOf("Juristic reasoning by analogy to full siblings")),
    PATERNAL_BROTHER_RESIDUARY(RuleCategory.RESIDUARY, "Paternal brothers take the residue as ʿaṣabah by themselves", listOf("Juristic reasoning by analogy to full siblings")),
    PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS(RuleCategory.RESIDUARY, "Paternal sisters become ʿaṣabah alongside daughters or son's daughters", listOf("Juristic reasoning by analogy to the full sister")),
    NEPHEW_RESIDUARY(RuleCategory.RESIDUARY, "A brother's son takes the residue as the nearest agnate", listOf("Sunnah: 'give the shares to those entitled, what remains goes to the nearest male'")),
    UNCLE_RESIDUARY(RuleCategory.RESIDUARY, "A paternal uncle takes the residue as the nearest agnate", listOf("Sunnah: 'give the shares to those entitled, what remains goes to the nearest male'")),
    COUSIN_RESIDUARY(RuleCategory.RESIDUARY, "A paternal uncle's son takes the residue as the nearest agnate", listOf("Sunnah: 'give the shares to those entitled, what remains goes to the nearest male'")),

    // ---------------------------------------------------------------- grandfather with siblings
    GRANDFATHER_MUQASAMA(RuleCategory.SPECIAL_CASE, "Grandfather divides with the siblings as though he were a brother", listOf("Position of Maliki, Shafi'i and Hanbali; and of Abu Yusuf and Muhammad")),
    GRANDFATHER_THIRD_WITH_SIBLINGS(RuleCategory.SPECIAL_CASE, "Grandfather takes one third of the estate as more favourable than dividing with the siblings", listOf("Position of Maliki, Shafi'i and Hanbali")),
    GRANDFATHER_SIXTH_WITH_SIBLINGS(RuleCategory.SPECIAL_CASE, "Grandfather takes one sixth as a floor when dividing with the siblings would give him less", listOf("Position of Maliki, Shafi'i and Hanbali")),
    AKDARIYYA_APPLIED(RuleCategory.SPECIAL_CASE, "Al-Akdariyyah: husband, mother, grandfather and one full sister — the sister's half is assigned, then she and the grandfather pool their shares and divide two to one", listOf("Ruling attributed to Zayd ibn Thābit; followed by Maliki, Shafi'i and Hanbali")),
    SIBLINGS_RESIDUE_WITH_GRANDFATHER(RuleCategory.SPECIAL_CASE, "Siblings divide the remainder left after the grandfather has taken his more favourable option", listOf("Position of Maliki, Shafi'i and Hanbali")),

    // ---------------------------------------------------------------- blocking
    BLOCK_SONS_SON_BY_SON(RuleCategory.BLOCKING, "A son excludes the son's son", listOf("Consensus: the nearer descendant excludes the more remote")),
    BLOCK_SONS_DAUGHTER_BY_SON(RuleCategory.BLOCKING, "A son excludes the son's daughter", listOf("Consensus: the nearer descendant excludes the more remote")),
    BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS(RuleCategory.BLOCKING, "Two or more daughters exhaust the two thirds and exclude the son's daughters", listOf("Consensus of the four schools")),
    BLOCK_GRANDFATHER_BY_FATHER(RuleCategory.BLOCKING, "The father excludes the paternal grandfather", listOf("Consensus: the nearer ascendant excludes the more remote")),
    BLOCK_GRANDMOTHER_BY_MOTHER(RuleCategory.BLOCKING, "The mother excludes every grandmother", listOf("Consensus of the four schools")),
    BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER(RuleCategory.BLOCKING, "The father excludes his own mother, the paternal grandmother", listOf("Position of Hanafi, Maliki and Shafi'i; the Hanbali school lets her inherit with him")),
    BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT(RuleCategory.BLOCKING, "Any inheriting descendant excludes the maternal siblings", listOf("Qur'an 4:12: maternal siblings inherit only in kalālah")),
    BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT(RuleCategory.BLOCKING, "The father or paternal grandfather excludes the maternal siblings", listOf("Qur'an 4:12: maternal siblings inherit only in kalālah")),
    BLOCK_SIBLINGS_BY_MALE_DESCENDANT(RuleCategory.BLOCKING, "A son or son's son excludes all siblings", listOf("Qur'an 4:176: siblings inherit only in kalālah")),
    BLOCK_SIBLINGS_BY_FATHER(RuleCategory.BLOCKING, "The father excludes all siblings", listOf("Consensus of the four schools")),
    BLOCK_SIBLINGS_BY_GRANDFATHER(RuleCategory.BLOCKING, "The paternal grandfather excludes all full and paternal siblings", listOf("Position of Abu Hanifa; the other three schools have him share with them instead")),
    BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER(RuleCategory.BLOCKING, "A full brother excludes the paternal siblings", listOf("Consensus: the stronger agnatic tie excludes the weaker")),
    BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS(RuleCategory.BLOCKING, "Two or more full sisters exhaust the two thirds and exclude the paternal sisters", listOf("Consensus of the four schools")),
    BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY(RuleCategory.BLOCKING, "A full sister who has become ʿaṣabah alongside daughters excludes the paternal siblings", listOf("Consensus of the four schools")),
    BLOCK_AGNATE_BY_NEARER_AGNATE(RuleCategory.BLOCKING, "A nearer agnate excludes every more remote agnate", listOf("Sunnah: 'what remains goes to the nearest male relative'")),
    BLOCK_COLLATERAL_BY_MALE_DESCENDANT(RuleCategory.BLOCKING, "A son or son's son excludes nephews, uncles and cousins", listOf("Sunnah: 'what remains goes to the nearest male relative'")),
    BLOCK_COLLATERAL_BY_MALE_ASCENDANT(RuleCategory.BLOCKING, "The father or paternal grandfather excludes nephews, uncles and cousins", listOf("Sunnah: 'what remains goes to the nearest male relative'")),

    // ---------------------------------------------------------------- settlement
    AWL_APPLIED(RuleCategory.SETTLEMENT, "ʿAwl: prescribed shares exceed the estate, so the common denominator is increased and every share is reduced proportionally", listOf("Ruling of ʿUmar ibn al-Khaṭṭāb, adopted by the four schools")),
    RADD_APPLIED(RuleCategory.SETTLEMENT, "Radd: the surplus returns proportionally to the prescribed-share heirs", listOf("Position of Hanafi and Hanbali")),
    RADD_EXCLUDES_SPOUSE(RuleCategory.SETTLEMENT, "A spouse does not participate in radd", listOf("Position of Hanafi and Hanbali")),
    RADD_TO_SPOUSE_AS_SOLE_HEIR(RuleCategory.SETTLEMENT, "The surplus returns to the surviving spouse because no other heir exists", listOf("Later Hanafi practice and codified law in several jurisdictions; requires local confirmation")),
    SURPLUS_TO_TREASURY(RuleCategory.SETTLEMENT, "The surplus passes to the public treasury rather than returning to the heirs", listOf("Classical position of Maliki and Shafi'i")),
    RESIDUE_TO_RESIDUARY(RuleCategory.SETTLEMENT, "The remainder after prescribed shares passes to the residuary heirs", listOf("Qur'an 4:11", "Sunnah")),
    SHARES_EXACTLY_COMPLETE(RuleCategory.SETTLEMENT, "The prescribed shares exactly exhaust the estate", listOf("Engineering invariant")),
    MUSHTARAKA_APPLIED(RuleCategory.SPECIAL_CASE, "Al-Mushtarakah: full brothers join the maternal siblings in their one third", listOf("Position of Maliki and Shafi'i")),
    MUSHTARAKA_NOT_APPLIED(RuleCategory.SPECIAL_CASE, "Al-Ḥimāriyyah: the prescribed shares exhaust the estate and the full brothers receive nothing", listOf("Position of Hanafi and Hanbali")),
    NO_RESIDUE_REMAINING(RuleCategory.SETTLEMENT, "A residuary heir survives but the prescribed shares left nothing to distribute", listOf("Engineering invariant")),
    ;

    val sourceReferences: List<SourceReference> get() = sources.map(::SourceReference)
}

/** A case the engine refuses to answer, rather than guessing. */
enum class DisputedIssueCode(val title: String, val guidance: String) {
    DEEPER_AGNATIC_DESCENDANT(
        "Descendants beyond the son's son",
        "This version models descendants down to the son's son and son's daughter. Great-grandchildren through sons require a scholar-reviewed extension.",
    ),
    DISTANT_KINDRED_REQUIRED(
        "Estate would pass to distant kindred (dhawū al-arḥām)",
        "No prescribed-share or agnatic heir survives. Distribution among distant kindred is not implemented in this version and must be referred to a qualified scholar.",
    ),
    TREASURY_DISPOSITION(
        "Surplus would pass to the public treasury",
        "The selected school does not return the surplus to the heirs. Where no functioning bayt al-māl exists, contemporary scholars differ on the correct disposal; refer this case for a ruling.",
    ),
    NO_HEIR_AT_ALL(
        "No surviving heir is recognised by this rule set",
        "The estate has no heir under the selected school. This requires a ruling on charitable or state disposition.",
    ),
    GRANDFATHER_WITH_MIXED_SIBLINGS(
        "Grandfather together with both full and paternal siblings",
        "When the paternal grandfather coexists with full siblings *and* paternal siblings, the schools that let him share apply al-muʿāddah: the paternal siblings are counted against him in the division and then hand their portion to the full siblings. The variants are not implemented in this version; refer this case for a ruling.",
    ),
    GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT(
        "Grandfather together with siblings and a female descendant",
        "The grandfather takes a prescribed sixth because of the descendant, while the sisters simultaneously become residuaries alongside her. The interaction of the two rules is contested; refer this case for a ruling.",
    ),
    MULTIPLE_GRANDMOTHER_LINES(
        "More than two grandmother lines supplied",
        "The schools differ on how many grandmothers inherit and through which lines. Refer this case for a ruling.",
    ),
}
