package com.zhk.faraid.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhk.faraid.feature.R
import com.zhk.faraid.feature.common.panelCardBorder
import com.zhk.faraid.feature.common.panelCardColors

/**
 * First screen after launch: who this app is, in three languages, then what it does.
 *
 * Nothing about a particular estate is shown here. The next step is the deceased.
 */
@Composable
fun HomeScreen(
    onNewCalculation: () -> Unit,
    onSavedCases: () -> Unit,
    onLearn: () -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Button(
                    onClick = onNewCalculation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .semantics { testTag = "action_new" },
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        stringResource(R.string.home_begin),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TextButton(onClick = onSavedCases, modifier = Modifier.semantics { testTag = "action_saved" }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.action_saved))
                    }
                    TextButton(onClick = onLearn, modifier = Modifier.semantics { testTag = "action_learn" }) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.action_learn))
                    }
                    TextButton(onClick = onSettings, modifier = Modifier.semantics { testTag = "action_settings" }) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.action_settings))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            Image(
                painter = painterResource(R.drawable.ic_almirath),
                contentDescription = stringResource(R.string.home_name_ar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(28.dp)),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.home_name_ar),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.home_name_en),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.home_name_ur),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(28.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = panelCardColors(),
                elevation = CardDefaults.cardElevation(0.dp),
                border = panelCardBorder(),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        stringResource(R.string.home_intro_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.home_intro_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.home_intro_schools),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.home_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
