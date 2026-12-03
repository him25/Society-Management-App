package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.UserAccountEntity
import com.example.data.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.state.SocietyViewModel
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer

private data class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val Destinations = listOf(
    NavDest("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDest("Units", Icons.Filled.Apartment, Icons.Outlined.Apartment),
    NavDest("Finance", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDest("Desk", Icons.Filled.SupportAgent, Icons.Outlined.SupportAgent),
    NavDest("Hub", Icons.Filled.Tune, Icons.Outlined.Tune)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicNestApp(viewModel: SocietyViewModel) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val permissions by viewModel.currentPermissions.collectAsStateWithLifecycle()
    val allPermissions by viewModel.rolePermissions.collectAsStateWithLifecycle()
    val societyProfile by viewModel.societyProfile.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val houses by viewModel.houses.collectAsStateWithLifecycle()
    val occupancyHistory by viewModel.occupancyHistory.collectAsStateWithLifecycle()
    val maintenanceHeads by viewModel.maintenanceHeads.collectAsStateWithLifecycle()
    val maintenanceBills by viewModel.maintenanceBills.collectAsStateWithLifecycle()
    val transactions by viewModel.financeTransactions.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()
    val salaries by viewModel.salaryPayments.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val amenities by viewModel.amenities.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val messageLogs by viewModel.messageLogs.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val pendingOtpCode by viewModel.pendingOtpCode.collectAsStateWithLifecycle()
    val pendingOtpUser by viewModel.pendingOtpUser.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    if (!isReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val activeUser = currentUser
    if (activeUser == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            AuthScreen(
                societyProfile = societyProfile,
                seededUsers = users,
                houses = houses,
                pendingOtpCode = pendingOtpCode,
                pendingOtpUser = pendingOtpUser,
                onEmailLogin = viewModel::loginWithEmail,
                onRequestOtp = viewModel::requestMobileOtp,
                onVerifyOtp = viewModel::verifyMobileOtp,
                onClearOtp = viewModel::clearOtpSession,
                onRegister = viewModel::registerAccount,
                onQuickLogin = viewModel::quickLoginAs,
                onStartFreshSetup = viewModel::startFreshSetup,
                modifier = Modifier.padding(innerPadding)
            )
        }
    } else {
        MainSocietyShell(
            currentUser = activeUser,
            users = users,
            permissions = permissions,
            allPermissions = allPermissions,
            societyProfile = societyProfile,
            houses = houses,
            occupancyHistory = occupancyHistory,
            maintenanceHeads = maintenanceHeads,
            maintenanceBills = maintenanceBills,
            transactions = transactions,
            workers = workers,
            salaries = salaries,
            complaints = complaints,
            amenities = amenities,
            bookings = bookings,
            messageLogs = messageLogs,
            notices = notices,
            auditLogs = auditLogs,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainSocietyShell(
    currentUser: UserAccountEntity,
    users: List<UserAccountEntity>,
    permissions: com.example.data.db.RolePermissionEntity,
    allPermissions: List<com.example.data.db.RolePermissionEntity>,
    societyProfile: com.example.data.db.SocietyProfileEntity?,
    houses: List<com.example.data.db.HouseEntity>,
    occupancyHistory: List<com.example.data.db.OccupancyHistoryEntity>,
    maintenanceHeads: List<com.example.data.db.MaintenanceHeadEntity>,
    maintenanceBills: List<com.example.data.db.MaintenanceBillEntity>,
    transactions: List<com.example.data.db.FinanceTransactionEntity>,
    workers: List<com.example.data.db.WorkerEntity>,
    salaries: List<com.example.data.db.SalaryPaymentEntity>,
    complaints: List<com.example.data.db.ComplaintEntity>,
    amenities: List<com.example.data.db.AmenityEntity>,
    bookings: List<com.example.data.db.BookingEntity>,
    messageLogs: List<com.example.data.db.MessageLogEntity>,
    notices: List<com.example.data.db.NoticeEntity>,
    auditLogs: List<com.example.data.db.AuditLogEntity>,
    snackbarHostState: SnackbarHostState,
    viewModel: SocietyViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var deskInitialTab by remember { mutableIntStateOf(0) }
    var hubInitialTab by remember { mutableIntStateOf(0) }
    var adminSubTab by remember { mutableIntStateOf(0) }
    var showRoleMenu by remember { mutableStateOf(false) }

    // BackHandler returns secondary tabs to Home dashboard
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val roleEnum = UserRole.fromString(currentUser.role)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "CivicNest",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = societyProfile?.name ?: "Society Desk",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        Box {
                            TextButton(
                                onClick = { showRoleMenu = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("role_switcher_button")
                            ) {
                                StatusPill(
                                    label = roleEnum.shortLabel,
                                    containerColor = MintContainer,
                                    contentColor = OnMintContainer
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Switch role or sign out")
                            }
                            DropdownMenu(
                                expanded = showRoleMenu,
                                onDismissRequest = { showRoleMenu = false }
                            ) {
                                Text(
                                    "Switch Role Preview",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                users.forEach { u ->
                                    val r = UserRole.fromString(u.role)
                                    DropdownMenuItem(
                                        text = { Text("${u.fullName} (${r.shortLabel})") },
                                        leadingIcon = {
                                            if (u.id == currentUser.id) Icon(Icons.Filled.Check, contentDescription = null)
                                        },
                                        onClick = {
                                            viewModel.quickLoginAs(u)
                                            showRoleMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Change Password / Users") },
                                    leadingIcon = { Icon(Icons.Outlined.LockReset, contentDescription = null) },
                                    onClick = {
                                        showRoleMenu = false
                                        hubInitialTab = 2
                                        adminSubTab = 1
                                        selectedTab = 4
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign Out") },
                                    leadingIcon = { Icon(Icons.Outlined.Logout, contentDescription = null) },
                                    onClick = {
                                        showRoleMenu = false
                                        viewModel.logout()
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        Destinations.forEachIndexed { idx, dest ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        if (selectedTab == idx) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("bottom_nav_$idx")
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        Destinations.forEachIndexed { idx, dest ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        if (selectedTab == idx) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_nav_$idx")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            currentUser = currentUser,
                            permissions = permissions,
                            societyProfile = societyProfile,
                            houses = houses,
                            bills = maintenanceBills,
                            transactions = transactions,
                            complaints = complaints,
                            bookings = bookings,
                            workers = workers,
                            notices = notices,
                            auditLogs = auditLogs,
                            onNavigateTab = { selectedTab = it },
                            onOpenSubModule = { route ->
                                when (route) {
                                    "bookings" -> {
                                        deskInitialTab = 1
                                        selectedTab = 3
                                    }
                                    "comms" -> {
                                        hubInitialTab = 0
                                        selectedTab = 4
                                    }
                                    "reports" -> {
                                        hubInitialTab = 1
                                        selectedTab = 4
                                    }
                                    "permissions" -> {
                                        hubInitialTab = 2
                                        adminSubTab = 0
                                        selectedTab = 4
                                    }
                                    "settings" -> {
                                        hubInitialTab = 2
                                        adminSubTab = 3
                                        selectedTab = 4
                                    }
                                }
                            },
                            onPublishNotice = viewModel::publishNotice
                        )

                        1 -> HousesScreen(
                            currentUser = currentUser,
                            permissions = permissions,
                            houses = houses,
                            occupancyHistory = occupancyHistory,
                            onSaveHouse = viewModel::saveHouse,
                            onArchiveHouse = viewModel::archiveHouse,
                            onRestoreHouse = viewModel::restoreHouse,
                            onAssignTenant = viewModel::assignOrUpdateTenant,
                            onMoveOutTenant = viewModel::moveOutTenant
                        )

                        2 -> BillingFinanceScreen(
                            permissions = permissions,
                            heads = maintenanceHeads,
                            bills = maintenanceBills,
                            transactions = transactions,
                            workers = workers,
                            salaries = salaries,
                            onGenerateBills = viewModel::generateBills,
                            onRecordPayment = viewModel::recordBillPayment,
                            onSaveHead = viewModel::saveMaintenanceHead,
                            onLogReminder = viewModel::logMessage,
                            onAddTransaction = viewModel::addFinanceEntry,
                            onDecideExpense = viewModel::decideExpenseApproval,
                            onSaveWorker = viewModel::saveWorker,
                            onArchiveWorker = viewModel::archiveWorker,
                            onPaySalary = viewModel::paySalary
                        )

                        3 -> HelpdeskBookingScreen(
                            initialTab = deskInitialTab,
                            currentUser = currentUser,
                            permissions = permissions,
                            houses = houses,
                            workers = workers,
                            complaints = complaints,
                            amenities = amenities,
                            bookings = bookings,
                            onRaiseComplaint = viewModel::raiseComplaint,
                            onUpdateComplaint = viewModel::updateComplaintStatus,
                            onSubmitFeedback = viewModel::submitComplaintFeedback,
                            onSubmitBooking = viewModel::submitBooking,
                            onDecideBooking = viewModel::decideBooking
                        )

                        else -> GovernanceHubScreen(
                            initialTab = hubInitialTab,
                            initialAdminSubTab = adminSubTab,
                            currentUser = currentUser,
                            permissions = permissions,
                            allPermissions = allPermissions,
                            societyProfile = societyProfile,
                            houses = houses,
                            users = users,
                            bills = maintenanceBills,
                            transactions = transactions,
                            salaries = salaries,
                            complaints = complaints,
                            amenities = amenities,
                            bookings = bookings,
                            messageLogs = messageLogs,
                            auditLogs = auditLogs,
                            onToggleWhatsappOptIn = viewModel::toggleWhatsappOptIn,
                            onLogMessage = viewModel::logMessage,
                            onUpdatePermission = viewModel::updateRolePermission,
                            onSaveProfile = viewModel::saveSocietyProfile,
                            onSaveAmenity = viewModel::saveAmenity,
                            onChangeOwnPassword = viewModel::changeOwnPassword,
                            onAdminResetPassword = viewModel::adminResetPassword,
                            onAdminRegisterUser = viewModel::adminRegisterUser,
                            onAdminUpdateUserRole = viewModel::adminUpdateUserRole,
                            onStartFreshSetup = viewModel::startFreshSetup,
                            onExportBackup = viewModel::exportBackupJson,
                            onRestoreBackup = viewModel::restoreBackupJson,
                            onToast = viewModel::postMessage
                        )
                    }
                }
            }
        }
    }
}
