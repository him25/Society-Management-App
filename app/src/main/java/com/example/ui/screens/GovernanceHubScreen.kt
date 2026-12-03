package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.MessageTargetType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GovernanceHubScreen(
    initialTab: Int = 0, // 0 = Comms, 1 = Reports, 2 = Admin
    initialAdminSubTab: Int = 0,
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    allPermissions: List<RolePermissionEntity>,
    societyProfile: SocietyProfileEntity?,
    houses: List<HouseEntity>,
    users: List<UserAccountEntity>,
    bills: List<MaintenanceBillEntity>,
    transactions: List<FinanceTransactionEntity>,
    salaries: List<SalaryPaymentEntity>,
    complaints: List<ComplaintEntity>,
    amenities: List<AmenityEntity>,
    bookings: List<BookingEntity>,
    messageLogs: List<MessageLogEntity>,
    auditLogs: List<AuditLogEntity>,
    onToggleWhatsappOptIn: (Boolean) -> Unit,
    onLogMessage: (MessageTargetType, String, String, String, String, String) -> Unit,
    onUpdatePermission: (RolePermissionEntity) -> Unit,
    onSaveProfile: (SocietyProfileEntity) -> Unit,
    onSaveAmenity: (AmenityEntity) -> Unit,
    onChangeOwnPassword: (String, String, () -> Unit) -> Unit,
    onAdminResetPassword: (UserAccountEntity, String, () -> Unit) -> Unit,
    onAdminRegisterUser: (String, String, String, String, com.example.data.model.UserRole, Long?, () -> Unit) -> Unit,
    onAdminUpdateUserRole: (UserAccountEntity, com.example.data.model.UserRole, Long?, Boolean) -> Unit,
    onStartFreshSetup: (String, Boolean) -> Unit,
    onExportBackup: suspend () -> String?,
    onRestoreBackup: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Comms", "Reports", "Admin")

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            tabs.forEachIndexed { idx, lbl ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("hub_subtab_$idx")
                ) {
                    Text(lbl, maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> CommsScreen(
                currentUser = currentUser,
                permissions = permissions,
                societyProfile = societyProfile,
                houses = houses,
                users = users,
                messageLogs = messageLogs,
                onToggleWhatsappOptIn = onToggleWhatsappOptIn,
                onLogMessage = onLogMessage,
                onToast = onToast
            )
            1 -> ReportsScreen(
                permissions = permissions,
                houses = houses,
                bills = bills,
                transactions = transactions,
                salaries = salaries,
                complaints = complaints,
                bookings = bookings,
                auditLogs = auditLogs
            )
            else -> AdminSettingsScreen(
                initialSubSection = initialAdminSubTab,
                currentUser = currentUser,
                permissions = permissions,
                allPermissions = allPermissions,
                users = users,
                houses = houses,
                societyProfile = societyProfile,
                amenities = amenities,
                auditLogs = auditLogs,
                onUpdatePermission = onUpdatePermission,
                onSaveProfile = onSaveProfile,
                onSaveAmenity = onSaveAmenity,
                onChangeOwnPassword = onChangeOwnPassword,
                onAdminResetPassword = onAdminResetPassword,
                onAdminRegisterUser = onAdminRegisterUser,
                onAdminUpdateUserRole = onAdminUpdateUserRole,
                onStartFreshSetup = onStartFreshSetup,
                onExportBackup = onExportBackup,
                onRestoreBackup = onRestoreBackup,
                onToast = onToast
            )
        }
    }
}
