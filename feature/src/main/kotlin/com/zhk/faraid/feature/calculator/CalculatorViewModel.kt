package com.zhk.faraid.feature.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.RuleSetPolicy
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.data.export.ReportBuilder
import com.zhk.faraid.engine.EngineInvariantException
import com.zhk.faraid.engine.InheritanceCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Orchestrates the wizard. Owns no inheritance logic whatsoever.
 *
 * The only validation performed here is about *input shape* — is this a number, is this within
 * range. Whether a son excludes a brother is never decided in this class, or anywhere else in the
 * UI layer. Duplicating a rule here would create a second, untested copy of the fiqh that can drift
 * away from the engine, and the drift would show up as a screen that disagrees with its own result.
 */
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val calculator: InheritanceCalculator,
    private val savedCaseRepository: SavedCaseRepository,
    private val preferencesRepository: PreferencesRepository,
    private val reportBuilder: ReportBuilder,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            _uiState.update {
                it.copy(currency = prefs.currency, madhhab = prefs.madhhab, showTrace = prefs.showCalculationTrace)
            }
        }
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(showTrace = prefs.showCalculationTrace) }
            }
        }
    }

    fun reportText(label: String = "Inheritance calculation"): String? {
        val state = _uiState.value
        val man = state.result as? CalculationResult.Completed
        val woman = state.spouseResult as? CalculationResult.Completed
        if (man == null && woman == null) return null
        val named = state.documentLabel()
        val heading = named.ifBlank { label }
        val parts = buildList {
            if (man != null) {
                add(reportFor(estateHeading(state, Sex.MALE, heading, dual = woman != null), man, state, Sex.MALE))
            }
            if (woman != null) {
                add(reportFor(estateHeading(state, Sex.FEMALE, heading, dual = true), woman, state, Sex.FEMALE))
            }
        }
        return parts.joinToString("\n\n")
    }

    private fun estateHeading(
        state: CalculatorUiState,
        sex: Sex,
        generic: String,
        dual: Boolean,
    ): String {
        val name = state.personName(sex)
        if (name.isNotEmpty()) return "Estate of $name"
        if (!dual) return generic
        return if (sex == Sex.MALE) "$generic — man's estate" else "$generic — woman's estate"
    }

    private fun reportFor(
        label: String,
        completed: CalculationResult.Completed,
        state: CalculatorUiState,
        sex: Sex,
    ): String {
        val assetLines = state.estateComposition().mapNotNull { asset ->
            val amount = if (state.isBothSpouses) asset.amount.shareFor(asset.belonging, sex) else asset.amount
            if (amount.isZero) return@mapNotNull null
            val name = listOfNotNull(
                englishAssetKind(asset.kind),
                asset.label.ifBlank { null },
                if (state.isBothSpouses) belongingEnglish(asset.belonging) else null,
            ).joinToString(" · ")
            val extra = if (asset.weightGrams != null && asset.pricePerGram != null) {
                " (${asset.weightGrams} g × ${asset.pricePerGram.toDisplayString()}/g)"
            } else {
                ""
            }
            "$name$extra: ${amount.toDisplayString()}"
        }
        val debtLines = state.debtComposition().mapNotNull { debt ->
            val amount = if (state.isBothSpouses) debt.amount.shareFor(debt.belonging, sex) else debt.amount
            if (amount.isZero) return@mapNotNull null
            val name = listOfNotNull(
                englishDebtKind(debt.kind),
                debt.label.ifBlank { null },
                if (state.isBothSpouses) belongingEnglish(debt.belonging) else null,
            ).joinToString(" · ")
            "$name: ${amount.toDisplayString()}"
        }
        return reportBuilder.buildPlainText(
            label,
            completed,
            estateLines = assetLines,
            debtLines = debtLines,
            estateOf = state.personName(sex).ifBlank { null },
        )
    }

    fun onAction(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.SexChanged -> onSubjectChanged(
                if (action.sex == Sex.MALE) EstateSubject.MAN else EstateSubject.WOMAN,
            )
            is CalculatorAction.SubjectChanged -> onSubjectChanged(action.subject)
            is CalculatorAction.ManNameChanged -> _uiState.update { it.copy(manName = action.name) }
            is CalculatorAction.WomanNameChanged -> _uiState.update { it.copy(womanName = action.name) }
            is CalculatorAction.SavingsBelongingChanged -> _uiState.update {
                it.copy(savingsBelonging = action.belonging, result = null, spouseResult = null)
            }
            is CalculatorAction.AssetBelongingChanged -> updateAsset(action.id) {
                it.copy(belonging = action.belonging)
            }
            is CalculatorAction.DebtBelongingChanged -> updateDebt(action.id) {
                it.copy(belonging = action.belonging)
            }
            is CalculatorAction.EstateChanged -> onEstateChanged(action.raw)
            is CalculatorAction.AssetAdded -> onAssetAdded(action.kind)
            is CalculatorAction.AssetRemoved -> onAssetRemoved(action.id)
            is CalculatorAction.AssetLabelChanged -> updateAsset(action.id) { it.copy(label = action.label) }
            is CalculatorAction.AssetAmountChanged -> updateAsset(action.id) {
                it.copy(amountInput = filterAmountInput(action.raw))
            }
            is CalculatorAction.AssetJewelleryModeChanged -> updateAsset(action.id) {
                it.copy(jewelleryMode = action.mode)
            }
            is CalculatorAction.AssetWeightChanged -> updateAsset(action.id) {
                it.copy(weightGramsInput = filterAmountInput(action.raw))
            }
            is CalculatorAction.AssetPricePerGramChanged -> updateAsset(action.id) {
                it.copy(pricePerGramInput = filterAmountInput(action.raw))
            }
            is CalculatorAction.DebtAdded -> onDebtAdded(action.kind)
            is CalculatorAction.DebtRemoved -> onDebtRemoved(action.id)
            is CalculatorAction.DebtLabelChanged -> updateDebt(action.id) { it.copy(label = action.label) }
            is CalculatorAction.DebtAmountChanged -> updateDebt(action.id) {
                it.copy(amountInput = filterAmountInput(action.raw))
            }
            is CalculatorAction.CurrencyChanged -> _uiState.update {
                it.copy(currency = action.currency).also { s -> validateEstateFields(s) }
            }
            is CalculatorAction.MadhhabChanged -> _uiState.update {
                it.copy(madhhab = action.madhhab, result = null, spouseResult = null)
            }
            is CalculatorAction.HeirCountChanged -> onHeirCountChanged(action.heir, action.count, action.side)
            CalculatorAction.Next -> moveBy(1)
            CalculatorAction.Back -> moveBy(-1)
            is CalculatorAction.GoToStep -> _uiState.update { it.copy(step = action.step) }
            CalculatorAction.Calculate -> calculate()
            is CalculatorAction.Save -> save(action.label)
            CalculatorAction.DismissMessage -> _uiState.update { it.copy(saveMessage = null, engineFailure = null) }
            CalculatorAction.StartOver -> _uiState.update {
                CalculatorUiState(currency = it.currency, madhhab = it.madhhab, showTrace = it.showTrace)
            }
        }
    }

    private fun onSubjectChanged(subject: EstateSubject) = _uiState.update { state ->
        // Switching whose estate this is would otherwise leave an impossible spouse behind — a
        // widow recorded on a man's estate. Clear spouses rather than letting validation reject later.
        val keepWomanSide = subject == EstateSubject.BOTH_SPOUSES
        state.copy(
            estateSubject = subject,
            heirCounts = state.heirCounts - HeirType.HUSBAND - HeirType.WIFE,
            womanHeirCounts = if (keepWomanSide) {
                state.womanHeirCounts - HeirType.HUSBAND - HeirType.WIFE
            } else {
                emptyMap()
            },
            result = null,
            spouseResult = null,
        )
    }

    private fun onEstateChanged(raw: String) = _uiState.update { state ->
        val filtered = filterAmountInput(raw)
        state.copy(estateInput = filtered, result = null, spouseResult = null).also { validateEstateFields(it) }
    }

    private fun onAssetAdded(kind: EstateAssetKind) = _uiState.update { state ->
        state.copy(assets = state.assets + EstateAsset(kind = kind), result = null, spouseResult = null)
    }

    private fun onAssetRemoved(id: String) = _uiState.update { state ->
        val remaining = state.assets.filterNot { it.id == id }
        state.copy(
            assets = remaining,
            fieldErrors = state.fieldErrors - "asset:$id",
            result = null,
            spouseResult = null,
        ).also { validateEstateFields(it) }
    }

    private fun updateAsset(id: String, transform: (EstateAsset) -> EstateAsset) = _uiState.update { state ->
        state.copy(
            assets = state.assets.map { if (it.id == id) transform(it) else it },
            result = null,
            spouseResult = null,
        ).also { validateEstateFields(it) }
    }

    private fun onDebtAdded(kind: EstateDebtKind) = _uiState.update { state ->
        state.copy(debts = state.debts + EstateDebt(kind = kind), result = null, spouseResult = null)
    }

    private fun onDebtRemoved(id: String) = _uiState.update { state ->
        val remaining = state.debts.filterNot { it.id == id }
        state.copy(
            debts = remaining,
            fieldErrors = state.fieldErrors - "debt:$id",
            result = null,
            spouseResult = null,
        ).also { validateEstateFields(it) }
    }

    private fun updateDebt(id: String, transform: (EstateDebt) -> EstateDebt) = _uiState.update { state ->
        state.copy(
            debts = state.debts.map { if (it.id == id) transform(it) else it },
            result = null,
            spouseResult = null,
        ).also { validateEstateFields(it) }
    }

    private fun validateEstateFields(state: CalculatorUiState) {
        val errors = state.fieldErrors.filterKeys {
            it != "estate" && !it.startsWith("asset:") && !it.startsWith("debt:")
        }.toMutableMap()

        if (state.estateInput.isNotBlank()) {
            runCatching { Money.parse(state.estateInput, state.currency) }.exceptionOrNull()?.let {
                errors["estate"] = it.message ?: "That amount could not be read."
            }
        }
        state.assets.forEach { asset ->
            asset.resolve(state.currency).exceptionOrNull()?.let {
                errors["asset:${asset.id}"] = it.message ?: "That amount could not be read."
            }
        }
        state.debts.forEach { debt ->
            debt.resolve(state.currency).exceptionOrNull()?.let {
                errors["debt:${debt.id}"] = it.message ?: "That amount could not be read."
            }
        }
        _uiState.update { it.copy(fieldErrors = errors) }
    }

    private fun onHeirCountChanged(heir: HeirType, count: Int, side: HeirSide) = _uiState.update { state ->
        val clamped = count.coerceIn(0, heir.maxCount)
        val womanSide = state.isBothSpouses && side == HeirSide.WOMAN && heir !in SHARED_DESCENDANTS
        if (womanSide) {
            val updated = if (clamped == 0) state.womanHeirCounts - heir else state.womanHeirCounts + (heir to clamped)
            state.copy(womanHeirCounts = updated, result = null, spouseResult = null)
        } else {
            val updated = if (clamped == 0) state.heirCounts - heir else state.heirCounts + (heir to clamped)
            state.copy(heirCounts = updated, result = null, spouseResult = null)
        }
    }

    private fun moveBy(delta: Int) = _uiState.update { state ->
        val steps = WizardStep.ordered
        var target = (state.stepIndex + delta).coerceIn(0, steps.lastIndex)
        // Skip the extended-relatives step in both directions when nobody there could inherit.
        if (steps[target] == WizardStep.EXTENDED_HEIRS && state.extendedHeirsAreIrrelevant) {
            target = (target + delta).coerceIn(0, steps.lastIndex)
        }
        state.copy(step = steps[target])
    }

    private fun calculate() {
        val state = _uiState.value
        if (state.estateSubject == null) return
        _uiState.update { it.copy(isCalculating = true, engineFailure = null) }

        val outcome = runCatching {
            if (state.isBothSpouses) {
                val manEstate = state.netEstateFor(Sex.MALE).getOrThrow()
                val womanEstate = state.netEstateFor(Sex.FEMALE).getOrThrow()
                val manResult = calculator.calculate(caseFor(state, Sex.MALE, manEstate))
                val womanResult = calculator.calculate(caseFor(state, Sex.FEMALE, womanEstate))
                manResult to womanResult
            } else {
                val sex = state.deceasedSex ?: return@runCatching (null to null)
                val estate = state.netEstateOrError().getOrThrow()
                calculator.calculate(caseFor(state, sex, estate)) to null
            }
        }

        _uiState.update { s ->
            outcome.fold(
                onSuccess = { (primary, spouse) ->
                    s.copy(result = primary, spouseResult = spouse, isCalculating = false)
                },
                onFailure = { throwable ->
                    s.copy(
                        isCalculating = false,
                        result = null,
                        spouseResult = null,
                        engineFailure = when (throwable) {
                            is EngineInvariantException ->
                                "This combination produced a distribution that does not add up, so no " +
                                    "result is shown. Please report it — the details needed to reproduce " +
                                    "it contain no personal information."
                            else -> throwable.message?.takeIf { it.contains("could not be read", ignoreCase = true) }
                                ?: "The calculation could not be completed."
                        }.also { message ->
                            if (throwable !is EngineInvariantException && throwable.message?.contains("could not be read") == true) {
                                // Keep going; field error is also recorded below.
                            }
                        },
                    )
                },
            )
        }
        outcome.exceptionOrNull()?.let { throwable ->
            if (throwable !is EngineInvariantException) {
                _uiState.update { s ->
                    s.copy(fieldErrors = s.fieldErrors + ("estate" to (throwable.message ?: "That amount could not be read.")))
                }
            }
        }
    }

    private fun caseFor(state: CalculatorUiState, sex: Sex, estate: Money) = InheritanceCase(
        deceasedSex = sex,
        netEstate = estate,
        heirs = state.heirsFor(sex),
        ruleSet = RuleSetPolicy.forMadhhab(state.madhhab),
    )

    private fun save(label: String) {
        val state = _uiState.value
        val man = state.result as? CalculationResult.Completed
        val woman = state.spouseResult as? CalculationResult.Completed
        if (man == null && woman == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val named = state.documentLabel()
            val base = label.ifBlank { named.ifBlank { "Untitled calculation" } }
            val outcome = runCatching {
                if (man != null) {
                    val manLabel = when {
                        state.personName(Sex.MALE).isNotEmpty() -> "Estate of ${state.personName(Sex.MALE)}"
                        woman != null -> "$base — man's estate"
                        else -> base
                    }
                    savedCaseRepository.save(manLabel, man.case, man)
                }
                if (woman != null) {
                    val womanLabel = if (state.personName(Sex.FEMALE).isNotEmpty()) {
                        "Estate of ${state.personName(Sex.FEMALE)}"
                    } else {
                        "$base — woman's estate"
                    }
                    savedCaseRepository.save(womanLabel, woman.case, woman)
                }
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    // A failed save must not discard the calculation the user is looking at.
                    saveMessage = outcome.fold(
                        onSuccess = { "Saved." },
                        onFailure = { "Could not save this calculation. Your result is still on screen." },
                    ),
                )
            }
        }
    }
}

private fun englishAssetKind(kind: EstateAssetKind): String = when (kind) {
    EstateAssetKind.SAVINGS -> "Savings account"
    EstateAssetKind.PROPERTY -> "Properties"
    EstateAssetKind.JEWELLERY -> "Jewellery"
    EstateAssetKind.RETIREMENT_401K -> "401(k)"
    EstateAssetKind.STOCKS -> "Stocks"
    EstateAssetKind.MISC -> "Miscellaneous"
}

private fun englishDebtKind(kind: EstateDebtKind): String = when (kind) {
    EstateDebtKind.MORTGAGE -> "Mortgage remaining"
    EstateDebtKind.CAR_LOAN -> "Car loan remaining"
    EstateDebtKind.PERSONAL -> "Owed to a person or group"
}

private fun belongingEnglish(belonging: AssetBelonging): String = when (belonging) {
    AssetBelonging.MAN -> "man's"
    AssetBelonging.WOMAN -> "woman's"
    AssetBelonging.JOINT -> "joint"
}
