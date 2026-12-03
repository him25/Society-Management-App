package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.db.*
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ComplaintsSection(
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    houses: List<HouseEntity>,
    workers: List<WorkerEntity>,
    complaints: List<ComplaintEntity>,
    onRaiseComplaint: (Long?, String, String, ComplaintPriority, String, String, String) -> Unit,
    onUpdateComplaint: (ComplaintEntity, ComplaintStatus, String, String, Boolean) -> Unit,
    onSubmitFeedback: (ComplaintEntity, Int, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, RESOLVED, ESCALATED
    var showNewDialog by remember { mutableStateOf(false) }
    var activeComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }
    var feedbackComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }

    val filtered = remember(complaints, statusFilter) {
        when (statusFilter) {
            "ACTIVE" -> complaints.filter { it.status in listOf("OPEN", "ASSIGNED", "IN_PROGRESS", "REOPENED") }
            "RESOLVED" -> complaints.filter { it.status in listOf("RESOLVED", "CLOSED") }
            "ESCALATED" -> complaints.filter { it.isEscalated }
            else -> complaints
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewDialog = true },
                icon = { Icon(Icons.Filled.AddComment, contentDescription = null) },
                text = { Text("New Ticket") },
                modifier = Modifier.testTag("raise_complaint_fab")
            )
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
                if (!permissions.canResolveComplaints) {
                    PermissionGateBanner(
                        "Complaint resolution is disabled for ${currentUser.role.replace("_", " ")} in Role Permissions. You can still raise tickets and rate resolved ones."
                    )
                    Spacer(Modifier.height(8.dp))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to "All (${complaints.size})",
                        "ACTIVE" to "Active (${complaints.count { it.status !in listOf("RESOLVED", "CLOSED") }})",
                        "ESCALATED" to "Escalated (${complaints.count { it.isEscalated }})",
                        "RESOLVED" to "Resolved"
                    )
                    items(chips) { (key, lbl) ->
                        FilterChip(selected = statusFilter == key, onClick = { statusFilter = key }, label = { Text(lbl) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SupportAgent,
                        title = "No complaints in this filter",
                        description = "Tap New Ticket to log a maintenance or society issue."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val status = ComplaintStatus.fromString(item.status)
                    val priority = ComplaintPriority.fromString(item.priority)
                    val (bg, fg) = when (status) {
                        ComplaintStatus.OPEN, ComplaintStatus.REOPENED -> StatusDangerBg to StatusDanger
                        ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS -> StatusWarningBg to StatusWarning
                        ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED -> StatusSuccessBg to StatusSuccess
                    }

                    CivicCard(
                        onClick = {
                            if (permissions.canResolveComplaints) {
                                activeComplaint = item
                            } else if (status == ComplaintStatus.RESOLVED && item.raisedByUserId == currentUser.id) {
                                feedbackComplaint = item
                            }
                        },
                        modifier = Modifier.testTag("complaint_card_${item.ticketNumber}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.ticketNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("• ${item.flatLabel}", style = MaterialTheme.typography.labelMedium)
                                if (item.isEscalated) {
                                    StatusPill("SLA Escalated", StatusDangerBg, StatusDanger)
                                }
                            }
                            StatusPill(status.label, bg, fg)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.photoUri.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            AsyncImage(
                                model = item.photoUri,
                                contentDescription = "Complaint attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${item.category} • ${priority.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Assigned: ${item.assignedTo.ifBlank { "Unassigned" }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (item.resolutionRemarks.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Resolution: ${item.resolutionRemarks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccess
                            )
                        }
                        if (item.rating > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text("Rating: ${"★".repeat(item.rating)} ${item.feedback}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (status == ComplaintStatus.RESOLVED && (item.raisedByUserId == currentUser.id || item.houseId == currentUser.houseId)) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { feedbackComplaint = item },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Rate & Close / Reopen")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showNewDialog) {
        NewComplaintDialog(
            currentUser = currentUser,
            houses = houses.filter { !it.isArchived },
            onDismiss = { showNewDialog = false },
            onSubmit = { hId, flat, cat, prio, title, desc, uri ->
                onRaiseComplaint(hId, flat, cat, prio, title, desc, uri)
                showNewDialog = false
            }
        )
    }

    activeComplaint?.let { comp ->
        ResolveComplaintDialog(
            complaint = comp,
            workers = workers.filter { !it.isArchived },
            onDismiss = { activeComplaint = null },
            onSave = { st, assignee, remarks, escalate ->
                onUpdateComplaint(comp, st, assignee, remarks, escalate)
                activeComplaint = null
            }
        )
    }

    feedbackComplaint?.let { comp ->
        var rating by remember { mutableIntStateOf(5) }
        var feedback by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { feedbackComplaint = null },
            title = { Text("Close or Reopen ${comp.ticketNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Resolution: ${comp.resolutionRemarks}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Rate $star stars",
                                    tint = OchreGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("Feedback / Remarks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitFeedback(comp, rating, feedback.trim(), false)
                    feedbackComplaint = null
                }) { Text("Close Ticket") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSubmitFeedback(comp, rating, feedback.trim(), true)
                    feedbackComplaint = null
                }) { Text("Reopen") }
            }
        )
    }
}

@Composable
private fun NewComplaintDialog(
    currentUser: UserAccountEntity,
    houses: List<HouseEntity>,
    onDismiss: () -> Unit,
    onSubmit: (Long?, String, String, ComplaintPriority, String, String, String) -> Unit
) {
    val defaultHouse = houses.firstOrNull { it.id == currentUser.houseId } ?: houses.firstOrNull()
    var selectedHouse by remember { mutableStateOf(defaultHouse) }
    var category by remember { mutableStateOf("Plumbing") }
    var priority by remember { mutableStateOf(ComplaintPriority.MEDIUM) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raise Society Complaint") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Unit", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(houses) { h ->
                        FilterChip(
                            selected = selectedHouse?.id == h.id,
                            onClick = { selectedHouse = h },
                            label = { Text(h.flatNumber) }
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Plumbing", "Electrical", "Lift & Power", "Cleanliness", "Security", "Parking")) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ComplaintPriority.entries) { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Issue Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Detailed Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Attach Photo (Optional)" else "Photo Attached ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        selectedHouse?.id,
                        selectedHouse?.flatNumber ?: "Common Area",
                        category,
                        priority,
                        title.trim(),
                        description.trim(),
                        photoUri
                    )
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                modifier = Modifier.testTag("submit_complaint_confirm")
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ResolveComplaintDialog(
    complaint: ComplaintEntity,
    workers: List<WorkerEntity>,
    onDismiss: () -> Unit,
    onSave: (ComplaintStatus, String, String, Boolean) -> Unit
) {
    var status by remember { mutableStateOf(ComplaintStatus.fromString(complaint.status)) }
    var assignee by remember { mutableStateOf(complaint.assignedTo) }
    var remarks by remember { mutableStateOf(complaint.resolutionRemarks) }
    var escalated by remember { mutableStateOf(complaint.isEscalated) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage ${complaint.ticketNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(complaint.title, style = MaterialTheme.typography.titleSmall)
                Text("Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(ComplaintStatus.OPEN, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                    }
                }
                Text("Assign to Staff / Committee", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(workers) { w ->
                        FilterChip(selected = assignee == w.fullName, onClick = { assignee = w.fullName }, label = { Text(w.fullName) })
                    }
                }
                OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text("Assigned Person / Vendor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Resolution Remarks / Closure Proof") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = escalated, onCheckedChange = { escalated = it })
                    Text("Flag as SLA Escalated")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, assignee.trim(), remarks.trim(), escalated) },
                modifier = Modifier.testTag("save_complaint_resolution")
            ) { Text("Update Ticket") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
