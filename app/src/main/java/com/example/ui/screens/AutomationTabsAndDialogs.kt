package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.automation.AlarmScheduler
import com.example.core.localization.AutomationStrings
import com.example.data.firebase.LedgerEntry
import com.example.data.firebase.RecurringRule
import com.example.data.firebase.ReminderItem
import com.example.data.firebase.formatPaiseToRupees
import com.example.data.firebase.formatShortDateTime
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.components.SecondaryBrandButton
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RozHisabThemeTokens
import java.util.Calendar

@Composable
fun RecurringAutomationTab(
    autoStrings: AutomationStrings,
    rules: List<RecurringRule>,
    entries: List<LedgerEntry>,
    onAddRule: (String, String, String, String, String, String, Boolean) -> Unit,
    onToggleRule: (RecurringRule, Boolean) -> Unit,
    onPostRuleNow: (RecurringRule) -> Unit,
    onPostAllDue: () -> Unit,
    onTrashRule: (RecurringRule) -> Unit
) {
    val colors = RozHisabThemeTokens.colors
    var showAddDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PrimaryBrandButton(
            text = autoStrings.addRecurring,
            icon = Icons.Rounded.Add,
            onClick = { showAddDialog = true },
            modifier = Modifier
                .weight(1f)
                .testTag("recurring_add_button")
        )
        SecondaryBrandButton(
            text = autoStrings.runDueNow,
            icon = Icons.Rounded.PlayArrow,
            onClick = onPostAllDue,
            modifier = Modifier
                .weight(0.8f)
                .testTag("recurring_post_due_button")
        )
    }

    if (rules.isEmpty()) {
        SectionCard {
            Text(
                text = autoStrings.recurringEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        rules.forEach { rule ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${rule.category} · ${rule.paymentMode} · ${rule.frequency}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggleRule(rule, it) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatPaiseToRupees(rule.amountPaise),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (rule.entryType == "INCOME") colors.mint else MaterialTheme.colorScheme.primary
                    )
                    StatusPill(
                        label = "Next: ${formatShortDateTime(rule.nextDueMillis)}",
                        containerColor = colors.goldContainer,
                        contentColor = colors.onGoldContainer
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { onPostRuleNow(rule) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(autoStrings.runOneNow)
                    }
                    TextButton(onClick = { onTrashRule(rule) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(autoStrings.moveToTrash, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (entries.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = autoStrings.autoPostedEntries,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        entries.take(10).forEach { entry ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${entry.category} · ${entry.paymentMode} · ${formatShortDateTime(entry.recordedAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = (if (entry.entryType == "INCOME") "+ " else "- ") + formatPaiseToRupees(entry.amountPaise),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.entryType == "INCOME") colors.mint else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddRecurringRuleDialog(
            autoStrings = autoStrings,
            onDismiss = { showAddDialog = false },
            onSave = { title, type, cat, mode, amt, freq, dueNow ->
                onAddRule(title, type, cat, mode, amt, freq, dueNow)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddRecurringRuleDialog(
    autoStrings: AutomationStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Bills") }
    var entryType by remember { mutableStateOf("BILL") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var dueNow by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(autoStrings.addRecurring) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(autoStrings.labelTitle) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(autoStrings.labelAmountRupees) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { if (it.length <= 40) category = it },
                    label = { Text(autoStrings.labelCategory) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("INCOME" to autoStrings.typeIncome, "EXPENSE" to autoStrings.typeExpense, "BILL" to autoStrings.typeBill).forEach { (k, lbl) ->
                        FilterChip(selected = entryType == k, onClick = { entryType = k }, label = { Text(lbl) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("CASH", "UPI", "BANK").forEach { mode ->
                        FilterChip(selected = paymentMode == mode, onClick = { paymentMode = mode }, label = { Text(mode) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("DAILY" to autoStrings.freqDaily, "WEEKLY" to autoStrings.freqWeekly, "MONTHLY" to autoStrings.freqMonthly).forEach { (k, lbl) ->
                        FilterChip(selected = frequency == k, onClick = { frequency = k }, label = { Text(lbl) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = dueNow, onCheckedChange = { dueNow = it })
                    Text("Mark due now (for immediate check)", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty() && amount.trim().isNotEmpty(),
                onClick = { onSave(title, entryType, category, paymentMode, amount, frequency, dueNow) }
            ) {
                Text(autoStrings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(autoStrings.cancel) }
        }
    )
}

@Composable
fun RemindersAutomationTab(
    autoStrings: AutomationStrings,
    reminders: List<ReminderItem>,
    onAddReminder: (String, String, String, Long, String) -> Unit,
    onMarkDone: (ReminderItem) -> Unit,
    onSnooze: (ReminderItem) -> Unit,
    onTrash: (ReminderItem) -> Unit
) {
    val colors = RozHisabThemeTokens.colors
    var showAddDialog by remember { mutableStateOf(false) }

    PrimaryBrandButton(
        text = autoStrings.addReminder,
        icon = Icons.Rounded.Alarm,
        onClick = { showAddDialog = true },
        modifier = Modifier.testTag("reminder_add_button")
    )

    if (reminders.isEmpty()) {
        SectionCard {
            Text(
                text = autoStrings.remindersEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        reminders.forEach { item ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${item.kind.replace('_', ' ')} · ${item.repeat} · ${formatShortDateTime(item.triggerAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!item.note.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(item.note, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    StatusPill(
                        label = if (item.done) autoStrings.reopened else autoStrings.offlineBadge,
                        containerColor = if (item.done) colors.softCardElevated else colors.mintContainer,
                        contentColor = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else colors.onMintContainer
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!item.done) {
                        TextButton(onClick = { onSnooze(item) }) {
                            Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(autoStrings.snooze10m)
                        }
                        TextButton(onClick = { onMarkDone(item) }) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.mint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(autoStrings.markDone)
                        }
                    }
                    TextButton(onClick = { onTrash(item) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            autoStrings = autoStrings,
            onDismiss = { showAddDialog = false },
            onSave = { title, kind, note, triggerAt, repeat ->
                onAddReminder(title, kind, note, triggerAt, repeat)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddReminderDialog(
    autoStrings: AutomationStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("BILL") }
    var repeat by remember { mutableStateOf("ONCE") }
    var timingChoice by remember { mutableIntStateOf(0) } // 0=15m, 1=1h, 2=tomorrow 9am, 3=next week

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(autoStrings.addReminder) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(autoStrings.labelTitle) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 240) note = it },
                    label = { Text(autoStrings.labelNote) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("BILL", "UDHAAR", "POCKET_MONEY", "BACKUP", "TASK").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ONCE" to autoStrings.repeatOnce,
                        "DAILY" to autoStrings.freqDaily,
                        "WEEKLY" to autoStrings.freqWeekly,
                        "MONTHLY" to autoStrings.freqMonthly
                    ).forEach { (r, lbl) ->
                        FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(lbl) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to autoStrings.when15m,
                        1 to autoStrings.when1h,
                        2 to autoStrings.whenTomorrow,
                        3 to autoStrings.whenNextWeek
                    ).forEach { (idx, lbl) ->
                        FilterChip(selected = timingChoice == idx, onClick = { timingChoice = idx }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    val trigger = when (timingChoice) {
                        0 -> System.currentTimeMillis() + 15 * 60_000L
                        1 -> System.currentTimeMillis() + 60 * 60_000L
                        2 -> AlarmScheduler.nextTimeOfDay(9, 0)
                        else -> AlarmScheduler.nextWeeklyTime(Calendar.MONDAY, 9, 0)
                    }
                    onSave(title, kind, note, trigger, repeat)
                }
            ) {
                Text(autoStrings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(autoStrings.cancel) }
        }
    )
}
