package com.example.data.model

enum class UserRole(val displayName: String, val shortLabel: String, val isCommitteeOrAdmin: Boolean) {
    SUPER_ADMIN("Super Admin", "Admin", true),
    CHAIRMAN("Society Chairman", "Chairman", true),
    SECRETARY("Secretary", "Secretary", true),
    COMMITTEE_MEMBER("Committee Member", "Committee", true),
    ACCOUNTANT("Accountant", "Accountant", true),
    HOUSE_OWNER("House Owner", "Owner", false),
    TENANT("Tenant", "Tenant", false),
    WORKER("Worker / Staff", "Staff", false);

    companion object {
        fun fromString(value: String): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HOUSE_OWNER
    }
}

enum class HouseStatus(val label: String) {
    OCCUPIED("Occupied"),
    VACANT("Vacant"),
    RENTED("Rented"),
    UNDER_MAINTENANCE("Under Maintenance");

    companion object {
        fun fromString(value: String): HouseStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OCCUPIED
    }
}

enum class PaymentResponsibility(val label: String) {
    OWNER("Owner"),
    TENANT("Tenant");

    companion object {
        fun fromString(value: String): PaymentResponsibility =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OWNER
    }
}

enum class BillStatus(val label: String) {
    PENDING("Pending"),
    PARTIAL("Partial"),
    PAID("Paid"),
    OVERDUE("Overdue");

    companion object {
        fun fromString(value: String): BillStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class FinanceType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense");

    companion object {
        fun fromString(value: String): FinanceType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EXPENSE
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromString(value: String): ApprovalStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class ComplaintStatus(val label: String) {
    OPEN("Open"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REOPENED("Reopened"),
    CLOSED("Closed");

    companion object {
        fun fromString(value: String): ComplaintStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OPEN
    }
}

enum class ComplaintPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun fromString(value: String): ComplaintPriority =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class BookingStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(value: String): BookingStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class MessageTargetType(val label: String) {
    INDIVIDUAL("Individual Unit"),
    BLOCK("Selected Block"),
    ALL("All Residents");

    companion object {
        fun fromString(value: String): MessageTargetType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ALL
    }
}
