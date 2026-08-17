package com.zhk.faraid.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.repository.UserPreferences
import com.zhk.faraid.feature.R
import com.zhk.faraid.feature.common.CurrencyPickerField
import com.zhk.faraid.feature.common.SectionHeader
import com.zhk.faraid.feature.common.panelCardBorder
import com.zhk.faraid.feature.common.panelCardColors
import com.zhk.faraid.feature.common.shortBlurb

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    appVersion: String,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val cardColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.go_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            item {
                SectionHeader(
                    stringResource(R.string.school_header),
                    stringResource(R.string.school_sub),
                )
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column {
                        Madhhab.entries.forEach { madhhab ->
                            ListItem(
                                headlineContent = { Text(madhhab.displayName) },
                                supportingContent = {
                                    Text(stringResource(R.string.madhhab_line, madhhab.arabicName, madhhab.shortBlurb()))
                                },
                                trailingContent = {
                                    RadioButton(
                                        selected = prefs.madhhab == madhhab,
                                        onClick = { viewModel.setMadhhab(madhhab) },
                                    )
                                },
                                colors = cardColors,
                                modifier = Modifier
                                    .clickable { viewModel.setMadhhab(madhhab) }
                                    .semantics { testTag = "madhhab_${madhhab.name}" },
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    stringResource(R.string.currency_header),
                    stringResource(R.string.currency_sub),
                )
            }
            item {
                CurrencyPickerField(
                    selected = prefs.currency,
                    onSelect = viewModel::setCurrency,
                )
            }

            item { SectionHeader(stringResource(R.string.theme_header)) }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    val themes = listOf(
                        UserPreferences.THEME_SYSTEM to stringResource(R.string.theme_system),
                        UserPreferences.THEME_LIGHT to stringResource(R.string.theme_light),
                        UserPreferences.THEME_DARK to stringResource(R.string.theme_dark),
                    )
                    themes.forEach { (mode, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            trailingContent = {
                                RadioButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                )
                            },
                            colors = cardColors,
                            modifier = Modifier.clickable { viewModel.setThemeMode(mode) },
                        )
                    }
                }
            }

            item { SectionHeader(stringResource(R.string.display_header)) }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.show_trace)) },
                        supportingContent = { Text(stringResource(R.string.show_trace_sub)) },
                        trailingContent = {
                            Switch(checked = prefs.showCalculationTrace, onCheckedChange = viewModel::setShowTrace)
                        },
                        colors = cardColors,
                    )
                }
            }

            item {
                SectionHeader(
                    stringResource(R.string.language_header),
                    stringResource(R.string.language_sub),
                )
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    val languages = listOf(
                        UserPreferences.SYSTEM_LANGUAGE to stringResource(R.string.language_system),
                        "en" to stringResource(R.string.language_english),
                        "ar" to stringResource(R.string.language_arabic),
                        "ur" to stringResource(R.string.language_urdu),
                    )
                    languages.forEach { (tag, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            trailingContent = {
                                RadioButton(
                                    selected = prefs.languageTag == tag,
                                    onClick = { viewModel.setLanguage(tag); applyLanguage(tag) },
                                )
                            },
                            colors = cardColors,
                            modifier = Modifier.clickable { viewModel.setLanguage(tag); applyLanguage(tag) },
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    stringResource(R.string.privacy_header),
                    stringResource(R.string.privacy_sub),
                )
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(Modifier.padding(16.dp)) {
                        listOf(
                            stringResource(R.string.privacy_1),
                            stringResource(R.string.privacy_2),
                            stringResource(R.string.privacy_3),
                            stringResource(R.string.privacy_4),
                        ).forEach {
                            Text("•  $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }

            item {
                SectionHeader(stringResource(R.string.about_header))
                Card(
                    Modifier.fillMaxWidth(),
                    colors = panelCardColors(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = panelCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.about_version, appVersion),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.engine_language_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().semantics { testTag = "delete_all" },
                ) { Text(stringResource(R.string.delete_all)) }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_all_title)) },
            text = { Text(stringResource(R.string.delete_all_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteAllData(); confirmDelete = false }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_keep_them))
                }
            },
        )
    }
}

internal fun applyLanguage(tag: String) {
    val locales = if (tag == UserPreferences.SYSTEM_LANGUAGE || tag.isBlank()) {
        LocaleListCompat.getEmptyLocaleList()
    } else {
        LocaleListCompat.forLanguageTags(tag)
    }
    AppCompatDelegate.setApplicationLocales(locales)
}
