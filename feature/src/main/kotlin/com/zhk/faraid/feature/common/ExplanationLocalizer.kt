package com.zhk.faraid.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.BlockedHeir
import com.zhk.faraid.core.model.CalculationStage
import com.zhk.faraid.core.model.DisputedIssue
import com.zhk.faraid.core.model.DisputedIssueCode
import com.zhk.faraid.core.model.HeirAllocation
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.SettlementInfo
import com.zhk.faraid.core.model.SettlementKind
import com.zhk.faraid.core.model.ValidationError
import com.zhk.faraid.feature.R

private val SETTLEMENT_CODES = setOf(
    RuleCode.AWL_APPLIED,
    RuleCode.RADD_APPLIED,
    RuleCode.RADD_EXCLUDES_SPOUSE,
    RuleCode.SHARES_EXACTLY_COMPLETE,
    RuleCode.RESIDUE_TO_RESIDUARY,
)

@Composable
fun HeirType.localizedName(): String = stringResource(
    when (this) {
        HeirType.HUSBAND -> R.string.heir_name_husband
        HeirType.WIFE -> R.string.heir_name_wife
        HeirType.FATHER -> R.string.heir_name_father
        HeirType.MOTHER -> R.string.heir_name_mother
        HeirType.PATERNAL_GRANDFATHER -> R.string.heir_name_paternal_grandfather
        HeirType.PATERNAL_GRANDMOTHER -> R.string.heir_name_paternal_grandmother
        HeirType.MATERNAL_GRANDMOTHER -> R.string.heir_name_maternal_grandmother
        HeirType.SON -> R.string.heir_name_son
        HeirType.DAUGHTER -> R.string.heir_name_daughter
        HeirType.SONS_SON -> R.string.heir_name_sons_son
        HeirType.SONS_DAUGHTER -> R.string.heir_name_sons_daughter
        HeirType.MATERNAL_BROTHER -> R.string.heir_name_maternal_brother
        HeirType.MATERNAL_SISTER -> R.string.heir_name_maternal_sister
        HeirType.FULL_BROTHER -> R.string.heir_name_full_brother
        HeirType.FULL_SISTER -> R.string.heir_name_full_sister
        HeirType.PATERNAL_BROTHER -> R.string.heir_name_paternal_brother
        HeirType.PATERNAL_SISTER -> R.string.heir_name_paternal_sister
        HeirType.FULL_BROTHERS_SON -> R.string.heir_name_full_brothers_son
        HeirType.PATERNAL_BROTHERS_SON -> R.string.heir_name_paternal_brothers_son
        HeirType.FULL_PATERNAL_UNCLE -> R.string.heir_name_full_paternal_uncle
        HeirType.PATERNAL_UNCLE -> R.string.heir_name_paternal_uncle
        HeirType.FULL_PATERNAL_UNCLES_SON -> R.string.heir_name_full_paternal_uncles_son
        HeirType.PATERNAL_UNCLES_SON -> R.string.heir_name_paternal_uncles_son
    },
)

@Composable
fun HeirType.localizedWithCount(count: Int): String =
    if (count > 1) stringResource(R.string.heir_count_paren, localizedName(), count) else localizedName()

@Composable
fun HeirType.localizedChip(count: Int): String {
    val name = localizedName()
    val lead = if (count > 1) stringResource(R.string.heir_times, name, count) else name
    return "$lead  ·  $arabicName"
}

@Composable
fun localizedRuleCatalogLines(codes: List<RuleCode>): String {
    val lines = ArrayList<String>(codes.size)
    for (code in codes) {
        lines += "• ${code.localizedTitle()}\n  (${code.name}) — ${code.sources.joinToString("; ")}"
    }
    return lines.joinToString("\n")
}

@Composable
fun RuleCode.localizedTitle(): String = stringResource(titleRes())

@Composable
fun CalculationStage.localizedName(): String = stringResource(
    when (this) {
        CalculationStage.VALIDATE -> R.string.stage_validate
        CalculationStage.DERIVE_FACTS -> R.string.stage_derive_facts
        CalculationStage.BLOCKING -> R.string.stage_blocking
        CalculationStage.FIXED_SHARES -> R.string.stage_fixed_shares
        CalculationStage.RESIDUARY -> R.string.stage_residuary
        CalculationStage.SETTLEMENT -> R.string.stage_settlement
        CalculationStage.NORMALIZE -> R.string.stage_normalize
        CalculationStage.MONEY -> R.string.stage_money
        CalculationStage.EXPLAIN -> R.string.stage_explain
    },
)

@Composable
fun localizedAllocationExplanation(allocation: HeirAllocation): String {
    val contentCodes = allocation.ruleCodes.filter { it !in SETTLEMENT_CODES }.ifEmpty { allocation.ruleCodes }
    val parts = LinkedHashSet<String>()
    for (code in contentCodes.distinct()) {
        parts += code.localizedExplanation(count = allocation.count, share = allocation.finalShare)
    }
    if (RuleCode.RADD_APPLIED in allocation.ruleCodes &&
        allocation.originalShare != allocation.finalShare &&
        allocation.originalShare.isPositive
    ) {
        parts += stringResource(R.string.explain_radd_raised, allocation.finalShare.toString())
    }
    if (RuleCode.AWL_APPLIED in allocation.ruleCodes &&
        allocation.originalShare != allocation.finalShare &&
        allocation.originalShare.isPositive
    ) {
        parts += stringResource(
            R.string.explain_awl_reduced,
            allocation.originalShare.toString(),
            allocation.finalShare.toString(),
        )
    }
    return parts.filter { it.isNotBlank() }.joinToString(" ").ifBlank { allocation.explanation }
}

@Composable
fun localizedBlockedExplanation(blocked: BlockedHeir): String =
    blocked.ruleCode.localizedExplanation(count = blocked.count).ifBlank { blocked.explanation }

@Composable
fun localizedSettlementExplanation(
    settlement: SettlementInfo,
    madhhabName: String,
    spouseTakesNoRadd: Boolean,
): String {
    val prescribed = settlement.prescribedTotalBeforeSettlement.toString()
    val surplus = (Fraction.ONE - settlement.prescribedTotalBeforeSettlement).toString()
    return when (settlement.ruleCode) {
        RuleCode.AWL_APPLIED -> stringResource(
            R.string.explain_settlement_awl,
            prescribed,
            settlement.baseDenominator.toString(),
            settlement.adjustedDenominator.toString(),
        )
        RuleCode.SHARES_EXACTLY_COMPLETE -> stringResource(R.string.explain_settlement_exact)
        RuleCode.RESIDUE_TO_RESIDUARY -> stringResource(R.string.explain_settlement_residue, prescribed, surplus)
        RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR -> stringResource(R.string.explain_settlement_radd_spouse_sole, surplus)
        RuleCode.RADD_APPLIED -> stringResource(
            if (spouseTakesNoRadd) R.string.explain_settlement_radd_spouse_excepted else R.string.explain_settlement_radd,
            prescribed,
            madhhabName,
            surplus,
        )
        RuleCode.SURPLUS_TO_TREASURY -> stringResource(
            R.string.explain_settlement_treasury,
            prescribed,
            madhhabName,
            surplus,
        )
        else -> when (settlement.kind) {
            SettlementKind.EXACT -> stringResource(R.string.explain_settlement_exact)
            SettlementKind.RESIDUE_DISTRIBUTED -> stringResource(R.string.explain_settlement_residue, prescribed, surplus)
            SettlementKind.AWL -> stringResource(
                R.string.explain_settlement_awl,
                prescribed,
                settlement.baseDenominator.toString(),
                settlement.adjustedDenominator.toString(),
            )
            SettlementKind.RADD -> stringResource(R.string.explain_settlement_radd, prescribed, madhhabName, surplus)
            SettlementKind.SURPLUS_TO_TREASURY -> stringResource(
                R.string.explain_settlement_treasury,
                prescribed,
                madhhabName,
                surplus,
            )
        }
    }
}

@Composable
fun localizedDisputedTitle(issue: DisputedIssue): String = stringResource(issue.code.titleRes())

@Composable
fun localizedDisputedBody(issue: DisputedIssue): String = stringResource(issue.code.bodyRes())

@Composable
fun localizedValidation(error: ValidationError): String {
    val heir = error.heir?.localizedName()
    return when (error.code) {
        RuleCode.NO_ELIGIBLE_HEIRS -> stringResource(R.string.valid_no_heirs)
        RuleCode.INVALID_SPOUSE_FOR_SEX -> when (error.heir) {
            HeirType.HUSBAND -> stringResource(R.string.valid_husband_for_male)
            HeirType.WIFE -> stringResource(R.string.valid_wife_for_female)
            else -> stringResource(R.string.valid_both_spouses)
        }
        RuleCode.IMPOSSIBLE_ASCENDANT_COMBINATION ->
            stringResource(R.string.valid_only_one, heir ?: "")
        RuleCode.INVALID_HEIR_COUNT -> {
            val name = heir ?: ""
            if (error.message.contains("cannot be negative")) {
                stringResource(R.string.valid_count_negative, name)
            } else {
                val max = error.heir?.maxCount ?: 0
                val entered = Regex("""but (\d+) were entered""")
                    .find(error.message)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: max
                stringResource(R.string.valid_count_max, max, name, entered)
            }
        }
        else -> error.message.ifBlank { stringResource(R.string.valid_generic) }
    }
}

@Composable
fun RuleCode.localizedExplanation(count: Int = 1, share: Fraction? = null): String = when (this) {
    RuleCode.HUSBAND_HALF_NO_DESCENDANT -> stringResource(R.string.explain_HUSBAND_HALF_NO_DESCENDANT)
    RuleCode.HUSBAND_QUARTER_WITH_DESCENDANT -> stringResource(R.string.explain_HUSBAND_QUARTER_WITH_DESCENDANT)
    RuleCode.WIFE_QUARTER_NO_DESCENDANT -> if (count > 1) {
        stringResource(R.string.explain_WIFE_QUARTER_NO_DESCENDANT_plural, count)
    } else {
        stringResource(R.string.explain_WIFE_QUARTER_NO_DESCENDANT)
    }
    RuleCode.WIFE_EIGHTH_WITH_DESCENDANT -> if (count > 1) {
        stringResource(R.string.explain_WIFE_EIGHTH_WITH_DESCENDANT_plural, count)
    } else {
        stringResource(R.string.explain_WIFE_EIGHTH_WITH_DESCENDANT)
    }
    RuleCode.FATHER_SIXTH_WITH_MALE_DESCENDANT -> stringResource(R.string.explain_FATHER_SIXTH_WITH_MALE_DESCENDANT)
    RuleCode.FATHER_SIXTH_PLUS_RESIDUE -> stringResource(R.string.explain_FATHER_SIXTH_PLUS_RESIDUE)
    RuleCode.FATHER_RESIDUARY_NO_DESCENDANT -> stringResource(R.string.explain_FATHER_RESIDUARY_NO_DESCENDANT)
    RuleCode.MOTHER_SIXTH_WITH_DESCENDANT -> stringResource(R.string.explain_MOTHER_SIXTH_WITH_DESCENDANT)
    RuleCode.MOTHER_SIXTH_WITH_SIBLINGS -> stringResource(R.string.explain_MOTHER_SIXTH_WITH_SIBLINGS)
    RuleCode.MOTHER_THIRD -> stringResource(R.string.explain_MOTHER_THIRD)
    RuleCode.MOTHER_THIRD_OF_REMAINDER -> stringResource(
        R.string.explain_MOTHER_THIRD_OF_REMAINDER,
        (share ?: Fraction.ONE_SIXTH).toString(),
    )
    RuleCode.GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT -> stringResource(R.string.explain_GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT)
    RuleCode.GRANDFATHER_SIXTH_PLUS_RESIDUE -> stringResource(R.string.explain_GRANDFATHER_SIXTH_PLUS_RESIDUE)
    RuleCode.GRANDFATHER_RESIDUARY_NO_DESCENDANT -> stringResource(R.string.explain_GRANDFATHER_RESIDUARY_NO_DESCENDANT)
    RuleCode.GRANDMOTHER_SIXTH -> stringResource(R.string.explain_GRANDMOTHER_SIXTH)
    RuleCode.GRANDMOTHERS_SHARE_SIXTH -> stringResource(R.string.explain_GRANDMOTHERS_SHARE_SIXTH)
    RuleCode.DAUGHTER_HALF_SINGLE -> stringResource(R.string.explain_DAUGHTER_HALF_SINGLE)
    RuleCode.DAUGHTERS_TWO_THIRDS -> stringResource(R.string.explain_DAUGHTERS_TWO_THIRDS, count)
    RuleCode.SONS_DAUGHTER_HALF_SINGLE -> stringResource(R.string.explain_SONS_DAUGHTER_HALF_SINGLE)
    RuleCode.SONS_DAUGHTERS_TWO_THIRDS -> stringResource(R.string.explain_SONS_DAUGHTERS_TWO_THIRDS)
    RuleCode.SONS_DAUGHTER_SIXTH_COMPLETION -> stringResource(R.string.explain_SONS_DAUGHTER_SIXTH_COMPLETION)
    RuleCode.MATERNAL_SIBLING_SIXTH -> stringResource(R.string.explain_MATERNAL_SIBLING_SIXTH)
    RuleCode.MATERNAL_SIBLINGS_THIRD -> stringResource(R.string.explain_MATERNAL_SIBLINGS_THIRD)
    RuleCode.FULL_SISTER_HALF_SINGLE -> stringResource(R.string.explain_FULL_SISTER_HALF_SINGLE)
    RuleCode.FULL_SISTERS_TWO_THIRDS -> stringResource(R.string.explain_FULL_SISTERS_TWO_THIRDS, count)
    RuleCode.PATERNAL_SISTER_HALF_SINGLE -> stringResource(R.string.explain_PATERNAL_SISTER_HALF_SINGLE)
    RuleCode.PATERNAL_SISTERS_TWO_THIRDS -> stringResource(R.string.explain_PATERNAL_SISTERS_TWO_THIRDS)
    RuleCode.PATERNAL_SISTER_SIXTH_COMPLETION -> stringResource(R.string.explain_PATERNAL_SISTER_SIXTH_COMPLETION)
    RuleCode.SON_RESIDUARY -> stringResource(R.string.explain_SON_RESIDUARY)
    RuleCode.CHILDREN_RESIDUARY_TWO_TO_ONE -> stringResource(R.string.explain_CHILDREN_RESIDUARY_TWO_TO_ONE)
    RuleCode.SONS_SON_RESIDUARY -> stringResource(R.string.explain_SONS_SON_RESIDUARY)
    RuleCode.SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE -> stringResource(R.string.explain_SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE)
    RuleCode.FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE -> stringResource(R.string.explain_FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE)
    RuleCode.FULL_BROTHER_RESIDUARY -> stringResource(R.string.explain_FULL_BROTHER_RESIDUARY)
    RuleCode.FULL_SISTER_RESIDUARY_WITH_DESCENDANTS -> stringResource(R.string.explain_FULL_SISTER_RESIDUARY_WITH_DESCENDANTS)
    RuleCode.PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE -> stringResource(R.string.explain_PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE)
    RuleCode.PATERNAL_BROTHER_RESIDUARY -> stringResource(R.string.explain_PATERNAL_BROTHER_RESIDUARY)
    RuleCode.PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS -> stringResource(R.string.explain_PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS)
    RuleCode.NEPHEW_RESIDUARY -> stringResource(R.string.explain_NEPHEW_RESIDUARY)
    RuleCode.UNCLE_RESIDUARY -> stringResource(R.string.explain_UNCLE_RESIDUARY)
    RuleCode.COUSIN_RESIDUARY -> stringResource(R.string.explain_COUSIN_RESIDUARY)
    RuleCode.GRANDFATHER_MUQASAMA -> stringResource(R.string.explain_GRANDFATHER_MUQASAMA)
    RuleCode.GRANDFATHER_THIRD_WITH_SIBLINGS -> stringResource(R.string.explain_GRANDFATHER_THIRD_WITH_SIBLINGS)
    RuleCode.GRANDFATHER_SIXTH_WITH_SIBLINGS -> stringResource(R.string.explain_GRANDFATHER_SIXTH_WITH_SIBLINGS)
    RuleCode.AKDARIYYA_APPLIED -> stringResource(R.string.explain_AKDARIYYA_APPLIED)
    RuleCode.SIBLINGS_RESIDUE_WITH_GRANDFATHER -> stringResource(R.string.explain_SIBLINGS_RESIDUE_WITH_GRANDFATHER)
    RuleCode.BLOCK_SONS_SON_BY_SON -> stringResource(R.string.explain_BLOCK_SONS_SON_BY_SON)
    RuleCode.BLOCK_SONS_DAUGHTER_BY_SON -> stringResource(R.string.explain_BLOCK_SONS_DAUGHTER_BY_SON)
    RuleCode.BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS -> stringResource(R.string.explain_BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS)
    RuleCode.BLOCK_GRANDFATHER_BY_FATHER -> stringResource(R.string.explain_BLOCK_GRANDFATHER_BY_FATHER)
    RuleCode.BLOCK_GRANDMOTHER_BY_MOTHER -> stringResource(R.string.explain_BLOCK_GRANDMOTHER_BY_MOTHER)
    RuleCode.BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER -> stringResource(R.string.explain_BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER)
    RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT -> stringResource(R.string.explain_BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT)
    RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT -> stringResource(R.string.explain_BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT)
    RuleCode.BLOCK_SIBLINGS_BY_MALE_DESCENDANT -> stringResource(R.string.explain_BLOCK_SIBLINGS_BY_MALE_DESCENDANT)
    RuleCode.BLOCK_SIBLINGS_BY_FATHER -> stringResource(R.string.explain_BLOCK_SIBLINGS_BY_FATHER)
    RuleCode.BLOCK_SIBLINGS_BY_GRANDFATHER -> stringResource(R.string.explain_BLOCK_SIBLINGS_BY_GRANDFATHER)
    RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER -> stringResource(R.string.explain_BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER)
    RuleCode.BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS -> stringResource(R.string.explain_BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS)
    RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY -> stringResource(R.string.explain_BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY)
    RuleCode.BLOCK_AGNATE_BY_NEARER_AGNATE -> stringResource(R.string.explain_BLOCK_AGNATE_BY_NEARER_AGNATE)
    RuleCode.BLOCK_COLLATERAL_BY_MALE_DESCENDANT -> stringResource(R.string.explain_BLOCK_COLLATERAL_BY_MALE_DESCENDANT)
    RuleCode.BLOCK_COLLATERAL_BY_MALE_ASCENDANT -> stringResource(R.string.explain_BLOCK_COLLATERAL_BY_MALE_ASCENDANT)
    RuleCode.MUSHTARAKA_APPLIED -> stringResource(R.string.explain_MUSHTARAKA_APPLIED)
    RuleCode.MUSHTARAKA_NOT_APPLIED -> stringResource(R.string.explain_MUSHTARAKA_NOT_APPLIED)
    RuleCode.NO_RESIDUE_REMAINING -> stringResource(R.string.explain_NO_RESIDUE_REMAINING)
    RuleCode.RADD_EXCLUDES_SPOUSE -> stringResource(R.string.explain_RADD_EXCLUDES_SPOUSE)
    RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR -> stringResource(R.string.explain_RADD_TO_SPOUSE_AS_SOLE_HEIR)
    RuleCode.RADD_APPLIED, RuleCode.AWL_APPLIED, RuleCode.SURPLUS_TO_TREASURY,
    RuleCode.RESIDUE_TO_RESIDUARY, RuleCode.SHARES_EXACTLY_COMPLETE,
    RuleCode.INVALID_HEIR_COUNT, RuleCode.INVALID_SPOUSE_FOR_SEX, RuleCode.INVALID_ESTATE,
    RuleCode.NO_ELIGIBLE_HEIRS, RuleCode.IMPOSSIBLE_ASCENDANT_COMBINATION,
    -> ""
}

private fun RuleCode.titleRes(): Int = when (this) {
    RuleCode.INVALID_HEIR_COUNT -> R.string.rule_title_INVALID_HEIR_COUNT
    RuleCode.INVALID_SPOUSE_FOR_SEX -> R.string.rule_title_INVALID_SPOUSE_FOR_SEX
    RuleCode.INVALID_ESTATE -> R.string.rule_title_INVALID_ESTATE
    RuleCode.NO_ELIGIBLE_HEIRS -> R.string.rule_title_NO_ELIGIBLE_HEIRS
    RuleCode.IMPOSSIBLE_ASCENDANT_COMBINATION -> R.string.rule_title_IMPOSSIBLE_ASCENDANT_COMBINATION
    RuleCode.HUSBAND_HALF_NO_DESCENDANT -> R.string.rule_title_HUSBAND_HALF_NO_DESCENDANT
    RuleCode.HUSBAND_QUARTER_WITH_DESCENDANT -> R.string.rule_title_HUSBAND_QUARTER_WITH_DESCENDANT
    RuleCode.WIFE_QUARTER_NO_DESCENDANT -> R.string.rule_title_WIFE_QUARTER_NO_DESCENDANT
    RuleCode.WIFE_EIGHTH_WITH_DESCENDANT -> R.string.rule_title_WIFE_EIGHTH_WITH_DESCENDANT
    RuleCode.FATHER_SIXTH_WITH_MALE_DESCENDANT -> R.string.rule_title_FATHER_SIXTH_WITH_MALE_DESCENDANT
    RuleCode.FATHER_SIXTH_PLUS_RESIDUE -> R.string.rule_title_FATHER_SIXTH_PLUS_RESIDUE
    RuleCode.FATHER_RESIDUARY_NO_DESCENDANT -> R.string.rule_title_FATHER_RESIDUARY_NO_DESCENDANT
    RuleCode.MOTHER_SIXTH_WITH_DESCENDANT -> R.string.rule_title_MOTHER_SIXTH_WITH_DESCENDANT
    RuleCode.MOTHER_SIXTH_WITH_SIBLINGS -> R.string.rule_title_MOTHER_SIXTH_WITH_SIBLINGS
    RuleCode.MOTHER_THIRD -> R.string.rule_title_MOTHER_THIRD
    RuleCode.MOTHER_THIRD_OF_REMAINDER -> R.string.rule_title_MOTHER_THIRD_OF_REMAINDER
    RuleCode.GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT -> R.string.rule_title_GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT
    RuleCode.GRANDFATHER_SIXTH_PLUS_RESIDUE -> R.string.rule_title_GRANDFATHER_SIXTH_PLUS_RESIDUE
    RuleCode.GRANDFATHER_RESIDUARY_NO_DESCENDANT -> R.string.rule_title_GRANDFATHER_RESIDUARY_NO_DESCENDANT
    RuleCode.GRANDMOTHER_SIXTH -> R.string.rule_title_GRANDMOTHER_SIXTH
    RuleCode.GRANDMOTHERS_SHARE_SIXTH -> R.string.rule_title_GRANDMOTHERS_SHARE_SIXTH
    RuleCode.DAUGHTER_HALF_SINGLE -> R.string.rule_title_DAUGHTER_HALF_SINGLE
    RuleCode.DAUGHTERS_TWO_THIRDS -> R.string.rule_title_DAUGHTERS_TWO_THIRDS
    RuleCode.SONS_DAUGHTER_HALF_SINGLE -> R.string.rule_title_SONS_DAUGHTER_HALF_SINGLE
    RuleCode.SONS_DAUGHTERS_TWO_THIRDS -> R.string.rule_title_SONS_DAUGHTERS_TWO_THIRDS
    RuleCode.SONS_DAUGHTER_SIXTH_COMPLETION -> R.string.rule_title_SONS_DAUGHTER_SIXTH_COMPLETION
    RuleCode.MATERNAL_SIBLING_SIXTH -> R.string.rule_title_MATERNAL_SIBLING_SIXTH
    RuleCode.MATERNAL_SIBLINGS_THIRD -> R.string.rule_title_MATERNAL_SIBLINGS_THIRD
    RuleCode.FULL_SISTER_HALF_SINGLE -> R.string.rule_title_FULL_SISTER_HALF_SINGLE
    RuleCode.FULL_SISTERS_TWO_THIRDS -> R.string.rule_title_FULL_SISTERS_TWO_THIRDS
    RuleCode.PATERNAL_SISTER_HALF_SINGLE -> R.string.rule_title_PATERNAL_SISTER_HALF_SINGLE
    RuleCode.PATERNAL_SISTERS_TWO_THIRDS -> R.string.rule_title_PATERNAL_SISTERS_TWO_THIRDS
    RuleCode.PATERNAL_SISTER_SIXTH_COMPLETION -> R.string.rule_title_PATERNAL_SISTER_SIXTH_COMPLETION
    RuleCode.SON_RESIDUARY -> R.string.rule_title_SON_RESIDUARY
    RuleCode.CHILDREN_RESIDUARY_TWO_TO_ONE -> R.string.rule_title_CHILDREN_RESIDUARY_TWO_TO_ONE
    RuleCode.SONS_SON_RESIDUARY -> R.string.rule_title_SONS_SON_RESIDUARY
    RuleCode.SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE -> R.string.rule_title_SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE
    RuleCode.FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE -> R.string.rule_title_FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE
    RuleCode.FULL_BROTHER_RESIDUARY -> R.string.rule_title_FULL_BROTHER_RESIDUARY
    RuleCode.FULL_SISTER_RESIDUARY_WITH_DESCENDANTS -> R.string.rule_title_FULL_SISTER_RESIDUARY_WITH_DESCENDANTS
    RuleCode.PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE -> R.string.rule_title_PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE
    RuleCode.PATERNAL_BROTHER_RESIDUARY -> R.string.rule_title_PATERNAL_BROTHER_RESIDUARY
    RuleCode.PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS -> R.string.rule_title_PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS
    RuleCode.NEPHEW_RESIDUARY -> R.string.rule_title_NEPHEW_RESIDUARY
    RuleCode.UNCLE_RESIDUARY -> R.string.rule_title_UNCLE_RESIDUARY
    RuleCode.COUSIN_RESIDUARY -> R.string.rule_title_COUSIN_RESIDUARY
    RuleCode.GRANDFATHER_MUQASAMA -> R.string.rule_title_GRANDFATHER_MUQASAMA
    RuleCode.GRANDFATHER_THIRD_WITH_SIBLINGS -> R.string.rule_title_GRANDFATHER_THIRD_WITH_SIBLINGS
    RuleCode.GRANDFATHER_SIXTH_WITH_SIBLINGS -> R.string.rule_title_GRANDFATHER_SIXTH_WITH_SIBLINGS
    RuleCode.AKDARIYYA_APPLIED -> R.string.rule_title_AKDARIYYA_APPLIED
    RuleCode.SIBLINGS_RESIDUE_WITH_GRANDFATHER -> R.string.rule_title_SIBLINGS_RESIDUE_WITH_GRANDFATHER
    RuleCode.BLOCK_SONS_SON_BY_SON -> R.string.rule_title_BLOCK_SONS_SON_BY_SON
    RuleCode.BLOCK_SONS_DAUGHTER_BY_SON -> R.string.rule_title_BLOCK_SONS_DAUGHTER_BY_SON
    RuleCode.BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS -> R.string.rule_title_BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS
    RuleCode.BLOCK_GRANDFATHER_BY_FATHER -> R.string.rule_title_BLOCK_GRANDFATHER_BY_FATHER
    RuleCode.BLOCK_GRANDMOTHER_BY_MOTHER -> R.string.rule_title_BLOCK_GRANDMOTHER_BY_MOTHER
    RuleCode.BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER -> R.string.rule_title_BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER
    RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT -> R.string.rule_title_BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT
    RuleCode.BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT -> R.string.rule_title_BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT
    RuleCode.BLOCK_SIBLINGS_BY_MALE_DESCENDANT -> R.string.rule_title_BLOCK_SIBLINGS_BY_MALE_DESCENDANT
    RuleCode.BLOCK_SIBLINGS_BY_FATHER -> R.string.rule_title_BLOCK_SIBLINGS_BY_FATHER
    RuleCode.BLOCK_SIBLINGS_BY_GRANDFATHER -> R.string.rule_title_BLOCK_SIBLINGS_BY_GRANDFATHER
    RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER -> R.string.rule_title_BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER
    RuleCode.BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS -> R.string.rule_title_BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS
    RuleCode.BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY -> R.string.rule_title_BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY
    RuleCode.BLOCK_AGNATE_BY_NEARER_AGNATE -> R.string.rule_title_BLOCK_AGNATE_BY_NEARER_AGNATE
    RuleCode.BLOCK_COLLATERAL_BY_MALE_DESCENDANT -> R.string.rule_title_BLOCK_COLLATERAL_BY_MALE_DESCENDANT
    RuleCode.BLOCK_COLLATERAL_BY_MALE_ASCENDANT -> R.string.rule_title_BLOCK_COLLATERAL_BY_MALE_ASCENDANT
    RuleCode.AWL_APPLIED -> R.string.rule_title_AWL_APPLIED
    RuleCode.RADD_APPLIED -> R.string.rule_title_RADD_APPLIED
    RuleCode.RADD_EXCLUDES_SPOUSE -> R.string.rule_title_RADD_EXCLUDES_SPOUSE
    RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR -> R.string.rule_title_RADD_TO_SPOUSE_AS_SOLE_HEIR
    RuleCode.SURPLUS_TO_TREASURY -> R.string.rule_title_SURPLUS_TO_TREASURY
    RuleCode.RESIDUE_TO_RESIDUARY -> R.string.rule_title_RESIDUE_TO_RESIDUARY
    RuleCode.SHARES_EXACTLY_COMPLETE -> R.string.rule_title_SHARES_EXACTLY_COMPLETE
    RuleCode.MUSHTARAKA_APPLIED -> R.string.rule_title_MUSHTARAKA_APPLIED
    RuleCode.MUSHTARAKA_NOT_APPLIED -> R.string.rule_title_MUSHTARAKA_NOT_APPLIED
    RuleCode.NO_RESIDUE_REMAINING -> R.string.rule_title_NO_RESIDUE_REMAINING
}

private fun DisputedIssueCode.titleRes(): Int = when (this) {
    DisputedIssueCode.DEEPER_AGNATIC_DESCENDANT -> R.string.dispute_title_deeper
    DisputedIssueCode.DISTANT_KINDRED_REQUIRED -> R.string.dispute_title_kindred
    DisputedIssueCode.TREASURY_DISPOSITION -> R.string.dispute_title_treasury
    DisputedIssueCode.NO_HEIR_AT_ALL -> R.string.dispute_title_no_heir
    DisputedIssueCode.GRANDFATHER_WITH_MIXED_SIBLINGS -> R.string.dispute_title_mixed_siblings
    DisputedIssueCode.GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT -> R.string.dispute_title_gf_descendant
    DisputedIssueCode.MULTIPLE_GRANDMOTHER_LINES -> R.string.dispute_title_grandmothers
}

private fun DisputedIssueCode.bodyRes(): Int = when (this) {
    DisputedIssueCode.DEEPER_AGNATIC_DESCENDANT -> R.string.dispute_body_deeper
    DisputedIssueCode.DISTANT_KINDRED_REQUIRED -> R.string.dispute_body_kindred
    DisputedIssueCode.TREASURY_DISPOSITION -> R.string.dispute_body_treasury
    DisputedIssueCode.NO_HEIR_AT_ALL -> R.string.dispute_body_no_heir
    DisputedIssueCode.GRANDFATHER_WITH_MIXED_SIBLINGS -> R.string.dispute_body_mixed_siblings
    DisputedIssueCode.GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT -> R.string.dispute_body_gf_descendant
    DisputedIssueCode.MULTIPLE_GRANDMOTHER_LINES -> R.string.dispute_body_grandmothers
}
