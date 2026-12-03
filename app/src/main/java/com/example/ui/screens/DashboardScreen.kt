package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    societyProfile: SocietyProfileEntity?,
    houses: List<HouseEntity>,
    bills: List<MaintenanceBillEntity>,
    transactions: List<FinanceTransactionEntity>,
    complaints: List<ComplaintEntity>,
    bookings: List<BookingEntity>,
    workers: List<WorkerEntity>,
    notices: List<NoticeEntity>,
    auditLogs: List<AuditLogEntity>,
    onNavigateTab: (Int) -> Unit,
    onOpenSubModule: (String) -> Unit,
    onPublishNotice: (String, String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(currentUser.role)
    val activeHouses = remember(houses) { houses.filter { !it.isArchived } }
    val myHouse = remember(houses, currentUser.houseId) { houses.firstOrNull { it.id == currentUser.houseId } }

    val pendingDues = remember(bills) {
        bills.filter { it.status != BillStatus.PAID.name }
            .sumOf { (it.baseAmount + it.penaltyAmount - it.paidAmount).coerceAtLeast(0.0) }
    }
    val myPendingDues = remember(bills, currentUser.houseId) {
        bills.filter { it.houseId == currentUser.houseId && it.status != BillStatus.PAID.name }
            .sumOf { (it.baseAmount + it.penaltyAmount - it.paidAmount).coerceAtLeast(0.0) }
    }
    val openComplaints = remember(complaints) {
        complaints.count { it.status !in listOf(ComplaintStatus.RESOLVED.name, ComplaintStatus.CLOSED.name) }
    }
    val pendingApprovalsCount = remember(transactions, bookings) {
        transactions.count { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.PENDING.name } +
            bookings.count { it.status == BookingStatus.PENDING.name }
    }
    val totalIncome = remember(transactions) {
        transactions.filter { it.type == FinanceType.INCOME.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    }
    val totalExpense = remember(transactions) {
        transactions.filter { it.type == FinanceType.EXPENSE.name && it.approvalStatus == ApprovalStatus.APPROVED.name }.sumOf { it.amount }
    }

    var showNoticeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CivicCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = societyProfile?.name ?: "Greenwood Terraces",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Hello, ${currentUser.fullName}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                append(role.displayName)
                                if (myHouse != null) append(" • Unit ${myHouse.flatNumber}")
                                append(" • FY ${societyProfile?.financialYear ?: "2026-27"}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = role.shortLabel,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Role-based KPI grid
        item {
            when (role) {
                UserRole.HOUSE_OWNER, UserRole.TENANT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile(
                                title = "My Unit",
                                value = myHouse?.flatNumber ?: "Unlinked",
                                subtitle = myHouse?.let { HouseStatus.fromString(it.status).label } ?: "Link in profile",
                                icon = Icons.Filled.Home,
                                accentColor = ForestTeal,
                                accentBg = MintContainer,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "My Dues",
                                value = formatCurrency(myPendingDues),
                                subtitle = if (myPendingDues > 0) "Tap Finance to pay" else "All clear",
                                icon = Icons.Filled.ReceiptLong,
                                accentColor = if (myPendingDues > 0) StatusDanger else StatusSuccess,
                                accentBg = if (myPendingDues > 0) StatusDangerBg else StatusSuccessBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val myComplaints = complaints.count { it.raisedByUserId == currentUser.id || it.houseId == currentUser.houseId }
                            val myBookings = bookings.count { it.requesterUserId == currentUser.id }
                            KpiTile(
                                title = "My Tickets",
                                value = "$myComplaints",
                                subtitle = "Helpdesk requests",
                                icon = Icons.Filled.SupportAgent,
                                accentColor = StatusWarning,
                                accentBg = StatusWarningBg,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "My Bookings",
                                value = "$myBookings",
                                subtitle = "Amenity requests",
                                icon = Icons.Filled.EventAvailable,
                                accentColor = StatusInfo,
                                accentBg = StatusInfoBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                UserRole.WORKER -> {
                    val assigned = complaints.count {
                        it.assignedTo.contains(currentUser.fullName.split(" ").first(), ignoreCase = true) &&
                            it.status != ComplaintStatus.CLOSED.name
                    }
                    val workerRec = workers.firstOrNull { it.fullName.equals(currentUser.fullName, ignoreCase = true) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            title = "Assigned Tasks",
                            value = "$assigned",
                            subtitle = "$openComplaints society open",
                            icon = Icons.Filled.Build,
                            accentColor = Terracotta,
                            accentBg = TerracottaContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = "Monthly Pay",
                            value = formatCurrency(workerRec?.monthlySalary ?: 18500.0),
                            subtitle = "${workerRec?.attendanceDays ?: 26} days logged",
                            icon = Icons.Filled.Payments,
                            accentColor = StatusSuccess,
                            accentBg = StatusSuccessBg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                UserRole.ACCOUNTANT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile(
                                title = "Society Balance",
                                value = formatCurrency(totalIncome - totalExpense),
                                subtitle = "In ${formatCurrency(totalIncome)}",
                                icon = Icons.Filled.AccountBalance,
                                accentColor = StatusSuccess,
                                accentBg = StatusSuccessBg,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "Receivables",
                                value = formatCurrency(pendingDues),
                                subtitle = "${bills.count { it.status != BillStatus.PAID.name }} unpaid bills",
                                icon = Icons.Filled.WarningAmber,
                                accentColor = StatusDanger,
                                accentBg = StatusDangerBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile(
                                title = "Expenses",
                                value = formatCurrency(totalExpense),
                                subtitle = "${transactions.count { it.approvalStatus == ApprovalStatus.PENDING.name }} pending approval",
                                icon = Icons.Filled.Receipt,
                                accentColor = Terracotta,
                                accentBg = TerracottaContainer,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "Active Staff",
                                value = "${workers.count { !it.isArchived }}",
                                subtitle = "Payroll roster",
                                icon = Icons.Filled.Badge,
                                accentColor = StatusInfo,
                                accentBg = StatusInfoBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                else -> {
                    val occupiedCount = activeHouses.count {
                        it.status == HouseStatus.OCCUPIED.name || it.status == HouseStatus.RENTED.name
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile(
                                title = "Active Units",
                                value = "${activeHouses.size}",
                                subtitle = "$occupiedCount occupied / rented",
                                icon = Icons.Filled.Apartment,
                                accentColor = ForestTeal,
                                accentBg = MintContainer,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "Pending Dues",
                                value = formatCurrency(pendingDues),
                                subtitle = "${bills.count { it.status == BillStatus.OVERDUE.name }} overdue",
                                icon = Icons.Filled.AccountBalanceWallet,
                                accentColor = StatusDanger,
                                accentBg = StatusDangerBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile(
                                title = "Open Tickets",
                                value = "$openComplaints",
                                subtitle = "${complaints.count { it.isEscalated }} escalated",
                                icon = Icons.Filled.ReportProblem,
                                accentColor = StatusWarning,
                                accentBg = StatusWarningBg,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "Approvals",
                                value = "$pendingApprovalsCount",
                                subtitle = "Vouchers & bookings",
                                icon = Icons.Filled.FactCheck,
                                accentColor = StatusInfo,
                                accentBg = StatusInfoBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            SectionHeader(title = "Quick Actions", subtitle = "Tailored to your role permissions")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    FilledTonalButton(
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.AddComment, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Raise Complaint")
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = { onOpenSubModule("bookings") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Event, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Book Amenity")
                    }
                }
                if (permissions.canSendMessages) {
                    item {
                        FilledTonalButton(
                            onClick = { onOpenSubModule("comms") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Broadcast / WhatsApp")
                        }
                    }
                }
                if (permissions.canViewReports) {
                    item {
                        FilledTonalButton(
                            onClick = { onOpenSubModule("reports") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Assessment, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Reports")
                        }
                    }
                }
                if (permissions.canManageSettings) {
                    item {
                        FilledTonalButton(
                            onClick = { onOpenSubModule("permissions") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Role Matrix")
                        }
                    }
                }
            }
        }

        // Notices, Circulars & Bylaws
        item {
            SectionHeader(
                title = "Notices, Circulars & Bylaws",
                subtitle = "Official society communications & governance",
                actionLabel = if (permissions.canSendMessages || permissions.canManageSettings) "+ Post" else null,
                onAction = { showNoticeDialog = true }
            )
        }

        items(notices.take(4), key = { it.id }) { notice ->
            CivicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = notice.category,
                        containerColor = when (notice.category) {
                            "BYLAW" -> OchreContainer
                            "CIRCULAR" -> StatusInfoBg
                            else -> MintContainer
                        },
                        contentColor = when (notice.category) {
                            "BYLAW" -> OnOchreContainer
                            "CIRCULAR" -> StatusInfo
                            else -> OnMintContainer
                        }
                    )
                    if (notice.isPinned) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Pinned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(notice.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(
                    "By ${notice.publishedBy} • ${formatTimestamp(notice.publishedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Recent Audit Trail snippet for committee/admin
        if (permissions.canViewReports || permissions.canManageSettings) {
            item {
                SectionHeader(
                    title = "Recent Audit Trail",
                    subtitle = "Immutable activity log",
                    actionLabel = "View All",
                    onAction = { onOpenSubModule("settings") }
                )
            }
            items(auditLogs.take(3), key = { it.id }) { log ->
                CivicCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily))
                        Text(formatTimestamp(log.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                    Text("${log.actorName} (${UserRole.fromString(log.actorRole).shortLabel})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showNoticeDialog) {
        PublishNoticeDialog(
            onDismiss = { showNoticeDialog = false },
            onPublish = { title, cat, body, pinned ->
                onPublishNotice(title, cat, body, pinned)
                showNoticeDialog = false
            }
        )
    }
}

@Composable
private fun PublishNoticeDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("NOTICE") }
    var body by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Notice / Bylaw") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NOTICE", "CIRCULAR", "BYLAW").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                    Text("Pin to top of dashboard")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title.trim(), category, body.trim(), pinned) },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("publish_notice_confirm")
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
