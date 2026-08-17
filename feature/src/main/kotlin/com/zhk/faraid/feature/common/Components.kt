package com.zhk.faraid.feature.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.feature.R

@Composable
fun panelCardColors(highlighted: Boolean = false) = CardDefaults.cardColors(
    containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    },
)

@Composable
fun panelCardBorder(selected: Boolean = false) = BorderStroke(
    width = if (selected) 2.dp else 1.dp,
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
)

/**
 * A relative and how many of them survive.
 *
 * Plus and minus buttons rather than a keyboard — a typo in a count silently changes everyone's
 * share. The whole row is one TalkBack node: "Daughters, 2".
 */
@Composable
fun HeirCounterRow(
    label: String,
    arabicLabel: String,
    count: Int,
    maxCount: Int,
    onCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    helperText: String? = null,
    rowTag: String = label,
) {
    val haptics = LocalHapticFeedback.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label, $arabicLabel"
                stateDescription = if (count == 0) "none recorded" else "$count recorded"
                testTag = "heir_row_$rowTag"
            },
        colors = panelCardColors(highlighted = count > 0),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(selected = count > 0),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    arabicLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (helperText != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        helperText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCountChange(count - 1)
                    },
                    enabled = count > 0,
                    modifier = Modifier.size(48.dp).clearAndSetSemantics {
                        contentDescription = "Remove one $label"
                    },
                ) { Icon(Icons.Default.Remove, contentDescription = null) }

                LtrText(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(44.dp).clearAndSetSemantics { },
                    textAlign = TextAlign.Center,
                )

                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCountChange(count + 1)
                    },
                    enabled = count < maxCount,
                    modifier = Modifier.size(48.dp).clearAndSetSemantics {
                        contentDescription = "Add one $label"
                    },
                ) { Icon(Icons.Default.Add, contentDescription = null) }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A card whose detail is hidden until asked for. The results screen shows a number for each
 * relative; the reason for that number is what turns a dispute into a conversation.
 */
@Composable
fun ExpandableReason(
    summary: @Composable () -> Unit,
    detail: String,
    modifier: Modifier = Modifier,
    expandLabel: String? = null,
) {
    val whyLabel = expandLabel ?: stringResource(R.string.why)
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = panelCardColors(),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp)) {
            summary()
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.semantics {
                    stateDescription = if (expanded) "expanded" else "collapsed"
                },
            ) {
                Text(if (expanded) stringResource(R.string.hide_explanation) else whyLabel)
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                )
            }
            if (expanded) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/**
 * A status chip that never relies on colour alone. Every state carries its own word.
 */
@Composable
fun StatusChip(text: String, container: Color, content: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        modifier = Modifier
            .background(container, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun KeyValueRow(key: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$key: $value" },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            key,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        LtrText(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun HeirChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun ShareBar(fraction: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun StepProgress(currentIndex: Int, total: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (index <= currentIndex) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
            )
        }
    }
}

@Composable
fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = panelCardColors(highlighted = selected),
        elevation = CardDefaults.cardElevation(0.dp),
        border = panelCardBorder(selected = selected),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(52.dp)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun Madhhab.shortBlurb(): String = stringResource(
    when (this) {
        Madhhab.HANAFI -> R.string.madhhab_blurb_hanafi
        Madhhab.MALIKI -> R.string.madhhab_blurb_maliki
        Madhhab.SHAFII -> R.string.madhhab_blurb_shafii
        Madhhab.HANBALI -> R.string.madhhab_blurb_hanbali
    },
)

@Composable
fun currencyDisplayName(code: String): String {
    val res = when (code) {
        "USD" -> R.string.currency_usd
        "EUR" -> R.string.currency_eur
        "GBP" -> R.string.currency_gbp
        "PKR" -> R.string.currency_pkr
        "INR" -> R.string.currency_inr
        "SAR" -> R.string.currency_sar
        "AED" -> R.string.currency_aed
        "EGP" -> R.string.currency_egp
        "MYR" -> R.string.currency_myr
        "IDR" -> R.string.currency_idr
        "TRY" -> R.string.currency_try
        "BDT" -> R.string.currency_bdt
        "NGN" -> R.string.currency_ngn
        "ZAR" -> R.string.currency_zar
        "CAD" -> R.string.currency_cad
        "AUD" -> R.string.currency_aud
        "KWD" -> R.string.currency_kwd
        "BHD" -> R.string.currency_bhd
        "OMR" -> R.string.currency_omr
        "JOD" -> R.string.currency_jod
        "TND" -> R.string.currency_tnd
        "JPY" -> R.string.currency_jpy
        else -> null
    }
    return if (res == null) code else stringResource(res)
}

/**
 * Fractions and amounts stay left-to-right inside an Arabic or Urdu layout.
 */
@Composable
fun LtrText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            style = style,
            modifier = modifier,
            fontWeight = fontWeight,
            color = color,
            textAlign = textAlign,
        )
    }
}
