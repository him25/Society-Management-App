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
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpdeskBookingScreen(
    initialTab: Int = 0,
    currentUser: UserAccountEntity,
    permissions: RolePermissionEntity,
    houses: List<HouseEntity>,
    workers: List<WorkerEntity>,
    complaints: List<ComplaintEntity>,
    amenities: List<AmenityEntity>,
    bookings: List<BookingEntity>,
    onRaiseComplaint: (Long?, String, String, ComplaintPriority, String, String, String) -> Unit,
    onUpdateComplaint: (ComplaintEntity, ComplaintStatus, String, String, Boolean) -> Unit,
    onSubmitFeedback: (ComplaintEntity, Int, String, Boolean) -> Unit,
    onSubmitBooking: (AmenityEntity, Long?, String, String, Int, Int, String, Int, String, () -> Unit) -> Unit,
    onDecideBooking: (BookingEntity, Boolean, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Complaint Book", "Amenity Bookings")

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("desk_subtab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        if (tab == 0) {
            ComplaintsSection(
                currentUser = currentUser,
                permissions = permissions,
                houses = houses,
                workers = workers,
                complaints = complaints,
                onRaiseComplaint = onRaiseComplaint,
                onUpdateComplaint = onUpdateComplaint,
                onSubmitFeedback = onSubmitFeedback
            )
        } else {
            BookingsSection(
                currentUser = currentUser,
                permissions = permissions,
                houses = houses,
                amenities = amenities,
                bookings = bookings,
                onSubmitBooking = onSubmitBooking,
                onDecideBooking = onDecideBooking
            )
        }
    }
}
