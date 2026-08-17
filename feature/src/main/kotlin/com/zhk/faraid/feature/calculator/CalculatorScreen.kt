package com.zhk.faraid.feature.calculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Man
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.feature.R
import com.zhk.faraid.feature.common.HeirChip
import com.zhk.faraid.feature.common.localizedChip
import com.zhk.faraid.feature.common.HeirCounterRow
import com.zhk.faraid.feature.common.KeyValueRow
import com.zhk.faraid.feature.common.SectionHeader
import com.zhk.faraid.feature.common.SelectableOptionCard
import com.zhk.faraid.feature.common.StepProgress
import com.zhk.faraid.feature.common.panelCardBorder
import com.zhk.faraid.feature.common.panelCardColors
import com.zhk.faraid.feature.common.shortBlurb

@Composable
fun CalculatorRoute(
    onBack: () -> Unit,
    onResult: () -> Unit,
    viewModel: CalculatorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalculatorScreen(
        state = state,
        onAction = { action ->
            viewModel.onAction(action)
            if (action is CalculatorAction.Calculate) {
                val snapshot = viewModel.uiState.value
                if (snapshot.result != null || snapshot.spouseResult != null || snapshot.engineFailure != null) {
                    onResult()
                }
            }
        },
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(state.step.titleText(), style = MaterialTheme.typography.titleMedium)
                            Text(
                                state.step.subtitleText(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (state.stepIndex == 0) onBack() else onAction(CalculatorAction.Back) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.go_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
                StepProgress(
                    currentIndex = state.stepIndex,
                    total = state.stepCount,
                    modifier = Modifier.semantics {
                        contentDescription = "Step ${state.stepIndex + 1} of ${state.stepCount}"
                    },
                )
            }
        },
        bottomBar = {
            Surface(tonalElevation = 0.dp, color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (state.step == WizardStep.IMMEDIATE_HEIRS || state.step == WizardStep.EXTENDED_HEIRS) {
                        Text(
                            pluralStringResource(R.plurals.relatives_recorded, state.totalHeirs, state.totalHeirs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.stepIndex > 0) {
                            OutlinedButton(
                                onClick = { onAction(CalculatorAction.Back) },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.action_back)) }
                        }
                        Button(
                            onClick = {
                                if (state.step == WizardStep.REVIEW) onAction(CalculatorAction.Calculate)
                                else onAction(CalculatorAction.Next)
                            },
                            enabled = state.canContinue,
                            modifier = Modifier.weight(2f).testTag("primary_action"),
                        ) {
                            Text(
                                if (state.step == WizardStep.REVIEW) {
                                    stringResource(R.string.action_calculate)
                                } else {
                                    stringResource(R.string.action_continue)
                                },
                            )
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                if (forward) {
                    (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 6 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 6 } + fadeOut())
                }.using(SizeTransform(clip = false))
            },
            label = "wizardStep",
            modifier = Modifier.fillMaxSize().padding(padding),
        ) { step ->
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            ) {
                when (step) {
                    WizardStep.DECEASED -> deceasedStep(state, onAction)
                    WizardStep.ESTATE -> estateStep(state, onAction)
                    WizardStep.IMMEDIATE_HEIRS -> immediateHeirsStep(state, onAction)
                    WizardStep.EXTENDED_HEIRS -> extendedHeirsStep(state, onAction)
                    WizardStep.REVIEW -> reviewStep(state, onAction)
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.deceasedStep(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    item {
        Spacer(Modifier.height(8.dp))
        SectionHeader(
            stringResource(R.string.sex_question),
            stringResource(R.string.sex_reason),
        )
    }
    item {
        Column(
            Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SelectableOptionCard(
                title = stringResource(R.string.sex_man),
                subtitle = stringResource(R.string.sex_man_detail),
                selected = state.estateSubject == EstateSubject.MAN,
                onClick = { onAction(CalculatorAction.SubjectChanged(EstateSubject.MAN)) },
                icon = Icons.Filled.Man,
                modifier = Modifier.fillMaxWidth().semantics { testTag = "sex_Man" },
            )
            SelectableOptionCard(
                title = stringResource(R.string.sex_woman),
                subtitle = stringResource(R.string.sex_woman_detail),
                selected = state.estateSubject == EstateSubject.WOMAN,
                onClick = { onAction(CalculatorAction.SubjectChanged(EstateSubject.WOMAN)) },
                icon = Icons.Filled.Woman,
                modifier = Modifier.fillMaxWidth().semantics { testTag = "sex_Woman" },
            )
            SelectableOptionCard(
                title = stringResource(R.string.sex_both),
                subtitle = stringResource(R.string.sex_both_detail),
                selected = state.estateSubject == EstateSubject.BOTH_SPOUSES,
                onClick = { onAction(CalculatorAction.SubjectChanged(EstateSubject.BOTH_SPOUSES)) },
                icon = Icons.Filled.People,
                modifier = Modifier.fillMaxWidth().semantics { testTag = "sex_Both" },
            )
        }
    }
    if (state.estateSubject != null) {
        item {
            Spacer(Modifier.height(20.dp))
            SectionHeader(
                stringResource(R.string.name_header),
                stringResource(R.string.name_reason),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.estateSubject != EstateSubject.WOMAN) {
                    OutlinedTextField(
                        value = state.manName,
                        onValueChange = { onAction(CalculatorAction.ManNameChanged(it)) },
                        label = { Text(stringResource(R.string.name_man)) },
                        placeholder = { Text(stringResource(R.string.name_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = if (state.isBothSpouses) ImeAction.Next else ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("man_name"),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
                if (state.estateSubject != EstateSubject.MAN) {
                    OutlinedTextField(
                        value = state.womanName,
                        onValueChange = { onAction(CalculatorAction.WomanNameChanged(it)) },
                        label = { Text(stringResource(R.string.name_woman)) },
                        placeholder = { Text(stringResource(R.string.name_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("woman_name"),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.immediateHeirsStep(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    item {
        Spacer(Modifier.height(8.dp))
        SectionHeader(
            stringResource(R.string.family_of_deceased_header),
            stringResource(
                if (state.isBothSpouses) R.string.family_of_both_sub else R.string.family_of_deceased_sub,
            ),
        )
    }
    if (state.extendedHeirsAreIrrelevant) {
        item {
            Card(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = panelCardColors(highlighted = true),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(0.dp),
                border = panelCardBorder(selected = true),
            ) {
                Text(
                    stringResource(R.string.skip_extended_notice),
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    item { SectionHeader(stringResource(R.string.section_children), stringResource(R.string.section_children_sub)) }
    items(listOf(HeirType.SON, HeirType.DAUGHTER)) { heir ->
        HeirCounterRow(
            label = stringResource(if (heir == HeirType.SON) R.string.heir_sons else R.string.heir_daughters),
            arabicLabel = heir.arabicName,
            count = state.heirCounts[heir] ?: 0,
            maxCount = heir.maxCount,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it)) },
            rowTag = heir.name,
        )
    }

    item {
        SectionHeader(
            stringResource(R.string.section_grandchildren),
            stringResource(R.string.section_grandchildren_sub),
        )
    }
    items(listOf(HeirType.SONS_SON, HeirType.SONS_DAUGHTER)) { heir ->
        HeirCounterRow(
            label = stringResource(if (heir == HeirType.SONS_SON) R.string.heir_sons_sons else R.string.heir_sons_daughters),
            arabicLabel = heir.arabicName,
            count = state.heirCounts[heir] ?: 0,
            maxCount = heir.maxCount,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it)) },
            rowTag = heir.name,
        )
    }

    if (state.isBothSpouses) {
        immediateSide(
            header = R.string.section_mans_family,
            sub = R.string.section_mans_family_sub,
            spouses = listOf(HeirType.WIFE),
            side = HeirSide.MAN,
            counts = state.heirCounts,
            onAction = onAction,
        )
        immediateSide(
            header = R.string.section_womans_family,
            sub = R.string.section_womans_family_sub,
            spouses = listOf(HeirType.HUSBAND),
            side = HeirSide.WOMAN,
            counts = state.womanHeirCounts,
            onAction = onAction,
        )
    } else {
        state.spouseTypes.forEach { spouse ->
            item { SectionHeader(stringResource(R.string.section_spouse)) }
            item {
                HeirCounterRow(
                    label = stringResource(if (spouse == HeirType.WIFE) R.string.heir_wives else R.string.heir_husband),
                    arabicLabel = spouse.arabicName,
                    count = state.heirCounts[spouse] ?: 0,
                    maxCount = spouse.maxCount,
                    helperText = if (spouse == HeirType.WIFE) stringResource(R.string.heir_wives_helper) else null,
                    onCountChange = { onAction(CalculatorAction.HeirCountChanged(spouse, it)) },
                    rowTag = spouse.name,
                )
            }
        }
        item { SectionHeader(stringResource(R.string.section_parents)) }
        items(listOf(HeirType.FATHER, HeirType.MOTHER)) { heir ->
            HeirCounterRow(
                label = stringResource(if (heir == HeirType.FATHER) R.string.heir_father else R.string.heir_mother),
                arabicLabel = heir.arabicName,
                count = state.heirCounts[heir] ?: 0,
                maxCount = 1,
                onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it)) },
                rowTag = heir.name,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.immediateSide(
    header: Int,
    sub: Int,
    spouses: List<HeirType>,
    side: HeirSide,
    counts: Map<HeirType, Int>,
    onAction: (CalculatorAction) -> Unit,
) {
    item { SectionHeader(stringResource(header), stringResource(sub)) }
    spouses.forEach { spouse ->
        item {
            HeirCounterRow(
                label = stringResource(if (spouse == HeirType.WIFE) R.string.heir_wives else R.string.heir_husband),
                arabicLabel = spouse.arabicName,
                count = counts[spouse] ?: 0,
                maxCount = spouse.maxCount,
                helperText = if (spouse == HeirType.WIFE) stringResource(R.string.heir_wives_helper) else null,
                onCountChange = { onAction(CalculatorAction.HeirCountChanged(spouse, it, side)) },
                rowTag = "${side.name}_${spouse.name}",
            )
        }
    }
    items(listOf(HeirType.FATHER, HeirType.MOTHER)) { heir ->
        HeirCounterRow(
            label = stringResource(if (heir == HeirType.FATHER) R.string.heir_father else R.string.heir_mother),
            arabicLabel = heir.arabicName,
            count = counts[heir] ?: 0,
            maxCount = 1,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it, side)) },
            rowTag = "${side.name}_${heir.name}",
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.extendedHeirsStep(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    if (state.isBothSpouses) {
        if (!state.manExtendedHeirsAreIrrelevant) {
            item { SectionHeader(stringResource(R.string.section_mans_family)) }
            extendedRelatives(state.heirCounts, HeirSide.MAN, onAction)
        }
        if (!state.womanExtendedHeirsAreIrrelevant) {
            item { SectionHeader(stringResource(R.string.section_womans_family)) }
            extendedRelatives(state.womanHeirCounts, HeirSide.WOMAN, onAction)
        }
    } else {
        extendedRelatives(state.heirCounts, HeirSide.MAN, onAction)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.extendedRelatives(
    counts: Map<HeirType, Int>,
    side: HeirSide,
    onAction: (CalculatorAction) -> Unit,
) {
    item {
        SectionHeader(
            stringResource(R.string.section_grandparents),
            stringResource(R.string.section_grandparents_sub),
        )
    }
    items(listOf(HeirType.PATERNAL_GRANDFATHER, HeirType.PATERNAL_GRANDMOTHER, HeirType.MATERNAL_GRANDMOTHER)) { heir ->
        HeirCounterRow(
            label = stringResource(
                when (heir) {
                    HeirType.PATERNAL_GRANDFATHER -> R.string.heir_fathers_father
                    HeirType.PATERNAL_GRANDMOTHER -> R.string.heir_fathers_mother
                    else -> R.string.heir_mothers_mother
                },
            ),
            arabicLabel = heir.arabicName,
            count = counts[heir] ?: 0,
            maxCount = 1,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it, side)) },
            rowTag = "${side.name}_${heir.name}",
        )
    }

    item {
        SectionHeader(
            stringResource(R.string.section_siblings),
            stringResource(R.string.section_siblings_sub),
        )
    }
    items(
        listOf(
            HeirType.FULL_BROTHER to R.string.heir_full_brothers,
            HeirType.FULL_SISTER to R.string.heir_full_sisters,
            HeirType.PATERNAL_BROTHER to R.string.heir_paternal_brothers,
            HeirType.PATERNAL_SISTER to R.string.heir_paternal_sisters,
            HeirType.MATERNAL_BROTHER to R.string.heir_maternal_brothers,
            HeirType.MATERNAL_SISTER to R.string.heir_maternal_sisters,
        ),
    ) { (heir, labelRes) ->
        HeirCounterRow(
            label = stringResource(labelRes),
            arabicLabel = heir.arabicName,
            count = counts[heir] ?: 0,
            maxCount = heir.maxCount,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it, side)) },
            rowTag = "${side.name}_${heir.name}",
        )
    }

    item {
        SectionHeader(
            stringResource(R.string.section_collaterals),
            stringResource(R.string.section_collaterals_sub),
        )
    }
    items(
        listOf(
            HeirType.FULL_BROTHERS_SON to R.string.heir_full_brothers_sons,
            HeirType.PATERNAL_BROTHERS_SON to R.string.heir_paternal_brothers_sons,
            HeirType.FULL_PATERNAL_UNCLE to R.string.heir_full_paternal_uncles,
            HeirType.PATERNAL_UNCLE to R.string.heir_paternal_uncles,
            HeirType.FULL_PATERNAL_UNCLES_SON to R.string.heir_full_paternal_uncles_sons,
            HeirType.PATERNAL_UNCLES_SON to R.string.heir_paternal_uncles_sons,
        ),
    ) { (heir, labelRes) ->
        HeirCounterRow(
            label = stringResource(labelRes),
            arabicLabel = heir.arabicName,
            count = counts[heir] ?: 0,
            maxCount = heir.maxCount,
            onCountChange = { onAction(CalculatorAction.HeirCountChanged(heir, it, side)) },
            rowTag = "${side.name}_${heir.name}",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.reviewStep(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    item {
        SectionHeader(
            stringResource(R.string.review_header),
            stringResource(R.string.review_subtitle),
        )
    }
    item {
        ReviewCard(onClick = { onAction(CalculatorAction.GoToStep(WizardStep.DECEASED)) }) {
            Text(stringResource(R.string.review_deceased), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            KeyValueRow(
                stringResource(R.string.review_sex),
                stringResource(
                    when (state.estateSubject) {
                        EstateSubject.MAN -> R.string.sex_man
                        EstateSubject.WOMAN -> R.string.sex_woman
                        EstateSubject.BOTH_SPOUSES -> R.string.sex_both
                        null -> R.string.sex_man
                    },
                ),
            )
            if (state.estateSubject != EstateSubject.WOMAN && state.manName.isNotBlank()) {
                KeyValueRow(stringResource(R.string.name_man), state.manName.trim())
            }
            if (state.estateSubject != EstateSubject.MAN && state.womanName.isNotBlank()) {
                KeyValueRow(stringResource(R.string.name_woman), state.womanName.trim())
            }
        }
    }
    item {
        Spacer(Modifier.height(8.dp))
        SectionHeader(
            stringResource(R.string.school_question),
            stringResource(R.string.school_reason),
        )
    }
    items(Madhhab.entries.toList()) { madhhab ->
        SelectableOptionCard(
            title = madhhab.displayName,
            subtitle = "${madhhab.arabicName}  ·  ${madhhab.shortBlurb()}",
            selected = state.madhhab == madhhab,
            onClick = { onAction(CalculatorAction.MadhhabChanged(madhhab)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
    }
    item {
        ReviewCard(onClick = { onAction(CalculatorAction.GoToStep(WizardStep.ESTATE)) }) {
            Text(stringResource(R.string.review_estate), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            state.estateComposition().forEach { asset ->
                val suffix = if (state.isBothSpouses) {
                    " · ${stringResource(asset.belonging.labelRes())}"
                } else {
                    ""
                }
                KeyValueRow(asset.displayName() + suffix, asset.amount.toDisplayString())
            }
            val debts = state.debtComposition()
            if (debts.isNotEmpty()) {
                debts.forEach { debt ->
                    val suffix = if (state.isBothSpouses) {
                        " · ${stringResource(debt.belonging.labelRes())}"
                    } else {
                        ""
                    }
                    KeyValueRow(
                        debt.displayName() + suffix,
                        stringResource(R.string.debt_amount_display, debt.amount.toDisplayString()),
                    )
                }
            }
            if (state.isBothSpouses) {
                KeyValueRow(
                    stringResource(R.string.estate_man_total),
                    state.netEstateFor(Sex.MALE).getOrNull()?.toDisplayString()
                        ?: Money.zero(state.currency).toDisplayString(),
                )
                KeyValueRow(
                    stringResource(R.string.estate_woman_total),
                    state.netEstateFor(Sex.FEMALE).getOrNull()?.toDisplayString()
                        ?: Money.zero(state.currency).toDisplayString(),
                )
            }
            KeyValueRow(
                stringResource(R.string.estate_running_total),
                state.netEstateOrError().getOrNull()?.toDisplayString()
                    ?: stringResource(R.string.estate_display, state.estateInput.ifBlank { "0" }, state.currency.code),
            )
        }
    }
    item {
        ReviewCard(onClick = { onAction(CalculatorAction.GoToStep(WizardStep.IMMEDIATE_HEIRS)) }) {
            Text(stringResource(R.string.review_relatives), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (state.totalHeirs == 0) {
                Text(
                    stringResource(R.string.review_no_relatives),
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.heirsFor(Sex.MALE).entries.sortedBy { it.key.ordinal }.forEach { (heir, count) ->
                        val prefix = if (state.isBothSpouses) stringResource(R.string.chip_man_prefix) else ""
                        HeirChip(prefix + heir.localizedChip(count))
                    }
                    if (state.isBothSpouses) {
                        state.heirsFor(Sex.FEMALE).entries.sortedBy { it.key.ordinal }.forEach { (heir, count) ->
                            HeirChip(stringResource(R.string.chip_woman_prefix) + heir.localizedChip(count))
                        }
                    }
                }
            }
        }
    }
    item {
        Card(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = panelCardColors(),
            shape = MaterialTheme.shapes.medium,
            elevation = CardDefaults.cardElevation(0.dp),
            border = panelCardBorder(),
        ) {
            Text(
                stringResource(R.string.review_disclaimer),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ReviewCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = panelCardColors(),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { content() }
            Column(horizontalAlignment = Alignment.End) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.tap_to_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WizardStep.titleText(): String = stringResource(
    when (this) {
        WizardStep.DECEASED -> R.string.wizard_deceased_title
        WizardStep.ESTATE -> R.string.wizard_estate_title
        WizardStep.IMMEDIATE_HEIRS -> R.string.wizard_immediate_title
        WizardStep.EXTENDED_HEIRS -> R.string.wizard_extended_title
        WizardStep.REVIEW -> R.string.wizard_review_title
    },
)

@Composable
private fun WizardStep.subtitleText(): String = stringResource(
    when (this) {
        WizardStep.DECEASED -> R.string.wizard_deceased_subtitle
        WizardStep.ESTATE -> R.string.wizard_estate_subtitle
        WizardStep.IMMEDIATE_HEIRS -> R.string.wizard_immediate_subtitle
        WizardStep.EXTENDED_HEIRS -> R.string.wizard_extended_subtitle
        WizardStep.REVIEW -> R.string.wizard_review_subtitle
    },
)

internal fun emptyState() = CalculatorUiState()

internal fun CalculationResult?.isCompleted() = this is CalculationResult.Completed
