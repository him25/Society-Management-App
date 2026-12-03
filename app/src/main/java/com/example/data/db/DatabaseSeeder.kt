package com.example.data.db

import com.example.data.model.UserRole
import com.example.data.security.PasswordHasher

object DatabaseSeeder {

    suspend fun seedIfEmpty(db: SocietyDatabase) {
        if (db.userAccountDao().count() > 0 || db.societyProfileDao().getProfileOnce() != null) return

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        db.societyProfileDao().upsert(
            SocietyProfileEntity(
                id = 1,
                name = "Greenwood Terraces Co-op Society",
                registrationNo = "HSG/MUM/2018/4829",
                address = "42 Orchard Avenue, Sector 14",
                city = "Pune",
                financialYear = "2026-27",
                contactPhone = "+91 98200 11000",
                whatsappGroupName = "Greenwood Terraces Official",
                defaultPaymentResponsibility = "OWNER",
                monthlyDueDay = 10,
                latePenaltyAmount = 250.0,
                smsAlertsEnabled = true,
                whatsappAlertsEnabled = true
            )
        )

        val defaultPerms = listOf(
            RolePermissionEntity(
                roleName = UserRole.SUPER_ADMIN.name,
                canManageHouses = true,
                canManageOccupancy = true,
                canManageBilling = true,
                canManageFinance = true,
                canApproveExpenses = true,
                canResolveComplaints = true,
                canSendMessages = true,
                canApproveBookings = true,
                canViewReports = true,
                canManageSettings = true
            ),
            RolePermissionEntity(
                roleName = UserRole.CHAIRMAN.name,
                canManageHouses = true,
                canManageOccupancy = true,
                canManageBilling = false,
                canManageFinance = false,
                canApproveExpenses = true,
                canResolveComplaints = true,
                canSendMessages = true,
                canApproveBookings = true,
                canViewReports = true,
                canManageSettings = false
            ),
            RolePermissionEntity(
                roleName = UserRole.SECRETARY.name,
                canManageHouses = true,
                canManageOccupancy = true,
                canManageBilling = true,
                canManageFinance = true,
                canApproveExpenses = true,
                canResolveComplaints = true,
                canSendMessages = true,
                canApproveBookings = true,
                canViewReports = true,
                canManageSettings = false
            ),
            RolePermissionEntity(
                roleName = UserRole.COMMITTEE_MEMBER.name,
                canManageHouses = false,
                canManageOccupancy = false,
                canManageBilling = false,
                canManageFinance = false,
                canApproveExpenses = false,
                canResolveComplaints = true,
                canSendMessages = true,
                canApproveBookings = true,
                canViewReports = true,
                canManageSettings = false
            ),
            RolePermissionEntity(
                roleName = UserRole.ACCOUNTANT.name,
                canManageHouses = false,
                canManageOccupancy = false,
                canManageBilling = true,
                canManageFinance = true,
                canApproveExpenses = false,
                canResolveComplaints = false,
                canSendMessages = false,
                canApproveBookings = false,
                canViewReports = true,
                canManageSettings = false
            ),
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
            ),
            RolePermissionEntity(
                roleName = UserRole.TENANT.name,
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
            ),
            RolePermissionEntity(
                roleName = UserRole.WORKER.name,
                canManageHouses = false,
                canManageOccupancy = false,
                canManageBilling = false,
                canManageFinance = false,
                canApproveExpenses = false,
                canResolveComplaints = true,
                canSendMessages = false,
                canApproveBookings = false,
                canViewReports = false,
                canManageSettings = false
            )
        )
        db.rolePermissionDao().upsertAll(defaultPerms)

        // Seed houses first so users can link to houseIds
        val houses = listOf(
            HouseEntity(
                id = 1,
                blockName = "Block A",
                floorNumber = 1,
                flatNumber = "A-101",
                areaSqFt = 1240,
                status = "OCCUPIED",
                ownerName = "Rajesh Kulkarni",
                ownerPhone = "+919820110101",
                ownerEmail = "rajesh.k@civicnest.org",
                parkingSlot = "P-A01",
                vehicleNumbers = "MH12-TR-4421",
                paymentResponsibility = "OWNER",
                documentSummary = "Share Cert #101, Parking Pass",
                createdAt = now - 60 * dayMs
            ),
            HouseEntity(
                id = 2,
                blockName = "Block A",
                floorNumber = 2,
                flatNumber = "A-204",
                areaSqFt = 1380,
                status = "RENTED",
                ownerName = "Meera Deshmukh",
                ownerPhone = "+919820110204",
                ownerEmail = "meera.d@civicnest.org",
                parkingSlot = "P-A08",
                vehicleNumbers = "MH12-KL-9012",
                paymentResponsibility = "TENANT",
                documentSummary = "Share Cert #204, Lease Agreement 2026, Police NOC",
                createdAt = now - 55 * dayMs
            ),
            HouseEntity(
                id = 3,
                blockName = "Block A",
                floorNumber = 3,
                flatNumber = "A-302",
                areaSqFt = 1240,
                status = "OCCUPIED",
                ownerName = "Ananya Verma",
                ownerPhone = "+919820110302",
                ownerEmail = "ananya.v@civicnest.org",
                parkingSlot = "P-A12",
                vehicleNumbers = "MH12-PQ-1180",
                paymentResponsibility = "OWNER",
                documentSummary = "Share Cert #302, EV Charger Approval",
                createdAt = now - 50 * dayMs
            ),
            HouseEntity(
                id = 4,
                blockName = "Block B",
                floorNumber = 1,
                flatNumber = "B-102",
                areaSqFt = 1120,
                status = "VACANT",
                ownerName = "Vikram Joshi",
                ownerPhone = "+919820110102",
                ownerEmail = "vikram.j@civicnest.org",
                parkingSlot = "P-B02",
                vehicleNumbers = "None",
                paymentResponsibility = "OWNER",
                documentSummary = "Share Cert #B102",
                createdAt = now - 45 * dayMs
            ),
            HouseEntity(
                id = 5,
                blockName = "Block B",
                floorNumber = 2,
                flatNumber = "B-201",
                areaSqFt = 1490,
                status = "UNDER_MAINTENANCE",
                ownerName = "Sonal Patel",
                ownerPhone = "+919820110201",
                ownerEmail = "sonal.p@civicnest.org",
                parkingSlot = "P-B05",
                vehicleNumbers = "MH12-AB-7704",
                paymentResponsibility = "OWNER",
                documentSummary = "Renovation NOC #2026-09",
                createdAt = now - 40 * dayMs
            ),
            HouseEntity(
                id = 6,
                blockName = "Block B",
                floorNumber = 4,
                flatNumber = "B-401",
                areaSqFt = 1320,
                status = "OCCUPIED",
                ownerName = "Harish Nair",
                ownerPhone = "+919820110401",
                ownerEmail = "harish.n@civicnest.org",
                parkingSlot = "P-B14",
                vehicleNumbers = "MH12-CD-3319",
                paymentResponsibility = "OWNER",
                documentSummary = "Share Cert #B401 (Merged Unit Archive Demo)",
                isArchived = true,
                archivedAt = now - 15 * dayMs,
                archiveReason = "Merged into Penthouse B-401/402; history retained",
                createdAt = now - 90 * dayMs
            )
        )
        db.houseDao().insertAll(houses)

        val occupancyRecords = listOf(
            OccupancyHistoryEntity(
                id = 1,
                houseId = 1,
                residentType = "OWNER",
                fullName = "Rajesh Kulkarni",
                phone = "+919820110101",
                email = "rajesh.k@civicnest.org",
                familyCount = 4,
                emergencyContact = "Sunita Kulkarni (+919820199101)",
                leaseStartDate = "2020-04-01",
                leaseEndDate = "Permanent",
                moveInDate = "2020-04-01",
                isActive = true,
                notes = "Society Chairman & Primary Owner"
            ),
            OccupancyHistoryEntity(
                id = 2,
                houseId = 2,
                residentType = "OWNER",
                fullName = "Meera Deshmukh",
                phone = "+919820110204",
                email = "meera.d@civicnest.org",
                familyCount = 2,
                emergencyContact = "Nikhil Deshmukh (+919820199204)",
                leaseStartDate = "2019-06-15",
                leaseEndDate = "Permanent",
                moveInDate = "2019-06-15",
                isActive = true,
                notes = "Owner residing abroad; unit rented"
            ),
            OccupancyHistoryEntity(
                id = 3,
                houseId = 2,
                residentType = "TENANT",
                fullName = "Arjun Rao",
                phone = "+919820220204",
                email = "arjun.rao@civicnest.org",
                familyCount = 3,
                emergencyContact = "Priya Rao (+919820299204)",
                leaseStartDate = "2024-01-01",
                leaseEndDate = "2025-05-31",
                moveInDate = "2024-01-05",
                moveOutDate = "2025-05-30",
                isActive = false,
                notes = "Previous tenant moved out cleanly; dues settled"
            ),
            OccupancyHistoryEntity(
                id = 4,
                houseId = 2,
                residentType = "TENANT",
                fullName = "Kabir Sharma",
                phone = "+919820330204",
                email = "kabir.s@civicnest.org",
                familyCount = 2,
                emergencyContact = "Ritu Sharma (+919820399204)",
                leaseStartDate = "2025-06-15",
                leaseEndDate = "2027-06-14",
                moveInDate = "2025-06-15",
                isActive = true,
                notes = "Current tenant; pays monthly maintenance"
            ),
            OccupancyHistoryEntity(
                id = 5,
                houseId = 3,
                residentType = "OWNER",
                fullName = "Ananya Verma",
                phone = "+919820110302",
                email = "ananya.v@civicnest.org",
                familyCount = 3,
                emergencyContact = "Deepak Verma (+919820199302)",
                leaseStartDate = "2021-11-01",
                leaseEndDate = "Permanent",
                moveInDate = "2021-11-01",
                isActive = true,
                notes = "Resident Owner"
            )
        )
        db.occupancyHistoryDao().insertAll(occupancyRecords)

        fun buildUser(
            id: Long,
            name: String,
            email: String,
            phone: String,
            role: UserRole,
            houseId: Long? = null
        ): UserAccountEntity {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword("civic1234", salt)
            return UserAccountEntity(
                id = id,
                fullName = name,
                email = email,
                phone = phone,
                passwordHash = hash,
                salt = salt,
                role = role.name,
                houseId = houseId,
                whatsappOptIn = true,
                isActive = true
            )
        }

        val users = listOf(
            buildUser(1, "Aarav Mehta", "admin@civicnest.org", "9000000001", UserRole.SUPER_ADMIN),
            buildUser(2, "Rajesh Kulkarni", "chairman@civicnest.org", "9000000002", UserRole.CHAIRMAN, 1L),
            buildUser(3, "Neha Iyer", "secretary@civicnest.org", "9000000003", UserRole.SECRETARY, 3L),
            buildUser(4, "Rohan Kapoor", "committee@civicnest.org", "9000000004", UserRole.COMMITTEE_MEMBER, 5L),
            buildUser(5, "Suresh Menon", "accountant@civicnest.org", "9000000005", UserRole.ACCOUNTANT),
            buildUser(6, "Ananya Verma", "ananya.v@civicnest.org", "9820110302", UserRole.HOUSE_OWNER, 3L),
            buildUser(7, "Kabir Sharma", "kabir.s@civicnest.org", "9820330204", UserRole.TENANT, 2L),
            buildUser(8, "Ramesh Yadav", "staff@civicnest.org", "9000000008", UserRole.WORKER)
        )
        db.userAccountDao().insertAll(users)

        val heads = listOf(
            MaintenanceHeadEntity(1, "General Maintenance & Housekeeping", 2400.0, "MONTHLY", true),
            MaintenanceHeadEntity(2, "Sinking & Reserve Fund", 650.0, "MONTHLY", true),
            MaintenanceHeadEntity(3, "Water & Common Lift Power", 550.0, "MONTHLY", true),
            MaintenanceHeadEntity(4, "Covered Parking Fee", 300.0, "MONTHLY", true)
        )
        db.maintenanceDao().insertHeads(heads)

        val bills = listOf(
            MaintenanceBillEntity(
                id = 1,
                billNumber = "INV-2026-11-A101",
                houseId = 1,
                flatLabel = "A-101",
                billingPeriod = "Nov 2026",
                dueDate = "2026-11-10",
                responsibleRole = "OWNER",
                responsibleName = "Rajesh Kulkarni",
                responsiblePhone = "+919820110101",
                baseAmount = 3900.0,
                penaltyAmount = 0.0,
                paidAmount = 3900.0,
                status = "PAID",
                paymentMode = "UPI",
                receiptNumber = "RCPT-8841",
                paidAt = now - 25 * dayMs,
                createdAt = now - 32 * dayMs
            ),
            MaintenanceBillEntity(
                id = 2,
                billNumber = "INV-2026-11-A204",
                houseId = 2,
                flatLabel = "A-204",
                billingPeriod = "Nov 2026",
                dueDate = "2026-11-10",
                responsibleRole = "TENANT",
                responsibleName = "Kabir Sharma",
                responsiblePhone = "+919820330204",
                baseAmount = 3900.0,
                penaltyAmount = 250.0,
                paidAmount = 0.0,
                status = "OVERDUE",
                notes = "Reminder queued for tenant",
                createdAt = now - 32 * dayMs
            ),
            MaintenanceBillEntity(
                id = 3,
                billNumber = "INV-2026-12-A302",
                houseId = 3,
                flatLabel = "A-302",
                billingPeriod = "Dec 2026",
                dueDate = "2026-12-10",
                responsibleRole = "OWNER",
                responsibleName = "Ananya Verma",
                responsiblePhone = "+919820110302",
                baseAmount = 3900.0,
                penaltyAmount = 0.0,
                paidAmount = 2000.0,
                status = "PARTIAL",
                paymentMode = "Bank Transfer",
                receiptNumber = "RCPT-8902",
                paidAt = now - 2 * dayMs,
                createdAt = now - 5 * dayMs
            ),
            MaintenanceBillEntity(
                id = 4,
                billNumber = "INV-2026-12-B102",
                houseId = 4,
                flatLabel = "B-102",
                billingPeriod = "Dec 2026",
                dueDate = "2026-12-10",
                responsibleRole = "OWNER",
                responsibleName = "Vikram Joshi",
                responsiblePhone = "+919820110102",
                baseAmount = 3900.0,
                penaltyAmount = 0.0,
                paidAmount = 0.0,
                status = "PENDING",
                createdAt = now - 5 * dayMs
            ),
            MaintenanceBillEntity(
                id = 5,
                billNumber = "INV-2026-10-B401",
                houseId = 6,
                flatLabel = "B-401 (Archived)",
                billingPeriod = "Oct 2026",
                dueDate = "2026-10-10",
                responsibleRole = "OWNER",
                responsibleName = "Harish Nair",
                responsiblePhone = "+919820110401",
                baseAmount = 3900.0,
                penaltyAmount = 0.0,
                paidAmount = 3900.0,
                status = "PAID",
                paymentMode = "Cheque",
                receiptNumber = "RCPT-8719",
                paidAt = now - 52 * dayMs,
                notes = "Historical bill preserved after unit archive",
                createdAt = now - 60 * dayMs
            )
        )
        db.maintenanceDao().insertBills(bills)

        val workers = listOf(
            WorkerEntity(1, "Ramesh Yadav", "Head Security Guard", "+919000000008", "2022-03-01", 18500.0, 28, false),
            WorkerEntity(2, "Lakshmi Devi", "Housekeeping Lead", "+919820550012", "2023-01-15", 14500.0, 27, false),
            WorkerEntity(3, "Mahesh Pawar", "Plumbing & Pump Tech", "+919820550019", "2021-08-10", 21000.0, 26, false),
            WorkerEntity(4, "Ganesh Mali", "Garden & Grounds", "+919820550023", "2024-02-01", 13000.0, 25, false)
        )
        db.financeDao().insertWorkers(workers)

        val transactions = listOf(
            FinanceTransactionEntity(
                id = 1,
                type = "INCOME",
                category = "Maintenance Collection",
                title = "Nov-Dec Maintenance Collections",
                amount = 64500.0,
                voucherNumber = "INC-2026-104",
                partyName = "Society Members",
                transactionDate = "2026-11-28",
                approvalStatus = "APPROVED",
                approvedBy = "Suresh Menon",
                budgetMonthlyCap = 85000.0,
                createdAt = now - 8 * dayMs
            ),
            FinanceTransactionEntity(
                id = 2,
                type = "INCOME",
                category = "Bank Interest & Clubhouse",
                title = "Reserve FD Quarterly Interest",
                amount = 14200.0,
                voucherNumber = "INC-2026-105",
                partyName = "Apex Co-op Bank",
                transactionDate = "2026-11-30",
                approvalStatus = "APPROVED",
                approvedBy = "Neha Iyer",
                budgetMonthlyCap = 15000.0,
                createdAt = now - 5 * dayMs
            ),
            FinanceTransactionEntity(
                id = 3,
                type = "EXPENSE",
                category = "Utilities & Power",
                title = "Common Corridor & Lift Electricity",
                amount = 18400.0,
                voucherNumber = "VCH-2026-311",
                partyName = "MSEDCL Utility",
                transactionDate = "2026-11-26",
                approvalStatus = "APPROVED",
                approvedBy = "Rajesh Kulkarni",
                budgetMonthlyCap = 22000.0,
                createdAt = now - 7 * dayMs
            ),
            FinanceTransactionEntity(
                id = 4,
                type = "EXPENSE",
                category = "Staff Salary",
                title = "Nov 2026 Salary - Ramesh Yadav",
                amount = 17500.0,
                voucherNumber = "SAL-2026-11-01",
                partyName = "Ramesh Yadav",
                transactionDate = "2026-12-01",
                approvalStatus = "APPROVED",
                approvedBy = "Neha Iyer",
                budgetMonthlyCap = 70000.0,
                linkedWorkerId = 1L,
                createdAt = now - 3 * dayMs
            ),
            FinanceTransactionEntity(
                id = 5,
                type = "EXPENSE",
                category = "Repairs & AMC",
                title = "Solar Water Heater Valve Replacement",
                amount = 8600.0,
                voucherNumber = "VCH-2026-318",
                partyName = "SunFlow Engineering",
                transactionDate = "2026-12-02",
                approvalStatus = "PENDING",
                budgetMonthlyCap = 15000.0,
                notes = "Awaiting committee/chairman approval",
                createdAt = now - 1 * dayMs
            )
        )
        db.financeDao().insertTransactions(transactions)

        db.financeDao().insertSalaries(
            listOf(
                SalaryPaymentEntity(
                    id = 1,
                    workerId = 1,
                    workerName = "Ramesh Yadav",
                    payMonth = "Nov 2026",
                    baseSalary = 18500.0,
                    advanceAmount = 1000.0,
                    deductionAmount = 0.0,
                    netPaid = 17500.0,
                    paidDate = "2026-12-01",
                    linkedTransactionId = 4L,
                    notes = "Adjusted Rs.1000 festival advance"
                )
            )
        )

        val complaints = listOf(
            ComplaintEntity(
                id = 1,
                ticketNumber = "CMP-401",
                houseId = 2,
                flatLabel = "A-204",
                raisedByUserId = 7,
                raisedByName = "Kabir Sharma",
                category = "Plumbing",
                priority = "HIGH",
                title = "Bathroom shaft seepage near balcony",
                description = "Noticeable dampness on the outer wall below the kitchen shaft since Tuesday.",
                status = "ASSIGNED",
                assignedTo = "Mahesh Pawar",
                createdAt = now - 2 * dayMs,
                updatedAt = now - 1 * dayMs
            ),
            ComplaintEntity(
                id = 2,
                ticketNumber = "CMP-402",
                houseId = 3,
                flatLabel = "A-302",
                raisedByUserId = 6,
                raisedByName = "Ananya Verma",
                category = "Lift & Power",
                priority = "URGENT",
                title = "Block A passenger lift intercom silent",
                description = "Emergency bell works, but intercom speaker inside Lift #1 has no audio.",
                status = "IN_PROGRESS",
                assignedTo = "Rohan Kapoor",
                isEscalated = true,
                createdAt = now - 3 * dayMs,
                updatedAt = now - 6 * 3600_000L
            ),
            ComplaintEntity(
                id = 3,
                ticketNumber = "CMP-398",
                houseId = 1,
                flatLabel = "A-101",
                raisedByUserId = 2,
                raisedByName = "Rajesh Kulkarni",
                category = "Cleanliness",
                priority = "LOW",
                title = "Lobby planter soil spill cleanup",
                description = "Watering overflow near main foyer steps.",
                status = "RESOLVED",
                assignedTo = "Lakshmi Devi",
                resolutionRemarks = "Cleaned and added drip tray under pot.",
                rating = 5,
                feedback = "Promptly handled.",
                createdAt = now - 6 * dayMs,
                updatedAt = now - 5 * dayMs
            )
        )
        db.complaintDao().insertAll(complaints)

        val amenities = listOf(
            AmenityEntity(1, "Clubhouse Banquet Hall", 120, 3500.0, 5000.0, "Music off by 10:00 PM. Max 120 guests. No confetti.", true),
            AmenityEntity(2, "Central Courtyard Lawn", 200, 4500.0, 7500.0, "Restore turf & clear catering waste before 11 PM.", true),
            AmenityEntity(3, "Rooftop Terrace Deck", 45, 1800.0, 2500.0, "No open flames; supervision required for kids.", true),
            AmenityEntity(4, "Guest Suite 1", 4, 1200.0, 1000.0, "Check-in 12 PM, Check-out 11 AM. ID proof required.", true)
        )
        db.bookingDao().insertAmenities(amenities)

        val bookings = listOf(
            BookingEntity(
                id = 1,
                bookingCode = "BKG-209",
                amenityId = 1,
                amenityName = "Clubhouse Banquet Hall",
                houseId = 3,
                flatLabel = "A-302",
                requesterUserId = 6,
                requesterName = "Ananya Verma",
                bookingDate = "2026-12-12",
                startHour = 17,
                endHour = 21,
                purpose = "Family Anniversary Dinner",
                guestCount = 55,
                attachmentNote = "Catering permit attached",
                feeAmount = 3500.0,
                depositAmount = 5000.0,
                status = "APPROVED",
                decisionBy = "Neha Iyer",
                decisionRemarks = "Approved; security notified for guest parking.",
                createdAt = now - 4 * dayMs
            ),
            BookingEntity(
                id = 2,
                bookingCode = "BKG-210",
                amenityId = 2,
                amenityName = "Central Courtyard Lawn",
                houseId = 2,
                flatLabel = "A-204",
                requesterUserId = 7,
                requesterName = "Kabir Sharma",
                bookingDate = "2026-12-19",
                startHour = 18,
                endHour = 22,
                purpose = "Birthday Evening Gathering",
                guestCount = 40,
                attachmentNote = "Acoustic speaker only",
                feeAmount = 4500.0,
                depositAmount = 7500.0,
                status = "PENDING",
                createdAt = now - 1 * dayMs
            )
        )
        db.bookingDao().insertBookings(bookings)

        db.communicationDao().insertNotices(
            listOf(
                NoticeEntity(
                    id = 1,
                    title = "Annual General Body Meeting (AGM) - Dec 20",
                    category = "NOTICE",
                    body = "All flat owners are invited to the Clubhouse Hall at 10:30 AM on Sunday, Dec 20 to review the FY 2026-27 solar rooftop budget and parking policy.",
                    publishedBy = "Neha Iyer (Secretary)",
                    publishedAt = now - 2 * dayMs,
                    isPinned = true
                ),
                NoticeEntity(
                    id = 2,
                    title = "Overhead Tank Cleaning Schedule",
                    category = "CIRCULAR",
                    body = "Block A and Block B overhead water tanks will be sanitized on Dec 06 from 11:00 AM to 3:00 PM. Please store water in advance.",
                    publishedBy = "Rajesh Kulkarni (Chairman)",
                    publishedAt = now - 1 * dayMs,
                    isPinned = false
                ),
                NoticeEntity(
                    id = 3,
                    title = "Society Bylaws: Tenant Move-In & NOC",
                    category = "BYLAW",
                    body = "Owners renting units must upload lease agreements and police verification within 7 days of move-in. Shift timings: 9 AM to 7 PM only.",
                    publishedBy = "Managing Committee",
                    publishedAt = now - 20 * dayMs,
                    isPinned = false
                )
            )
        )

        db.communicationDao().insertMessages(
            listOf(
                MessageLogEntity(
                    id = 1,
                    senderName = "Neha Iyer",
                    senderRole = "SECRETARY",
                    targetType = "ALL",
                    targetLabel = "All Active Residents",
                    channel = "WHATSAPP_GROUP",
                    templateUsed = "AGM Meeting Notice",
                    messageBody = "Reminder: Greenwood Terraces AGM is scheduled on Dec 20 at 10:30 AM in the Clubhouse Hall.",
                    sentAt = now - 2 * dayMs
                ),
                MessageLogEntity(
                    id = 2,
                    senderName = "Suresh Menon",
                    senderRole = "ACCOUNTANT",
                    targetType = "INDIVIDUAL",
                    targetLabel = "A-204 (Kabir Sharma)",
                    recipientPhone = "+919820330204",
                    channel = "WHATSAPP_DIRECT",
                    templateUsed = "Maintenance Due Reminder",
                    messageBody = "Dear Kabir, maintenance bill INV-2026-11-A204 (Rs.4,150 incl. late fee) is overdue. Kindly clear at the earliest.",
                    sentAt = now - 1 * dayMs
                )
            )
        )

        db.auditLogDao().insertAll(
            listOf(
                AuditLogEntity(
                    id = 1,
                    actorName = "Aarav Mehta",
                    actorRole = "SUPER_ADMIN",
                    action = "INITIALIZED_SOCIETY",
                    module = "Settings",
                    details = "Society master data and role permissions initialized in SQLite",
                    timestamp = now - 10 * dayMs
                ),
                AuditLogEntity(
                    id = 2,
                    actorName = "Neha Iyer",
                    actorRole = "SECRETARY",
                    action = "APPROVED_BOOKING",
                    module = "Bookings",
                    details = "Approved BKG-209 (Clubhouse Banquet Hall) for A-302",
                    timestamp = now - 4 * dayMs
                ),
                AuditLogEntity(
                    id = 3,
                    actorName = "Rajesh Kulkarni",
                    actorRole = "CHAIRMAN",
                    action = "ARCHIVED_HOUSE",
                    module = "Houses",
                    details = "Soft-archived B-401 (history and receipts preserved)",
                    timestamp = now - 3 * dayMs
                )
            )
        )
    }
}
