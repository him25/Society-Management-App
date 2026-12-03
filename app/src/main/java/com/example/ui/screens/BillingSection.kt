package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.BillStatus
import com.example.data.model.MessageTargetType
import com.example.ui.components.*
import com.example.ui.theme.*
import java.net.URLEncoder

@Composable
fun BillingSection(
    permissions: RolePermissionEntity,
    heads: List<MaintenanceHeadEntity>,
    bills: List<MaintenanceBillEntity>,
    onGenerateBills: (String, String) -> Unit,
    onRecordPayment: (MaintenanceBillEntity, Double, String, Double) -> Unit,
    onSaveHead: (MaintenanceHeadEntity) -> Unit,
    onLogReminder: (MessageTargetType, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") } // ALL, DUES, DEFAULTERS, PAID
    var showGenerateDialog by remember { mutableStateOf(false) }
    var payingBill by remember { mutableStateOf<MaintenanceBillEntity?>(null) }
    var showHeadsDialog by remember { mutableStateOf(false) }

    val filteredBills = remember(bills, filter) {
        when (filter) {
            "DUES" -> bills.filter { it.status != BillStatus.PAID.name }
            "DEFAULTERS" -> bills.filter { it.status == BillStatus.OVERDUE.name || (it.status != BillStatus.PAID.name && it.penaltyAmount > 0) }
            "PAID" -> bills.filter { it.status == BillStatus.PAID.name }
            else -> bills
        }
    }

    val totalDue = remember(bills) {
        bills.sumOf { (it.baseAmount + it.penaltyAmount - it.paidAmount).coerceAtLeast(0.0) }
    }
    val totalCollected = remember(bills) { bills.sumOf { it.paidAmount } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Total Collected",
                    value = formatCurrency(totalCollected),
                    subtitle = "${bills.count { it.status == BillStatus.PAID.name }} paid receipts",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = StatusSuccess,
                    accentBg = StatusSuccessBg,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Outstanding",
                    value = formatCurrency(totalDue),
                    subtitle = "${bills.count { it.status != BillStatus.PAID.name }} unpaid bills",
                    icon = Icons.Filled.PendingActions,
                    accentColor = StatusDanger,
                    accentBg = StatusDangerBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showHeadsDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Rates (${heads.count { it.isActive }})")
                }
                if (permissions.canManageBilling) {
                    Button(
                        onClick = { showGenerateDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("generate_bills_button")
                    ) {
                        Icon(Icons.Filled.PostAdd, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Bills")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    "ALL" to "All (${bills.size})",
                    "DUES" to "Pending / Partial",
                    "DEFAULTERS" to "Defaulters",
                    "PAID" to "Paid"
                )
                items(options) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        items(filteredBills, key = { it.id }) { bill ->
            val balance = (bill.baseAmount + bill.penaltyAmount - bill.paidAmount).coerceAtLeast(0.0)
            val status = BillStatus.fromString(bill.status)
            val (bg, fg) = when (status) {
                BillStatus.PAID -> StatusSuccessBg to StatusSuccess
                BillStatus.PARTIAL -> StatusInfoBg to StatusInfo
                BillStatus.OVERDUE -> StatusDangerBg to StatusDanger
                BillStatus.PENDING -> StatusWarningBg to StatusWarning
            }

            CivicCard(modifier = Modifier.testTag("bill_card_${bill.billNumber}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "${bill.flatLabel} • ${bill.billingPeriod}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            bill.billNumber,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(label = status.label, containerColor = bg, contentColor = fg)
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Payer (${bill.responsibleRole}): ${bill.responsibleName}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Due Date: ${bill.dueDate} • Base ${formatCurrency(bill.baseAmount)}" +
                        if (bill.penaltyAmount > 0) " + Penalty ${formatCurrency(bill.penaltyAmount)}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (balance > 0) "Balance: ${formatCurrency(balance)}" else "Paid in Full",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (balance > 0) StatusDanger else StatusSuccess,
                            fontWeight = FontWeight.Bold
                        )
                        if (bill.receiptNumber.isNotBlank()) {
                            Text(
                                "Receipt: ${bill.receiptNumber} (${bill.paymentMode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (balance > 0 && permissions.canSendMessages) {
                            OutlinedButton(
                                onClick = {
                                    val text = "Reminder: Maintenance bill ${bill.billNumber} for ${bill.flatLabel} (${bill.billingPeriod}) has a pending balance of ${formatCurrency(balance)}. Due ${bill.dueDate}."
                                    val phoneDigits = bill.responsiblePhone.filter { it.isDigit() }
                                    onLogReminder(
                                        MessageTargetType.INDIVIDUAL,
                                        "${bill.flatLabel} (${bill.responsibleName})",
                                        bill.responsiblePhone,
                                        "WHATSAPP_DIRECT",
                                        "Maintenance Due Reminder",
                                        text
                                    )
                                    val url = "https://wa.me/$phoneDigits?text=${URLEncoder.encode(text, "UTF-8")}"
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Remind")
                            }
                        }
                        if (balance > 0 && permissions.canManageBilling) {
                            Button(
                                onClick = { payingBill = bill },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pay_bill_${bill.billNumber}")
                            ) {
                                Text("Record Pay")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showGenerateDialog) {
        var period by remember { mutableStateOf("Jan 2027") }
        var dueDate by remember { mutableStateOf("2027-01-10") }
        AlertDialog(
            onDismissRequest = { showGenerateDialog = false },
            title = { Text("Generate Monthly/Quarterly Bills") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Total active rate: ${formatCurrency(heads.filter { it.isActive }.sumOf { it.defaultAmount })} per unit. Uses each unit's configured Owner/Tenant responsibility.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Billing Period") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onGenerateBills(period.trim(), dueDate.trim())
                    showGenerateDialog = false
                }) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showGenerateDialog = false }) { Text("Cancel") } }
        )
    }

    payingBill?.let { bill ->
        val remaining = (bill.baseAmount + bill.penaltyAmount - bill.paidAmount).coerceAtLeast(0.0)
        var amountStr by remember { mutableStateOf(remaining.toInt().toString()) }
        var penaltyStr by remember { mutableStateOf("0") }
        var mode by remember { mutableStateOf("UPI") }
        AlertDialog(
            onDismissRequest = { payingBill = null },
            title = { Text("Record Payment • ${bill.flatLabel}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${bill.billNumber} • Balance ${formatCurrency(remaining)}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount Received (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = penaltyStr, onValueChange = { penaltyStr = it }, label = { Text("Add Late Penalty (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPI", "Bank Transfer", "Cash", "Cheque").forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    val pen = penaltyStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0) onRecordPayment(bill, amt, mode, pen)
                    payingBill = null
                }) { Text("Save Receipt") }
            },
            dismissButton = { TextButton(onClick = { payingBill = null }) { Text("Cancel") } }
        )
    }

    if (showHeadsDialog) {
        var newTitle by remember { mutableStateOf("") }
        var newAmount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHeadsDialog = false },
            title = { Text("Maintenance Heads & Rates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    heads.forEach { head ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(head.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${head.frequency} • ${formatCurrency(head.defaultAmount)}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (permissions.canManageSettings || permissions.canManageBilling) {
                                Switch(
                                    checked = head.isActive,
                                    onCheckedChange = { onSaveHead(head.copy(isActive = it)) }
                                )
                            }
                        }
                    }
                    if (permissions.canManageSettings || permissions.canManageBilling) {
                        HorizontalDivider()
                        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("New Charge Head") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newAmount, onValueChange = { newAmount = it }, label = { Text("Default Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                val amt = newAmount.toDoubleOrNull() ?: 0.0
                                if (newTitle.isNotBlank() && amt > 0) {
                                    onSaveHead(MaintenanceHeadEntity(title = newTitle.trim(), defaultAmount = amt, frequency = "MONTHLY", isActive = true))
                                    newTitle = ""
                                    newAmount = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Rate Head") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHeadsDialog = false }) { Text("Close") } }
        )
    }
}
