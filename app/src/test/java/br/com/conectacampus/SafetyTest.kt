package br.com.conectacampus

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.DriverApplication
import br.com.conectacampus.model.DriverStatus
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.ItemStatus
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.Safety
import br.com.conectacampus.model.TrustLevel
import br.com.conectacampus.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SafetyTest {
    private val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 3, 12, 0, 0) }.timeInMillis
    private fun date(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { set(y, m - 1, d, 12, 0, 0) }.timeInMillis

    private val adult = date(2003, 5, 14)
    private val validApp = DriverApplication(
        cnhNumber = "12345678900", cnhCategory = "B", cnhExpiry = date(2029, 1, 1), firstLicenseYear = 2022,
        vehicle = Vehicle("Onix", "Prata", "RIO2A18"), acceptedTerms = true,
    )

    @Test fun cnhCheckDigits() {
        assertTrue(Safety.isValidCnh("12345678900"))
        assertTrue(Safety.isValidCnh("246.813.579-82"))
        assertFalse(Safety.isValidCnh("12345678901"))
        assertFalse(Safety.isValidCnh("11111111111"))
        assertFalse(Safety.isValidCnh("1234"))
    }

    @Test fun plates() {
        assertTrue(Safety.isValidPlate("RIO2A18"))
        assertTrue(Safety.isValidPlate("abc-1234"))
        assertFalse(Safety.isValidPlate("AB12345"))
        assertEquals("ABC-1234", Safety.formatPlate("abc1234"))
        assertEquals("RIO2A18", Safety.formatPlate("rio2a18"))
    }

    @Test fun ageCountsBirthday() {
        assertEquals(16, Safety.age(date(2009, 12, 4), now)) // faz 17 amanhã
        assertEquals(17, Safety.age(date(2009, 12, 3), now))
        assertEquals(26, Safety.age(date(2000, 2, 29), now)) // ano bissexto
        assertEquals(18, Safety.age(date(2008, 12, 3), now))
        assertEquals(-1, Safety.age(0, now))
    }

    @Test fun institutionalEmail() {
        assertTrue(Safety.isInstitutionalEmail("ana@aluno.ufmg.edu.br"))
        assertTrue(Safety.isInstitutionalEmail("alex@campus.edu"))
        assertFalse(Safety.isInstitutionalEmail("ana@gmail.com"))
    }

    @Test fun driverValidation() {
        assertNull(Safety.validateDriver(validApp, adult, now))
        assertNotNull(Safety.validateDriver(validApp, date(2010, 1, 1), now)) // menor de idade
        assertNotNull(Safety.validateDriver(validApp.copy(cnhNumber = "12345678901"), adult, now))
        assertNotNull(Safety.validateDriver(validApp.copy(cnhCategory = "A"), adult, now)) // só moto
        assertNotNull(Safety.validateDriver(validApp.copy(cnhExpiry = date(2025, 1, 1)), adult, now)) // vencida
        assertNotNull(Safety.validateDriver(validApp.copy(firstLicenseYear = 2026), adult, now)) // permissão para dirigir
        assertNotNull(Safety.validateDriver(validApp.copy(vehicle = validApp.vehicle.copy(plate = "XX")), adult, now))
        assertNotNull(Safety.validateDriver(validApp.copy(acceptedTerms = false), adult, now))
    }

    @Test fun onlyApprovedDriversPublishRides() {
        val student = Profile("me", studentVerified = true)
        assertNotNull(Safety.publishBlock(ItemKind.RIDE, student))
        assertNotNull(Safety.publishBlock(ItemKind.RIDE, student.copy(driverStatus = DriverStatus.PENDING)))
        assertNull(Safety.publishBlock(ItemKind.RIDE, student.copy(driverStatus = DriverStatus.APPROVED)))
        assertNull(Safety.publishBlock(ItemKind.MARKET, Profile("me")))
    }

    @Test fun ridePassengersMustBeVerifiedAdults() {
        val ride = CampusItem("r", ItemKind.RIDE, authorId = "d", startsAt = now + 60_000, capacity = 3)
        val driver = Profile("d", studentVerified = true, driverStatus = DriverStatus.APPROVED)
        val ok = Profile("me", studentVerified = true, birthDate = adult)
        assertNull(Safety.joinBlock(ride, ok, driver, blockedByMe = false, now = now))
        assertNotNull(Safety.joinBlock(ride, ok.copy(studentVerified = false), driver, false, now))
        assertNotNull(Safety.joinBlock(ride, ok.copy(birthDate = date(2010, 1, 1)), driver, false, now))
        assertNotNull(Safety.joinBlock(ride, ok.copy(birthDate = 0), driver, false, now))
        assertNotNull(Safety.joinBlock(ride, ok, driver.copy(driverStatus = DriverStatus.NONE), false, now))
        assertNotNull(Safety.joinBlock(ride, ok, driver, blockedByMe = true, now = now))
        // Fora das caronas, menores podem participar de eventos.
        assertNull(Safety.joinBlock(ride.copy(kind = ItemKind.EVENT), Profile("me"), driver, false, now))
    }

    @Test fun ratingOnlyAfterRideAndOnce() {
        val past = CampusItem("r", ItemKind.RIDE, authorId = "d", startsAt = now - 60_000, participants = mapOf("me" to "Eu"))
        assertTrue(Safety.canRate(past, "me", alreadyRated = false, now = now))
        assertFalse(Safety.canRate(past, "me", alreadyRated = true, now = now))
        assertFalse(Safety.canRate(past, "outro", alreadyRated = false, now = now))
        assertFalse(Safety.canRate(past.copy(startsAt = now + 60_000), "me", false, now))
        assertTrue(Safety.canRate(past.copy(startsAt = now + 60_000, status = ItemStatus.DONE), "me", false, now))
    }

    @Test fun trustLevels() {
        assertEquals(TrustLevel.BASIC, Profile().trust)
        assertEquals(TrustLevel.STUDENT, Profile(studentVerified = true).trust)
        assertEquals(TrustLevel.DRIVER, Profile(studentVerified = true, driverStatus = DriverStatus.APPROVED).trust)
    }
}
