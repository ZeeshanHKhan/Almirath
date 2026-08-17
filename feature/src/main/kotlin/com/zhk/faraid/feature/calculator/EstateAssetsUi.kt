package com.zhk.faraid.feature.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.feature.R
import com.zhk.faraid.feature.common.CurrencyPickerField
import com.zhk.faraid.feature.common.KeyValueRow
import com.zhk.faraid.feature.common.LtrText
import com.zhk.faraid.feature.common.panelCardBorder
import com.zhk.faraid.feature.common.panelCardColors

internal fun LazyListScope.estateStep(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    item {
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.estate_question),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(
                if (state.isBothSpouses) R.string.estate_reason_both else R.string.estate_reason_short,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
    item {
        EstatePanel(
            title = stringResource(R.string.currency_section),
            subtitle = stringResource(R.string.currency_reason),
        ) {
            CurrencyPickerField(
                selected = state.currency,
                onSelect = { onAction(CalculatorAction.CurrencyChanged(it)) },
            )
        }
    }
    item {
        val cashPreview = runCatching {
            if (state.estateInput.isBlank()) null
            else Money.parse(state.estateInput, state.currency).toDisplayString()
        }.getOrNull()
        EstatePanel(
            title = stringResource(R.string.estate_label),
            subtitle = stringResource(R.string.estate_zero_hint),
        ) {
            OutlinedTextField(
                value = state.estateInput,
                onValueChange = { onAction(CalculatorAction.EstateChanged(it)) },
                label = { Text(stringResource(R.string.asset_value)) },
                prefix = { Text(state.currency.code) },
                isError = state.fieldErrors["estate"] != null,
                supportingText = {
                    Text(state.fieldErrors["estate"] ?: cashPreview.orEmpty())
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("estate_field"),
                shape = MaterialTheme.shapes.medium,
            )
            if (state.isBothSpouses) {
                Spacer(Modifier.height(12.dp))
                BelongingChips(
                    selected = state.savingsBelonging,
                    onSelect = { onAction(CalculatorAction.SavingsBelongingChanged(it)) },
                )
            }
        }
    }
    items(state.assets, key = { it.id }) { asset ->
        EstatePanel(
            title = asset.kind.localizedLabel(),
            subtitle = asset.kind.sectionHint(),
            modifier = Modifier.testTag("asset_${asset.kind.name}"),
        ) {
            AssetFields(asset = asset, state = state, onAction = onAction)
            if (state.isBothSpouses) {
                Spacer(Modifier.height(12.dp))
                BelongingChips(
                    selected = asset.belonging,
                    onSelect = { onAction(CalculatorAction.AssetBelongingChanged(asset.id, it)) },
                )
            }
        }
    }
    item {
        OutlinedButton(
            onClick = { onAction(CalculatorAction.AssetAdded(EstateAssetKind.MISC)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
            Text(stringResource(R.string.asset_add))
        }
    }
    item {
        EstatePanel(
            title = stringResource(R.string.debts_section),
            subtitle = stringResource(R.string.debts_reason),
        ) {
            state.debts.forEach { debt ->
                DebtFields(debt = debt, state = state, onAction = onAction)
                Spacer(Modifier.height(16.dp))
            }
            OutlinedButton(
                onClick = { onAction(CalculatorAction.DebtAdded(EstateDebtKind.PERSONAL)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.debt_add))
            }
        }
    }
    item {
        val gross = state.grossEstateOrError().getOrNull()
        val owed = state.debtsTotalOrError().getOrNull()
        val total = state.netEstateOrError().getOrNull()
        EstatePanel(
            title = stringResource(R.string.estate_running_total),
            highlighted = true,
        ) {
            if (owed != null && !owed.isZero) {
                Text(stringResource(R.string.estate_gross_total), style = MaterialTheme.typography.titleSmall)
                LtrText(
                    gross?.toDisplayString() ?: Money.zero(state.currency).toDisplayString(),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.estate_debts_total), style = MaterialTheme.typography.titleSmall)
                LtrText(
                    stringResource(R.string.debt_amount_display, owed.toDisplayString()),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.estate_running_total), fontWeight = FontWeight.SemiBold)
            }
            LtrText(
                total?.toDisplayString() ?: Money.zero(state.currency).toDisplayString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            if (state.isBothSpouses) {
                Spacer(Modifier.height(16.dp))
                KeyValueRow(
                    stringResource(R.string.estate_man_total),
                    state.netEstateFor(Sex.MALE).getOrNull()
                        ?.toDisplayString() ?: Money.zero(state.currency).toDisplayString(),
                )
                Spacer(Modifier.height(8.dp))
                KeyValueRow(
                    stringResource(R.string.estate_woman_total),
                    state.netEstateFor(Sex.FEMALE).getOrNull()
                        ?.toDisplayString() ?: Money.zero(state.currency).toDisplayString(),
                )
            }
            if (state.nothingLeftAfterDebts()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.estate_debts_exceed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EstatePanel(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier.fillMaxWidth().padding(vertical = 10.dp),
        colors = panelCardColors(highlighted = highlighted),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(selected = highlighted),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AssetFields(
    asset: EstateAsset,
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    val error = state.fieldErrors["asset:${asset.id}"]
    val extraMisc = asset.kind == EstateAssetKind.MISC &&
        state.assets.count { it.kind == EstateAssetKind.MISC } > 1
    if (extraMisc) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onAction(CalculatorAction.AssetRemoved(asset.id)) }) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.asset_remove))
            }
        }
    }
    if (asset.kind == EstateAssetKind.MISC) {
        OutlinedTextField(
            value = asset.label,
            onValueChange = { onAction(CalculatorAction.AssetLabelChanged(asset.id, it)) },
            label = { Text(stringResource(R.string.asset_misc_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )
        Spacer(Modifier.height(12.dp))
    }
    if (asset.kind == EstateAssetKind.JEWELLERY) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 12.dp),
        ) {
            FilterChip(
                selected = asset.jewelleryMode == JewelleryEntryMode.VALUE,
                onClick = {
                    onAction(CalculatorAction.AssetJewelleryModeChanged(asset.id, JewelleryEntryMode.VALUE))
                },
                label = { Text(stringResource(R.string.jewellery_as_value)) },
            )
            FilterChip(
                selected = asset.jewelleryMode == JewelleryEntryMode.WEIGHT,
                onClick = {
                    onAction(CalculatorAction.AssetJewelleryModeChanged(asset.id, JewelleryEntryMode.WEIGHT))
                },
                label = { Text(stringResource(R.string.jewellery_as_weight)) },
            )
        }
    }
    if (asset.usesWeight) {
        OutlinedTextField(
            value = asset.weightGramsInput,
            onValueChange = { onAction(CalculatorAction.AssetWeightChanged(asset.id, it)) },
            label = { Text(stringResource(R.string.jewellery_weight)) },
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = asset.pricePerGramInput,
            onValueChange = { onAction(CalculatorAction.AssetPricePerGramChanged(asset.id, it)) },
            label = { Text(stringResource(R.string.jewellery_price_per_gram)) },
            prefix = { Text(state.currency.code) },
            isError = error != null,
            supportingText = {
                val computed = asset.resolve(state.currency).getOrNull()
                Text(
                    error ?: if (computed != null && !computed.isZero) {
                        stringResource(R.string.jewellery_computed, computed.toDisplayString())
                    } else {
                        ""
                    },
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )
    } else {
        val preview = asset.resolve(state.currency).getOrNull()
            ?.takeIf { !it.isZero }
            ?.toDisplayString()
        OutlinedTextField(
            value = asset.amountInput,
            onValueChange = { onAction(CalculatorAction.AssetAmountChanged(asset.id, it)) },
            label = { Text(stringResource(R.string.asset_value)) },
            prefix = { Text(state.currency.code) },
            isError = error != null,
            supportingText = { Text(error ?: preview.orEmpty()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )
    }
}

@Composable
private fun DebtFields(
    debt: EstateDebt,
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
) {
    val error = state.fieldErrors["debt:${debt.id}"]
    Column(Modifier.fillMaxWidth().testTag("debt_${debt.kind.name}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                debt.kind.localizedLabel(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            val extraPersonal = debt.kind == EstateDebtKind.PERSONAL &&
                state.debts.count { it.kind == EstateDebtKind.PERSONAL } > 1
            if (extraPersonal) {
                IconButton(onClick = { onAction(CalculatorAction.DebtRemoved(debt.id)) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.debt_remove))
                }
            }
        }
        if (debt.kind == EstateDebtKind.PERSONAL) {
            OutlinedTextField(
                value = debt.label,
                onValueChange = { onAction(CalculatorAction.DebtLabelChanged(debt.id, it)) },
                label = { Text(stringResource(R.string.debt_creditor_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = MaterialTheme.shapes.medium,
            )
        }
        val preview = debt.resolve(state.currency).getOrNull()
            ?.takeIf { !it.isZero }
            ?.toDisplayString()
        OutlinedTextField(
            value = debt.amountInput,
            onValueChange = { onAction(CalculatorAction.DebtAmountChanged(debt.id, it)) },
            label = { Text(stringResource(R.string.debt_amount)) },
            prefix = { Text(state.currency.code) },
            isError = error != null,
            supportingText = { Text(error ?: preview.orEmpty()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = MaterialTheme.shapes.medium,
        )
        if (state.isBothSpouses) {
            Spacer(Modifier.height(8.dp))
            BelongingChips(
                selected = debt.belonging,
                onSelect = { onAction(CalculatorAction.DebtBelongingChanged(debt.id, it)) },
            )
        }
    }
}

@Composable
private fun EstateAssetKind.sectionHint(): String? = when (this) {
    EstateAssetKind.PROPERTY -> stringResource(R.string.asset_hint_property)
    EstateAssetKind.JEWELLERY -> stringResource(R.string.asset_hint_jewellery)
    EstateAssetKind.RETIREMENT_401K -> stringResource(R.string.asset_hint_401k)
    EstateAssetKind.STOCKS -> stringResource(R.string.asset_hint_stocks)
    EstateAssetKind.MISC -> stringResource(R.string.asset_hint_misc)
    EstateAssetKind.SAVINGS -> null
}

@Composable
internal fun EstateAssetKind.localizedLabel(): String = stringResource(
    when (this) {
        EstateAssetKind.SAVINGS -> R.string.estate_label
        EstateAssetKind.PROPERTY -> R.string.asset_kind_property
        EstateAssetKind.JEWELLERY -> R.string.asset_kind_jewellery
        EstateAssetKind.RETIREMENT_401K -> R.string.asset_kind_401k
        EstateAssetKind.STOCKS -> R.string.asset_kind_stocks
        EstateAssetKind.MISC -> R.string.asset_kind_misc
    },
)

@Composable
internal fun ResolvedEstateAsset.displayName(): String {
    val kind = kind.localizedLabel()
    return if (label.isBlank()) kind else "$kind · $label"
}

@Composable
internal fun EstateDebtKind.localizedLabel(): String = stringResource(
    when (this) {
        EstateDebtKind.MORTGAGE -> R.string.debt_kind_mortgage
        EstateDebtKind.CAR_LOAN -> R.string.debt_kind_car
        EstateDebtKind.PERSONAL -> R.string.debt_kind_personal
    },
)

@Composable
internal fun ResolvedEstateDebt.displayName(): String {
    val kind = kind.localizedLabel()
    return if (label.isBlank()) kind else "$kind · $label"
}

internal fun AssetBelonging.labelRes(): Int = when (this) {
    AssetBelonging.MAN -> R.string.belonging_man
    AssetBelonging.WOMAN -> R.string.belonging_woman
    AssetBelonging.JOINT -> R.string.belonging_joint
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun BelongingChips(
    selected: AssetBelonging,
    onSelect: (AssetBelonging) -> Unit,
) {
    Text(
        stringResource(R.string.belonging_question),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssetBelonging.entries.forEach { belonging ->
            FilterChip(
                selected = selected == belonging,
                onClick = { onSelect(belonging) },
                label = { Text(stringResource(belonging.labelRes())) },
            )
        }
    }
}
