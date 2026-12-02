package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.history.HistoryEntity
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.theme.appAnimateItemModifier
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryBottomSheet(
    currentExpression: String,
    livePreview: String,
    copyableCurrentResult: String?,
    history: List<HistoryEntity>,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onReuseExpression: (String) -> Unit,
    onReuseResult: (String) -> Unit,
    onCopyResult: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    val view = LocalView.current
    var isDismissing by remember { mutableStateOf(false) }

    val todayLabel = stringResource(R.string.history_today)
    val yesterdayLabel = stringResource(R.string.history_yesterday)

    val groupedHistory = remember(history, todayLabel, yesterdayLabel) {
        groupHistoryByDay(history, todayLabel, yesterdayLabel)
    }

    val closeAndRun: (() -> Unit) -> Unit = { action ->
        if (!isDismissing) {
            isDismissing = true
            if (appAnimationsEnabled) {
                coroutineScope.launch {
                    try {
                        sheetState.hide()
                    } finally {
                        onDismiss()
                        action()
                    }
                }
            } else {
                onDismiss()
                action()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isDismissing) {
                isDismissing = true
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("history_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .semantics { heading() }
            )

            // Pinned "Current expression" section
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .combinedClickable(
                        enabled = !isDismissing,
                        onClick = { closeAndRun {} },
                        onLongClick = {
                            if (copyableCurrentResult != null) {
                                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.LONG_PRESS)
                                onCopyResult(copyableCurrentResult)
                            }
                        }
                    )
                    .testTag("history_current_expression_card"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.history_current_expression),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (currentExpression.isEmpty()) {
                        Text(
                            text = stringResource(R.string.history_no_current_expression),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    } else {
                        Text(
                            text = currentExpression,
                            style = TextStyle(
                                fontFamily = appFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (livePreview.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "= $livePreview",
                                style = TextStyle(
                                    fontFamily = appFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            AnimatedContent(
                targetState = history.isEmpty(),
                transitionSpec = { AppMotion.subtleFadeTransition(appAnimationsEnabled) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                label = "history_empty_or_list"
            ) { isEmpty ->
                if (isEmpty) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 44.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.history_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groupedHistory.forEach { (dateHeader, entries) ->
                            item(key = "header_$dateHeader") {
                                Text(
                                    text = dateHeader,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .then(appAnimateItemModifier(appAnimationsEnabled))
                                        .padding(top = 8.dp, bottom = 4.dp, start = 4.dp)
                                        .semantics { heading() }
                                )
                            }
                            items(
                                items = entries,
                                key = { it.id }
                            ) { entry ->
                                HistoryEntryCard(
                                    entry = entry,
                                    hapticsEnabled = hapticsEnabled,
                                    enabled = !isDismissing,
                                    onTapExpression = {
                                        closeAndRun { onReuseExpression(entry.expression) }
                                    },
                                    onTapResult = {
                                        closeAndRun { onReuseResult(entry.result) }
                                    },
                                    onLongPressResult = {
                                        val clean = entry.result.replace(",", "").replace('−', '-')
                                        onCopyResult(clean)
                                    },
                                    modifier = appAnimateItemModifier(appAnimationsEnabled)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryEntryCard(
    entry: HistoryEntity,
    hapticsEnabled: Boolean,
    enabled: Boolean,
    onTapExpression: () -> Unit,
    onTapResult: () -> Unit,
    onLongPressResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val appFontFamily = LocalAppFontFamily.current

    val exprDesc = stringResource(R.string.cd_history_reuse_expression, entry.expression)
    val resultDesc = stringResource(R.string.cd_history_reuse_result, entry.result)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_item_${entry.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = entry.expression,
                style = TextStyle(
                    fontFamily = appFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        enabled = enabled,
                        onClick = {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onTapExpression()
                        }
                    )
                    .semantics {
                        contentDescription = exprDesc
                        role = Role.Button
                    }
                    .padding(vertical = 8.dp)
            )
            Text(
                text = entry.result,
                style = TextStyle(
                    fontFamily = appFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        enabled = enabled,
                        onClick = {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onTapResult()
                        },
                        onLongClick = {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.LONG_PRESS)
                            onLongPressResult()
                        }
                    )
                    .semantics {
                        contentDescription = resultDesc
                        role = Role.Button
                    }
                    .padding(vertical = 6.dp)
            )
        }
    }
}

private fun groupHistoryByDay(
    entries: List<HistoryEntity>,
    todayLabel: String,
    yesterdayLabel: String
): List<Pair<String, List<HistoryEntity>>> {
    if (entries.isEmpty()) return emptyList()
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    val groups = LinkedHashMap<String, MutableList<HistoryEntity>>()
    for (entry in entries) {
        val cal = Calendar.getInstance().apply { timeInMillis = entry.timestamp }
        val label = when {
            isSameDay(cal, todayCal) -> todayLabel
            isSameDay(cal, yesterdayCal) -> yesterdayLabel
            else -> dateFormat.format(Date(entry.timestamp))
        }
        groups.getOrPut(label) { mutableListOf() }.add(entry)
    }
    return groups.entries.map { it.key to it.value }
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
