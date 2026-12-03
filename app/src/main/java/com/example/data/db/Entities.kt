package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "society_profile")
data class SocietyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val registrationNo: String,
    val address: String,
    val city: String,
    val financialYear: String,
    val contactPhone: String,
    val whatsappGroupName: String,
    val defaultPaymentResponsibility: String,
    val monthlyDueDay: Int,
    val latePenaltyAmount: Double,
    val smsAlertsEnabled: Boolean,
    val whatsappAlertsEnabled: Boolean
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val salt: String,
    val role: String,
    val houseId: Long? = null,
    val whatsappOptIn: Boolean = true,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "role_permissions")
data class RolePermissionEntity(
    @PrimaryKey val roleName: String,
    val canManageHouses: Boolean,
    val canManageOccupancy: Boolean,
    val canManageBilling: Boolean,
    val canManageFinance: Boolean,
    val canApproveExpenses: Boolean,
    val canResolveComplaints: Boolean,
    val canSendMessages: Boolean,
    val canApproveBookings: Boolean,
    val canViewReports: Boolean,
    val canManageSettings: Boolean
)

@Entity(tableName = "houses")
data class HouseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val blockName: String,
    val floorNumber: Int,
    val flatNumber: String,
    val areaSqFt: Int,
    val status: String,
    val ownerName: String,
    val ownerPhone: String,
    val ownerEmail: String,
    val parkingSlot: String,
    val vehicleNumbers: String,
    val paymentResponsibility: String,
    val documentSummary: String,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val archiveReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "occupancy_history")
data class OccupancyHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val houseId: Long,
    val residentType: String, // OWNER or TENANT
    val fullName: String,
    val phone: String,
    val email: String,
    val familyCount: Int,
    val emergencyContact: String,
    val leaseStartDate: String,
    val leaseEndDate: String,
    val moveInDate: String,
    val moveOutDate: String = "",
    val isActive: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "maintenance_heads")
data class MaintenanceHeadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val defaultAmount: Double,
    val frequency: String, // MONTHLY or QUARTERLY
    val isActive: Boolean = true
)

@Entity(tableName = "maintenance_bills")
data class MaintenanceBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val houseId: Long,
    val flatLabel: String,
    val billingPeriod: String,
    val dueDate: String,
    val responsibleRole: String,
    val responsibleName: String,
    val responsiblePhone: String,
    val baseAmount: Double,
    val penaltyAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String,
    val paymentMode: String = "",
    val receiptNumber: String = "",
    val paidAt: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_transactions")
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // INCOME or EXPENSE
    val category: String,
    val title: String,
    val amount: Double,
    val voucherNumber: String,
    val partyName: String,
    val transactionDate: String,
    val approvalStatus: String,
    val approvedBy: String = "",
    val budgetMonthlyCap: Double = 0.0,
    val linkedWorkerId: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val staffRole: String,
    val phone: String,
    val joiningDate: String,
    val monthlySalary: Double,
    val attendanceDays: Int = 26,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salary_payments")
data class SalaryPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val workerName: String,
    val payMonth: String,
    val baseSalary: Double,
    val advanceAmount: Double = 0.0,
    val deductionAmount: Double = 0.0,
    val netPaid: Double,
    val paidDate: String,
    val linkedTransactionId: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketNumber: String,
    val houseId: Long?,
    val flatLabel: String,
    val raisedByUserId: Long,
    val raisedByName: String,
    val category: String,
    val priority: String,
    val title: String,
    val description: String,
    val photoUri: String = "",
    val status: String,
    val assignedTo: String = "",
    val resolutionRemarks: String = "",
    val closureNote: String = "",
    val rating: Int = 0,
    val feedback: String = "",
    val isEscalated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "amenities")
data class AmenityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val capacity: Int,
    val feePerSlot: Double,
    val securityDeposit: Double,
    val rules: String,
    val isActive: Boolean = true
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingCode: String,
    val amenityId: Long,
    val amenityName: String,
    val houseId: Long?,
    val flatLabel: String,
    val requesterUserId: Long,
    val requesterName: String,
    val bookingDate: String, // YYYY-MM-DD
    val startHour: Int,
    val endHour: Int,
    val purpose: String,
    val guestCount: Int,
    val attachmentNote: String = "",
    val feeAmount: Double,
    val depositAmount: Double,
    val status: String,
    val decisionBy: String = "",
    val decisionRemarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "message_logs")
data class MessageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val senderRole: String,
    val targetType: String,
    val targetLabel: String,
    val recipientPhone: String = "",
    val channel: String,
    val templateUsed: String,
    val messageBody: String,
    val sentAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // NOTICE, CIRCULAR, BYLAW, MINUTES
    val body: String,
    val publishedBy: String,
    val publishedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorName: String,
    val actorRole: String,
    val action: String,
    val module: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)
