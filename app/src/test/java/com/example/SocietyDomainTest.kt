package com.example

import com.example.data.model.*
import com.example.data.security.PasswordHasher
import org.junit.Assert.*
import org.junit.Test

class SocietyDomainTest {

    @Test
    fun `password hashing produces salted pbkdf2 hash and verifies accurately`() {
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash = PasswordHasher.hashPassword("civic1234", salt1)
        assertTrue(PasswordHasher.verifyPassword("civic1234", salt1, hash))
        assertFalse(PasswordHasher.verifyPassword("wrong", salt1, hash))
        assertFalse(PasswordHasher.verifyPassword("civic1234", salt2, hash))
    }

    @Test
    fun `domain enums parse safely with sensible defaults`() {
        assertEquals(UserRole.COMMITTEE_MEMBER, UserRole.fromString("committee_member"))
        assertEquals(HouseStatus.RENTED, HouseStatus.fromString("RENTED"))
        assertEquals(BillStatus.OVERDUE, BillStatus.fromString("overdue"))
        assertEquals(BookingStatus.APPROVED, BookingStatus.fromString("APPROVED"))
        assertEquals(ComplaintStatus.IN_PROGRESS, ComplaintStatus.fromString("in_progress"))
    }
}
