package com.zhk.faraid.fixtures

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.DisputedIssueCode
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.HeirType.DAUGHTER
import com.zhk.faraid.core.model.HeirType.FATHER
import com.zhk.faraid.core.model.HeirType.FULL_BROTHER
import com.zhk.faraid.core.model.HeirType.FULL_BROTHERS_SON
import com.zhk.faraid.core.model.HeirType.FULL_PATERNAL_UNCLE
import com.zhk.faraid.core.model.HeirType.FULL_SISTER
import com.zhk.faraid.core.model.HeirType.HUSBAND
import com.zhk.faraid.core.model.HeirType.MATERNAL_BROTHER
import com.zhk.faraid.core.model.HeirType.MATERNAL_GRANDMOTHER
import com.zhk.faraid.core.model.HeirType.MATERNAL_SISTER
import com.zhk.faraid.core.model.HeirType.MOTHER
import com.zhk.faraid.core.model.HeirType.PATERNAL_BROTHER
import com.zhk.faraid.core.model.HeirType.PATERNAL_GRANDFATHER
import com.zhk.faraid.core.model.HeirType.PATERNAL_GRANDMOTHER
import com.zhk.faraid.core.model.HeirType.PATERNAL_SISTER
import com.zhk.faraid.core.model.HeirType.PATERNAL_UNCLE
import com.zhk.faraid.core.model.HeirType.SON
import com.zhk.faraid.core.model.HeirType.SONS_DAUGHTER
import com.zhk.faraid.core.model.HeirType.SONS_SON
import com.zhk.faraid.core.model.HeirType.WIFE
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.SettlementKind
import com.zhk.faraid.core.model.Sex

/**
 * The scholar-review corpus.
 *
 * Every expected value here was worked out from the classical rules by hand and is stated as an
 * exact fraction, independently of the engine. That independence is the point: if a resolver is
 * rewritten and a case still passes, the rewrite preserved the ruling; if it fails, either the code
 * or this table is wrong and a human must decide which.
 *
 * A change to an expected value is a change to a *ruling*. Such a change must be reviewed by the
 * rule-domain reviewer, not merged as an ordinary code fix — the CI gate in
 * `.github/workflows/ci.yml` prints the affected case IDs for exactly this reason.
 */
sealed interface Expectation {

    /** @param shares class-level final shares, keyed by heir type. Omitted heirs must receive zero. */
    data class Shares(
        val shares: Map<HeirType, Fraction>,
        val blocked: Set<HeirType> = emptySet(),
        val settlement: SettlementKind,
        val treasury: Fraction = Fraction.ZERO,
    ) : Expectation

    data class ScholarReview(val code: DisputedIssueCode) : Expectation
}

data class GoldenCase(
    val id: String,
    val description: String,
    val madhhabs: List<Madhhab>,
    val deceasedSex: Sex,
    val estateMinorUnits: Long,
    val heirs: Map<HeirType, Int>,
    val expectation: Expectation,
    val reviewedBy: String? = null,
    val reviewDate: String? = null,
)

private fun fr(n: Long, d: Long) = Fraction.of(n, d)
private val ALL = Madhhab.entries.toList()
private val RADD_SCHOOLS = listOf(Madhhab.HANAFI, Madhhab.HANBALI)
private val TREASURY_SCHOOLS = listOf(Madhhab.MALIKI, Madhhab.SHAFII)
private val SHARING_SCHOOLS = listOf(Madhhab.MALIKI, Madhhab.SHAFII, Madhhab.HANBALI)

/** Default estate: 120,000 minor units, chosen because it divides by 2, 3, 4, 6, 8 and 24. */
private const val E = 120_000L

object GoldenCorpus {

    val cases: List<GoldenCase> = listOf(

        // ---------------------------------------------------------------- spouses
        GoldenCase(
            "G-001", "Husband with a full brother — the husband's one half in the absence of descendants",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), FULL_BROTHER to fr(1, 2)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-002", "Husband with a son — the descendant halves the husband's share to one quarter",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, SON to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 4), SON to fr(3, 4)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-003", "Wife with a full brother — the wife's one quarter in the absence of descendants",
            ALL, Sex.MALE, E, mapOf(WIFE to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 4), FULL_BROTHER to fr(3, 4)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-004", "Wife with a son — the wife's share drops to one eighth",
            ALL, Sex.MALE, E, mapOf(WIFE to 1, SON to 1),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 8), SON to fr(7, 8)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-005", "Two wives with two sons — co-wives divide the single one eighth between them",
            ALL, Sex.MALE, E, mapOf(WIFE to 2, SON to 2),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 8), SON to fr(7, 8)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- descendants
        GoldenCase(
            "G-010", "One daughter with a full brother — she takes one half, he takes the remainder",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(1, 2), FULL_BROTHER to fr(1, 2)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-011", "Three daughters with a full brother — the daughters share two thirds",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 3, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(2, 3), FULL_BROTHER to fr(1, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-012", "One son and one daughter — taʿṣīb at two to one",
            ALL, Sex.MALE, E, mapOf(SON to 1, DAUGHTER to 1),
            Expectation.Shares(
                mapOf(SON to fr(2, 3), DAUGHTER to fr(1, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-013", "Two sons and three daughters — seven equal parts, two to each son",
            ALL, Sex.MALE, E, mapOf(SON to 2, DAUGHTER to 3),
            Expectation.Shares(
                mapOf(SON to fr(4, 7), DAUGHTER to fr(3, 7)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- parents
        GoldenCase(
            "G-020", "Father with a son — the father takes his prescribed one sixth only",
            ALL, Sex.MALE, E, mapOf(FATHER to 1, SON to 1),
            Expectation.Shares(
                mapOf(FATHER to fr(1, 6), SON to fr(5, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-021", "Father with one daughter — one sixth as a prescribed share plus the remainder",
            ALL, Sex.MALE, E, mapOf(FATHER to 1, DAUGHTER to 1),
            Expectation.Shares(
                mapOf(FATHER to fr(1, 2), DAUGHTER to fr(1, 2)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-022", "Mother and father alone — she takes one third, he takes the rest",
            ALL, Sex.MALE, E, mapOf(MOTHER to 1, FATHER to 1),
            Expectation.Shares(
                mapOf(MOTHER to fr(1, 3), FATHER to fr(2, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-023", "Mother with two full brothers — two siblings reduce her to one sixth",
            ALL, Sex.MALE, E, mapOf(MOTHER to 1, FULL_BROTHER to 2),
            Expectation.Shares(
                mapOf(MOTHER to fr(1, 6), FULL_BROTHER to fr(5, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-030", "ʿUmariyyatayn, first case: husband, mother and father",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, MOTHER to 1, FATHER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), MOTHER to fr(1, 6), FATHER to fr(1, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-031", "ʿUmariyyatayn, second case: wife, mother and father",
            ALL, Sex.MALE, E, mapOf(WIFE to 1, MOTHER to 1, FATHER to 1),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 4), MOTHER to fr(1, 4), FATHER to fr(1, 2)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- grandparents
        GoldenCase(
            "G-040", "Paternal grandfather with a son — he stands in the father's place for the one sixth",
            ALL, Sex.MALE, E, mapOf(PATERNAL_GRANDFATHER to 1, SON to 1),
            Expectation.Shares(
                mapOf(PATERNAL_GRANDFATHER to fr(1, 6), SON to fr(5, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-041", "Both grandmothers with a son — they divide the single one sixth",
            ALL, Sex.MALE, E, mapOf(PATERNAL_GRANDMOTHER to 1, MATERNAL_GRANDMOTHER to 1, SON to 1),
            Expectation.Shares(
                mapOf(PATERNAL_GRANDMOTHER to fr(1, 12), MATERNAL_GRANDMOTHER to fr(1, 12), SON to fr(5, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-042", "Mother with a maternal grandmother and a son — the mother excludes the grandmother",
            ALL, Sex.MALE, E, mapOf(MOTHER to 1, MATERNAL_GRANDMOTHER to 1, SON to 1),
            Expectation.Shares(
                mapOf(MOTHER to fr(1, 6), SON to fr(5, 6)),
                blocked = setOf(MATERNAL_GRANDMOTHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-043a", "Father with his own mother — three schools exclude her",
            listOf(Madhhab.HANAFI, Madhhab.MALIKI, Madhhab.SHAFII), Sex.MALE, E,
            mapOf(FATHER to 1, PATERNAL_GRANDMOTHER to 1),
            Expectation.Shares(
                mapOf(FATHER to Fraction.ONE),
                blocked = setOf(PATERNAL_GRANDMOTHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-043b", "Father with his own mother — the Hanbali school lets her take her one sixth",
            listOf(Madhhab.HANBALI), Sex.MALE, E,
            mapOf(FATHER to 1, PATERNAL_GRANDMOTHER to 1),
            Expectation.Shares(
                mapOf(FATHER to fr(5, 6), PATERNAL_GRANDMOTHER to fr(1, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- son's daughters
        GoldenCase(
            "G-050", "One daughter and a son's daughter — the one sixth that completes two thirds",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 1, SONS_DAUGHTER to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(1, 2), SONS_DAUGHTER to fr(1, 6), FULL_BROTHER to fr(1, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-051", "Two daughters exclude the son's daughter when no son's son survives",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 2, SONS_DAUGHTER to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(2, 3), FULL_BROTHER to fr(1, 3)),
                blocked = setOf(SONS_DAUGHTER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-052", "A son's son rescues the son's daughter from exclusion by two daughters",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 2, SONS_DAUGHTER to 1, SONS_SON to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(2, 3), SONS_SON to fr(2, 9), SONS_DAUGHTER to fr(1, 9)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- maternal siblings
        GoldenCase(
            "G-060", "One maternal brother with a full brother — one sixth against five sixths",
            ALL, Sex.MALE, E, mapOf(MATERNAL_BROTHER to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(MATERNAL_BROTHER to fr(1, 6), FULL_BROTHER to fr(5, 6)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-061", "Three maternal siblings share one third equally, brothers and sisters alike",
            ALL, Sex.MALE, E, mapOf(MATERNAL_BROTHER to 2, MATERNAL_SISTER to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(MATERNAL_BROTHER to fr(2, 9), MATERNAL_SISTER to fr(1, 9), FULL_BROTHER to fr(2, 3)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-062", "Husband, mother and one maternal sister — the shares come to exactly one",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, MOTHER to 1, MATERNAL_SISTER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), MOTHER to fr(1, 3), MATERNAL_SISTER to fr(1, 6)),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-063", "A son excludes the maternal siblings entirely",
            ALL, Sex.MALE, E, mapOf(SON to 1, MATERNAL_BROTHER to 2),
            Expectation.Shares(
                mapOf(SON to Fraction.ONE),
                blocked = setOf(MATERNAL_BROTHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- full and paternal sisters
        GoldenCase(
            "G-071", "Two full sisters with a paternal brother and sister — the brother pulls his sister in",
            ALL, Sex.MALE, E, mapOf(FULL_SISTER to 2, PATERNAL_BROTHER to 1, PATERNAL_SISTER to 1),
            Expectation.Shares(
                mapOf(FULL_SISTER to fr(2, 3), PATERNAL_BROTHER to fr(2, 9), PATERNAL_SISTER to fr(1, 9)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-072", "One daughter and one full sister — ʿaṣabah maʿa al-ghayr",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(1, 2), FULL_SISTER to fr(1, 2)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-073", "A full sister made residuary by a daughter excludes the paternal brother",
            ALL, Sex.MALE, E, mapOf(DAUGHTER to 1, FULL_SISTER to 1, PATERNAL_BROTHER to 1),
            Expectation.Shares(
                mapOf(DAUGHTER to fr(1, 2), FULL_SISTER to fr(1, 2)),
                blocked = setOf(PATERNAL_BROTHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- blocking chains
        GoldenCase(
            "G-080", "A son excludes the son's son and every sibling",
            ALL, Sex.MALE, E, mapOf(SON to 1, SONS_SON to 1, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(SON to Fraction.ONE),
                blocked = setOf(SONS_SON, FULL_BROTHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-081", "The father excludes the paternal grandfather",
            ALL, Sex.MALE, E, mapOf(FATHER to 1, PATERNAL_GRANDFATHER to 1, SON to 1),
            Expectation.Shares(
                mapOf(FATHER to fr(1, 6), SON to fr(5, 6)),
                blocked = setOf(PATERNAL_GRANDFATHER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-082", "A full paternal uncle excludes the paternal-only uncle",
            ALL, Sex.MALE, E, mapOf(FULL_PATERNAL_UNCLE to 1, PATERNAL_UNCLE to 1),
            Expectation.Shares(
                mapOf(FULL_PATERNAL_UNCLE to Fraction.ONE),
                blocked = setOf(PATERNAL_UNCLE),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-083", "A brother's son takes the residue after the wife's share",
            ALL, Sex.MALE, E, mapOf(WIFE to 1, FULL_BROTHERS_SON to 1),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 4), FULL_BROTHERS_SON to fr(3, 4)),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),

        // ---------------------------------------------------------------- ʿawl
        GoldenCase(
            "G-090", "ʿAwl from six to seven: husband and two full sisters",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, FULL_SISTER to 2),
            Expectation.Shares(
                mapOf(HUSBAND to fr(3, 7), FULL_SISTER to fr(4, 7)),
                settlement = SettlementKind.AWL,
            ),
        ),
        GoldenCase(
            "G-091", "ʿAwl from six to eight: husband, mother and two full sisters",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, MOTHER to 1, FULL_SISTER to 2),
            Expectation.Shares(
                mapOf(HUSBAND to fr(3, 8), MOTHER to fr(1, 8), FULL_SISTER to fr(1, 2)),
                settlement = SettlementKind.AWL,
            ),
        ),
        GoldenCase(
            "G-092", "ʿAwl from twelve to fifteen: husband, two daughters, mother and father",
            ALL, Sex.FEMALE, E, mapOf(HUSBAND to 1, DAUGHTER to 2, MOTHER to 1, FATHER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 5), DAUGHTER to fr(8, 15), MOTHER to fr(2, 15), FATHER to fr(2, 15)),
                settlement = SettlementKind.AWL,
            ),
        ),

        // ---------------------------------------------------------------- radd and the treasury
        GoldenCase(
            "G-100a", "Radd: mother and one daughter, surplus returned in proportion",
            RADD_SCHOOLS, Sex.MALE, E, mapOf(MOTHER to 1, DAUGHTER to 1),
            Expectation.Shares(
                mapOf(MOTHER to fr(1, 4), DAUGHTER to fr(3, 4)),
                settlement = SettlementKind.RADD,
            ),
        ),
        GoldenCase(
            "G-100b", "No radd: the same case sends the surplus to the treasury",
            TREASURY_SCHOOLS, Sex.MALE, E, mapOf(MOTHER to 1, DAUGHTER to 1),
            Expectation.Shares(
                mapOf(MOTHER to fr(1, 6), DAUGHTER to fr(1, 2)),
                settlement = SettlementKind.SURPLUS_TO_TREASURY,
                treasury = fr(1, 3),
            ),
        ),
        GoldenCase(
            "G-101a", "Radd never reaches the spouse: husband with a son's daughter",
            RADD_SCHOOLS, Sex.FEMALE, E, mapOf(HUSBAND to 1, SONS_DAUGHTER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 4), SONS_DAUGHTER to fr(3, 4)),
                settlement = SettlementKind.RADD,
            ),
        ),
        GoldenCase(
            "G-102a", "A sole surviving wife takes the whole estate under later Hanafi practice",
            listOf(Madhhab.HANAFI), Sex.MALE, E, mapOf(WIFE to 1),
            Expectation.Shares(
                mapOf(WIFE to Fraction.ONE),
                settlement = SettlementKind.RADD,
            ),
        ),
        GoldenCase(
            "G-102b", "A sole surviving wife keeps only her quarter under the other three schools",
            listOf(Madhhab.MALIKI, Madhhab.SHAFII, Madhhab.HANBALI), Sex.MALE, E, mapOf(WIFE to 1),
            Expectation.Shares(
                mapOf(WIFE to fr(1, 4)),
                settlement = SettlementKind.SURPLUS_TO_TREASURY,
                treasury = fr(3, 4),
            ),
        ),
        GoldenCase(
            "G-103a", "Radd between two sisters: one full and one paternal",
            RADD_SCHOOLS, Sex.MALE, E, mapOf(FULL_SISTER to 1, PATERNAL_SISTER to 1),
            Expectation.Shares(
                mapOf(FULL_SISTER to fr(3, 4), PATERNAL_SISTER to fr(1, 4)),
                settlement = SettlementKind.RADD,
            ),
        ),

        // ---------------------------------------------------------------- al-Mushtarakah
        GoldenCase(
            "G-110a", "Al-Ḥimāriyyah: the full brother receives nothing",
            RADD_SCHOOLS, Sex.FEMALE, E,
            mapOf(HUSBAND to 1, MOTHER to 1, MATERNAL_BROTHER to 2, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), MOTHER to fr(1, 6), MATERNAL_BROTHER to fr(1, 3)),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-110b", "Al-Mushtarakah: the full brother joins the maternal siblings in their third",
            TREASURY_SCHOOLS, Sex.FEMALE, E,
            mapOf(HUSBAND to 1, MOTHER to 1, MATERNAL_BROTHER to 2, FULL_BROTHER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), MOTHER to fr(1, 6), MATERNAL_BROTHER to fr(2, 9), FULL_BROTHER to fr(1, 9)),
                settlement = SettlementKind.EXACT,
            ),
        ),

        // ---------------------------------------------------------------- grandfather with siblings
        GoldenCase(
            "G-120a", "Grandfather and one full sister — the Hanafi school excludes her",
            listOf(Madhhab.HANAFI), Sex.MALE, E, mapOf(PATERNAL_GRANDFATHER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                mapOf(PATERNAL_GRANDFATHER to Fraction.ONE),
                blocked = setOf(FULL_SISTER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-120b", "Grandfather and one full sister — muqāsamah gives him two thirds",
            SHARING_SCHOOLS, Sex.MALE, E, mapOf(PATERNAL_GRANDFATHER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                mapOf(PATERNAL_GRANDFATHER to fr(2, 3), FULL_SISTER to fr(1, 3)),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-121", "Husband, grandfather and one full sister — one third of the remainder wins",
            SHARING_SCHOOLS, Sex.FEMALE, E,
            mapOf(HUSBAND to 1, PATERNAL_GRANDFATHER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                mapOf(HUSBAND to fr(1, 2), PATERNAL_GRANDFATHER to fr(1, 3), FULL_SISTER to fr(1, 6)),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-122a", "Al-Akdariyyah — base twenty-seven",
            SHARING_SCHOOLS, Sex.FEMALE, E,
            mapOf(HUSBAND to 1, MOTHER to 1, PATERNAL_GRANDFATHER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                mapOf(
                    HUSBAND to fr(9, 27), MOTHER to fr(6, 27),
                    PATERNAL_GRANDFATHER to fr(8, 27), FULL_SISTER to fr(4, 27),
                ),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-122b", "The same heirs under the Hanafi school — the sister is simply excluded",
            listOf(Madhhab.HANAFI), Sex.FEMALE, E,
            mapOf(HUSBAND to 1, MOTHER to 1, PATERNAL_GRANDFATHER to 1, FULL_SISTER to 1),
            Expectation.Shares(
                // The grandfather has no descendant to give him a prescribed sixth here; he takes the
                // sixth that is left over as the residuary, which is a different settlement path.
                mapOf(HUSBAND to fr(1, 2), MOTHER to fr(1, 3), PATERNAL_GRANDFATHER to fr(1, 6)),
                blocked = setOf(FULL_SISTER),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-123", "Husband, mother, grandfather and three full brothers — the one sixth floor wins",
            SHARING_SCHOOLS, Sex.FEMALE, E,
            mapOf(HUSBAND to 1, MOTHER to 1, PATERNAL_GRANDFATHER to 1, FULL_BROTHER to 3),
            Expectation.Shares(
                mapOf(
                    HUSBAND to fr(1, 2), MOTHER to fr(1, 6),
                    PATERNAL_GRANDFATHER to fr(1, 6), FULL_BROTHER to fr(1, 6),
                ),
                settlement = SettlementKind.EXACT,
            ),
        ),
        GoldenCase(
            "G-124", "Grandfather with both full and paternal brothers — refused pending review",
            SHARING_SCHOOLS, Sex.MALE, E,
            mapOf(PATERNAL_GRANDFATHER to 1, FULL_BROTHER to 1, PATERNAL_BROTHER to 1),
            Expectation.ScholarReview(DisputedIssueCode.GRANDFATHER_WITH_MIXED_SIBLINGS),
        ),
        GoldenCase(
            "G-125", "Five full sisters with the grandfather — one third caps the sisters at two thirds",
            SHARING_SCHOOLS, Sex.MALE, E, mapOf(PATERNAL_GRANDFATHER to 1, FULL_SISTER to 5),
            Expectation.Shares(
                mapOf(PATERNAL_GRANDFATHER to fr(1, 3), FULL_SISTER to fr(2, 3)),
                settlement = SettlementKind.EXACT,
            ),
        ),

        // ---------------------------------------------------------------- money conservation
        GoldenCase(
            "G-140", "Three sons dividing an amount that does not divide by three",
            ALL, Sex.MALE, 100L, mapOf(SON to 3),
            Expectation.Shares(
                mapOf(SON to Fraction.ONE),
                settlement = SettlementKind.RESIDUE_DISTRIBUTED,
            ),
        ),
        GoldenCase(
            "G-141", "ʿAwl over sevenths against a decimal estate",
            ALL, Sex.FEMALE, 10_000L, mapOf(HUSBAND to 1, FULL_SISTER to 2),
            Expectation.Shares(
                mapOf(HUSBAND to fr(3, 7), FULL_SISTER to fr(4, 7)),
                settlement = SettlementKind.AWL,
            ),
        ),
    )

    fun byId(id: String): GoldenCase = cases.first { it.id == id }
}
