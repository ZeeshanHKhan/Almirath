package com.zhk.faraid.feature.calculator

import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.CurrencyCode

/**
 * Steps of the wizard.
 *
 * Immediate and extended relatives are separate steps rather than one long list. Most estates are
 * settled by the first screen alone — spouse, parents, children — and asking a grieving user about
 * paternal uncles' sons before they have entered their own children is both slower and colder.
 */
enum class WizardStep(val title: String, val subtitle: String) {
    DECEASED("Whose estate?", "A man, a woman, or both spouses"),
    ESTATE("The estate", "Assets, then any debts still owed"),
    IMMEDIATE_HEIRS("Family members", "Spouse, parents and children"),
    EXTENDED_HEIRS("Other relatives", "Only needed when closer relatives are absent"),
    REVIEW("Check the details", "Everything you entered, in one place"),
    ;

    companion object {
        val ordered: List<WizardStep> = entries.toList()
    }
}

data class CalculatorUiState(
    val step: WizardStep = WizardStep.DECEASED,
    val estateSubject: EstateSubject? = null,
    val manName: String = "",
    val womanName: String = "",
    val estateInput: String = "",
    val savingsBelonging: AssetBelonging = AssetBelonging.JOINT,
    val assets: List<EstateAsset> = defaultEstateAssets(),
    val debts: List<EstateDebt> = defaultEstateDebts(),
    val currency: CurrencyCode = CurrencyCode.USD,
    val madhhab: Madhhab = Madhhab.HANAFI,
    val heirCounts: Map<HeirType, Int> = emptyMap(),
    val womanHeirCounts: Map<HeirType, Int> = emptyMap(),
    val fieldErrors: Map<String, String> = emptyMap(),
    val result: CalculationResult? = null,
    val spouseResult: CalculationResult? = null,
    val isCalculating: Boolean = false,
    val engineFailure: String? = null,
    val isSaving: Boolean = false,
    val saveMessage: String? = null,
    val showTrace: Boolean = false,
) {
    val isBothSpouses: Boolean get() = estateSubject == EstateSubject.BOTH_SPOUSES

    val deceasedSex: Sex? get() = estateSubject?.toSex()
    val stepIndex: Int
        get() = visibleSteps.indexOf(step).let { if (it >= 0) it else WizardStep.ordered.indexOf(step).coerceAtLeast(0) }
    val stepCount: Int get() = visibleSteps.size
    val progress: Float get() = (stepIndex + 1f) / stepCount

    val totalHeirs: Int get() = heirCounts.values.sum() + womanHeirCounts.values.sum()

    /**
     * Whether the extended-relatives step can be skipped.
     *
     * A son, or a father, excludes every collateral relative, so once one of them is recorded there
     * is nothing an uncle or a nephew could change. Telling the user that — rather than making them
     * answer eleven pointless questions — is the single biggest usability win in the flow.
     */
    val manExtendedHeirsAreIrrelevant: Boolean
        get() = (heirCounts[HeirType.SON] ?: 0) > 0 || (heirCounts[HeirType.FATHER] ?: 0) > 0

    val womanExtendedHeirsAreIrrelevant: Boolean
        get() = (heirCounts[HeirType.SON] ?: 0) > 0 || (womanHeirCounts[HeirType.FATHER] ?: 0) > 0

    val extendedHeirsAreIrrelevant: Boolean
        get() = if (isBothSpouses) {
            manExtendedHeirsAreIrrelevant && womanExtendedHeirsAreIrrelevant
        } else {
            manExtendedHeirsAreIrrelevant
        }

    val visibleSteps: List<WizardStep>
        get() = if (extendedHeirsAreIrrelevant) {
            WizardStep.ordered.filter { it != WizardStep.EXTENDED_HEIRS }
        } else {
            WizardStep.ordered
        }

    val canContinue: Boolean
        get() = when (step) {
            WizardStep.DECEASED -> estateSubject != null
            WizardStep.ESTATE -> fieldErrors.none {
                it.key == "estate" || it.key.startsWith("asset:") || it.key.startsWith("debt:")
            }
            WizardStep.IMMEDIATE_HEIRS -> true
            WizardStep.EXTENDED_HEIRS -> true
            WizardStep.REVIEW -> totalHeirs > 0
        }

    /**
     * Spouse questions depend on whose estate this is. Asking the impossible pair on a *single*
     * estate would be rejected by the engine; both spouses are asked only when two estates will
     * be calculated.
     */
    val spouseTypes: List<HeirType>
        get() = when (estateSubject) {
            EstateSubject.MAN -> listOf(HeirType.WIFE)
            EstateSubject.WOMAN -> listOf(HeirType.HUSBAND)
            EstateSubject.BOTH_SPOUSES -> listOf(HeirType.WIFE, HeirType.HUSBAND)
            null -> emptyList()
        }

    fun heirsFor(sex: Sex): Map<HeirType, Int> {
        val shared = heirCounts.filterKeys { it in SHARED_DESCENDANTS }
        return when (sex) {
            Sex.MALE -> heirCounts - HeirType.HUSBAND
            Sex.FEMALE -> if (isBothSpouses) {
                shared + (womanHeirCounts - HeirType.WIFE)
            } else {
                heirCounts - HeirType.WIFE
            }
        }.filterValues { it > 0 }
    }

    fun personName(sex: Sex): String = when (sex) {
        Sex.MALE -> manName.trim()
        Sex.FEMALE -> womanName.trim()
    }

    /** A short family-facing title for saves and reports, empty when no name was entered. */
    fun documentLabel(): String {
        val man = manName.trim()
        val woman = womanName.trim()
        return when (estateSubject) {
            EstateSubject.MAN -> man
            EstateSubject.WOMAN -> woman
            EstateSubject.BOTH_SPOUSES -> listOf(man, woman).filter { it.isNotEmpty() }.joinToString(" & ")
            null -> ""
        }
    }
}

sealed interface CalculatorAction {
    data class SexChanged(val sex: Sex) : CalculatorAction
    data class SubjectChanged(val subject: EstateSubject) : CalculatorAction
    data class ManNameChanged(val name: String) : CalculatorAction
    data class WomanNameChanged(val name: String) : CalculatorAction
    data class SavingsBelongingChanged(val belonging: AssetBelonging) : CalculatorAction
    data class AssetBelongingChanged(val id: String, val belonging: AssetBelonging) : CalculatorAction
    data class DebtBelongingChanged(val id: String, val belonging: AssetBelonging) : CalculatorAction
    data class EstateChanged(val raw: String) : CalculatorAction
    data class AssetAdded(val kind: EstateAssetKind) : CalculatorAction
    data class AssetRemoved(val id: String) : CalculatorAction
    data class AssetLabelChanged(val id: String, val label: String) : CalculatorAction
    data class AssetAmountChanged(val id: String, val raw: String) : CalculatorAction
    data class AssetJewelleryModeChanged(val id: String, val mode: JewelleryEntryMode) : CalculatorAction
    data class AssetWeightChanged(val id: String, val raw: String) : CalculatorAction
    data class AssetPricePerGramChanged(val id: String, val raw: String) : CalculatorAction
    data class DebtAdded(val kind: EstateDebtKind) : CalculatorAction
    data class DebtRemoved(val id: String) : CalculatorAction
    data class DebtLabelChanged(val id: String, val label: String) : CalculatorAction
    data class DebtAmountChanged(val id: String, val raw: String) : CalculatorAction
    data class CurrencyChanged(val currency: CurrencyCode) : CalculatorAction
    data class MadhhabChanged(val madhhab: Madhhab) : CalculatorAction
    data class HeirCountChanged(
        val heir: HeirType,
        val count: Int,
        val side: HeirSide = HeirSide.MAN,
    ) : CalculatorAction
    data object Next : CalculatorAction
    data object Back : CalculatorAction
    data class GoToStep(val step: WizardStep) : CalculatorAction
    data object Calculate : CalculatorAction
    data class Save(val label: String) : CalculatorAction
    data object DismissMessage : CalculatorAction
    data object StartOver : CalculatorAction
}
