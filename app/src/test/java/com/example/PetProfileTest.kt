package com.example

import com.example.data.model.EnergyLevel
import com.example.data.model.FavoredPlayStyle
import com.example.data.model.PetProfile
import com.example.data.model.PetSize
import com.example.data.model.isBirthMonth
import com.example.data.model.isBirthdayToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PetProfileTest {

    @Test
    fun `resolvedAgeYears prefers explicit age and falls back to ageYears`() {
        val withExplicitAge = PetProfile(
            name = "Sunny",
            breed = "Golden Retriever",
            age = 4L,
            ageYears = 2L,
            bio = "Friendly park buddy"
        )
        assertEquals(4L, withExplicitAge.resolvedAgeYears())

        val fallbackAge = PetProfile(
            name = "Milo",
            breed = "Corgi",
            age = null,
            ageYears = 3L,
            bio = "Loves short sprints"
        )
        assertEquals(3L, fallbackAge.resolvedAgeYears())
    }

    @Test
    fun `hasVerifiedDocs requires vaccineVerified plus document metadata`() {
        assertFalse(PetProfile(vaccineVerified = true, vaccinationDocProvided = false).hasVerifiedDocs())
        assertFalse(PetProfile(vaccineVerified = false, vaccinationDocProvided = true).hasVerifiedDocs())
        assertTrue(PetProfile(vaccineVerified = true, vaccinationDocProvided = true).hasVerifiedDocs())
        assertTrue(PetProfile(vaccineVerified = true, vaccinationDocName = "rabies.pdf").hasVerifiedDocs())
    }

    @Test
    fun `birthday helpers detect birth month and exact birthday`() {
        val reference = LocalDate.of(2026, 5, 14)
        assertTrue(isBirthMonth("2023-05-01", reference))
        assertFalse(isBirthMonth("2023-05-01", LocalDate.of(2026, 6, 1)))
        assertTrue(isBirthdayToday("2023-05-14", reference))
        assertFalse(isBirthdayToday("2023-05-15", reference))
        assertFalse(isBirthdayToday(null, reference))
    }

    @Test
    fun `enum helpers parse raw strings with safe defaults`() {
        assertEquals(PetSize.LARGE, PetSize.fromRaw("LARGE"))
        assertEquals(PetSize.MEDIUM, PetSize.fromRaw("UNKNOWN"))
        assertEquals(EnergyLevel.HIGH_ENERGY, EnergyLevel.fromRaw("HIGH_ENERGY"))
        assertEquals(EnergyLevel.MODERATE, EnergyLevel.fromRaw(null))
        assertTrue(FavoredPlayStyle.allLabels.contains("Parallel Sniff"))
    }
}
