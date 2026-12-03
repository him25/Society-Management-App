package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.*
import com.example.data.model.*
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SocietyRepository(private val db: SocietyDatabase) {

    val societyProfile: Flow<SocietyProfileEntity?> = db.societyProfileDao().observeProfile()
    val users: Flow<List<UserAccountEntity>> = db.userAccountDao().observeActiveUsers()
    val rolePermissions: Flow<List<RolePermissionEntity>> = db.rolePermissionDao().observeAll()
    val houses: Flow<List<HouseEntity>> = db.houseDao().observeAllHouses()
    val occupancyHistory: Flow<List<OccupancyHistoryEntity>> = db.occupancyHistoryDao().observeAll()
    val maintenanceHeads: Flow<List<MaintenanceHeadEntity>> = db.maintenanceDao().observeHeads()
    val maintenanceBills: Flow<List<MaintenanceBillEntity>> = db.maintenanceDao().observeBills()
    val financeTransactions: Flow<List<FinanceTransactionEntity>> = db.financeDao().observeTransactions()
    val workers: Flow<List<WorkerEntity>> = db.financeDao().observeWorkers()
    val salaryPayments: Flow<List<SalaryPaymentEntity>> = db.financeDao().observeSalaries()
    val complaints: Flow<List<ComplaintEntity>> = db.complaintDao().observeComplaints()
    val amenities: Flow<List<AmenityEntity>> = db.bookingDao().observeAmenities()
    val bookings: Flow<List<BookingEntity>> = db.bookingDao().observeBookings()
    val messageLogs: Flow<List<MessageLogEntity>> = db.communicationDao().observeMessages()
    val notices: Flow<List<NoticeEntity>> = db.communicationDao().observeNotices()
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeLogs()

    suspend fun ensureInitialized() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    suspend fun authenticateEmailPassword(email: String, password: String): Result<UserAccountEntity> {
        val user = db.userAccountDao().findByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("No active account found for this email."))
        val valid = PasswordHasher.verifyPassword(password, user.salt, user.passwordHash)
        return if (valid) {
            logAudit(user.fullName, user.role, "LOGIN_EMAIL", "Auth", "Signed in via email/password")
            Result.success(user)
        } else {
            Result.failure(IllegalArgumentException("Incorrect password."))
        }
    }

    suspend fun findUserByPhone(phone: String): UserAccountEntity? {
        val digits = phone.filter { it.isDigit() }
        val all = db.userAccountDao().getAllOnce()
        return all.firstOrNull { it.isActive && it.phone.filter { ch -> ch.isDigit() }.endsWith(digits.takeLast(10)) && digits.length >= 8 }
    }

    suspend fun recordOtpLogin(user: UserAccountEntity) {
        logAudit(user.fullName, user.role, "LOGIN_OTP", "Auth", "Signed in via Mobile OTP")
    }

    suspend fun registerUser(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        houseId: Long?
    ): Result<UserAccountEntity> {
        if (db.userAccountDao().findByEmail(email.trim()) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val newUser = UserAccountEntity(
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = hash,
            salt = salt,
            role = role.name,
            houseId = houseId,
            whatsappOptIn = true,
            isActive = true
        )
        val id = db.userAccountDao().insert(newUser)
        val saved = newUser.copy(id = id)
        logAudit(saved.fullName, saved.role, "REGISTER_ACCOUNT", "Auth", "Created account for ${saved.email} (${role.displayName})")
        return Result.success(saved)
    }

    suspend fun changeOwnPassword(
        user: UserAccountEntity,
        currentPassword: String,
        newPassword: String
    ): Result<UserAccountEntity> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        if (!PasswordHasher.verifyPassword(currentPassword, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val updated = user.copy(passwordHash = newHash, salt = newSalt)
        db.userAccountDao().update(updated)
        logAudit(user.fullName, user.role, "CHANGE_OWN_PASSWORD", "Auth", "Updated own password")
        return Result.success(updated)
    }

    suspend fun adminResetUserPassword(
        actor: UserAccountEntity,
        targetUser: UserAccountEntity,
        newPassword: String
    ): Result<UserAccountEntity> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val updated = targetUser.copy(passwordHash = newHash, salt = newSalt)
        db.userAccountDao().update(updated)
        logAudit(
            actor.fullName,
            actor.role,
            "ADMIN_RESET_PASSWORD",
            "Auth",
            "Changed password for ${targetUser.fullName} (${UserRole.fromString(targetUser.role).displayName})"
        )
        return Result.success(updated)
    }

    suspend fun adminSaveUserRole(
        actor: UserAccountEntity,
        targetUser: UserAccountEntity,
        newRole: UserRole,
        houseId: Long?,
        isActive: Boolean
    ): UserAccountEntity {
        val updated = targetUser.copy(role = newRole.name, houseId = houseId, isActive = isActive)
        db.userAccountDao().update(updated)
        logAudit(
            actor.fullName,
            actor.role,
            "UPDATE_USER_ROLE",
            "Auth",
            "Updated ${targetUser.fullName} -> ${newRole.displayName} (active=$isActive)"
        )
        return updated
    }

    suspend fun startFreshSocietySetup(societyName: String, clearOperationalData: Boolean) {
        db.withTransaction {
            val existingProfile = db.societyProfileDao().getProfileOnce()
            db.societyProfileDao().upsert(
                (existingProfile ?: SocietyProfileEntity(
                    id = 1,
                    name = societyName.ifBlank { "My Residential Society" },
                    registrationNo = "",
                    address = "",
                    city = "",
                    financialYear = "2026-27",
                    contactPhone = "",
                    whatsappGroupName = "Society Official Group",
                    defaultPaymentResponsibility = "OWNER",
                    monthlyDueDay = 10,
                    latePenaltyAmount = 250.0,
                    smsAlertsEnabled = true,
                    whatsappAlertsEnabled = true
                )).copy(name = societyName.ifBlank { "My Residential Society" })
            )
            db.userAccountDao().clearAll()
            if (clearOperationalData) {
                db.houseDao().clearAll()
                db.occupancyHistoryDao().clearAll()
                db.maintenanceDao().clearBills()
                db.financeDao().clearTransactions()
                db.financeDao().clearWorkers()
                db.financeDao().clearSalaries()
                db.complaintDao().clearAll()
                db.bookingDao().clearBookings()
                db.communicationDao().clearMessages()
                db.communicationDao().clearNotices()
            }
            db.auditLogDao().clearAll()
        }
        logAudit("System", "SUPER_ADMIN", "FRESH_SOCIETY_SETUP", "Settings", "Started fresh society setup: $societyName")
    }

    suspend fun toggleWhatsappOptIn(user: UserAccountEntity, optIn: Boolean): UserAccountEntity {
        val updated = user.copy(whatsappOptIn = optIn)
        db.userAccountDao().update(updated)
        logAudit(user.fullName, user.role, "PRIVACY_OPT_IN", "Communication", "WhatsApp opt-in set to $optIn")
        return updated
    }

    suspend fun updateRolePermission(actor: UserAccountEntity, updated: RolePermissionEntity) {
        db.rolePermissionDao().upsert(updated)
        logAudit(
            actor.fullName,
            actor.role,
            "UPDATE_ROLE_PERMISSIONS",
            "Governance",
            "Updated permission matrix for ${updated.roleName}"
        )
    }

    suspend fun saveSocietyProfile(actor: UserAccountEntity, profile: SocietyProfileEntity) {
        db.societyProfileDao().upsert(profile)
        logAudit(actor.fullName, actor.role, "UPDATE_SOCIETY_PROFILE", "Settings", "Updated society settings: ${profile.name}")
    }

    suspend fun addOrUpdateHouse(actor: UserAccountEntity, house: HouseEntity) {
        val isNew = house.id == 0L
        db.houseDao().insert(house)
        logAudit(
            actor.fullName,
            actor.role,
            if (isNew) "ADD_HOUSE" else "UPDATE_HOUSE",
            "Houses",
            "${if (isNew) "Added" else "Updated"} ${house.flatNumber} (${house.blockName})"
        )
    }

    /**
     * Soft-archives a house instead of deleting it so financial, complaint, and occupancy history remain intact.
     */
    suspend fun archiveHouse(actor: UserAccountEntity, house: HouseEntity, reason: String) {
        val archived = house.copy(
            isArchived = true,
            archivedAt = System.currentTimeMillis(),
            archiveReason = reason.ifBlank { "Archived by ${actor.fullName}" }
        )
        db.houseDao().update(archived)
        logAudit(
            actor.fullName,
            actor.role,
            "ARCHIVE_HOUSE",
            "Houses",
            "Soft-archived ${house.flatNumber} (financial & complaint history preserved). Reason: ${archived.archiveReason}"
        )
    }

    suspend fun restoreHouse(actor: UserAccountEntity, house: HouseEntity) {
        db.houseDao().update(house.copy(isArchived = false, archivedAt = null, archiveReason = ""))
        logAudit(actor.fullName, actor.role, "RESTORE_HOUSE", "Houses", "Restored ${house.flatNumber} from archive")
    }

    suspend fun assignOrUpdateTenant(
        actor: UserAccountEntity,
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
        db.withTransaction {
            val existing = db.occupancyHistoryDao().getActiveTenantForHouse(house.id)
            if (existing != null) {
                db.occupancyHistoryDao().update(
                    existing.copy(
                        fullName = tenantName,
                        phone = tenantPhone,
                        email = tenantEmail,
                        familyCount = familyCount,
                        emergencyContact = emergencyContact,
                        leaseStartDate = leaseStart,
                        leaseEndDate = leaseEnd,
                        notes = notes
                    )
                )
            } else {
                db.occupancyHistoryDao().insert(
                    OccupancyHistoryEntity(
                        houseId = house.id,
                        residentType = "TENANT",
                        fullName = tenantName,
                        phone = tenantPhone,
                        email = tenantEmail,
                        familyCount = familyCount,
                        emergencyContact = emergencyContact,
                        leaseStartDate = leaseStart,
                        leaseEndDate = leaseEnd,
                        moveInDate = todayString(),
                        isActive = true,
                        notes = notes
                    )
                )
            }
            if (house.status != HouseStatus.RENTED.name) {
                db.houseDao().update(house.copy(status = HouseStatus.RENTED.name))
            }
        }
        logAudit(
            actor.fullName,
            actor.role,
            "ASSIGN_TENANT",
            "Occupancy",
            "Assigned/updated tenant $tenantName for ${house.flatNumber} (owner ${house.ownerName} remains linked)"
        )
    }

    /**
     * Moves out / archives tenant while keeping owner linked and preserving full occupancy history.
     */
    suspend fun moveOutTenant(actor: UserAccountEntity, house: HouseEntity, tenantRecord: OccupancyHistoryEntity, moveOutNotes: String) {
        db.withTransaction {
            db.occupancyHistoryDao().update(
                tenantRecord.copy(
                    isActive = false,
                    moveOutDate = todayString(),
                    notes = listOf(tenantRecord.notes, moveOutNotes).filter { it.isNotBlank() }.joinToString(" | ")
                )
            )
            db.houseDao().update(house.copy(status = HouseStatus.VACANT.name))
        }
        logAudit(
            actor.fullName,
            actor.role,
            "MOVEOUT_TENANT",
            "Occupancy",
            "Tenant ${tenantRecord.fullName} moved out from ${house.flatNumber}; owner ${house.ownerName} remains linked and history preserved"
        )
    }

    suspend fun saveMaintenanceHead(actor: UserAccountEntity, head: MaintenanceHeadEntity) {
        db.maintenanceDao().insertHead(head)
        logAudit(actor.fullName, actor.role, "SAVE_MAINTENANCE_HEAD", "Billing", "Saved maintenance head ${head.title}")
    }

    suspend fun generateBillsForPeriod(actor: UserAccountEntity, billingPeriod: String, dueDate: String): Int {
        val activeHouses = db.houseDao().getAllOnce().filter { !it.isArchived }
        val activeHeads = db.maintenanceDao().getHeadsOnce().filter { it.isActive }
        val baseTotal = activeHeads.sumOf { it.defaultAmount }.coerceAtLeast(1000.0)
        var generated = 0

        db.withTransaction {
            for (house in activeHouses) {
                if (db.maintenanceDao().countBillForHousePeriod(house.id, billingPeriod) > 0) continue
                val activeTenant = db.occupancyHistoryDao().getActiveTenantForHouse(house.id)
                val useTenant = house.paymentResponsibility == PaymentResponsibility.TENANT.name && activeTenant != null
                val respRole = if (useTenant) "TENANT" else "OWNER"
                val respName = if (useTenant) activeTenant.fullName else house.ownerName
                val respPhone = if (useTenant) activeTenant.phone else house.ownerPhone
                val billCode = "INV-${billingPeriod.replace(" ", "").uppercase()}-${house.flatNumber}"

                db.maintenanceDao().insertBill(
                    MaintenanceBillEntity(
                        billNumber = billCode,
                        houseId = house.id,
                        flatLabel = house.flatNumber,
                        billingPeriod = billingPeriod,
                        dueDate = dueDate,
                        responsibleRole = respRole,
                        responsibleName = respName,
                        responsiblePhone = respPhone,
                        baseAmount = baseTotal,
                        status = BillStatus.PENDING.name
                    )
                )
                generated++
            }
        }
        logAudit(
            actor.fullName,
            actor.role,
            "GENERATE_BILLS",
            "Billing",
            "Generated $generated maintenance bills for $billingPeriod (base ₹${baseTotal.toInt()})"
        )
        return generated
    }

    suspend fun recordBillPayment(
        actor: UserAccountEntity,
        bill: MaintenanceBillEntity,
        amountPaid: Double,
        paymentMode: String,
        applyPenalty: Double = 0.0
    ) {
        val newPenalty = bill.penaltyAmount + applyPenalty
        val totalDue = bill.baseAmount + newPenalty
        val newPaid = (bill.paidAmount + amountPaid).coerceAtMost(totalDue)
        val newStatus = when {
            newPaid >= totalDue -> BillStatus.PAID.name
            newPaid > 0.0 -> BillStatus.PARTIAL.name
            else -> bill.status
        }
        val receipt = bill.receiptNumber.ifBlank { "RCPT-${(System.currentTimeMillis() % 90000) + 10000}" }

        db.withTransaction {
            db.maintenanceDao().updateBill(
                bill.copy(
                    penaltyAmount = newPenalty,
                    paidAmount = newPaid,
                    status = newStatus,
                    paymentMode = paymentMode,
                    receiptNumber = receipt,
                    paidAt = System.currentTimeMillis()
                )
            )
            if (amountPaid > 0) {
                db.financeDao().insertTransaction(
                    FinanceTransactionEntity(
                        type = FinanceType.INCOME.name,
                        category = "Maintenance Collection",
                        title = "Bill ${bill.billNumber} (${bill.flatLabel})",
                        amount = amountPaid,
                        voucherNumber = receipt,
                        partyName = bill.responsibleName,
                        transactionDate = todayString(),
                        approvalStatus = ApprovalStatus.APPROVED.name,
                        approvedBy = actor.fullName,
                        budgetMonthlyCap = 85000.0,
                        notes = "Paid via $paymentMode"
                    )
                )
            }
        }
        logAudit(
            actor.fullName,
            actor.role,
            "RECORD_BILL_PAYMENT",
            "Billing",
            "Recorded ₹${amountPaid.toInt()} for ${bill.billNumber} ($newStatus, $receipt)"
        )
    }

    suspend fun addFinanceTransaction(
        actor: UserAccountEntity,
        type: FinanceType,
        category: String,
        title: String,
        amount: Double,
        partyName: String,
        budgetMonthlyCap: Double,
        notes: String,
        autoApprove: Boolean
    ) {
        val prefix = if (type == FinanceType.INCOME) "INC" else "VCH"
        val voucher = "$prefix-${(System.currentTimeMillis() % 90000) + 10000}"
        val status = if (type == FinanceType.INCOME || autoApprove) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
        db.financeDao().insertTransaction(
            FinanceTransactionEntity(
                type = type.name,
                category = category,
                title = title,
                amount = amount,
                voucherNumber = voucher,
                partyName = partyName,
                transactionDate = todayString(),
                approvalStatus = status,
                approvedBy = if (status == ApprovalStatus.APPROVED.name) actor.fullName else "",
                budgetMonthlyCap = budgetMonthlyCap,
                notes = notes
            )
        )
        logAudit(
            actor.fullName,
            actor.role,
            "ADD_FINANCE_ENTRY",
            "Finance",
            "Added ${type.label}: $title (₹${amount.toInt()}, $status)"
        )
    }

    suspend fun decideExpenseApproval(actor: UserAccountEntity, tx: FinanceTransactionEntity, approve: Boolean) {
        val newStatus = if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
        db.financeDao().updateTransaction(
            tx.copy(
                approvalStatus = newStatus,
                approvedBy = actor.fullName
            )
        )
        logAudit(
            actor.fullName,
            actor.role,
            if (approve) "APPROVE_EXPENSE" else "REJECT_EXPENSE",
            "Finance",
            "${if (approve) "Approved" else "Rejected"} ${tx.voucherNumber} (${tx.title})"
        )
    }

    suspend fun saveWorker(actor: UserAccountEntity, worker: WorkerEntity) {
        db.financeDao().insertWorker(worker)
        logAudit(actor.fullName, actor.role, "SAVE_WORKER", "Workers", "Saved staff record: ${worker.fullName} (${worker.staffRole})")
    }

    suspend fun archiveWorker(actor: UserAccountEntity, worker: WorkerEntity) {
        db.financeDao().updateWorker(worker.copy(isArchived = true))
        logAudit(actor.fullName, actor.role, "ARCHIVE_WORKER", "Workers", "Archived staff ${worker.fullName}; salary history preserved")
    }

    suspend fun payWorkerSalary(
        actor: UserAccountEntity,
        worker: WorkerEntity,
        payMonth: String,
        advance: Double,
        deduction: Double,
        notes: String
    ) {
        val net = (worker.monthlySalary - advance - deduction).coerceAtLeast(0.0)
        val voucher = "SAL-${(System.currentTimeMillis() % 90000) + 10000}"
        db.withTransaction {
            val txId = db.financeDao().insertTransaction(
                FinanceTransactionEntity(
                    type = FinanceType.EXPENSE.name,
                    category = "Staff Salary",
                    title = "$payMonth Salary - ${worker.fullName}",
                    amount = net,
                    voucherNumber = voucher,
                    partyName = worker.fullName,
                    transactionDate = todayString(),
                    approvalStatus = ApprovalStatus.APPROVED.name,
                    approvedBy = actor.fullName,
                    budgetMonthlyCap = 70000.0,
                    linkedWorkerId = worker.id,
                    notes = notes
                )
            )
            db.financeDao().insertSalary(
                SalaryPaymentEntity(
                    workerId = worker.id,
                    workerName = worker.fullName,
                    payMonth = payMonth,
                    baseSalary = worker.monthlySalary,
                    advanceAmount = advance,
                    deductionAmount = deduction,
                    netPaid = net,
                    paidDate = todayString(),
                    linkedTransactionId = txId,
                    notes = notes
                )
            )
        }
        logAudit(
            actor.fullName,
            actor.role,
            "PAY_SALARY",
            "Workers",
            "Paid ₹${net.toInt()} to ${worker.fullName} for $payMonth (linked to Finance $voucher)"
        )
    }

    suspend fun raiseComplaint(
        actor: UserAccountEntity,
        houseId: Long?,
        flatLabel: String,
        category: String,
        priority: ComplaintPriority,
        title: String,
        description: String,
        photoUri: String
    ) {
        val ticket = "CMP-${(System.currentTimeMillis() % 9000) + 1000}"
        db.complaintDao().insert(
            ComplaintEntity(
                ticketNumber = ticket,
                houseId = houseId,
                flatLabel = flatLabel,
                raisedByUserId = actor.id,
                raisedByName = actor.fullName,
                category = category,
                priority = priority.name,
                title = title,
                description = description,
                photoUri = photoUri,
                status = ComplaintStatus.OPEN.name
            )
        )
        logAudit(actor.fullName, actor.role, "RAISE_COMPLAINT", "Complaints", "Raised $ticket ($flatLabel): $title")
    }

    suspend fun updateComplaintStatus(
        actor: UserAccountEntity,
        complaint: ComplaintEntity,
        newStatus: ComplaintStatus,
        assignedTo: String,
        resolutionRemarks: String,
        escalate: Boolean
    ) {
        db.complaintDao().update(
            complaint.copy(
                status = newStatus.name,
                assignedTo = assignedTo,
                resolutionRemarks = resolutionRemarks,
                isEscalated = escalate,
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(
            actor.fullName,
            actor.role,
            "UPDATE_COMPLAINT",
            "Complaints",
            "${complaint.ticketNumber} -> ${newStatus.label} (Assigned: ${assignedTo.ifBlank { "Unassigned" }})"
        )
    }

    suspend fun submitComplaintFeedback(actor: UserAccountEntity, complaint: ComplaintEntity, rating: Int, feedback: String, reopen: Boolean) {
        val nextStatus = if (reopen) ComplaintStatus.REOPENED.name else ComplaintStatus.CLOSED.name
        db.complaintDao().update(
            complaint.copy(
                status = nextStatus,
                rating = rating,
                feedback = feedback,
                closureNote = if (reopen) "Reopened by resident" else "Closed after resident rating ($rating/5)",
                updatedAt = System.currentTimeMillis()
            )
        )
        logAudit(actor.fullName, actor.role, "COMPLAINT_FEEDBACK", "Complaints", "${complaint.ticketNumber} $nextStatus ($rating★)")
    }

    suspend fun saveAmenity(actor: UserAccountEntity, amenity: AmenityEntity) {
        db.bookingDao().insertAmenity(amenity)
        logAudit(actor.fullName, actor.role, "SAVE_AMENITY", "Bookings", "Saved amenity ${amenity.name}")
    }

    suspend fun submitBooking(
        actor: UserAccountEntity,
        amenity: AmenityEntity,
        houseId: Long?,
        flatLabel: String,
        date: String,
        startHour: Int,
        endHour: Int,
        purpose: String,
        guestCount: Int,
        attachmentNote: String
    ): Result<BookingEntity> {
        if (endHour <= startHour) {
            return Result.failure(IllegalArgumentException("End hour must be after start hour."))
        }
        val conflicts = db.bookingDao().findConflictingBookings(amenity.id, date, startHour, endHour)
        if (conflicts.isNotEmpty()) {
            val first = conflicts.first()
            return Result.failure(
                IllegalStateException(
                    "Slot conflict with ${first.bookingCode} (${first.startHour}:00–${first.endHour}:00, ${first.status})."
                )
            )
        }
        val code = "BKG-${(System.currentTimeMillis() % 9000) + 1000}"
        val booking = BookingEntity(
            bookingCode = code,
            amenityId = amenity.id,
            amenityName = amenity.name,
            houseId = houseId,
            flatLabel = flatLabel,
            requesterUserId = actor.id,
            requesterName = actor.fullName,
            bookingDate = date,
            startHour = startHour,
            endHour = endHour,
            purpose = purpose,
            guestCount = guestCount,
            attachmentNote = attachmentNote,
            feeAmount = amenity.feePerSlot,
            depositAmount = amenity.securityDeposit,
            status = BookingStatus.PENDING.name
        )
        val id = db.bookingDao().insertBooking(booking)
        logAudit(actor.fullName, actor.role, "REQUEST_BOOKING", "Bookings", "Requested ${amenity.name} on $date ($startHour:00-$endHour:00)")
        return Result.success(booking.copy(id = id))
    }

    suspend fun decideBooking(actor: UserAccountEntity, booking: BookingEntity, approve: Boolean, remarks: String) {
        val status = if (approve) BookingStatus.APPROVED.name else BookingStatus.REJECTED.name
        db.bookingDao().updateBooking(
            booking.copy(
                status = status,
                decisionBy = actor.fullName,
                decisionRemarks = remarks
            )
        )
        logAudit(
            actor.fullName,
            actor.role,
            if (approve) "APPROVE_BOOKING" else "REJECT_BOOKING",
            "Bookings",
            "${if (approve) "Approved" else "Rejected"} ${booking.bookingCode} (${booking.amenityName})"
        )
    }

    suspend fun logMessage(
        actor: UserAccountEntity,
        targetType: MessageTargetType,
        targetLabel: String,
        recipientPhone: String,
        channel: String,
        templateUsed: String,
        body: String
    ) {
        db.communicationDao().insertMessage(
            MessageLogEntity(
                senderName = actor.fullName,
                senderRole = actor.role,
                targetType = targetType.name,
                targetLabel = targetLabel,
                recipientPhone = recipientPhone,
                channel = channel,
                templateUsed = templateUsed,
                messageBody = body
            )
        )
        logAudit(actor.fullName, actor.role, "SEND_MESSAGE", "Communication", "Sent via $channel to $targetLabel")
    }

    suspend fun publishNotice(actor: UserAccountEntity, title: String, category: String, body: String, isPinned: Boolean) {
        db.communicationDao().insertNotice(
            NoticeEntity(
                title = title,
                category = category,
                body = body,
                publishedBy = "${actor.fullName} (${UserRole.fromString(actor.role).shortLabel})",
                isPinned = isPinned
            )
        )
        logAudit(actor.fullName, actor.role, "PUBLISH_NOTICE", "Notices", "Published $category: $title")
    }

    suspend fun exportBackupJson(actor: UserAccountEntity): String {
        val json = BackupManager.exportToJson(db)
        logAudit(actor.fullName, actor.role, "EXPORT_BACKUP", "Security", "Exported SQLite JSON backup")
        return json
    }

    suspend fun restoreBackupJson(actor: UserAccountEntity, json: String): Result<Int> {
        return try {
            val count = BackupManager.restoreFromJson(db, json)
            logAudit(actor.fullName, actor.role, "RESTORE_BACKUP", "Security", "Restored $count records from JSON backup")
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun logAudit(actorName: String, actorRole: String, action: String, module: String, details: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                actorName = actorName,
                actorRole = actorRole,
                action = action,
                module = module,
                details = details
            )
        )
    }

    private fun todayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
