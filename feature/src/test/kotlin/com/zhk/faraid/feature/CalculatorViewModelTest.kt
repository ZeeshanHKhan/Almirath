package com.zhk.faraid.feature

import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.SavedCase
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.core.repository.SavedCaseSummary
import com.zhk.faraid.core.repository.UserPreferences
import com.zhk.faraid.data.export.ReportBuilder
import com.zhk.faraid.engine.DefaultInheritanceCalculator
import com.zhk.faraid.feature.calculator.AssetBelonging
import com.zhk.faraid.feature.calculator.CalculatorAction
import com.zhk.faraid.feature.calculator.CalculatorViewModel
import com.zhk.faraid.feature.calculator.EstateAssetKind
import com.zhk.faraid.feature.calculator.EstateDebtKind
import com.zhk.faraid.feature.calculator.EstateSubject
import com.zhk.faraid.feature.calculator.JewelleryEntryMode
import com.zhk.faraid.feature.calculator.WizardStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeSavedCases(var failOnSave: Boolean = false) : SavedCaseRepository {
        val saved = mutableListOf<String>()
        override fun observeSummaries(): Flow<List<SavedCaseSummary>> = flowOf(emptyList())
        override suspend fun load(id: Long): SavedCase? = null
        override suspend fun save(label: String, case: InheritanceCase, result: CalculationResult.Completed): Long {
            if (failOnSave) throw IllegalStateException("disk full")
            saved += label
            return saved.size.toLong()
        }
        override suspend fun delete(id: Long) = Unit
        override suspend fun deleteAll() = Unit
    }

    private class FakePreferences(private val prefs: UserPreferences) : PreferencesRepository {
        override val preferences: Flow<UserPreferences> = flowOf(prefs)
        override suspend fun setCurrency(currency: CurrencyCode) = Unit
        override suspend fun setMadhhab(madhhab: Madhhab) = Unit
        override suspend fun setShowCalculationTrace(show: Boolean) = Unit
        override suspend fun setLanguageTag(tag: String) = Unit
        override suspend fun setThemeMode(mode: String) = Unit
    }

    private fun viewModel(
        savedCases: SavedCaseRepository = FakeSavedCases(),
        prefs: UserPreferences = UserPreferences(),
    ) = CalculatorViewModel(DefaultInheritanceCalculator(), savedCases, FakePreferences(prefs), ReportBuilder())

    @BeforeEach fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    @Test
    @DisplayName("stored preferences seed the school and currency")
    fun preferencesSeedState() = runTest(dispatcher) {
        val vm = viewModel(prefs = UserPreferences(currency = CurrencyCode.KWD, madhhab = Madhhab.SHAFII))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CurrencyCode.KWD, vm.uiState.value.currency)
        assertEquals(Madhhab.SHAFII, vm.uiState.value.madhhab)
    }

    @Test
    @DisplayName("changing the deceased's sex clears a spouse that has become impossible")
    fun switchingSexClearsSpouse() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.WIFE, 2))
        assertEquals(2, vm.uiState.value.heirCounts[HeirType.WIFE])

        vm.onAction(CalculatorAction.SexChanged(Sex.FEMALE))
        assertNull(vm.uiState.value.heirCounts[HeirType.WIFE])
    }

    @Test
    @DisplayName("an unreadable estate amount blocks Continue with a message")
    fun estateValidation() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.Next)
        vm.onAction(CalculatorAction.EstateChanged("1.999"))

        assertTrue(vm.uiState.value.fieldErrors.containsKey("estate"))
        assertTrue(!vm.uiState.value.canContinue)

        vm.onAction(CalculatorAction.EstateChanged("1.99"))
        assertTrue(vm.uiState.value.fieldErrors.isEmpty())
        assertTrue(vm.uiState.value.canContinue)
    }

    @Test
    @DisplayName("heir counts are clamped to what is possible")
    fun heirCountsAreClamped() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.WIFE, 9))
        assertEquals(4, vm.uiState.value.heirCounts[HeirType.WIFE])

        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.WIFE, -1))
        assertNull(vm.uiState.value.heirCounts[HeirType.WIFE])
    }

    @Test
    @DisplayName("the progress bar shortens when the extended-relatives step is skipped")
    fun visibleStepsShrinkWhenSonPresent() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        assertEquals(5, vm.uiState.value.stepCount)

        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        assertEquals(4, vm.uiState.value.stepCount)
        assertTrue(WizardStep.EXTENDED_HEIRS !in vm.uiState.value.visibleSteps)
    }

    @Test
    @DisplayName("the extended-relatives step is skipped when a son or father makes it pointless")
    fun extendedStepIsSkipped() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.GoToStep(WizardStep.IMMEDIATE_HEIRS))
        vm.onAction(CalculatorAction.Next)
        assertEquals(WizardStep.REVIEW, vm.uiState.value.step)
    }

    @Test
    @DisplayName("the extended-relatives step is shown when collaterals could still inherit")
    fun extendedStepIsShown() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.DAUGHTER, 1))
        vm.onAction(CalculatorAction.GoToStep(WizardStep.IMMEDIATE_HEIRS))
        vm.onAction(CalculatorAction.Next)
        assertEquals(WizardStep.EXTENDED_HEIRS, vm.uiState.value.step)
    }

    @Test
    @DisplayName("a completed calculation reaches the state with the engine's own numbers")
    fun calculateMapsToState() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("1200"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.WIFE, 1))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val completed = vm.uiState.value.result as CalculationResult.Completed
        assertEquals(com.zhk.faraid.core.fraction.Fraction.of(1, 8), completed.allocations.first { it.heir == HeirType.WIFE }.finalShare)
        assertEquals(120_000L, completed.totalAllocatedMinorUnits)
    }

    @Test
    @DisplayName("both spouses split a joint estate into two engine calculations")
    fun bothSpousesSplitJointEstate() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SubjectChanged(EstateSubject.BOTH_SPOUSES))
        vm.onAction(CalculatorAction.EstateChanged("1000"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val man = vm.uiState.value.result as CalculationResult.Completed
        val woman = vm.uiState.value.spouseResult as CalculationResult.Completed
        assertEquals(50_000L, man.case.netEstate.minorUnits)
        assertEquals(50_000L, woman.case.netEstate.minorUnits)
        assertEquals(Sex.MALE, man.case.deceasedSex)
        assertEquals(Sex.FEMALE, woman.case.deceasedSex)
        assertEquals(1, man.case.count(HeirType.SON))
        assertEquals(1, woman.case.count(HeirType.SON))
    }

    @Test
    @DisplayName("an asset marked as the woman's is excluded from the man's estate")
    fun belongingKeepsAssetsOnTheCorrectEstate() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SubjectChanged(EstateSubject.BOTH_SPOUSES))
        vm.onAction(CalculatorAction.EstateChanged("200"))
        vm.onAction(CalculatorAction.SavingsBelongingChanged(AssetBelonging.MAN))
        val jewelleryId = vm.uiState.value.assets.first { it.kind == EstateAssetKind.JEWELLERY }.id
        vm.onAction(CalculatorAction.AssetAmountChanged(jewelleryId, "800"))
        vm.onAction(CalculatorAction.AssetBelongingChanged(jewelleryId, AssetBelonging.WOMAN))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val man = vm.uiState.value.result as CalculationResult.Completed
        val woman = vm.uiState.value.spouseResult as CalculationResult.Completed
        assertEquals(20_000L, man.case.netEstate.minorUnits)
        assertEquals(80_000L, woman.case.netEstate.minorUnits)
    }

    @Test
    @DisplayName("a disputed case surfaces as a scholar-review result, not as numbers")
    fun scholarReviewSurfaces() = runTest(dispatcher) {
        val vm = viewModel(prefs = UserPreferences(madhhab = Madhhab.SHAFII))
        dispatcher.scheduler.advanceUntilIdle()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("1000"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.PATERNAL_GRANDFATHER, 1))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.FULL_BROTHER, 1))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.PATERNAL_BROTHER, 1))
        vm.onAction(CalculatorAction.Calculate)

        assertTrue(vm.uiState.value.result is CalculationResult.RequiresScholarReview)
    }

    @Test
    @DisplayName("a failed save keeps the result on screen and says so")
    fun failedSaveKeepsResult() = runTest(dispatcher) {
        val vm = viewModel(savedCases = FakeSavedCases(failOnSave = true))
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("100"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)
        vm.onAction(CalculatorAction.Save("Grandfather's estate"))
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.result is CalculationResult.Completed)
        assertTrue(vm.uiState.value.saveMessage!!.contains("still on screen"))
    }

    @Test
    @DisplayName("itemized assets are added to the cash figure before the engine runs")
    fun assetsSumIntoEstate() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("1000"))
        val propertyId = vm.uiState.value.assets.first { it.kind == EstateAssetKind.PROPERTY }.id
        vm.onAction(CalculatorAction.AssetAmountChanged(propertyId, "2000"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val completed = vm.uiState.value.result as CalculationResult.Completed
        assertEquals(300_000L, completed.case.netEstate.minorUnits)
        assertEquals(300_000L, completed.totalAllocatedMinorUnits)
    }

    @Test
    @DisplayName("jewellery entered by weight is converted with the price per gram")
    fun jewelleryWeightBecomesValue() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        val id = vm.uiState.value.assets.first { it.kind == EstateAssetKind.JEWELLERY }.id
        vm.onAction(CalculatorAction.AssetJewelleryModeChanged(id, JewelleryEntryMode.WEIGHT))
        vm.onAction(CalculatorAction.AssetWeightChanged(id, "12.5"))
        vm.onAction(CalculatorAction.AssetPricePerGramChanged(id, "50"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val completed = vm.uiState.value.result as CalculationResult.Completed
        // 12.5 g × $50.00 = $625.00
        assertEquals(62_500L, completed.case.netEstate.minorUnits)
    }

    @Test
    @DisplayName("debts are subtracted from the composed assets before the engine runs")
    fun debtsReduceNetEstate() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("1000"))
        val propertyId = vm.uiState.value.assets.first { it.kind == EstateAssetKind.PROPERTY }.id
        vm.onAction(CalculatorAction.AssetAmountChanged(propertyId, "9000"))
        val mortgageId = vm.uiState.value.debts.first { it.kind == EstateDebtKind.MORTGAGE }.id
        vm.onAction(CalculatorAction.DebtAmountChanged(mortgageId, "3000"))
        val personalId = vm.uiState.value.debts.first { it.kind == EstateDebtKind.PERSONAL }.id
        vm.onAction(CalculatorAction.DebtLabelChanged(personalId, "Ahmad"))
        vm.onAction(CalculatorAction.DebtAmountChanged(personalId, "500"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val completed = vm.uiState.value.result as CalculationResult.Completed
        // $1,000 + $9,000 − $3,000 − $500 = $6,500
        assertEquals(650_000L, completed.case.netEstate.minorUnits)
        assertEquals(650_000L, completed.totalAllocatedMinorUnits)
    }

    @Test
    @DisplayName("debts larger than the assets leave a zero estate rather than a negative one")
    fun debtsCannotMakeEstateNegative() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SexChanged(Sex.MALE))
        vm.onAction(CalculatorAction.EstateChanged("100"))
        val carId = vm.uiState.value.debts.first { it.kind == EstateDebtKind.CAR_LOAN }.id
        vm.onAction(CalculatorAction.DebtAmountChanged(carId, "500"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val completed = vm.uiState.value.result as CalculationResult.Completed
        assertEquals(0L, completed.case.netEstate.minorUnits)
    }

    @Test
    @DisplayName("a person's name is written on the official report")
    fun nameAppearsOnReport() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SubjectChanged(EstateSubject.MAN))
        vm.onAction(CalculatorAction.ManNameChanged("Ahmad ibn Yusuf"))
        vm.onAction(CalculatorAction.EstateChanged("1000"))
        vm.onAction(CalculatorAction.HeirCountChanged(HeirType.SON, 1))
        vm.onAction(CalculatorAction.Calculate)

        val report = vm.reportText()
        assertTrue(report!!.contains("Estate of:        Ahmad ibn Yusuf"))
        assertTrue(report.contains("Estate of Ahmad ibn Yusuf"))
    }
}
