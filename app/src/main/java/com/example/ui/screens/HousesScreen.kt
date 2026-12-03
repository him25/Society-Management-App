package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.data.model.HouseStatus
import com.example.data.model.PaymentResponsibility
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HousesScreen(
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    houses: List<HouseEntity>,
    occupancyHistory: List<OccupancyHistoryEntity>,
    onSaveHouse: (HouseEntity) -> Unit,
    onArchiveHouse: (HouseEntity, String) -> Unit,
    onRestoreHouse: (HouseEntity) -> Unit,
    onAssignTenant: (HouseEntity, String, String, String, Int, String, String, String, String) -> Unit,
    onMoveOutTenant: (HouseEntity, OccupancyHistoryEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ACTIVE") } // ACTIVE, ARCHIVED, RENTED, VACANT
    var selectedHouse by remember { mutableStateOf<HouseEntity?>(null) }
    var editingHouse by remember { mutableStateOf<HouseEntity?>(null) }
    var showAddHouse by remember { mutableStateOf(false) }

    val role = UserRole.fromString(currentUser.role)
    val visibleHouses = remember(houses, searchQuery, selectedFilter, currentUser) {
        houses.filter { h ->
            val matchesRole = if (role == UserRole.HOUSE_OWNER || role == UserRole.TENANT) {
                h.id == currentUser.houseId || !h.isArchived
            } else true
            val matchesFilter = when (selectedFilter) {
                "ARCHIVED" -> h.isArchived
                "RENTED" -> !h.isArchived && h.status == HouseStatus.RENTED.name
                "VACANT" -> !h.isArchived && h.status == HouseStatus.VACANT.name
                else -> !h.isArchived
            }
            val matchesSearch = searchQuery.isBlank() ||
                h.flatNumber.contains(searchQuery, ignoreCase = true) ||
                h.ownerName.contains(searchQuery, ignoreCase = true) ||
                h.blockName.contains(searchQuery, ignoreCase = true)
            matchesRole && matchesFilter && matchesSearch
        }
    }

    Scaffold(
        floatingActionButton = {
            if (permissions.canManageHouses) {
                ExtendedFloatingActionButton(
                    onClick = { showAddHouse = true },
                    icon = { Icon(Icons.Filled.AddHome, contentDescription = null) },
                    text = { Text("Add Unit") },
                    modifier = Modifier.testTag("add_house_fab")
                )
            }
        },
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Units & Occupancy",
                    subtitle = "${houses.count { !it.isArchived }} active units • ${houses.count { it.isArchived }} archived"
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search flat, block, or owner...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("houses_search_input")
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val filters = listOf(
                        "ACTIVE" to "Active (${houses.count { !it.isArchived }})",
                        "RENTED" to "Rented",
                        "VACANT" to "Vacant",
                        "ARCHIVED" to "Archived (${houses.count { it.isArchived }})"
                    )
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("house_filter_$key")
                        )
                    }
                }
            }

            if (visibleHouses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Apartment,
                        title = "No units match this view",
                        description = "Try clearing filters or add a new society unit."
                    )
                }
            } else {
                items(visibleHouses, key = { it.id }) { house ->
                    val houseHistory = occupancyHistory.filter { it.houseId == house.id }
                    val activeTenant = houseHistory.firstOrNull { it.residentType == "TENANT" && it.isActive }
                    val statusEnum = HouseStatus.fromString(house.status)
                    val (bgColor, fgColor) = when {
                        house.isArchived -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        statusEnum == HouseStatus.OCCUPIED -> StatusSuccessBg to StatusSuccess
                        statusEnum == HouseStatus.RENTED -> StatusInfoBg to StatusInfo
                        statusEnum == HouseStatus.VACANT -> StatusWarningBg to StatusWarning
                        else -> StatusDangerBg to StatusDanger
                    }

                    CivicCard(
                        onClick = { selectedHouse = house },
                        modifier = Modifier.testTag("house_card_${house.flatNumber}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = house.flatNumber,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${house.blockName} • Fl ${house.floorNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = if (house.isArchived) "Archived" else statusEnum.label,
                                containerColor = bgColor,
                                contentColor = fgColor
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Owner: ${house.ownerName} (${house.ownerPhone})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (activeTenant != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Tenant: ${activeTenant.fullName} (Lease til ${activeTenant.leaseEndDate})",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusInfo
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Bill Payer: ${house.paymentResponsibility}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Parking: ${house.parkingSlot.ifBlank { "None" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${houseHistory.size} occupancy logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    selectedHouse?.let { current ->
        val freshHouse = houses.firstOrNull { it.id == current.id } ?: current
        val history = occupancyHistory.filter { it.houseId == freshHouse.id }
        HouseDetailDialog(
            house = freshHouse,
            history = history,
            permissions = permissions,
            onDismiss = { selectedHouse = null },
            onEditHouse = {
                selectedHouse = null
                editingHouse = freshHouse
            },
            onArchiveHouse = { reason ->
                onArchiveHouse(freshHouse, reason)
                selectedHouse = null
            },
            onRestoreHouse = {
                onRestoreHouse(freshHouse)
                selectedHouse = null
            },
            onAssignTenant = { name, phone, email, fam, emerg, start, end, notes ->
                onAssignTenant(freshHouse, name, phone, email, fam, emerg, start, end, notes)
            },
            onMoveOutTenant = { tenantRec, notes ->
                onMoveOutTenant(freshHouse, tenantRec, notes)
            }
        )
    }

    if (showAddHouse || editingHouse != null) {
        HouseEditorDialog(
            initial = editingHouse,
            onDismiss = {
                showAddHouse = false
                editingHouse = null
            },
            onSave = { h ->
                onSaveHouse(h)
                showAddHouse = false
                editingHouse = null
            }
        )
    }
}

@Composable
private fun HouseDetailDialog(
    house: HouseEntity,
    history: List<OccupancyHistoryEntity>,
    permissions: RolePermissionEntity,
    onDismiss: () -> Unit,
    onEditHouse: () -> Unit,
    onArchiveHouse: (String) -> Unit,
    onRestoreHouse: () -> Unit,
    onAssignTenant: (String, String, String, Int, String, String, String, String) -> Unit,
    onMoveOutTenant: (OccupancyHistoryEntity, String) -> Unit
) {
    val activeTenant = history.firstOrNull { it.residentType == "TENANT" && it.isActive }
    var showTenantForm by remember { mutableStateOf(false) }
    var showArchivePrompt by remember { mutableStateOf(false) }
    var archiveReason by remember { mutableStateOf("") }
    var moveOutNotes by remember { mutableStateOf("Keys returned & dues verified") }
    var showMoveOutPrompt by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${house.flatNumber} • ${house.blockName}")
                StatusPill(
                    label = if (house.isArchived) "Archived" else HouseStatus.fromString(house.status).label,
                    containerColor = MintContainer,
                    contentColor = OnMintContainer
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Owner (Linked Permanently)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("${house.ownerName} • ${house.ownerPhone}\n${house.ownerEmail}", style = MaterialTheme.typography.bodySmall)
                Text("Floor ${house.floorNumber} • ${house.areaSqFt} sq.ft • Parking: ${house.parkingSlot} • Vehicles: ${house.vehicleNumbers}", style = MaterialTheme.typography.bodySmall)
                Text("Maintenance Payer: ${house.paymentResponsibility}", style = MaterialTheme.typography.labelMedium)
                Text("Docs: ${house.documentSummary.ifBlank { "No docs attached" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (house.isArchived) {
                    PermissionGateBanner("Archived: ${house.archiveReason}. Financial & complaint records remain preserved.")
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Occupancy & Tenant History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (permissions.canManageOccupancy && !house.isArchived) {
                        TextButton(onClick = { showTenantForm = true }) {
                            Text(if (activeTenant == null) "+ Add Tenant" else "Edit Tenant")
                        }
                    }
                }

                if (activeTenant != null && permissions.canManageOccupancy && !house.isArchived) {
                    OutlinedButton(
                        onClick = { showMoveOutPrompt = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PersonRemove, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Move-Out Tenant (Preserve History)")
                    }
                }

                history.forEach { rec ->
                    Surface(
                        color = if (rec.isActive) MintContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${rec.residentType}: ${rec.fullName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (rec.isActive) "Active" else "Moved Out",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rec.isActive) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${rec.phone} • Family: ${rec.familyCount}", style = MaterialTheme.typography.bodySmall)
                            Text("Lease: ${rec.leaseStartDate} → ${rec.leaseEndDate}", style = MaterialTheme.typography.labelSmall)
                            if (rec.moveOutDate.isNotBlank()) {
                                Text("Moved out: ${rec.moveOutDate}", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                            }
                            if (rec.emergencyContact.isNotBlank()) {
                                Text("Emergency: ${rec.emergencyContact}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (rec.notes.isNotBlank()) {
                                Text(rec.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (permissions.canManageHouses) {
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditHouse, modifier = Modifier.weight(1f)) {
                            Text("Edit Unit")
                        }
                        if (!house.isArchived) {
                            Button(
                                onClick = { showArchivePrompt = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("archive_house_button")
                            ) {
                                Text("Archive")
                            }
                        } else {
                            Button(
                                onClick = onRestoreHouse,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    if (showTenantForm) {
        TenantEditorDialog(
            existing = activeTenant,
            onDismiss = { showTenantForm = false },
            onSave = { name, phone, email, fam, emerg, start, end, notes ->
                onAssignTenant(name, phone, email, fam, emerg, start, end, notes)
                showTenantForm = false
            }
        )
    }

    if (showArchivePrompt) {
        AlertDialog(
            onDismissRequest = { showArchivePrompt = false },
            title = { Text("Archive ${house.flatNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Archiving keeps all billing receipts, occupancy history, and complaint records intact (no permanent deletion).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = archiveReason,
                        onValueChange = { archiveReason = it },
                        label = { Text("Archive Reason") },
                        placeholder = { Text("e.g. Unit merged or decommissioned") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onArchiveHouse(archiveReason)
                    showArchivePrompt = false
                }) {
                    Text("Confirm Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchivePrompt = false }) { Text("Cancel") }
            }
        )
    }

    if (showMoveOutPrompt && activeTenant != null) {
        AlertDialog(
            onDismissRequest = { showMoveOutPrompt = false },
            title = { Text("Move Out ${activeTenant.fullName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Owner ${house.ownerName} remains linked to ${house.flatNumber}, and this tenant's lease history is preserved.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = moveOutNotes,
                        onValueChange = { moveOutNotes = it },
                        label = { Text("Move-out Remarks") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onMoveOutTenant(activeTenant, moveOutNotes)
                    showMoveOutPrompt = false
                }) {
                    Text("Complete Move-Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMoveOutPrompt = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HouseEditorDialog(
    initial: HouseEntity?,
    onDismiss: () -> Unit,
    onSave: (HouseEntity) -> Unit
) {
    var blockName by remember { mutableStateOf(initial?.blockName ?: "Block A") }
    var floor by remember { mutableStateOf((initial?.floorNumber ?: 1).toString()) }
    var flat by remember { mutableStateOf(initial?.flatNumber ?: "") }
    var area by remember { mutableStateOf((initial?.areaSqFt ?: 1200).toString()) }
    var status by remember { mutableStateOf(initial?.status ?: HouseStatus.OCCUPIED.name) }
    var ownerName by remember { mutableStateOf(initial?.ownerName ?: "") }
    var ownerPhone by remember { mutableStateOf(initial?.ownerPhone ?: "") }
    var ownerEmail by remember { mutableStateOf(initial?.ownerEmail ?: "") }
    var parking by remember { mutableStateOf(initial?.parkingSlot ?: "") }
    var vehicles by remember { mutableStateOf(initial?.vehicleNumbers ?: "") }
    var payer by remember { mutableStateOf(initial?.paymentResponsibility ?: PaymentResponsibility.OWNER.name) }
    var docs by remember { mutableStateOf(initial?.documentSummary ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New House / Flat" else "Edit ${initial.flatNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = blockName, onValueChange = { blockName = it }, label = { Text("Block") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = flat, onValueChange = { flat = it }, label = { Text("Flat No") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = floor, onValueChange = { floor = it }, label = { Text("Floor") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area sq.ft") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HouseStatus.entries) { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ownerPhone, onValueChange = { ownerPhone = it }, label = { Text("Owner Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ownerEmail, onValueChange = { ownerEmail = it }, label = { Text("Owner Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = parking, onValueChange = { parking = it }, label = { Text("Parking Slot") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = vehicles, onValueChange = { vehicles = it }, label = { Text("Vehicle No.") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("Maintenance Payment Responsibility", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentResponsibility.entries.forEach { r ->
                        FilterChip(
                            selected = payer == r.name,
                            onClick = { payer = r.name },
                            label = { Text(r.label) }
                        )
                    }
                }
                OutlinedTextField(value = docs, onValueChange = { docs = it }, label = { Text("Documents / NOC Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        HouseEntity(
                            id = initial?.id ?: 0L,
                            blockName = blockName.trim(),
                            floorNumber = floor.toIntOrNull() ?: 1,
                            flatNumber = flat.trim().uppercase(),
                            areaSqFt = area.toIntOrNull() ?: 1200,
                            status = status,
                            ownerName = ownerName.trim(),
                            ownerPhone = ownerPhone.trim(),
                            ownerEmail = ownerEmail.trim(),
                            parkingSlot = parking.trim(),
                            vehicleNumbers = vehicles.trim(),
                            paymentResponsibility = payer,
                            documentSummary = docs.trim(),
                            isArchived = initial?.isArchived ?: false,
                            archivedAt = initial?.archivedAt,
                            archiveReason = initial?.archiveReason ?: ""
                        )
                    )
                },
                enabled = flat.isNotBlank() && ownerName.isNotBlank()
            ) {
                Text("Save Unit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun TenantEditorDialog(
    existing: OccupancyHistoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var family by remember { mutableStateOf((existing?.familyCount ?: 2).toString()) }
    var emergency by remember { mutableStateOf(existing?.emergencyContact ?: "") }
    var leaseStart by remember { mutableStateOf(existing?.leaseStartDate ?: "2026-12-01") }
    var leaseEnd by remember { mutableStateOf(existing?.leaseEndDate ?: "2027-11-30") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Assign Tenant" else "Update Tenant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tenant Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = family, onValueChange = { family = it }, label = { Text("Family Members") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = leaseStart, onValueChange = { leaseStart = it }, label = { Text("Lease Start") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = leaseEnd, onValueChange = { leaseEnd = it }, label = { Text("Lease End") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = { Text("Emergency Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Agreement / Police Verification Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        phone.trim(),
                        email.trim(),
                        family.toIntOrNull() ?: 1,
                        emergency.trim(),
                        leaseStart.trim(),
                        leaseEnd.trim(),
                        notes.trim()
                    )
                },
                enabled = name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Save Tenant")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
