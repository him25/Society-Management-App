package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.model.*
import com.example.data.repository.SocietyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class SocietyViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SocietyDatabase.getInstance(application)
    private val repo = SocietyRepository(db)

    val societyProfile: StateFlow<SocietyProfileEntity?> =
        repo.societyProfile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val users: StateFlow<List<UserAccountEntity>> =
        repo.users.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rolePermissions: StateFlow<List<RolePermissionEntity>> =
        repo.rolePermissions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val houses: StateFlow<List<HouseEntity>> =
        repo.houses.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val occupancyHistory: StateFlow<List<OccupancyHistoryEntity>> =
        repo.occupancyHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maintenanceHeads: StateFlow<List<MaintenanceHeadEntity>> =
        repo.maintenanceHeads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maintenanceBills: StateFlow<List<MaintenanceBillEntity>> =
        repo.maintenanceBills.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financeTransactions: StateFlow<List<FinanceTransactionEntity>> =
        repo.financeTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workers: StateFlow<List<WorkerEntity>> =
        repo.workers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salaryPayments: StateFlow<List<SalaryPaymentEntity>> =
        repo.salaryPayments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val complaints: StateFlow<List<ComplaintEntity>> =
        repo.complaints.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val amenities: StateFlow<List<AmenityEntity>> =
        repo.amenities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookings: StateFlow<List<BookingEntity>> =
        repo.bookings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messageLogs: StateFlow<List<MessageLogEntity>> =
        repo.messageLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notices: StateFlow<List<NoticeEntity>> =
        repo.notices.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> =
        repo.auditLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentUser = MutableStateFlow<UserAccountEntity?>(null)
    val currentUser: StateFlow<UserAccountEntity?> = _currentUser.asStateFlow()

    private val _pendingOtpCode = MutableStateFlow<String?>(null)
    val pendingOtpCode: StateFlow<String?> = _pendingOtpCode.asStateFlow()

    private val _pendingOtpUser = MutableStateFlow<UserAccountEntity?>(null)
    val pendingOtpUser: StateFlow<UserAccountEntity?> = _pendingOtpUser.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val currentPermissions: StateFlow<RolePermissionEntity> = combine(
        _currentUser,
        rolePermissions
    ) { user, perms ->
        val roleName = user?.role ?: UserRole.HOUSE_OWNER.name
        perms.firstOrNull { it.roleName == roleName } ?: RolePermissionEntity(
            roleName = roleName,
            canManageHouses = false,
            canManageOccupancy = false,
            canManageBilling = false,
            canManageFinance = false,
            canApproveExpenses = false,
            canResolveComplaints = false,
            canSendMessages = false,
            canApproveBookings = false,
            canViewReports = false,
            canManageSettings = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        RolePermissionEntity(
            roleName = UserRole.HOUSE_OWNER.name,
            canManageHouses = false,
            canManageOccupancy = false,
            canManageBilling = false,
            canManageFinance = false,
            canApproveExpenses = false,
            canResolveComplaints = false,
            canSendMessages = false,
            canApproveBookings = false,
            canViewReports = false,
            canManageSettings = false
        )
    )

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
            _isReady.value = true
        }
    }

    fun consumeMessage() {
        _toastMessage.value = null
    }

    fun postMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun loginWithEmail(email: String, password: String) {
        viewModelScope.launch {
            repo.authenticateEmailPassword(email, password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _toastMessage.value = "Welcome back, ${user.fullName}"
                }
                .onFailure { err ->
                    _toastMessage.value = err.message ?: "Login failed"
                }
        }
    }

    fun requestMobileOtp(phone: String) {
        viewModelScope.launch {
            val found = repo.findUserByPhone(phone)
            if (found == null) {
                _toastMessage.value = "No active resident/staff account found for $phone"
            } else {
                val otp = (100000 + Random.nextInt(900000)).toString()
                _pendingOtpUser.value = found
                _pendingOtpCode.value = otp
                _toastMessage.value = "Verification OTP generated for ${found.fullName}: $otp"
            }
        }
    }

    fun verifyMobileOtp(enteredOtp: String) {
        viewModelScope.launch {
            val expected = _pendingOtpCode.value
            val user = _pendingOtpUser.value
            if (expected != null && user != null && enteredOtp.trim() == expected) {
                repo.recordOtpLogin(user)
                _currentUser.value = user
                _pendingOtpCode.value = null
                _pendingOtpUser.value = null
                _toastMessage.value = "Signed in as ${user.fullName}"
            } else {
                _toastMessage.value = "Invalid OTP code. Please check and retry."
            }
        }
    }

    fun clearOtpSession() {
        _pendingOtpCode.value = null
        _pendingOtpUser.value = null
    }

    fun quickLoginAs(user: UserAccountEntity) {
        viewModelScope.launch {
            _currentUser.value = user
            _toastMessage.value = "Signed in as ${user.fullName} (${UserRole.fromString(user.role).displayName})"
        }
    }

    fun registerAccount(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        houseId: Long?
    ) {
        viewModelScope.launch {
            repo.registerUser(fullName, email, phone, password, role, houseId)
                .onSuccess { user ->
                    _currentUser.value = user
                    _toastMessage.value = "Account created for ${user.fullName} (${role.displayName})"
                }
                .onFailure {
                    _toastMessage.value = it.message ?: "Registration failed"
                }
        }
    }

    fun changeOwnPassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repo.changeOwnPassword(user, currentPassword, newPassword)
                .onSuccess { updated ->
                    _currentUser.value = updated
                    _toastMessage.value = "Your password has been updated"
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.value = it.message ?: "Could not update password"
                }
        }
    }

    fun adminResetPassword(targetUser: UserAccountEntity, newPassword: String, onSuccess: () -> Unit) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageSettings && actor.role != UserRole.SUPER_ADMIN.name) {
            _toastMessage.value = "Permission denied: Settings access required"
            return
        }
        viewModelScope.launch {
            repo.adminResetUserPassword(actor, targetUser, newPassword)
                .onSuccess { updated ->
                    if (updated.id == actor.id) {
                        _currentUser.value = updated
                    }
                    _toastMessage.value = "Password updated for ${updated.fullName} (${UserRole.fromString(updated.role).shortLabel})"
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.value = it.message ?: "Could not update password"
                }
        }
    }

    fun adminRegisterUser(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        houseId: Long?,
        onSuccess: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageSettings && actor.role != UserRole.SUPER_ADMIN.name) {
            _toastMessage.value = "Permission denied: Settings access required"
            return
        }
        viewModelScope.launch {
            repo.registerUser(fullName, email, phone, password, role, houseId)
                .onSuccess { created ->
                    _toastMessage.value = "Registered ${created.fullName} as ${role.displayName}"
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.value = it.message ?: "Could not register account"
                }
        }
    }

    fun adminUpdateUserRole(targetUser: UserAccountEntity, newRole: UserRole, houseId: Long?, isActive: Boolean) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageSettings && actor.role != UserRole.SUPER_ADMIN.name) {
            _toastMessage.value = "Permission denied"
            return
        }
        viewModelScope.launch {
            val updated = repo.adminSaveUserRole(actor, targetUser, newRole, houseId, isActive)
            if (updated.id == actor.id) {
                _currentUser.value = if (isActive) updated else null
            }
            _toastMessage.value = "Updated ${updated.fullName} to ${newRole.displayName}"
        }
    }

    fun startFreshSetup(societyName: String, clearOperationalData: Boolean) {
        viewModelScope.launch {
            repo.startFreshSocietySetup(societyName, clearOperationalData)
            _currentUser.value = null
            clearOtpSession()
            _toastMessage.value = "Demo accounts cleared. Register your Super Admin & roles below."
        }
    }

    fun logout() {
        _currentUser.value = null
        clearOtpSession()
    }

    fun toggleWhatsappOptIn(optIn: Boolean) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _currentUser.value = repo.toggleWhatsappOptIn(user, optIn)
            _toastMessage.value = if (optIn) "WhatsApp updates enabled" else "WhatsApp updates opted out"
        }
    }

    fun updateRolePermission(updated: RolePermissionEntity) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageSettings && actor.role != UserRole.SUPER_ADMIN.name) {
            _toastMessage.value = "Permission denied: Settings access required"
            return
        }
        viewModelScope.launch {
            repo.updateRolePermission(actor, updated)
            _toastMessage.value = "Updated permissions for ${UserRole.fromString(updated.roleName).displayName}"
        }
    }

    fun saveSocietyProfile(profile: SocietyProfileEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.saveSocietyProfile(actor, profile)
            _toastMessage.value = "Society settings saved"
        }
    }

    fun saveHouse(house: HouseEntity) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageHouses) {
            _toastMessage.value = "Permission denied: House management disabled for your role"
            return
        }
        viewModelScope.launch {
            repo.addOrUpdateHouse(actor, house)
            _toastMessage.value = "${house.flatNumber} saved"
        }
    }

    fun archiveHouse(house: HouseEntity, reason: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageHouses) {
            _toastMessage.value = "Permission denied: House management disabled for your role"
            return
        }
        viewModelScope.launch {
            repo.archiveHouse(actor, house, reason)
            _toastMessage.value = "${house.flatNumber} archived (history preserved)"
        }
    }

    fun restoreHouse(house: HouseEntity) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageHouses) {
            _toastMessage.value = "Permission denied"
            return
        }
        viewModelScope.launch {
            repo.restoreHouse(actor, house)
            _toastMessage.value = "${house.flatNumber} restored"
        }
    }

    fun assignOrUpdateTenant(
        house: HouseEntity,
        tenantName: String,
        tenantPhone: String,
        tenantEmail: String,
        familyCount: Int,
        emergencyContact: String,
        leaseStart: String,
        leaseEnd: String,
        notes: String
    ) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageOccupancy) {
            _toastMessage.value = "Permission denied: Occupancy management disabled for your role"
            return
        }
        viewModelScope.launch {
            repo.assignOrUpdateTenant(
                actor, house, tenantName, tenantPhone, tenantEmail,
                familyCount, emergencyContact, leaseStart, leaseEnd, notes
            )
            _toastMessage.value = "Tenant updated for ${house.flatNumber}"
        }
    }

    fun moveOutTenant(house: HouseEntity, tenantRecord: OccupancyHistoryEntity, notes: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageOccupancy) {
            _toastMessage.value = "Permission denied: Occupancy management disabled for your role"
            return
        }
        viewModelScope.launch {
            repo.moveOutTenant(actor, house, tenantRecord, notes)
            _toastMessage.value = "Tenant moved out; owner remains linked"
        }
    }

    fun saveMaintenanceHead(head: MaintenanceHeadEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.saveMaintenanceHead(actor, head)
            _toastMessage.value = "Saved billing head ${head.title}"
        }
    }

    fun generateBills(period: String, dueDate: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageBilling) {
            _toastMessage.value = "Permission denied: Billing access required"
            return
        }
        viewModelScope.launch {
            val count = repo.generateBillsForPeriod(actor, period, dueDate)
            _toastMessage.value = if (count > 0) "Generated $count bills for $period" else "All active units already billed for $period"
        }
    }

    fun recordBillPayment(bill: MaintenanceBillEntity, amount: Double, mode: String, penalty: Double = 0.0) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageBilling) {
            _toastMessage.value = "Permission denied: Billing access required"
            return
        }
        viewModelScope.launch {
            repo.recordBillPayment(actor, bill, amount, mode, penalty)
            _toastMessage.value = "Recorded payment of ₹${amount.toInt()} for ${bill.flatLabel}"
        }
    }

    fun addFinanceEntry(
        type: FinanceType,
        category: String,
        title: String,
        amount: Double,
        partyName: String,
        budgetCap: Double,
        notes: String
    ) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageFinance) {
            _toastMessage.value = "Permission denied: Finance access required"
            return
        }
        val autoApprove = currentPermissions.value.canApproveExpenses
        viewModelScope.launch {
            repo.addFinanceTransaction(actor, type, category, title, amount, partyName, budgetCap, notes, autoApprove)
            _toastMessage.value = "${type.label} entry recorded"
        }
    }

    fun decideExpenseApproval(tx: FinanceTransactionEntity, approve: Boolean) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canApproveExpenses) {
            _toastMessage.value = "Permission denied: Expense approval permission required"
            return
        }
        viewModelScope.launch {
            repo.decideExpenseApproval(actor, tx, approve)
            _toastMessage.value = if (approve) "Voucher ${tx.voucherNumber} approved" else "Voucher ${tx.voucherNumber} rejected"
        }
    }

    fun saveWorker(worker: WorkerEntity) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageFinance && !currentPermissions.value.canManageSettings) {
            _toastMessage.value = "Permission denied"
            return
        }
        viewModelScope.launch {
            repo.saveWorker(actor, worker)
            _toastMessage.value = "Saved staff member ${worker.fullName}"
        }
    }

    fun archiveWorker(worker: WorkerEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.archiveWorker(actor, worker)
            _toastMessage.value = "Archived ${worker.fullName}; salary records preserved"
        }
    }

    fun paySalary(worker: WorkerEntity, payMonth: String, advance: Double, deduction: Double, notes: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageFinance) {
            _toastMessage.value = "Permission denied: Finance access required"
            return
        }
        viewModelScope.launch {
            repo.payWorkerSalary(actor, worker, payMonth, advance, deduction, notes)
            _toastMessage.value = "Salary paid & linked to Society Finance"
        }
    }

    fun raiseComplaint(
        houseId: Long?,
        flatLabel: String,
        category: String,
        priority: ComplaintPriority,
        title: String,
        description: String,
        photoUri: String
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.raiseComplaint(actor, houseId, flatLabel, category, priority, title, description, photoUri)
            _toastMessage.value = "Complaint ticket submitted"
        }
    }

    fun updateComplaintStatus(
        complaint: ComplaintEntity,
        newStatus: ComplaintStatus,
        assignedTo: String,
        remarks: String,
        escalate: Boolean
    ) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canResolveComplaints) {
            _toastMessage.value = "Permission denied: Your role is not configured to resolve complaints"
            return
        }
        viewModelScope.launch {
            repo.updateComplaintStatus(actor, complaint, newStatus, assignedTo, remarks, escalate)
            _toastMessage.value = "${complaint.ticketNumber} updated to ${newStatus.label}"
        }
    }

    fun submitComplaintFeedback(complaint: ComplaintEntity, rating: Int, feedback: String, reopen: Boolean) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.submitComplaintFeedback(actor, complaint, rating, feedback, reopen)
            _toastMessage.value = if (reopen) "Ticket reopened" else "Thank you for your feedback"
        }
    }

    fun saveAmenity(amenity: AmenityEntity) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.saveAmenity(actor, amenity)
            _toastMessage.value = "Saved amenity ${amenity.name}"
        }
    }

    fun submitBooking(
        amenity: AmenityEntity,
        houseId: Long?,
        flatLabel: String,
        date: String,
        startHour: Int,
        endHour: Int,
        purpose: String,
        guestCount: Int,
        attachmentNote: String,
        onSuccess: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.submitBooking(actor, amenity, houseId, flatLabel, date, startHour, endHour, purpose, guestCount, attachmentNote)
                .onSuccess {
                    _toastMessage.value = "Booking ${it.bookingCode} submitted for approval"
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.value = it.message ?: "Booking conflict detected"
                }
        }
    }

    fun decideBooking(booking: BookingEntity, approve: Boolean, remarks: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canApproveBookings) {
            _toastMessage.value = "Permission denied: Your role is not configured to approve bookings"
            return
        }
        viewModelScope.launch {
            repo.decideBooking(actor, booking, approve, remarks)
            _toastMessage.value = if (approve) "Booking ${booking.bookingCode} approved" else "Booking ${booking.bookingCode} rejected"
        }
    }

    fun logMessage(
        targetType: MessageTargetType,
        targetLabel: String,
        recipientPhone: String,
        channel: String,
        templateUsed: String,
        body: String
    ) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canSendMessages) {
            _toastMessage.value = "Permission denied: Messaging permission required"
            return
        }
        viewModelScope.launch {
            repo.logMessage(actor, targetType, targetLabel, recipientPhone, channel, templateUsed, body)
            _toastMessage.value = "Message logged ($channel)"
        }
    }

    fun publishNotice(title: String, category: String, body: String, isPinned: Boolean) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canSendMessages && !currentPermissions.value.canManageSettings) {
            _toastMessage.value = "Permission denied"
            return
        }
        viewModelScope.launch {
            repo.publishNotice(actor, title, category, body, isPinned)
            _toastMessage.value = "Published $category"
        }
    }

    suspend fun exportBackupJson(): String? {
        val actor = _currentUser.value ?: return null
        return repo.exportBackupJson(actor)
    }

    fun restoreBackupJson(json: String) {
        val actor = _currentUser.value ?: return
        if (!currentPermissions.value.canManageSettings) {
            _toastMessage.value = "Permission denied: Settings access required"
            return
        }
        viewModelScope.launch {
            repo.restoreBackupJson(actor, json)
                .onSuccess { count -> _toastMessage.value = "Restored $count records from SQLite JSON backup" }
                .onFailure { _toastMessage.value = "Restore failed: ${it.message}" }
        }
    }
}
