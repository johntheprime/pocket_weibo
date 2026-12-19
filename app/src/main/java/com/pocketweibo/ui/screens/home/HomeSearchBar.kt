package com.pocketweibo.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.PocketMenuDivider
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Inline home search, kept to a single line: date ranges live in a compact dropdown inside the
 * field, and the result count is a small number instead of its own sentence. Closing the bar
 * preserves the query and range — use the X to clear the text for the next search.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSearchBar(
    state: HomeSearchState,
    resultCount: Int,
    focusRequester: FocusRequester,
    onChange: (HomeSearchState) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRangeMenu by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = state.text,
            onValueChange = { onChange(state.copy(text = it)) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isActive) {
                        val resultCountCd = stringResource(R.string.home_search_result_count, resultCount)
                        Text(
                            text = resultCount.toString(),
                            fontSize = 11.sp,
                            color = if (resultCount == 0) WeiboOrange else GrayMiddle,
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .semantics {
                                    liveRegion = LiveRegionMode.Polite
                                    contentDescription = resultCountCd
                                }
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showRangeMenu = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = stringResource(R.string.home_search_range_cd),
                                tint = if (state.range != SearchDateRange.All) WeiboOrange else GrayMiddle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        PocketDropdownMenu(
                            expanded = showRangeMenu,
                            onDismissRequest = { showRangeMenu = false },
                            header = stringResource(R.string.home_search_range_cd)
                        ) {
                            val presets = listOf(
                                Triple(SearchDateRange.All, R.string.home_search_range_all, Icons.Default.AllInclusive),
                                Triple(SearchDateRange.Today, R.string.home_search_range_today, Icons.Default.Today),
                                Triple(SearchDateRange.Last7Days, R.string.home_search_range_7d, Icons.Default.DateRange),
                                Triple(SearchDateRange.Last30Days, R.string.home_search_range_30d, Icons.Default.CalendarMonth),
                            )
                            presets.forEach { (range, label, icon) ->
                                PocketMenuItem(
                                    text = stringResource(label),
                                    icon = icon,
                                    selected = state.range == range,
                                    onClick = {
                                        onChange(state.copy(range = range))
                                        showRangeMenu = false
                                    }
                                )
                            }
                            PocketMenuDivider()
                            val custom = state.range as? SearchDateRange.Custom
                            PocketMenuItem(
                                text = stringResource(R.string.home_search_range_custom),
                                subtitle = custom?.let { formatRange(it.startDay, it.endDay) },
                                icon = Icons.Default.EditCalendar,
                                selected = custom != null,
                                onClick = {
                                    showRangeMenu = false
                                    showRangePicker = true
                                }
                            )
                        }
                    }
                    if (state.text.text.isNotEmpty()) {
                        IconButton(
                            onClick = { onChange(state.clearText()) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.home_search_clear_text_cd),
                                tint = GrayMiddle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ExpandLess,
                            contentDescription = stringResource(R.string.home_search_close_cd),
                            tint = GrayMiddle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    stringResource(R.string.home_search_hint),
                    color = GrayMiddle,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
    }

    if (showRangePicker) {
        val current = state.range as? SearchDateRange.Custom
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = current?.startDay?.toUtcMillis(),
            initialSelectedEndDateMillis = current?.endDay?.toUtcMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedStartDateMillis != null,
                    onClick = {
                        val s = pickerState.selectedStartDateMillis?.toUtcDay()
                        val e = pickerState.selectedEndDateMillis?.toUtcDay() ?: s
                        if (s != null && e != null) onChange(state.copy(range = SearchDateRange.Custom(s, e)))
                        showRangePicker = false
                    }
                ) { Text(stringResource(R.string.home_search_range_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                modifier = Modifier.weight(1f),
                title = {
                    Text(
                        stringResource(R.string.home_search_range_custom),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                }
            )
        }
    }
}

// DateRangePicker reports UTC-midnight millis for the selected calendar days.
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toUtcDay(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun formatRange(a: LocalDate, b: LocalDate): String {
    val f = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    return if (a == b) a.format(f) else "${a.format(f)} – ${b.format(f)}"
}
