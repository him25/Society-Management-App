package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.FinanceTransactionEntity
import com.example.data.db.RolePermissionEntity
import com.example.data.model.ApprovalStatus
import com.example.data.model.FinanceType
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun FinanceSection(
    permissions: RolePermissionEntity,
    transactions: List<FinanceTransactionEntity>,
    onAddTransaction: (FinanceType, String, String, Double, String, Double, String) -> Unit,
    onDecideExpense: (FinanceTransactionEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, PENDING
    var showAddDialog by remember { mutableStateOf(false) }

    val approvedIncome = remember(transactions) {
        transactions.filter { it.type == FinanceType.INCOME.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    }
    val approvedExpense = remember(transactions) {
        transactions.filter { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    }
    val pendingExpenses = remember(transactions) {
        transactions.filter { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.PENDING.name }
    }

    val filtered = remember(transactions, filter) {
        when (filter) {
            "INCOME" -> transactions.filter { it.type == FinanceType.INCOME.name }
            "EXPENSE" -> transactions.filter { it.type == FinanceType.EXPENSE.name }
            "PENDING" -> transactions.filter { it.approvalStatus == ApprovalStatus.PENDING.name }
            else -> transactions
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Net Balance",
                    value = formatCurrency(approvedIncome - approvedExpense),
                    subtitle = "In ${formatCurrency(approvedIncome)}",
                    icon = Icons.Filled.AccountBalance,
                    accentColor = ForestTeal,
                    accentBg = MintContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Approved Outflow",
                    value = formatCurrency(approvedExpense),
                    subtitle = "${pendingExpenses.size} pending approval",
                    icon = Icons.Filled.ReceiptLong,
                    accentColor = Terracotta,
                    accentBg = TerracottaContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Budget vs Actual Summary Card
        item {
            val expenseCategories = transactions
                .filter { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.APPROVED.name }
                .groupBy { it.category }
            CivicCard {
                Text("Budget vs Actual (Approved Expenses)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                expenseCategories.forEach { (cat, list) ->
                    val actual = list.sumOf { it.amount }
                    val cap = list.maxOfOrNull { it.budgetMonthlyCap }?.takeIf { it > 0 } ?: 25000.0
                    val ratio = (actual / cap).toFloat().coerceIn(0f, 1f)
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cat, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(
                                "${formatCurrency(actual)} / ${formatCurrency(cap)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = if (actual > cap) StatusDanger else ForestTeal,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val opts = listOf(
                        "ALL" to "All",
                        "INCOME" to "Income",
                        "EXPENSE" to "Expense",
                        "PENDING" to "Pending (${pendingExpenses.size})"
                    )
                    items(opts) { (k, lbl) ->
                        FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                    }
                }
                if (permissions.canManageFinance) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("add_finance_entry_button")
                    ) {
                        Text("+ Entry")
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { tx ->
            val isIncome = tx.type == FinanceType.INCOME.name
            val approval = ApprovalStatus.fromString(tx.approvalStatus)
            val (bg, fg) = when (approval) {
                ApprovalStatus.APPROVED -> StatusSuccessBg to StatusSuccess
                ApprovalStatus.PENDING -> StatusWarningBg to StatusWarning
                ApprovalStatus.REJECTED -> StatusDangerBg to StatusDanger
            }
            CivicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tx.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${tx.voucherNumber} • ${tx.category} • ${tx.transactionDate}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = (if (isIncome) "+" else "-") + formatCurrency(tx.amount),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (isIncome) StatusSuccess else Terracotta,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Party: ${tx.partyName}", style = MaterialTheme.typography.bodySmall)
                        if (tx.approvedBy.isNotBlank()) {
                            Text("By: ${tx.approvedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    StatusPill(label = approval.label, containerColor = bg, contentColor = fg)
                }
                if (approval == ApprovalStatus.PENDING && permissions.canApproveExpenses) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onDecideExpense(tx, false) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Reject")
                        }
                        Button(
                            onClick = { onDecideExpense(tx, true) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("approve_expense_${tx.voucherNumber}")
                        ) {
                            Text("Approve")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        var type by remember { mutableStateOf(FinanceType.EXPENSE) }
        var category by remember { mutableStateOf("Repairs & AMC") }
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var party by remember { mutableStateOf("") }
        var budgetCap by remember { mutableStateOf("20000") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Income / Expense Voucher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinanceType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = {
                                    type = t
                                    category = if (t == FinanceType.INCOME) "Donations & Grants" else "Repairs & AMC"
                                },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("Vendor / Payer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = budgetCap, onValueChange = { budgetCap = it }, label = { Text("Monthly Budget Cap (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0) {
                            onAddTransaction(type, category.trim(), title.trim(), amt, party.trim(), budgetCap.toDoubleOrNull() ?: 20000.0, notes.trim())
                            showAddDialog = false
                        }
                    }
                ) { Text("Save Voucher") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
