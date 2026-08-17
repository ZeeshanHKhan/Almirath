package com.zhk.faraid.feature.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.HeirAllocation
import com.zhk.faraid.core.model.HeirStatus
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.SettlementKind
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.feature.R
import com.zhk.faraid.feature.calculator.ResolvedEstateAsset
import com.zhk.faraid.feature.calculator.ResolvedEstateDebt
import com.zhk.faraid.feature.calculator.displayName
import com.zhk.faraid.feature.calculator.floorTimes
import com.zhk.faraid.feature.calculator.shareFor
import com.zhk.faraid.feature.common.ExpandableReason
import com.zhk.faraid.feature.common.HeirChip
import com.zhk.faraid.feature.common.KeyValueRow
import com.zhk.faraid.feature.common.LtrText
import com.zhk.faraid.feature.common.SectionHeader
import com.zhk.faraid.feature.common.ShareBar
import com.zhk.faraid.feature.common.StatusChip
import com.zhk.faraid.feature.common.panelCardBorder
import com.zhk.faraid.feature.common.panelCardColors
import com.zhk.faraid.feature.common.localizedAllocationExplanation
import com.zhk.faraid.feature.common.localizedBlockedExplanation
import com.zhk.faraid.feature.common.localizedChip
import com.zhk.faraid.feature.common.localizedDisputedBody
import com.zhk.faraid.feature.common.localizedDisputedTitle
import com.zhk.faraid.feature.common.localizedName
import com.zhk.faraid.feature.common.localizedRuleCatalogLines
import com.zhk.faraid.feature.common.localizedSettlementExplanation
import com.zhk.faraid.feature.common.localizedTitle
import com.zhk.faraid.feature.common.localizedValidation
import com.zhk.faraid.feature.common.localizedWithCount

/**
 * The screen the whole app exists for.
 *
 * A number nobody can explain is worse than no number. Every section answers a question a family
 * actually asks — who gets what, why does this person get nothing, why do the shares not look like
 * the plain fractions they expected.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
    result: CalculationResult?,
    showTrace: Boolean,
    engineFailure: String?,
    saveMessage: String?,
    isSaving: Boolean,
    isReadOnly: Boolean,
    onBack: () -> Unit,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit,
    onSave: (String) -> Unit,
    onDismissMessage: () -> Unit,
    onStartOver: (() -> Unit)? = null,
    heirSummary: Map<HeirType, Int> = emptyMap(),
    assets: List<ResolvedEstateAsset> = emptyList(),
    debts: List<ResolvedEstateDebt> = emptyList(),
    spouseResult: CalculationResult? = null,
    documentTitle: String = "",
    manEstateTitle: String? = null,
    womanEstateTitle: String? = null,
    suggestedSaveLabel: String = "",
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var saveLabel by remember { mutableStateOf(suggestedSaveLabel) }
    val snackbar = remember { SnackbarHostState() }
    val untitled = stringResource(R.string.untitled_calculation)
    val completed = result as? CalculationResult.Completed
    val spouseCompleted = spouseResult as? CalculationResult.Completed
    val scholar = result as? CalculationResult.RequiresScholarReview
    val anyCompleted = completed != null || spouseCompleted != null
    val dual = spouseResult != null

    LaunchedEffect(saveMessage) {
        if (saveMessage != null) {
            snackbar.showSnackbar(saveMessage)
            onDismissMessage()
        }
    }

    val schoolChip = (completed ?: spouseCompleted)?.case?.ruleSet?.id?.madhhab?.displayName

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        documentTitle.ifBlank { stringResource(R.string.results_title) },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.go_back))
                    }
                },
                actions = {
                    if (schoolChip != null) {
                        StatusChip(
                            schoolChip,
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (anyCompleted) {
                Surface(tonalElevation = 0.dp, color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showShareSheet = true },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.action_share)) }
                        if (!isReadOnly) {
                            Button(
                                onClick = { showSaveDialog = true },
                                enabled = !isSaving,
                                modifier = Modifier.weight(1f).testTag("save_button"),
                            ) { Text(stringResource(if (isSaving) R.string.action_saving else R.string.action_save)) }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            when {
                engineFailure != null -> item { ErrorCard(engineFailure) }
                dual -> {
                    item {
                        SectionHeader(manEstateTitle ?: stringResource(R.string.results_man_estate))
                    }
                    emitResult(
                        result,
                        showTrace,
                        onStartOver = null,
                        assets.assetShare(Sex.MALE),
                        debts.debtShare(Sex.MALE),
                        heirSummary,
                    )
                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(womanEstateTitle ?: stringResource(R.string.results_woman_estate))
                    }
                    emitResult(
                        spouseResult,
                        showTrace,
                        onStartOver,
                        assets.assetShare(Sex.FEMALE),
                        debts.debtShare(Sex.FEMALE),
                        (spouseResult as? CalculationResult.Completed)?.case?.presentHeirs
                            ?: (spouseResult as? CalculationResult.RequiresScholarReview)?.let { emptyMap() }
                            ?: emptyMap(),
                    )
                }
                result is CalculationResult.InvalidInput -> item {
                    val lines = ArrayList<String>(result.errors.size)
                    for (error in result.errors) {
                        lines += "• ${localizedValidation(error)}"
                    }
                    ErrorCard(lines.joinToString("\n"))
                }
                scholar != null -> scholarContent(scholar, heirSummary, onStartOver)
                completed != null -> completedContent(completed, showTrace, onStartOver, assets, debts)
                else -> item {
                    Text(stringResource(R.string.no_calculation), Modifier.padding(24.dp))
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_dialog_title)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.save_dialog_body),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = saveLabel,
                        onValueChange = { saveLabel = it },
                        label = { Text(stringResource(R.string.save_label)) },
                        placeholder = { Text(suggestedSaveLabel.ifBlank { stringResource(R.string.save_placeholder) }) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSave(saveLabel.ifBlank { suggestedSaveLabel.ifBlank { untitled } })
                        showSaveDialog = false
                        saveLabel = ""
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.action_not_now))
                }
            },
        )
    }

    if (showShareSheet) {
        ModalBottomSheet(onDismissRequest = { showShareSheet = false }) {
            Column(Modifier.padding(bottom = 28.dp)) {
                Text(
                    stringResource(R.string.share_how),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                ShareChoiceRow(
                    icon = { Icon(Icons.AutoMirrored.Outlined.TextSnippet, contentDescription = null) },
                    label = stringResource(R.string.action_share_text),
                    onClick = {
                        showShareSheet = false
                        onShareText()
                    },
                )
                ShareChoiceRow(
                    icon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                    label = stringResource(R.string.action_share_pdf),
                    onClick = {
                        showShareSheet = false
                        onSharePdf()
                    },
                )
            }
        }
    }
}

@Composable
private fun ShareChoiceRow(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = panelCardColors(),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Text(label, modifier = Modifier.padding(start = 16.dp), fontWeight = FontWeight.Medium)
        }
    }
}

private fun LazyListScope.emitResult(
    result: CalculationResult?,
    showTrace: Boolean,
    onStartOver: (() -> Unit)?,
    assets: List<ResolvedEstateAsset>,
    debts: List<ResolvedEstateDebt>,
    heirSummary: Map<HeirType, Int>,
) {
    when (result) {
        is CalculationResult.InvalidInput -> item {
            val lines = ArrayList<String>(result.errors.size)
            for (error in result.errors) {
                lines += "• ${localizedValidation(error)}"
            }
            ErrorCard(lines.joinToString("\n"))
        }
        is CalculationResult.RequiresScholarReview -> scholarContent(result, heirSummary, onStartOver)
        is CalculationResult.Completed -> completedContent(result, showTrace, onStartOver, assets, debts)
        null -> item {
            Text(stringResource(R.string.no_calculation), Modifier.padding(24.dp))
        }
    }
}

private fun List<ResolvedEstateAsset>.assetShare(sex: Sex): List<ResolvedEstateAsset> =
    map { it.copy(amount = it.amount.shareFor(it.belonging, sex)) }
        .filter { !it.amount.isZero || it.label.isNotEmpty() }

private fun List<ResolvedEstateDebt>.debtShare(sex: Sex): List<ResolvedEstateDebt> =
    map { it.copy(amount = it.amount.shareFor(it.belonging, sex)) }
        .filter { !it.amount.isZero || it.label.isNotEmpty() }

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.scholarContent(
    result: CalculationResult.RequiresScholarReview,
    heirSummary: Map<HeirType, Int>,
    onStartOver: (() -> Unit)?,
) {
    if (heirSummary.isNotEmpty()) {
        item { RelativesCard(heirSummary) }
    }
    items(result.issues) { issue ->
        ScholarReviewCard(localizedDisputedTitle(issue), localizedDisputedBody(issue))
    }
    if (onStartOver != null) {
        item {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onStartOver, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.start_another))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.completedContent(
    result: CalculationResult.Completed,
    showTrace: Boolean,
    onStartOver: (() -> Unit)?,
    assets: List<ResolvedEstateAsset>,
    debts: List<ResolvedEstateDebt>,
) {
    item { RelativesCard(result.case.presentHeirs) }

    if (assets.isNotEmpty() || debts.isNotEmpty()) {
        item {
            SectionHeader(
                stringResource(R.string.estate_assets_on_results),
                stringResource(
                    if (debts.isNotEmpty()) R.string.estate_assets_on_results_sub_with_debts
                    else R.string.estate_assets_on_results_sub,
                ),
            )
            Card(
                Modifier.fillMaxWidth(),
                colors = panelCardColors(),
                elevation = CardDefaults.cardElevation(0.dp),
                border = panelCardBorder(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(16.dp)) {
                    assets.forEach { asset ->
                        KeyValueRow(asset.displayName(), asset.amount.toDisplayString())
                    }
                    if (debts.isNotEmpty()) {
                        if (assets.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        }
                        Text(
                            stringResource(R.string.estate_debts_on_results),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        debts.forEach { debt ->
                            KeyValueRow(
                                debt.displayName(),
                                stringResource(R.string.debt_amount_display, debt.amount.toDisplayString()),
                            )
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    KeyValueRow(
                        stringResource(R.string.estate_running_total),
                        result.case.netEstate.toDisplayString(),
                    )
                    if (debts.isNotEmpty() && result.case.netEstate.isZero) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.estate_debts_exceed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    item { SettlementBanner(result) }

    item {
        SectionHeader(
            stringResource(R.string.who_receives),
            stringResource(R.string.who_receives_sub),
        )
    }

    items(result.allocations.filter { it.finalShare.isPositive }) { allocation ->
        AllocationCard(allocation, assets, showAssetShare = debts.isEmpty())
    }

    result.settlement.treasuryAmount?.let { amount ->
        item {
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = panelCardColors(highlighted = true),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(0.dp),
                border = panelCardBorder(selected = true),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.public_treasury), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    KeyValueRow(stringResource(R.string.treasury_share), result.settlement.treasuryShare.toString())
                    KeyValueRow(stringResource(R.string.treasury_amount), amount.toDisplayString())
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.treasury_note),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    if (result.blocked.isNotEmpty()) {
        item {
            SectionHeader(
                stringResource(R.string.receive_nothing),
                stringResource(R.string.receive_nothing_sub),
            )
        }
        items(result.blocked) { blockedHeir ->
            val sourceLines = ArrayList<String>(blockedHeir.ruleCode.sources.size)
            for (source in blockedHeir.ruleCode.sources) {
                sourceLines += stringResource(R.string.source_line, source)
            }
            ExpandableReason(
                summary = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                blockedHeir.heir.localizedWithCount(blockedHeir.count),
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                stringResource(R.string.excluded_by, blockedHeir.blockedBy.localizedName()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusChip(
                            stringResource(R.string.status_excluded),
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                },
                detail = "${localizedBlockedExplanation(blockedHeir)}\n\n" +
                    stringResource(R.string.rule_line, blockedHeir.ruleCode.name) + "\n" +
                    blockedHeir.ruleCode.localizedTitle() + "\n" +
                    sourceLines.joinToString("\n"),
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
    }

    item {
        SectionHeader(stringResource(R.string.totals), stringResource(R.string.totals_sub))
        Card(
            Modifier.fillMaxWidth(),
            colors = panelCardColors(),
            elevation = CardDefaults.cardElevation(0.dp),
            border = panelCardBorder(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(Modifier.padding(16.dp)) {
                KeyValueRow(stringResource(R.string.sum_of_shares), result.totalShare.toString())
                KeyValueRow(stringResource(R.string.common_denominator), result.commonDenominator().toString())
                KeyValueRow(stringResource(R.string.distributable_estate), result.case.netEstate.toDisplayString())
                KeyValueRow(
                    stringResource(R.string.money_allocated),
                    stringResource(
                        R.string.money_allocated_value,
                        result.totalAllocatedMinorUnits,
                        result.case.netEstate.minorUnits,
                    ),
                )
                KeyValueRow(
                    stringResource(R.string.rule_set),
                    stringResource(
                        R.string.rule_set_value,
                        result.case.ruleSet.id.madhhab.displayName,
                        result.case.ruleSet.id.version,
                    ),
                )
                KeyValueRow(stringResource(R.string.engine), result.engineVersion)
            }
        }
    }

    if (showTrace) {
        item { SectionHeader(stringResource(R.string.trace), stringResource(R.string.trace_sub)) }
        item {
            Card(
                Modifier.fillMaxWidth(),
                colors = panelCardColors(),
                elevation = CardDefaults.cardElevation(0.dp),
                border = panelCardBorder(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(16.dp)) {
                    result.trace.steps.forEach { step ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text(
                                "${step.index + 1}. ${step.stage.localizedName()}" +
                                    (step.ruleCode?.let { "  ·  ${it.name}" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(step.message, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }

    if (onStartOver != null) {
        item {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onStartOver, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.start_another))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelativesCard(heirs: Map<HeirType, Int>) {
    Card(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = panelCardColors(),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.surviving_relatives), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                heirs.entries.sortedBy { it.key.ordinal }.forEach { (heir, count) ->
                    HeirChip(heir.localizedChip(count))
                }
            }
        }
    }
}

@Composable
private fun SettlementBanner(result: CalculationResult.Completed) {
    val title = stringResource(
        when (result.settlement.kind) {
            SettlementKind.EXACT -> R.string.settlement_exact
            SettlementKind.RESIDUE_DISTRIBUTED -> R.string.settlement_residue
            SettlementKind.AWL -> R.string.settlement_awl
            SettlementKind.RADD -> R.string.settlement_radd
            SettlementKind.SURPLUS_TO_TREASURY -> R.string.settlement_treasury
        },
    )
    Card(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = panelCardColors(highlighted = true),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(selected = true),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val spousePresent = result.allocations.any {
                it.heir == HeirType.HUSBAND || it.heir == HeirType.WIFE
            }
            Text(
                localizedSettlementExplanation(
                    result.settlement,
                    result.case.ruleSet.id.madhhab.displayName,
                    spouseTakesNoRadd = spousePresent && result.settlement.ruleCode == RuleCode.RADD_APPLIED,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun AllocationCard(
    allocation: HeirAllocation,
    assets: List<ResolvedEstateAsset>,
    showAssetShare: Boolean,
) {
    val statusLabel = stringResource(
        when (allocation.status) {
            HeirStatus.ELIGIBLE_FIXED -> R.string.status_fixed
            HeirStatus.ELIGIBLE_RESIDUARY -> R.string.status_residuary
            HeirStatus.ELIGIBLE_FIXED_AND_RESIDUARY -> R.string.status_both
            HeirStatus.BLOCKED -> R.string.status_excluded
            HeirStatus.EXCLUDED_NO_RESIDUE -> R.string.status_nothing_left
        },
    )
    val percent = allocation.finalShare.toPercentDisplay()
    val name = allocation.heir.localizedWithCount(allocation.count)

    ExpandableReason(
        modifier = Modifier.padding(vertical = 4.dp),
        summary = {
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "$name, ${allocation.count} people, share ${allocation.finalShare}, ${allocation.amount}"
                },
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            allocation.heir.arabicName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StatusChip(
                        statusLabel,
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }

                Spacer(Modifier.height(10.dp))
                if (allocation.count > 1) {
                    Text(
                        stringResource(R.string.together),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    LtrText(
                        allocation.finalShare.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    LtrText(allocation.amount.toDisplayString(), style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    stringResource(R.string.percent_of_estate, percent),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (allocation.count > 1) {
                    val typicalAmount = allocation.perPersonAmounts.groupingBy { it }
                        .eachCount()
                        .maxBy { it.value }
                        .key
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.each_heir, allocation.heir.localizedName()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        LtrText(
                            allocation.perPersonShare.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LtrText(
                            typicalAmount.toDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (allocation.perPersonAmounts.distinct().size > 1) {
                        Spacer(Modifier.height(6.dp))
                        LtrText(
                            allocation.perPersonAmounts.joinToString(" · ") { it.toDisplayString() },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            stringResource(R.string.amounts_differ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                ShareBar(
                    fraction = percent.toFloatOrNull()?.div(100f) ?: 0f,
                    modifier = Modifier.padding(top = 8.dp),
                )

                if (showAssetShare && assets.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.of_which),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    assets.forEach { asset ->
                        KeyValueRow(
                            asset.displayName(),
                            asset.amount.floorTimes(allocation.finalShare).toDisplayString(),
                        )
                    }
                }

                if (allocation.originalShare != allocation.finalShare && allocation.originalShare.isPositive) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(
                            R.string.originally_adjusted,
                            allocation.originalShare.toString(),
                            allocation.finalShare.toString(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        detail = localizedAllocationExplanation(allocation) + "\n\n" +
            stringResource(R.string.rules_applied) + "\n" +
            localizedRuleCatalogLines(allocation.ruleCodes),
    )
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.cannot_calculate), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ScholarReviewCard(title: String, detail: String) {
    Card(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = panelCardColors(highlighted = true),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(selected = true),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.scholar_banner), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.scholar_will_not_guess),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
