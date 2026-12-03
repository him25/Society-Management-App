package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.*
import com.example.data.model.BookingStatus
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun BookingsSection(
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    houses: List<HouseEntity>,
    amenities: List<AmenityEntity>,
    bookings: List<BookingEntity>,
    onSubmitBooking: (AmenityEntity, Long?, String, String, Int, Int, String, Int, String, () -> Unit) -> Unit,
    onDecideBooking: (BookingEntity, Boolean, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAmenity by remember { mutableStateOf<AmenityEntity?>(null) }
    var filterStatus by remember { mutableStateOf("ALL") } // ALL, PENDING, APPROVED
    var decisionTarget by remember { mutableStateOf<Pair<BookingEntity, Boolean>?>(null) }

    val filteredBookings = remember(bookings, filterStatus) {
        when (filterStatus) {
            "PENDING" -> bookings.filter { it.status == BookingStatus.PENDING.name }
            "APPROVED" -> bookings.filter { it.status == BookingStatus.APPROVED.name }
            else -> bookings
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_amenity_hall_1796300806337),
                    contentDescription = "Clubhouse and community lawn",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ForestTeal.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        "Amenities, Grounds & Permissions",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Automatic slot conflict detection & committee approval",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        if (!permissions.canApproveBookings) {
            item {
                PermissionGateBanner(
                    "Booking approvals are restricted by Role Permissions. You can submit event/ground permission requests below."
                )
            }
        }

        item {
            SectionHeader(title = "Available Amenities & Grounds", subtitle = "Tap Request Slot to check calendar & submit")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(amenities.filter { it.isActive }, key = { it.id }) { amenity ->
                    CivicCard(modifier = Modifier.width(240.dp)) {
                        Text(amenity.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Cap: ${amenity.capacity} • Fee ${formatCurrency(amenity.feePerSlot)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestTeal
                        )
                        Text(
                            "Deposit: ${formatCurrency(amenity.securityDeposit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            amenity.rules,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { selectedAmenity = amenity },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("request_amenity_${amenity.id}")
                        ) {
                            Text("Request Slot")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Booking Calendar & Requests", subtitle = "Real-time slot occupancy")
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val opts = listOf(
                    "ALL" to "All (${bookings.size})",
                    "PENDING" to "Pending (${bookings.count { it.status == "PENDING" }})",
                    "APPROVED" to "Approved"
                )
                items(opts) { (k, lbl) ->
                    FilterChip(selected = filterStatus == k, onClick = { filterStatus = k }, label = { Text(lbl) })
                }
            }
        }

        items(filteredBookings, key = { it.id }) { booking ->
            val st = BookingStatus.fromString(booking.status)
            val (bg, fg) = when (st) {
                BookingStatus.APPROVED -> StatusSuccessBg to StatusSuccess
                BookingStatus.PENDING -> StatusWarningBg to StatusWarning
                BookingStatus.REJECTED, BookingStatus.CANCELLED -> StatusDangerBg to StatusDanger
            }
            CivicCard(modifier = Modifier.testTag("booking_card_${booking.bookingCode}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(booking.amenityName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${booking.bookingCode} • ${booking.bookingDate} (${booking.startHour}:00–${booking.endHour}:00)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    StatusPill(st.label, bg, fg)
                }
                Spacer(Modifier.height(6.dp))
                Text("${booking.purpose} • ${booking.guestCount} guests", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Requested by ${booking.requesterName} (${booking.flatLabel}) • Fee ${formatCurrency(booking.feeAmount)} + Deposit ${formatCurrency(booking.depositAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (booking.decisionRemarks.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Decision (${booking.decisionBy}): ${booking.decisionRemarks}",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg
                    )
                }
                if (st == BookingStatus.PENDING && permissions.canApproveBookings) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { decisionTarget = booking to false },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) { Text("Reject") }
                        Button(
                            onClick = { decisionTarget = booking to true },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("approve_booking_${booking.bookingCode}")
                        ) { Text("Approve") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    selectedAmenity?.let { amenity ->
        val activeHouses = houses.filter { !it.isArchived }
        var house by remember { mutableStateOf(activeHouses.firstOrNull { it.id == currentUser.houseId } ?: activeHouses.firstOrNull()) }
        var date by remember { mutableStateOf("2026-12-24") }
        var startHour by remember { mutableStateOf("18") }
        var endHour by remember { mutableStateOf("21") }
        var purpose by remember { mutableStateOf("") }
        var guests by remember { mutableStateOf("35") }
        var attachment by remember { mutableStateOf("Sound/catering guidelines agreed") }

        val existingOnDate = bookings.filter {
            it.amenityId == amenity.id && it.bookingDate == date && it.status in listOf("APPROVED", "PENDING")
        }

        AlertDialog(
            onDismissRequest = { selectedAmenity = null },
            title = { Text("Book ${amenity.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Fee: ${formatCurrency(amenity.feePerSlot)} • Refundable Deposit: ${formatCurrency(amenity.securityDeposit)}", style = MaterialTheme.typography.labelMedium, color = ForestTeal)
                    if (existingOnDate.isNotEmpty()) {
                        PermissionGateBanner(
                            "Booked slots on $date: " + existingOnDate.joinToString { "${it.startHour}:00-${it.endHour}:00 (${it.status})" }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activeHouses) { h ->
                            FilterChip(selected = house?.id == h.id, onClick = { house = h }, label = { Text(h.flatNumber) })
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startHour, onValueChange = { startHour = it }, label = { Text("Start Hr (0-23)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endHour, onValueChange = { endHour = it }, label = { Text("End Hr (1-24)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Event / Purpose") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = guests, onValueChange = { guests = it }, label = { Text("Expected Guests (Max ${amenity.capacity})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = attachment, onValueChange = { attachment = it }, label = { Text("Attachment / Permission Note") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitBooking(
                            amenity,
                            house?.id,
                            house?.flatNumber ?: "Member",
                            date.trim(),
                            startHour.toIntOrNull() ?: 18,
                            endHour.toIntOrNull() ?: 21,
                            purpose.trim(),
                            guests.toIntOrNull() ?: 20,
                            attachment.trim()
                        ) { selectedAmenity = null }
                    },
                    enabled = purpose.isNotBlank() && date.isNotBlank()
                ) { Text("Submit Request") }
            },
            dismissButton = { TextButton(onClick = { selectedAmenity = null }) { Text("Cancel") } }
        )
    }

    decisionTarget?.let { (booking, approve) ->
        var remarks by remember { mutableStateOf(if (approve) "Approved as per society rules" else "Requested slot unavailable") }
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            title = { Text("${if (approve) "Approve" else "Reject"} ${booking.bookingCode}") },
            text = {
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Committee Remarks") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDecideBooking(booking, approve, remarks.trim())
                    decisionTarget = null
                }) { Text(if (approve) "Approve" else "Reject") }
            },
            dismissButton = { TextButton(onClick = { decisionTarget = null }) { Text("Cancel") } }
        )
    }
}
