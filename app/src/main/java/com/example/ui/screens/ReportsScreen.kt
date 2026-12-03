package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ReportsScreen(
    permissions: RolePermissionEntity,
    houses: List<HouseEntity>,
    bills: List<MaintenanceBillEntity>,
    transactions: List<FinanceTransactionEntity>,
    salaries: List<SalaryPaymentEntity>,
    complaints: List<ComplaintEntity>,
    bookings: List<BookingEntity>,
    auditLogs: List<AuditLogEntity>,
    modifier: Modifier = Modifier
) {
    if (!permissions.canViewReports) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            PermissionGateBanner("Reports & analytics are restricted for your role. Ask Super Admin to enable 'View Reports' in Role Permissions.")
        }
        return
    }

    val activeHouses = houses.filter { !it.isArchived }
    val occupied = activeHouses.count { it.status == HouseStatus.OCCUPIED.name }
    val rented = activeHouses.count { it.status == HouseStatus.RENTED.name }
    val vacant = activeHouses.count { it.status == HouseStatus.VACANT.name }
    val maint = activeHouses.count { it.status == HouseStatus.UNDER_MAINTENANCE.name }
    val occupancyRate = if (activeHouses.isNotEmpty()) ((occupied + rented) * 100 / activeHouses.size) else 0

    val totalBilled = bills.sumOf { it.baseAmount + it.penaltyAmount }
    val totalCollected = bills.sumOf { it.paidAmount }
    val totalDefaultersAmt = bills.filter { it.status != BillStatus.PAID.name }
        .sumOf { (it.baseAmount + it.penaltyAmount - it.paidAmount).coerceAtLeast(0.0) }

    val approvedIncome = transactions.filter { it.type == FinanceType.INCOME.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    val approvedExpense = transactions.filter { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    val totalSalariesPaid = salaries.sumOf { it.netPaid }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Society Reports & Analytics", subtitle = "Live SQLite aggregates across all modules")
        }

        // 1. Occupancy Report
        item {
            CivicCard {
                Text("1. Occupancy & Unit Report", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Active Units: ${activeHouses.size} (Archived: ${houses.count { it.isArchived }})", style = MaterialTheme.typography.bodySmall)
                    Text("$occupancyRate% Occupied", style = MaterialTheme.typography.labelLarge, color = ForestTeal)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { occupancyRate / 100f },
                    color = ForestTeal,
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Owner-Occupied: $occupied  •  Rented: $rented  •  Vacant: $vacant  •  Maintenance: $maint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Maintenance Collection & Defaulter Report
        item {
            CivicCard {
                Text("2. Maintenance Dues & Defaulter Report", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReportRow("Total Billed (incl. penalties)", formatCurrency(totalBilled))
                ReportRow("Total Collected", formatCurrency(totalCollected), StatusSuccess)
                ReportRow("Outstanding Dues", formatCurrency(totalDefaultersAmt), StatusDanger)
                val defaulters = bills.filter { it.status != BillStatus.PAID.name }
                if (defaulters.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Pending / Defaulter Units (${defaulters.size})", style = MaterialTheme.typography.labelMedium)
                    defaulters.forEach { b ->
                        val due = (b.baseAmount + b.penaltyAmount - b.paidAmount).coerceAtLeast(0.0)
                        ReportRow("${b.flatLabel} • ${b.responsibleName} (${b.status})", formatCurrency(due))
                    }
                }
            }
        }

        // 3. Income / Expense Statement
        item {
            CivicCard {
                Text("3. Income & Expense Balance Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReportRow("Approved Total Income", formatCurrency(approvedIncome), StatusSuccess)
                ReportRow("Approved Total Expense", formatCurrency(approvedExpense), Terracotta)
                ReportRow("Net Society Surplus", formatCurrency(approvedIncome - approvedExpense), ForestTeal)
                ReportRow("Pending Expense Approvals", "${transactions.count { it.approvalStatus == ApprovalStatus.PENDING.name }} vouchers")
            }
        }

        // 4. Salary Report
        item {
            CivicCard {
                Text("4. Worker Salary Register Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReportRow("Total Salary Disbursed", formatCurrency(totalSalariesPaid), ForestTeal)
                ReportRow("Total Payslips Recorded", "${salaries.size} entries")
                salaries.take(5).forEach { s ->
                    ReportRow("${s.workerName} (${s.payMonth})", formatCurrency(s.netPaid))
                }
            }
        }

        // 5. Complaint & SLA Report
        item {
            val open = complaints.count { it.status !in listOf("RESOLVED", "CLOSED") }
            val resolved = complaints.count { it.status in listOf("RESOLVED", "CLOSED") }
            val escalated = complaints.count { it.isEscalated }
            CivicCard {
                Text("5. Complaint Book & SLA Report", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReportRow("Total Tickets", "${complaints.size}")
                ReportRow("Open / In-Progress", "$open", StatusWarning)
                ReportRow("Resolved / Closed", "$resolved", StatusSuccess)
                ReportRow("SLA Escalated", "$escalated", StatusDanger)
            }
        }

        // 6. Booking & Audit Report
        item {
            CivicCard {
                Text("6. Amenity Bookings & Audit Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReportRow("Total Booking Requests", "${bookings.size}")
                ReportRow("Approved Bookings", "${bookings.count { it.status == BookingStatus.APPROVED.name }}", StatusSuccess)
                ReportRow("Pending Approvals", "${bookings.count { it.status == BookingStatus.PENDING.name }}", StatusWarning)
                ReportRow("Recorded Audit Events", "${auditLogs.size}")
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
