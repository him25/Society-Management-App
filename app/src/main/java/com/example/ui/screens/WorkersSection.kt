package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.db.RolePermissionEntity
import com.example.data.db.SalaryPaymentEntity
import com.example.data.db.WorkerEntity
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun WorkersSection(
    permissions: RolePermissionEntity,
    workers: List<WorkerEntity>,
    salaries: List<SalaryPaymentEntity>,
    onSaveWorker: (WorkerEntity) -> Unit,
    onArchiveWorker: (WorkerEntity) -> Unit,
    onPaySalary: (WorkerEntity, String, Double, Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddWorker by remember { mutableStateOf(false) }
    var payingWorker by remember { mutableStateOf<WorkerEntity?>(null) }

    val activeWorkers = remember(workers) { workers.filter { !it.isArchived } }
    val totalMonthlyPayroll = remember(activeWorkers) { activeWorkers.sumOf { it.monthlySalary } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Active Staff",
                    value = "${activeWorkers.size}",
                    subtitle = "Security, housekeeping, tech",
                    icon = Icons.Filled.Badge,
                    accentColor = ForestTeal,
                    accentBg = MintContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Monthly Payroll",
                    value = formatCurrency(totalMonthlyPayroll),
                    subtitle = "${salaries.size} salary slips",
                    icon = Icons.Filled.Payments,
                    accentColor = OchreGold,
                    accentBg = OchreContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = "Staff Roster",
                subtitle = "Linked directly to Society Finance expenses",
                actionLabel = if (permissions.canManageFinance || permissions.canManageSettings) "+ Add Staff" else null,
                onAction = { showAddWorker = true }
            )
        }

        items(activeWorkers, key = { it.id }) { worker ->
            CivicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(worker.fullName, style = MaterialTheme.typography.titleMedium)
                        Text("${worker.staffRole} • ${worker.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Joined ${worker.joiningDate} • Attendance: ${worker.attendanceDays} days", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        formatCurrency(worker.monthlySalary),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = ForestTeal
                    )
                }
                if (permissions.canManageFinance) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onArchiveWorker(worker) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Archive")
                        }
                        Button(
                            onClick = { payingWorker = worker },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("pay_salary_${worker.id}")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Pay Salary")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Monthly Salary Register", subtitle = "Auto-posted as Finance Expense vouchers")
        }

        items(salaries, key = { it.id }) { sal ->
            CivicCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${sal.workerName} (${sal.payMonth})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        formatCurrency(sal.netPaid),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = StatusSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Base ${formatCurrency(sal.baseSalary)} • Adv -${formatCurrency(sal.advanceAmount)} • Ded -${formatCurrency(sal.deductionAmount)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text("Paid ${sal.paidDate} • ${sal.notes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddWorker) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("Security Guard") }
        var phone by remember { mutableStateOf("") }
        var salary by remember { mutableStateOf("15000") }
        AlertDialog(
            onDismissRequest = { showAddWorker = false },
            title = { Text("Add Worker / Staff") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Staff Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Monthly Salary (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sal = salary.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && sal > 0) {
                        onSaveWorker(WorkerEntity(fullName = name.trim(), staffRole = role.trim(), phone = phone.trim(), joiningDate = "2026-12-01", monthlySalary = sal))
                        showAddWorker = false
                    }
                }) { Text("Save Staff") }
            },
            dismissButton = { TextButton(onClick = { showAddWorker = false }) { Text("Cancel") } }
        )
    }

    payingWorker?.let { worker ->
        var month by remember { mutableStateOf("Dec 2026") }
        var advance by remember { mutableStateOf("0") }
        var deduction by remember { mutableStateOf("0") }
        var notes by remember { mutableStateOf("Monthly payroll disbursement") }
        val net = (worker.monthlySalary - (advance.toDoubleOrNull() ?: 0.0) - (deduction.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
        AlertDialog(
            onDismissRequest = { payingWorker = null },
            title = { Text("Pay Salary • ${worker.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Base Salary: ${formatCurrency(worker.monthlySalary)}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("Pay Month") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = advance, onValueChange = { advance = it }, label = { Text("Advance Adjusted (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deduction, onValueChange = { deduction = it }, label = { Text("Deduction (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Net Payable: ${formatCurrency(net)} (auto-recorded as Expense)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPaySalary(worker, month.trim(), advance.toDoubleOrNull() ?: 0.0, deduction.toDoubleOrNull() ?: 0.0, notes.trim())
                    payingWorker = null
                }) { Text("Confirm Payout") }
            },
            dismissButton = { TextButton(onClick = { payingWorker = null }) { Text("Cancel") } }
        )
    }
}
