package com.zhk.faraid.feature.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.feature.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerField(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    var open by remember { mutableStateOf(false) }

    Card(
        onClick = { open = true },
        modifier = modifier
            .fillMaxWidth()
            .semantics { testTag = "currency_picker" },
        colors = panelCardColors(),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.currency_section),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.currency_current, selected.code, currencyDisplayName(selected.code)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                supportingText ?: stringResource(R.string.currency_decimals, selected.defaultFractionDigits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (open) {
        CurrencyPickerSheet(
            selected = selected,
            onSelect = {
                onSelect(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val names = CurrencyCode.SUPPORTED.associateWith { currencyDisplayName(it.code) }
    val filtered = remember(query, names) {
        CurrencyCode.SUPPORTED.filter { currency ->
            val q = query.trim()
            q.isEmpty() ||
                currency.code.contains(q, ignoreCase = true) ||
                (names[currency]?.contains(q, ignoreCase = true) == true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(
                stringResource(R.string.currency_picker_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                singleLine = true,
                label = { Text(stringResource(R.string.currency_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            )
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(filtered, key = { it.code }) { currency ->
                    ListItem(
                        headlineContent = {
                            Text("${currency.code}  ·  ${currencyDisplayName(currency.code)}")
                        },
                        supportingContent = {
                            Text(stringResource(R.string.currency_decimals, currency.defaultFractionDigits))
                        },
                        trailingContent = {
                            RadioButton(selected = selected == currency, onClick = { onSelect(currency) })
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(currency) },
                    )
                }
            }
        }
    }
}
