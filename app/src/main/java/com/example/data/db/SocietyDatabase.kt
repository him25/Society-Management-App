package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SocietyProfileEntity::class,
        UserAccountEntity::class,
        RolePermissionEntity::class,
        HouseEntity::class,
        OccupancyHistoryEntity::class,
        MaintenanceHeadEntity::class,
        MaintenanceBillEntity::class,
        FinanceTransactionEntity::class,
        WorkerEntity::class,
        SalaryPaymentEntity::class,
        ComplaintEntity::class,
        AmenityEntity::class,
        BookingEntity::class,
        MessageLogEntity::class,
        NoticeEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SocietyDatabase : RoomDatabase() {
    abstract fun societyProfileDao(): SocietyProfileDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun rolePermissionDao(): RolePermissionDao
    abstract fun houseDao(): HouseDao
    abstract fun occupancyHistoryDao(): OccupancyHistoryDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun financeDao(): FinanceDao
    abstract fun complaintDao(): ComplaintDao
    abstract fun bookingDao(): BookingDao
    abstract fun communicationDao(): CommunicationDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: SocietyDatabase? = null

        fun getInstance(context: Context): SocietyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SocietyDatabase::class.java,
                    "civicnest_society.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
