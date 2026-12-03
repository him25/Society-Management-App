package com.example.data.db

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    suspend fun exportToJson(db: SocietyDatabase): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        db.societyProfileDao().getProfileOnce()?.let { p ->
            root.put("societyProfile", JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("registrationNo", p.registrationNo)
                put("address", p.address)
                put("city", p.city)
                put("financialYear", p.financialYear)
                put("contactPhone", p.contactPhone)
                put("whatsappGroupName", p.whatsappGroupName)
                put("defaultPaymentResponsibility", p.defaultPaymentResponsibility)
                put("monthlyDueDay", p.monthlyDueDay)
                put("latePenaltyAmount", p.latePenaltyAmount)
                put("smsAlertsEnabled", p.smsAlertsEnabled)
                put("whatsappAlertsEnabled", p.whatsappAlertsEnabled)
            })
        }

        root.put("rolePermissions", JSONArray().apply {
            db.rolePermissionDao().getAllOnce().forEach { r ->
                put(JSONObject().apply {
                    put("roleName", r.roleName)
                    put("canManageHouses", r.canManageHouses)
                    put("canManageOccupancy", r.canManageOccupancy)
                    put("canManageBilling", r.canManageBilling)
                    put("canManageFinance", r.canManageFinance)
                    put("canApproveExpenses", r.canApproveExpenses)
                    put("canResolveComplaints", r.canResolveComplaints)
                    put("canSendMessages", r.canSendMessages)
                    put("canApproveBookings", r.canApproveBookings)
                    put("canViewReports", r.canViewReports)
                    put("canManageSettings", r.canManageSettings)
                })
            }
        })

        root.put("houses", JSONArray().apply {
            db.houseDao().getAllOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("blockName", h.blockName)
                    put("floorNumber", h.floorNumber)
                    put("flatNumber", h.flatNumber)
                    put("areaSqFt", h.areaSqFt)
                    put("status", h.status)
                    put("ownerName", h.ownerName)
                    put("ownerPhone", h.ownerPhone)
                    put("ownerEmail", h.ownerEmail)
                    put("parkingSlot", h.parkingSlot)
                    put("vehicleNumbers", h.vehicleNumbers)
                    put("paymentResponsibility", h.paymentResponsibility)
                    put("documentSummary", h.documentSummary)
                    put("isArchived", h.isArchived)
                    put("archivedAt", h.archivedAt ?: JSONObject.NULL)
                    put("archiveReason", h.archiveReason)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("occupancyHistory", JSONArray().apply {
            db.occupancyHistoryDao().getAllOnce().forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("houseId", o.houseId)
                    put("residentType", o.residentType)
                    put("fullName", o.fullName)
                    put("phone", o.phone)
                    put("email", o.email)
                    put("familyCount", o.familyCount)
                    put("emergencyContact", o.emergencyContact)
                    put("leaseStartDate", o.leaseStartDate)
                    put("leaseEndDate", o.leaseEndDate)
                    put("moveInDate", o.moveInDate)
                    put("moveOutDate", o.moveOutDate)
                    put("isActive", o.isActive)
                    put("notes", o.notes)
                })
            }
        })

        root.put("maintenanceHeads", JSONArray().apply {
            db.maintenanceDao().getHeadsOnce().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("defaultAmount", m.defaultAmount)
                    put("frequency", m.frequency)
                    put("isActive", m.isActive)
                })
            }
        })

        root.put("maintenanceBills", JSONArray().apply {
            db.maintenanceDao().getBillsOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("billNumber", b.billNumber)
                    put("houseId", b.houseId)
                    put("flatLabel", b.flatLabel)
                    put("billingPeriod", b.billingPeriod)
                    put("dueDate", b.dueDate)
                    put("responsibleRole", b.responsibleRole)
                    put("responsibleName", b.responsibleName)
                    put("responsiblePhone", b.responsiblePhone)
                    put("baseAmount", b.baseAmount)
                    put("penaltyAmount", b.penaltyAmount)
                    put("paidAmount", b.paidAmount)
                    put("status", b.status)
                    put("paymentMode", b.paymentMode)
                    put("receiptNumber", b.receiptNumber)
                    put("paidAt", b.paidAt ?: JSONObject.NULL)
                    put("notes", b.notes)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("financeTransactions", JSONArray().apply {
            db.financeDao().getTransactionsOnce().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("type", f.type)
                    put("category", f.category)
                    put("title", f.title)
                    put("amount", f.amount)
                    put("voucherNumber", f.voucherNumber)
                    put("partyName", f.partyName)
                    put("transactionDate", f.transactionDate)
                    put("approvalStatus", f.approvalStatus)
                    put("approvedBy", f.approvedBy)
                    put("budgetMonthlyCap", f.budgetMonthlyCap)
                    put("linkedWorkerId", f.linkedWorkerId ?: JSONObject.NULL)
                    put("notes", f.notes)
                    put("createdAt", f.createdAt)
                })
            }
        })

        root.put("workers", JSONArray().apply {
            db.financeDao().getWorkersOnce().forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("fullName", w.fullName)
                    put("staffRole", w.staffRole)
                    put("phone", w.phone)
                    put("joiningDate", w.joiningDate)
                    put("monthlySalary", w.monthlySalary)
                    put("attendanceDays", w.attendanceDays)
                    put("isArchived", w.isArchived)
                    put("createdAt", w.createdAt)
                })
            }
        })

        root.put("salaryPayments", JSONArray().apply {
            db.financeDao().getSalariesOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("workerId", s.workerId)
                    put("workerName", s.workerName)
                    put("payMonth", s.payMonth)
                    put("baseSalary", s.baseSalary)
                    put("advanceAmount", s.advanceAmount)
                    put("deductionAmount", s.deductionAmount)
                    put("netPaid", s.netPaid)
                    put("paidDate", s.paidDate)
                    put("linkedTransactionId", s.linkedTransactionId ?: JSONObject.NULL)
                    put("notes", s.notes)
                })
            }
        })

        root.put("complaints", JSONArray().apply {
            db.complaintDao().getAllOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("ticketNumber", c.ticketNumber)
                    put("houseId", c.houseId ?: JSONObject.NULL)
                    put("flatLabel", c.flatLabel)
                    put("raisedByUserId", c.raisedByUserId)
                    put("raisedByName", c.raisedByName)
                    put("category", c.category)
                    put("priority", c.priority)
                    put("title", c.title)
                    put("description", c.description)
                    put("photoUri", c.photoUri)
                    put("status", c.status)
                    put("assignedTo", c.assignedTo)
                    put("resolutionRemarks", c.resolutionRemarks)
                    put("closureNote", c.closureNote)
                    put("rating", c.rating)
                    put("feedback", c.feedback)
                    put("isEscalated", c.isEscalated)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                })
            }
        })

        root.put("amenities", JSONArray().apply {
            db.bookingDao().getAmenitiesOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("capacity", a.capacity)
                    put("feePerSlot", a.feePerSlot)
                    put("securityDeposit", a.securityDeposit)
                    put("rules", a.rules)
                    put("isActive", a.isActive)
                })
            }
        })

        root.put("bookings", JSONArray().apply {
            db.bookingDao().getBookingsOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("bookingCode", b.bookingCode)
                    put("amenityId", b.amenityId)
                    put("amenityName", b.amenityName)
                    put("houseId", b.houseId ?: JSONObject.NULL)
                    put("flatLabel", b.flatLabel)
                    put("requesterUserId", b.requesterUserId)
                    put("requesterName", b.requesterName)
                    put("bookingDate", b.bookingDate)
                    put("startHour", b.startHour)
                    put("endHour", b.endHour)
                    put("purpose", b.purpose)
                    put("guestCount", b.guestCount)
                    put("attachmentNote", b.attachmentNote)
                    put("feeAmount", b.feeAmount)
                    put("depositAmount", b.depositAmount)
                    put("status", b.status)
                    put("decisionBy", b.decisionBy)
                    put("decisionRemarks", b.decisionRemarks)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("notices", JSONArray().apply {
            db.communicationDao().getNoticesOnce().forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("category", n.category)
                    put("body", n.body)
                    put("publishedBy", n.publishedBy)
                    put("publishedAt", n.publishedAt)
                    put("isPinned", n.isPinned)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun restoreFromJson(db: SocietyDatabase, jsonText: String): Int {
        val root = JSONObject(jsonText)
        require(root.has("houses") && root.has("rolePermissions")) {
            "Invalid CivicNest backup file"
        }

        var restoredCount = 0
        db.withTransaction {
            root.optJSONObject("societyProfile")?.let { p ->
                db.societyProfileDao().upsert(
                    SocietyProfileEntity(
                        id = 1,
                        name = p.getString("name"),
                        registrationNo = p.optString("registrationNo"),
                        address = p.optString("address"),
                        city = p.optString("city"),
                        financialYear = p.optString("financialYear", "2026-27"),
                        contactPhone = p.optString("contactPhone"),
                        whatsappGroupName = p.optString("whatsappGroupName"),
                        defaultPaymentResponsibility = p.optString("defaultPaymentResponsibility", "OWNER"),
                        monthlyDueDay = p.optInt("monthlyDueDay", 10),
                        latePenaltyAmount = p.optDouble("latePenaltyAmount", 250.0),
                        smsAlertsEnabled = p.optBoolean("smsAlertsEnabled", true),
                        whatsappAlertsEnabled = p.optBoolean("whatsappAlertsEnabled", true)
                    )
                )
            }

            root.optJSONArray("rolePermissions")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RolePermissionEntity(
                        roleName = o.getString("roleName"),
                        canManageHouses = o.getBoolean("canManageHouses"),
                        canManageOccupancy = o.getBoolean("canManageOccupancy"),
                        canManageBilling = o.getBoolean("canManageBilling"),
                        canManageFinance = o.getBoolean("canManageFinance"),
                        canApproveExpenses = o.getBoolean("canApproveExpenses"),
                        canResolveComplaints = o.getBoolean("canResolveComplaints"),
                        canSendMessages = o.getBoolean("canSendMessages"),
                        canApproveBookings = o.getBoolean("canApproveBookings"),
                        canViewReports = o.getBoolean("canViewReports"),
                        canManageSettings = o.getBoolean("canManageSettings")
                    )
                }
                if (list.isNotEmpty()) {
                    db.rolePermissionDao().clearAll()
                    db.rolePermissionDao().upsertAll(list)
                    restoredCount += list.size
                }
            }

            root.optJSONArray("houses")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    HouseEntity(
                        id = o.getLong("id"),
                        blockName = o.getString("blockName"),
                        floorNumber = o.getInt("floorNumber"),
                        flatNumber = o.getString("flatNumber"),
                        areaSqFt = o.getInt("areaSqFt"),
                        status = o.getString("status"),
                        ownerName = o.getString("ownerName"),
                        ownerPhone = o.getString("ownerPhone"),
                        ownerEmail = o.optString("ownerEmail"),
                        parkingSlot = o.optString("parkingSlot"),
                        vehicleNumbers = o.optString("vehicleNumbers"),
                        paymentResponsibility = o.optString("paymentResponsibility", "OWNER"),
                        documentSummary = o.optString("documentSummary"),
                        isArchived = o.optBoolean("isArchived", false),
                        archivedAt = if (o.isNull("archivedAt")) null else o.getLong("archivedAt"),
                        archiveReason = o.optString("archiveReason"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                db.houseDao().clearAll()
                db.houseDao().insertAll(list)
                restoredCount += list.size
            }

            root.optJSONArray("occupancyHistory")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    OccupancyHistoryEntity(
                        id = o.getLong("id"),
                        houseId = o.getLong("houseId"),
                        residentType = o.getString("residentType"),
                        fullName = o.getString("fullName"),
                        phone = o.getString("phone"),
                        email = o.optString("email"),
                        familyCount = o.optInt("familyCount", 1),
                        emergencyContact = o.optString("emergencyContact"),
                        leaseStartDate = o.optString("leaseStartDate"),
                        leaseEndDate = o.optString("leaseEndDate"),
                        moveInDate = o.optString("moveInDate"),
                        moveOutDate = o.optString("moveOutDate"),
                        isActive = o.optBoolean("isActive", true),
                        notes = o.optString("notes")
                    )
                }
                db.occupancyHistoryDao().clearAll()
                db.occupancyHistoryDao().insertAll(list)
                restoredCount += list.size
            }

            root.optJSONArray("maintenanceHeads")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MaintenanceHeadEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        defaultAmount = o.getDouble("defaultAmount"),
                        frequency = o.getString("frequency"),
                        isActive = o.optBoolean("isActive", true)
                    )
                }
                db.maintenanceDao().clearHeads()
                db.maintenanceDao().insertHeads(list)
            }

            root.optJSONArray("maintenanceBills")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MaintenanceBillEntity(
                        id = o.getLong("id"),
                        billNumber = o.getString("billNumber"),
                        houseId = o.getLong("houseId"),
                        flatLabel = o.getString("flatLabel"),
                        billingPeriod = o.getString("billingPeriod"),
                        dueDate = o.getString("dueDate"),
                        responsibleRole = o.getString("responsibleRole"),
                        responsibleName = o.getString("responsibleName"),
                        responsiblePhone = o.optString("responsiblePhone"),
                        baseAmount = o.getDouble("baseAmount"),
                        penaltyAmount = o.optDouble("penaltyAmount", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        status = o.getString("status"),
                        paymentMode = o.optString("paymentMode"),
                        receiptNumber = o.optString("receiptNumber"),
                        paidAt = if (o.isNull("paidAt")) null else o.getLong("paidAt"),
                        notes = o.optString("notes"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                db.maintenanceDao().clearBills()
                db.maintenanceDao().insertBills(list)
                restoredCount += list.size
            }

            root.optJSONArray("financeTransactions")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    FinanceTransactionEntity(
                        id = o.getLong("id"),
                        type = o.getString("type"),
                        category = o.getString("category"),
                        title = o.getString("title"),
                        amount = o.getDouble("amount"),
                        voucherNumber = o.getString("voucherNumber"),
                        partyName = o.optString("partyName"),
                        transactionDate = o.optString("transactionDate"),
                        approvalStatus = o.getString("approvalStatus"),
                        approvedBy = o.optString("approvedBy"),
                        budgetMonthlyCap = o.optDouble("budgetMonthlyCap", 0.0),
                        linkedWorkerId = if (o.isNull("linkedWorkerId")) null else o.getLong("linkedWorkerId"),
                        notes = o.optString("notes"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                db.financeDao().clearTransactions()
                db.financeDao().insertTransactions(list)
                restoredCount += list.size
            }

            root.optJSONArray("workers")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    WorkerEntity(
                        id = o.getLong("id"),
                        fullName = o.getString("fullName"),
                        staffRole = o.getString("staffRole"),
                        phone = o.getString("phone"),
                        joiningDate = o.optString("joiningDate"),
                        monthlySalary = o.getDouble("monthlySalary"),
                        attendanceDays = o.optInt("attendanceDays", 26),
                        isArchived = o.optBoolean("isArchived", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                db.financeDao().clearWorkers()
                db.financeDao().insertWorkers(list)
            }

            root.optJSONArray("salaryPayments")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SalaryPaymentEntity(
                        id = o.getLong("id"),
                        workerId = o.getLong("workerId"),
                        workerName = o.getString("workerName"),
                        payMonth = o.getString("payMonth"),
                        baseSalary = o.getDouble("baseSalary"),
                        advanceAmount = o.optDouble("advanceAmount", 0.0),
                        deductionAmount = o.optDouble("deductionAmount", 0.0),
                        netPaid = o.getDouble("netPaid"),
                        paidDate = o.getString("paidDate"),
                        linkedTransactionId = if (o.isNull("linkedTransactionId")) null else o.getLong("linkedTransactionId"),
                        notes = o.optString("notes")
                    )
                }
                db.financeDao().clearSalaries()
                db.financeDao().insertSalaries(list)
            }

            root.optJSONArray("complaints")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ComplaintEntity(
                        id = o.getLong("id"),
                        ticketNumber = o.getString("ticketNumber"),
                        houseId = if (o.isNull("houseId")) null else o.getLong("houseId"),
                        flatLabel = o.getString("flatLabel"),
                        raisedByUserId = o.getLong("raisedByUserId"),
                        raisedByName = o.getString("raisedByName"),
                        category = o.getString("category"),
                        priority = o.getString("priority"),
                        title = o.getString("title"),
                        description = o.getString("description"),
                        photoUri = o.optString("photoUri"),
                        status = o.getString("status"),
                        assignedTo = o.optString("assignedTo"),
                        resolutionRemarks = o.optString("resolutionRemarks"),
                        closureNote = o.optString("closureNote"),
                        rating = o.optInt("rating", 0),
                        feedback = o.optString("feedback"),
                        isEscalated = o.optBoolean("isEscalated", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
                db.complaintDao().clearAll()
                db.complaintDao().insertAll(list)
                restoredCount += list.size
            }

            root.optJSONArray("amenities")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AmenityEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        capacity = o.getInt("capacity"),
                        feePerSlot = o.getDouble("feePerSlot"),
                        securityDeposit = o.getDouble("securityDeposit"),
                        rules = o.optString("rules"),
                        isActive = o.optBoolean("isActive", true)
                    )
                }
                db.bookingDao().clearAmenities()
                db.bookingDao().insertAmenities(list)
            }

            root.optJSONArray("bookings")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BookingEntity(
                        id = o.getLong("id"),
                        bookingCode = o.getString("bookingCode"),
                        amenityId = o.getLong("amenityId"),
                        amenityName = o.getString("amenityName"),
                        houseId = if (o.isNull("houseId")) null else o.getLong("houseId"),
                        flatLabel = o.getString("flatLabel"),
                        requesterUserId = o.getLong("requesterUserId"),
                        requesterName = o.getString("requesterName"),
                        bookingDate = o.getString("bookingDate"),
                        startHour = o.getInt("startHour"),
                        endHour = o.getInt("endHour"),
                        purpose = o.getString("purpose"),
                        guestCount = o.getInt("guestCount"),
                        attachmentNote = o.optString("attachmentNote"),
                        feeAmount = o.getDouble("feeAmount"),
                        depositAmount = o.getDouble("depositAmount"),
                        status = o.getString("status"),
                        decisionBy = o.optString("decisionBy"),
                        decisionRemarks = o.optString("decisionRemarks"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                db.bookingDao().clearBookings()
                db.bookingDao().insertBookings(list)
                restoredCount += list.size
            }

            root.optJSONArray("notices")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    NoticeEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        category = o.getString("category"),
                        body = o.getString("body"),
                        publishedBy = o.getString("publishedBy"),
                        publishedAt = o.optLong("publishedAt", System.currentTimeMillis()),
                        isPinned = o.optBoolean("isPinned", false)
                    )
                }
                db.communicationDao().clearNotices()
                db.communicationDao().insertNotices(list)
            }
        }
        return restoredCount
    }
}
