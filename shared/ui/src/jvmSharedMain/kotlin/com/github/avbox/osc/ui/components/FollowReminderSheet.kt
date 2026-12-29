package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val TimeMenuMaxHeight = 280.dp

@Composable
fun FollowReminderSheet(
    initialDays: Set<Int>,
    initialHour: Int,
    initialMinute: Int,
    onDismissRequest: () -> Unit,
    onSave: (days: Set<Int>, hour: Int, minute: Int) -> Unit,
) {
    val dismissAnimated = LocalSheetDismiss.current
    var selectedDays by rememberSaveable { mutableStateOf(initialDays) }
    var selectedHour by rememberSaveable { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    val separator = stringResource(Res.string.follow_days_separator)
    val timeText = formatReminderTime(selectedHour, selectedMinute)
    val dayLabels = WeekdayRes.map { stringResource(it) }
    val daysText = joinedDaysText(dayLabels, selectedDays, separator)

    AVBoxBottomSheet(
        onDismissRequest = onDismissRequest,
        title = null,
        modifier = Modifier.fillMaxHeight(SheetHeightFraction),
    ) {
        ReminderSectionTitle(titleRes = Res.string.follow_update_day)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            WeekdayRes.forEachIndexed { index, nameRes ->
                WeekdayChip(
                    label = stringResource(nameRes),
                    selected = index in selectedDays,
                    onClick = {
                        selectedDays = if (index in selectedDays) {
                            if (selectedDays.size > 1) selectedDays - index else selectedDays
                        } else {
                            selectedDays + index
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        ReminderGroupDivider()
        ReminderSectionTitle(titleRes = Res.string.follow_reminder_time)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReminderTimeMenu(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.follow_hour),
                value = selectedHour,
                range = 0..23,
                onSelect = { selectedHour = it },
            )
            Text(":", style = MaterialTheme.typography.titleMedium)
            ReminderTimeMenu(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.follow_minute),
                value = selectedMinute,
                range = 0..59,
                onSelect = { selectedMinute = it },
            )
        }

        ReminderGroupDivider()
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.cardContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_follow_update_week),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(Res.string.follow_summary, daysText, timeText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Button(
            onClick = {
                onSave(selectedDays, selectedHour, selectedMinute)
                dismissAnimated()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        ) {
            Text(stringResource(Res.string.follow_save_settings))
        }
    }
}

@Composable
private fun ReminderTimeMenu(
    modifier: Modifier,
    label: String,
    value: Int,
    range: IntRange,
    onSelect: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val options = remember(range) { range.map(::formatReminderPart) }
    Box(modifier) {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.cardContainer,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = formatReminderPart(value),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = controlPainter(ControlIcon.Next),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp).rotate(if (open) 90f else 0f),
                )
            }
        }
        AVBoxOptionMenu(
            expanded = open,
            options = options,
            selectedIndex = value - range.first,
            onSelect = { index ->
                open = false
                onSelect(range.first + index)
            },
            onDismissRequest = { open = false },
            modifier = Modifier.heightIn(max = TimeMenuMaxHeight),
        )
    }
}

@Composable
private fun ReminderSectionTitle(titleRes: StringResource) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp),
    )
}

@Composable
private fun ReminderGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
