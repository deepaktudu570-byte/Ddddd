package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Member
import com.example.data.model.MoneyRecord
import com.example.data.model.MoneyRecordType
import com.example.data.model.MoneyStatus
import com.example.ui.MoneySummary
import com.example.ui.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.MatchLiveRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantPitch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MoneyCollectionScreen(
    moneyRecordsState: UiState<List<MoneyRecord>>,
    moneySummary: MoneySummary,
    membersState: UiState<List<Member>>,
    isAdminUnlocked: Boolean,
    onSaveRecord: (MoneyRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFmt = remember { NumberFormat.getNumberInstance(Locale("en", "IN")) }
    val tabs = listOf("History", "Members", "Reports")
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRecord by remember { mutableStateOf<MoneyRecord?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MoneyRecord?>(null) }

    val members = (membersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = {
                        editingRecord = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_money_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Payment Record")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Financial Transparency Header Cards
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "TOTAL CLUB FUND (NET BALANCE)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "₹${currencyFmt.format(moneySummary.netClubFund.toLong())}",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinanceMetricTile(
                            label = "Collected",
                            value = "₹${currencyFmt.format(moneySummary.totalCollected.toLong())}",
                            accent = VibrantPitch,
                            modifier = Modifier.weight(1f)
                        )
                        FinanceMetricTile(
                            label = "Pending",
                            value = "₹${currencyFmt.format(moneySummary.totalPending.toLong())}",
                            accent = DrawAmber,
                            modifier = Modifier.weight(1f)
                        )
                        FinanceMetricTile(
                            label = "Expenses",
                            value = "₹${currencyFmt.format(moneySummary.totalExpenses.toLong())}",
                            accent = MatchLiveRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title) }
                        )
                    }
                }

                when (moneyRecordsState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load ledger",
                            subtitle = moneyRecordsState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        val records = moneyRecordsState.data
                        if (records.isEmpty()) {
                            EmptyClubState(
                                title = "No Collection Records Yet",
                                subtitle = "Transparent member contributions, pending dues, and club fund reports appear here.",
                                actionLabel = if (isAdminUnlocked) "Add First Record" else null,
                                onAction = if (isAdminUnlocked) {
                                    {
                                        editingRecord = null
                                        showFormDialog = true
                                    }
                                } else null,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            when (selectedTab) {
                                0 -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(records, key = { it.id }) { record ->
                                            MoneyRecordCard(
                                                record = record,
                                                currencyFmt = currencyFmt,
                                                isAdminUnlocked = isAdminUnlocked,
                                                onEdit = {
                                                    editingRecord = record
                                                    showFormDialog = true
                                                },
                                                onDelete = { pendingDelete = record }
                                            )
                                        }
                                    }
                                }
                                1 -> {
                                    val byMember = records
                                        .filter { it.recordType != MoneyRecordType.EXPENSE.name }
                                        .groupBy { it.memberName }
                                        .entries
                                        .sortedByDescending { (_, list) ->
                                            list.filter { it.status == MoneyStatus.PAID.name }.sumOf { it.amount }
                                        }
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(byMember, key = { it.key }) { (memberName, items) ->
                                            val paid = items.filter { it.status == MoneyStatus.PAID.name }.sumOf { it.amount }
                                            val pending = items.filter { it.status == MoneyStatus.PENDING.name }.sumOf { it.amount }
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = MaterialTheme.shapes.medium,
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        Text(memberName, style = MaterialTheme.typography.titleMedium)
                                                        Text(
                                                            "${items.size} entries",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            "Paid: ₹${currencyFmt.format(paid.toLong())}",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = VibrantPitch
                                                        )
                                                        if (pending > 0) {
                                                            Text(
                                                                "Pending: ₹${currencyFmt.format(pending.toLong())}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = DrawAmber
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                2 -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        item {
                                            Text(
                                                "MONTHLY COLLECTION REPORT",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        val maxMonthly = (moneySummary.monthlyTotals.values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                                        items(moneySummary.monthlyTotals.entries.toList(), key = { "m_${it.key}" }) { (month, total) ->
                                            ReportBarRow(
                                                label = month,
                                                amount = "₹${currencyFmt.format(total.toLong())}",
                                                fraction = (total / maxMonthly).toFloat().coerceIn(0.05f, 1f)
                                            )
                                        }
                                        item {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "YEARLY COLLECTION REPORT",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        val maxYearly = (moneySummary.yearlyTotals.values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                                        items(moneySummary.yearlyTotals.entries.toList(), key = { "y_${it.key}" }) { (year, total) ->
                                            ReportBarRow(
                                                label = year,
                                                amount = "₹${currencyFmt.format(total.toLong())}",
                                                fraction = (total / maxYearly).toFloat().coerceIn(0.05f, 1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        MoneyFormDialog(
            initial = editingRecord,
            members = members,
            onSave = { rec -> onSaveRecord(rec) { showFormDialog = false } },
            onDismiss = { showFormDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Payment Record",
            message = "Delete ₹${target.amount.toInt()} record for ${target.memberName}?",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun FinanceMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun ReportBarRow(
    label: String,
    amount: String,
    fraction: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(amount, style = MaterialTheme.typography.titleSmall, color = VibrantPitch)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(VibrantPitch)
                )
            }
        }
    }
}

@Composable
private fun MoneyRecordCard(
    record: MoneyRecord,
    currencyFmt: NumberFormat,
    isAdminUnlocked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isPending = record.status == MoneyStatus.PENDING.name
    val isExpense = record.recordType == MoneyRecordType.EXPENSE.name
    val amountColor = when {
        isPending -> DrawAmber
        isExpense -> MatchLiveRed
        else -> VibrantPitch
    }
    val prefix = if (isExpense) "-" else "+"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("money_card_${record.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = record.memberName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    StatusTag(
                        text = record.status,
                        containerColor = if (isPending) DrawAmber else VibrantPitch.copy(alpha = 0.2f),
                        contentColor = if (isPending) PitchBlack else VibrantPitch
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${record.purpose} • ${record.paymentDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!record.notes.isNullOrBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefix₹${currencyFmt.format(record.amount.toLong())}",
                    style = MaterialTheme.typography.titleLarge,
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
                if (isAdminUnlocked) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_money_${record.id}")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Payment")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_money_${record.id}")) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Payment",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoneyFormDialog(
    initial: MoneyRecord?,
    members: List<Member>,
    onSave: (MoneyRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var memberId by remember { mutableStateOf(initial?.memberId ?: "") }
    var memberName by remember { mutableStateOf(initial?.memberName ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.toInt()?.toString() ?: "") }
    var recordType by remember { mutableStateOf(initial?.recordType ?: MoneyRecordType.CONTRIBUTION.name) }
    var status by remember { mutableStateOf(initial?.status ?: MoneyStatus.PAID.name) }
    var paymentDate by remember { mutableStateOf(initial?.paymentDate ?: "2026-12-17") }
    var monthYear by remember { mutableStateOf(initial?.monthYear ?: "2026-12") }
    var purpose by remember { mutableStateOf(initial?.purpose ?: "Monthly Club Fee") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Payment Record" else "Edit Payment") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (members.isNotEmpty()) {
                    Text("Quick Pick Squad Member", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        members.forEach { m ->
                            FilterChip(
                                selected = memberName == m.name,
                                onClick = {
                                    memberId = m.id
                                    memberName = m.name
                                },
                                label = { Text(m.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = memberName,
                    onValueChange = { memberName = it },
                    label = { Text("Member / Source Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Record Type", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoneyRecordType.entries.forEach { type ->
                        FilterChip(
                            selected = recordType == type.name,
                            onClick = { recordType = type.name },
                            label = { Text(type.label) }
                        )
                    }
                }

                Text("Payment Status", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paymentDate,
                        onValueChange = {
                            paymentDate = it
                            if (it.length >= 7) monthYear = it.take(7)
                        },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = monthYear,
                        onValueChange = { monthYear = it },
                        label = { Text("Month (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Purpose *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onSave(
                        MoneyRecord(
                            id = initial?.id ?: "",
                            memberId = memberId.takeIf { it.isNotBlank() },
                            memberName = memberName.trim(),
                            amount = amt,
                            recordType = recordType,
                            status = status,
                            paymentDate = paymentDate.trim(),
                            monthYear = monthYear.trim().ifBlank { paymentDate.take(7) },
                            purpose = purpose.trim(),
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = memberName.trim().isNotEmpty() && (amountText.toDoubleOrNull() ?: -1.0) >= 0.0 && purpose.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_money_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
