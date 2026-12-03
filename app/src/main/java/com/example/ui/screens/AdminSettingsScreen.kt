package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    initialSubSection: Int = 0, // 0 = Role Matrix, 1 = Users & Passwords, 2 = Master Data, 3 = Audit & Backup
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    allPermissions: List<RolePermissionEntity>,
    users: List<UserAccountEntity>,
    houses: List<HouseEntity>,
    societyProfile: SocietyProfileEntity?,
    amenities: List<AmenityEntity>,
    auditLogs: List<AuditLogEntity>,
    onUpdatePermission: (RolePermissionEntity) -> Unit,
    onSaveProfile: (SocietyProfileEntity) -> Unit,
    onSaveAmenity: (AmenityEntity) -> Unit,
    onChangeOwnPassword: (String, String, () -> Unit) -> Unit,
    onAdminResetPassword: (UserAccountEntity, String, () -> Unit) -> Unit,
    onAdminRegisterUser: (String, String, String, String, UserRole, Long?, () -> Unit) -> Unit,
    onAdminUpdateUserRole: (UserAccountEntity, UserRole, Long?, Boolean) -> Unit,
    onStartFreshSetup: (String, Boolean) -> Unit,
    onExportBackup: suspend () -> String?,
    onRestoreBackup: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subSection by remember(initialSubSection) { mutableIntStateOf(initialSubSection) }
    var resetTargetUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var editRoleUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var showFreshResetDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportBackup()
                if (json != null) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        onToast("SQLite backup exported successfully")
                    }.onFailure {
                        onToast("Export failed: ${it.message}")
                    }
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { json ->
                if (!json.isNullOrBlank()) onRestoreBackup(json)
            }.onFailure {
                onToast("Failed to read backup file: ${it.message}")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    0 to "Role Matrix",
                    1 to "Users & Passwords",
                    2 to "Master Data",
                    3 to "Audit & Backup"
                )
                items(tabs) { (idx, lbl) ->
                    FilterChip(
                        selected = subSection == idx,
                        onClick = { subSection = idx },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("settings_sub_$idx")
                    )
                }
            }
        }

        when (subSection) {
            0 -> {
                item {
                    SectionHeader(
                        title = "Configurable Role Permission Matrix",
                        subtitle = "Configure which committee roles can resolve complaints, approve bookings, or manage finance."
                    )
                    if (!permissions.canManageSettings && currentUser.role != UserRole.SUPER_ADMIN.name) {
                        Spacer(Modifier.height(6.dp))
                        PermissionGateBanner("Only Super Admin / Settings managers can edit role permissions.")
                    }
                }

                // Committee Directory
                item {
                    CivicCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Text("Committee & Governance Directory", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        users.filter { UserRole.fromString(it.role).isCommitteeOrAdmin }.forEach { u ->
                            val r = UserRole.fromString(u.role)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(u.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                StatusPill(r.displayName, MintContainer, OnMintContainer)
                            }
                        }
                    }
                }

                item {
                    var selectedRole by remember { mutableStateOf(UserRole.COMMITTEE_MEMBER) }
                    val editableRoles = listOf(
                        UserRole.CHAIRMAN,
                        UserRole.SECRETARY,
                        UserRole.COMMITTEE_MEMBER,
                        UserRole.ACCOUNTANT,
                        UserRole.WORKER,
                        UserRole.HOUSE_OWNER,
                        UserRole.TENANT,
                        UserRole.SUPER_ADMIN
                    )
                    val targetPerm = allPermissions.firstOrNull { it.roleName == selectedRole.name }

                    CivicCard {
                        Text("Select Role to Configure", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(editableRoles) { r ->
                                FilterChip(
                                    selected = selectedRole == r,
                                    onClick = { selectedRole = r },
                                    label = { Text(r.shortLabel) },
                                    modifier = Modifier.testTag("matrix_role_${r.name}")
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (targetPerm != null) {
                            val canEdit = permissions.canManageSettings || currentUser.role == UserRole.SUPER_ADMIN.name
                            PermissionToggleRow(
                                label = "Resolve / Close Complaints",
                                checked = targetPerm.canResolveComplaints,
                                enabled = canEdit,
                                testTag = "perm_resolve_complaints"
                            ) { onUpdatePermission(targetPerm.copy(canResolveComplaints = it)) }

                            PermissionToggleRow(
                                label = "Approve / Reject Amenity Bookings",
                                checked = targetPerm.canApproveBookings,
                                enabled = canEdit,
                                testTag = "perm_approve_bookings"
                            ) { onUpdatePermission(targetPerm.copy(canApproveBookings = it)) }

                            PermissionToggleRow(
                                label = "Approve Expense Vouchers",
                                checked = targetPerm.canApproveExpenses,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canApproveExpenses = it)) }

                            PermissionToggleRow(
                                label = "Add / Modify / Archive Houses",
                                checked = targetPerm.canManageHouses,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canManageHouses = it)) }

                            PermissionToggleRow(
                                label = "Manage Tenant Occupancy",
                                checked = targetPerm.canManageOccupancy,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canManageOccupancy = it)) }

                            PermissionToggleRow(
                                label = "Generate Bills & Record Payments",
                                checked = targetPerm.canManageBilling,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canManageBilling = it)) }

                            PermissionToggleRow(
                                label = "Manage Finance & Worker Salaries",
                                checked = targetPerm.canManageFinance,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canManageFinance = it)) }

                            PermissionToggleRow(
                                label = "Send Broadcasts & WhatsApp Messages",
                                checked = targetPerm.canSendMessages,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canSendMessages = it)) }

                            PermissionToggleRow(
                                label = "View Society Reports & Audit",
                                checked = targetPerm.canViewReports,
                                enabled = canEdit
                            ) { onUpdatePermission(targetPerm.copy(canViewReports = it)) }

                            PermissionToggleRow(
                                label = "Manage Admin Settings & Permissions",
                                checked = targetPerm.canManageSettings,
                                enabled = canEdit && selectedRole != UserRole.SUPER_ADMIN
                            ) { onUpdatePermission(targetPerm.copy(canManageSettings = it)) }
                        }
                    }
                }
            }

            1 -> {
                item {
                    var currentPwd by remember { mutableStateOf("") }
                    var newPwd by remember { mutableStateOf("") }
                    var confirmPwd by remember { mutableStateOf("") }

                    CivicCard {
                        Text("Change My Password", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Signed in as ${currentUser.fullName} (${UserRole.fromString(currentUser.role).displayName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = currentPwd,
                            onValueChange = { currentPwd = it },
                            label = { Text("Current Password") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("own_current_password")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newPwd,
                            onValueChange = { newPwd = it },
                            label = { Text("New Password (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("own_new_password")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = confirmPwd,
                            onValueChange = { confirmPwd = it },
                            label = { Text("Confirm New Password") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (newPwd != confirmPwd) {
                                    onToast("New passwords do not match")
                                } else {
                                    onChangeOwnPassword(currentPwd, newPwd) {
                                        currentPwd = ""
                                        newPwd = ""
                                        confirmPwd = ""
                                    }
                                }
                            },
                            enabled = currentPwd.isNotBlank() && newPwd.length >= 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("change_own_password_button")
                        ) {
                            Text("Update My Password")
                        }
                    }
                }

                val isAdmin = permissions.canManageSettings || currentUser.role == UserRole.SUPER_ADMIN.name
                if (isAdmin) {
                    item {
                        SectionHeader(
                            title = "Manage All Role Accounts & Passwords",
                            subtitle = "Reset password or register Super Admin, Chairman, Secretary, Committee & Residents",
                            actionLabel = "+ Register Role",
                            onAction = { showCreateUserDialog = true }
                        )
                    }

                    items(users, key = { it.id }) { u ->
                        val role = UserRole.fromString(u.role)
                        val linkedFlat = houses.firstOrNull { it.id == u.houseId }?.flatNumber
                        CivicCard(modifier = Modifier.testTag("user_manage_card_${u.id}")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${u.email} • ${u.phone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (linkedFlat != null) {
                                        Text("Unit: $linkedFlat", style = MaterialTheme.typography.labelSmall, color = ForestTeal)
                                    }
                                }
                                StatusPill(
                                    label = role.shortLabel,
                                    containerColor = if (role.isCommitteeOrAdmin) MintContainer else TerracottaContainer,
                                    contentColor = if (role.isCommitteeOrAdmin) OnMintContainer else OnTerracottaContainer
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { editRoleUser = u },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Edit Role")
                                }
                                Button(
                                    onClick = { resetTargetUser = u },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("reset_pwd_user_${u.id}")
                                ) {
                                    Text("Set Password")
                                }
                            }
                        }
                    }

                    item {
                        CivicCard(containerColor = StatusDangerBg.copy(alpha = 0.55f)) {
                            Text("Start Fresh / Re-Register All Roles", style = MaterialTheme.typography.titleMedium, color = StatusDanger)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Wipe demo accounts (and optionally demo records) so you can onboard your Super Admin, Chairman, Secretary, and residents from scratch.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { showFreshResetDialog = true },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Reset & Register Roles From Start")
                            }
                        }
                    }
                } else {
                    item {
                        PermissionGateBanner("Managing other users' roles and passwords requires Super Admin / Settings permission.")
                    }
                }
            }

            2 -> {
                item {
                    val prof = societyProfile
                    if (prof != null) {
                        var name by remember(prof) { mutableStateOf(prof.name) }
                        var regNo by remember(prof) { mutableStateOf(prof.registrationNo) }
                        var address by remember(prof) { mutableStateOf(prof.address) }
                        var fy by remember(prof) { mutableStateOf(prof.financialYear) }
                        var waGroup by remember(prof) { mutableStateOf(prof.whatsappGroupName) }
                        var penalty by remember(prof) { mutableStateOf(prof.latePenaltyAmount.toInt().toString()) }
                        var defaultPayer by remember(prof) { mutableStateOf(prof.defaultPaymentResponsibility) }

                        CivicCard {
                            Text("Society Profile & Billing Defaults", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Society Name") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("Registration No.") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = fy, onValueChange = { fy = it }, label = { Text("Financial Year") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = penalty, onValueChange = { penalty = it }, label = { Text("Late Penalty (₹)") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = waGroup, onValueChange = { waGroup = it }, label = { Text("WhatsApp Group Name") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("OWNER", "TENANT").forEach { p ->
                                    FilterChip(selected = defaultPayer == p, onClick = { defaultPayer = p }, label = { Text("Default Payer: $p") })
                                }
                            }
                            if (permissions.canManageSettings) {
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        onSaveProfile(
                                            prof.copy(
                                                name = name.trim(),
                                                registrationNo = regNo.trim(),
                                                address = address.trim(),
                                                financialYear = fy.trim(),
                                                whatsappGroupName = waGroup.trim(),
                                                latePenaltyAmount = penalty.toDoubleOrNull() ?: prof.latePenaltyAmount,
                                                defaultPaymentResponsibility = defaultPayer
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Save Society Settings")
                                }
                            }
                        }
                    }
                }

                item {
                    var amenityName by remember { mutableStateOf("") }
                    var capacity by remember { mutableStateOf("50") }
                    var fee by remember { mutableStateOf("2000") }
                    CivicCard {
                        Text("Amenities & Grounds Master", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        amenities.forEach { a ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${a.name} (Cap ${a.capacity})", style = MaterialTheme.typography.bodySmall)
                                Text(formatCurrency(a.feePerSlot), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily))
                            }
                        }
                        if (permissions.canManageSettings) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            OutlinedTextField(value = amenityName, onValueChange = { amenityName = it }, label = { Text("Add Amenity / Ground") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text("Slot Fee (₹)") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (amenityName.isNotBlank()) {
                                        onSaveAmenity(
                                            AmenityEntity(
                                                name = amenityName.trim(),
                                                capacity = capacity.toIntOrNull() ?: 50,
                                                feePerSlot = fee.toDoubleOrNull() ?: 2000.0,
                                                securityDeposit = 2500.0,
                                                rules = "Standard society usage hours 7 AM - 10 PM"
                                            )
                                        )
                                        amenityName = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Add Amenity") }
                        }
                    }
                }
            }

            else -> {
                item {
                    CivicCard {
                        Text("SQLite Database Backup & Restore", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Export or restore the entire society SQLite database (units, occupancy history, bills, finance, complaints, bookings, permissions) as portable JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { exportLauncher.launch("civicnest_backup_${System.currentTimeMillis() / 1000}.json") },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            if (permissions.canManageSettings) {
                                Button(
                                    onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restore JSON")
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = "Security & Activity Audit Log", subtitle = "${auditLogs.size} events retained")
                }

                items(auditLogs, key = { it.id }) { log ->
                    CivicCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = ForestTeal)
                            Text(formatTimestamp(log.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                        Text("${log.actorName} • ${log.module}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    resetTargetUser?.let { target ->
        var newPwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetTargetUser = null },
            title = { Text("Set Password • ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Role: ${UserRole.fromString(target.role).displayName}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it },
                        label = { Text("New Password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_reset_pwd_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdminResetPassword(target, newPwd) { resetTargetUser = null }
                    },
                    enabled = newPwd.length >= 6,
                    modifier = Modifier.testTag("admin_reset_pwd_confirm")
                ) { Text("Save Password") }
            },
            dismissButton = { TextButton(onClick = { resetTargetUser = null }) { Text("Cancel") } }
        )
    }

    editRoleUser?.let { target ->
        var chosenRole by remember { mutableStateOf(UserRole.fromString(target.role)) }
        var chosenHouseId by remember { mutableStateOf(target.houseId) }
        var active by remember { mutableStateOf(target.isActive) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editRoleUser = null },
            title = { Text("Edit Role • ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = chosenRole.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Role") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            UserRole.entries.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.displayName) },
                                    onClick = {
                                        chosenRole = r
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Text("Link Unit (Optional)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = chosenHouseId == null, onClick = { chosenHouseId = null }, label = { Text("None") })
                        }
                        items(houses.filter { !it.isArchived }) { h ->
                            FilterChip(selected = chosenHouseId == h.id, onClick = { chosenHouseId = h.id }, label = { Text(h.flatNumber) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = active, onCheckedChange = { active = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Account Active")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAdminUpdateUserRole(target, chosenRole, chosenHouseId, active)
                    editRoleUser = null
                }) { Text("Save Role") }
            },
            dismissButton = { TextButton(onClick = { editRoleUser = null }) { Text("Cancel") } }
        )
    }

    if (showCreateUserDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var pwd by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.CHAIRMAN) }
        var houseId by remember { mutableStateOf<Long?>(null) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateUserDialog = false },
            title = { Text("Register New Role Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("Password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = role.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assign Role") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            UserRole.entries.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.displayName) },
                                    onClick = {
                                        role = r
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = houseId == null, onClick = { houseId = null }, label = { Text("No Unit") })
                        }
                        items(houses.filter { !it.isArchived }) { h ->
                            FilterChip(selected = houseId == h.id, onClick = { houseId = h.id }, label = { Text(h.flatNumber) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdminRegisterUser(name, email, phone, pwd, role, houseId) { showCreateUserDialog = false }
                    },
                    enabled = name.isNotBlank() && email.contains("@") && pwd.length >= 6
                ) { Text("Create Account") }
            },
            dismissButton = { TextButton(onClick = { showCreateUserDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFreshResetDialog) {
        var societyName by remember { mutableStateOf(societyProfile?.name ?: "My Residential Society") }
        var clearOps by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showFreshResetDialog = false },
            title = { Text("Start Fresh Society Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Clears all demo accounts and returns to the Registration screen so you can register Super Admin, Chairman, and other roles from start.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = societyName, onValueChange = { societyName = it }, label = { Text("Society Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearOps, onCheckedChange = { clearOps = it })
                        Text("Also clear sample houses, bills & tickets", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFreshResetDialog = false
                        onStartFreshSetup(societyName.trim(), clearOps)
                    },
                    enabled = societyName.isNotBlank()
                ) { Text("Reset Now") }
            },
            dismissButton = { TextButton(onClick = { showFreshResetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
