package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SocietyProfileDao {
    @Query("SELECT * FROM society_profile WHERE id = 1")
    fun observeProfile(): Flow<SocietyProfileEntity?>

    @Query("SELECT * FROM society_profile WHERE id = 1")
    suspend fun getProfileOnce(): SocietyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: SocietyProfileEntity)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE isActive = 1 ORDER BY id ASC")
    fun observeActiveUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts ORDER BY id ASC")
    suspend fun getAllOnce(): List<UserAccountEntity>

    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) AND isActive = 1 LIMIT 1")
    suspend fun findByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE phone = :phone AND isActive = 1 LIMIT 1")
    suspend fun findByPhone(phone: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UserAccountEntity?

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: UserAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserAccountEntity>)

    @Update
    suspend fun update(user: UserAccountEntity)

    @Query("DELETE FROM user_accounts")
    suspend fun clearAll()
}

@Dao
interface RolePermissionDao {
    @Query("SELECT * FROM role_permissions")
    fun observeAll(): Flow<List<RolePermissionEntity>>

    @Query("SELECT * FROM role_permissions WHERE roleName = :roleName LIMIT 1")
    fun observeForRole(roleName: String): Flow<RolePermissionEntity?>

    @Query("SELECT * FROM role_permissions WHERE roleName = :roleName LIMIT 1")
    suspend fun getForRole(roleName: String): RolePermissionEntity?

    @Query("SELECT * FROM role_permissions")
    suspend fun getAllOnce(): List<RolePermissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(permission: RolePermissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(permissions: List<RolePermissionEntity>)

    @Query("DELETE FROM role_permissions")
    suspend fun clearAll()
}

@Dao
interface HouseDao {
    @Query("SELECT * FROM houses ORDER BY isArchived ASC, blockName ASC, floorNumber ASC, flatNumber ASC")
    fun observeAllHouses(): Flow<List<HouseEntity>>

    @Query("SELECT * FROM houses ORDER BY id ASC")
    suspend fun getAllOnce(): List<HouseEntity>

    @Query("SELECT * FROM houses WHERE id = :houseId LIMIT 1")
    suspend fun findById(houseId: Long): HouseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(house: HouseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(houses: List<HouseEntity>)

    @Update
    suspend fun update(house: HouseEntity)

    @Query("DELETE FROM houses")
    suspend fun clearAll()
}

@Dao
interface OccupancyHistoryDao {
    @Query("SELECT * FROM occupancy_history ORDER BY isActive DESC, id DESC")
    fun observeAll(): Flow<List<OccupancyHistoryEntity>>

    @Query("SELECT * FROM occupancy_history WHERE houseId = :houseId ORDER BY isActive DESC, id DESC")
    fun observeForHouse(houseId: Long): Flow<List<OccupancyHistoryEntity>>

    @Query("SELECT * FROM occupancy_history WHERE houseId = :houseId AND residentType = 'TENANT' AND isActive = 1 LIMIT 1")
    suspend fun getActiveTenantForHouse(houseId: Long): OccupancyHistoryEntity?

    @Query("SELECT * FROM occupancy_history ORDER BY id ASC")
    suspend fun getAllOnce(): List<OccupancyHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: OccupancyHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<OccupancyHistoryEntity>)

    @Update
    suspend fun update(record: OccupancyHistoryEntity)

    @Query("DELETE FROM occupancy_history")
    suspend fun clearAll()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_heads ORDER BY id ASC")
    fun observeHeads(): Flow<List<MaintenanceHeadEntity>>

    @Query("SELECT * FROM maintenance_heads ORDER BY id ASC")
    suspend fun getHeadsOnce(): List<MaintenanceHeadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHead(head: MaintenanceHeadEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeads(heads: List<MaintenanceHeadEntity>)

    @Update
    suspend fun updateHead(head: MaintenanceHeadEntity)

    @Query("SELECT * FROM maintenance_bills ORDER BY createdAt DESC, id DESC")
    fun observeBills(): Flow<List<MaintenanceBillEntity>>

    @Query("SELECT * FROM maintenance_bills ORDER BY id ASC")
    suspend fun getBillsOnce(): List<MaintenanceBillEntity>

    @Query("SELECT COUNT(*) FROM maintenance_bills WHERE houseId = :houseId AND billingPeriod = :period")
    suspend fun countBillForHousePeriod(houseId: Long, period: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: MaintenanceBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<MaintenanceBillEntity>)

    @Update
    suspend fun updateBill(bill: MaintenanceBillEntity)

    @Query("DELETE FROM maintenance_heads")
    suspend fun clearHeads()

    @Query("DELETE FROM maintenance_bills")
    suspend fun clearBills()
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY createdAt DESC, id DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions ORDER BY id ASC")
    suspend fun getTransactionsOnce(): List<FinanceTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: FinanceTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<FinanceTransactionEntity>)

    @Update
    suspend fun updateTransaction(tx: FinanceTransactionEntity)

    @Query("SELECT * FROM workers ORDER BY isArchived ASC, fullName ASC")
    fun observeWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers ORDER BY id ASC")
    suspend fun getWorkersOnce(): List<WorkerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: WorkerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkers(workers: List<WorkerEntity>)

    @Update
    suspend fun updateWorker(worker: WorkerEntity)

    @Query("SELECT * FROM salary_payments ORDER BY id DESC")
    fun observeSalaries(): Flow<List<SalaryPaymentEntity>>

    @Query("SELECT * FROM salary_payments ORDER BY id ASC")
    suspend fun getSalariesOnce(): List<SalaryPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalary(payment: SalaryPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaries(payments: List<SalaryPaymentEntity>)

    @Query("DELETE FROM finance_transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM workers")
    suspend fun clearWorkers()

    @Query("DELETE FROM salary_payments")
    suspend fun clearSalaries()
}

@Dao
interface ComplaintDao {
    @Query("SELECT * FROM complaints ORDER BY createdAt DESC, id DESC")
    fun observeComplaints(): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints ORDER BY id ASC")
    suspend fun getAllOnce(): List<ComplaintEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(complaint: ComplaintEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(complaints: List<ComplaintEntity>)

    @Update
    suspend fun update(complaint: ComplaintEntity)

    @Query("DELETE FROM complaints")
    suspend fun clearAll()
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM amenities ORDER BY id ASC")
    fun observeAmenities(): Flow<List<AmenityEntity>>

    @Query("SELECT * FROM amenities ORDER BY id ASC")
    suspend fun getAmenitiesOnce(): List<AmenityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmenity(amenity: AmenityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmenities(amenities: List<AmenityEntity>)

    @Update
    suspend fun updateAmenity(amenity: AmenityEntity)

    @Query("SELECT * FROM bookings ORDER BY bookingDate DESC, startHour ASC, id DESC")
    fun observeBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings ORDER BY id ASC")
    suspend fun getBookingsOnce(): List<BookingEntity>

    @Query(
        "SELECT * FROM bookings WHERE amenityId = :amenityId AND bookingDate = :date " +
            "AND status IN ('APPROVED', 'PENDING') AND NOT (endHour <= :startHour OR startHour >= :endHour)"
    )
    suspend fun findConflictingBookings(
        amenityId: Long,
        date: String,
        startHour: Int,
        endHour: Int
    ): List<BookingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("DELETE FROM amenities")
    suspend fun clearAmenities()

    @Query("DELETE FROM bookings")
    suspend fun clearBookings()
}

@Dao
interface CommunicationDao {
    @Query("SELECT * FROM message_logs ORDER BY sentAt DESC, id DESC")
    fun observeMessages(): Flow<List<MessageLogEntity>>

    @Query("SELECT * FROM message_logs ORDER BY id ASC")
    suspend fun getMessagesOnce(): List<MessageLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(msgs: List<MessageLogEntity>)

    @Query("SELECT * FROM notices ORDER BY isPinned DESC, publishedAt DESC, id DESC")
    fun observeNotices(): Flow<List<NoticeEntity>>

    @Query("SELECT * FROM notices ORDER BY id ASC")
    suspend fun getNoticesOnce(): List<NoticeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: NoticeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotices(notices: List<NoticeEntity>)

    @Query("DELETE FROM message_logs")
    suspend fun clearMessages()

    @Query("DELETE FROM notices")
    suspend fun clearNotices()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC, id DESC")
    fun observeLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY id ASC")
    suspend fun getAllOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}
