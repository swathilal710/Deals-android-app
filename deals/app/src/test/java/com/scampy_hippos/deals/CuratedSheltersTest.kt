package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.MapPlace
import com.scampy_hippos.deals.data.model.MapPlaceKind
import com.scampy_hippos.deals.data.places.confidentialShelterLines
import com.scampy_hippos.deals.data.places.curatedShelters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the hand-entered shelter list against typos when it's edited. */
class CuratedSheltersTest {

    private val phonePattern = Regex("""^(1-\d{3}|\d{3})-\d{3}-\d{4}$""")

    @Test
    fun `every pinned shelter is inside Edmonton`() {
        curatedShelters.forEach {
            assertTrue(it.name, it.latitude in 53.39..53.72 && it.longitude in -113.72..-113.27)
        }
    }

    @Test
    fun `every pinned shelter has an address, a valid phone number and who it serves`() {
        curatedShelters.forEach {
            assertTrue(it.name, it.address.isNotBlank())
            assertTrue("${it.name}: ${it.phone}", phonePattern.matches(it.phone))
            assertTrue(it.name, it.serves.isNotBlank())
            assertEquals(MapPlaceKind.SHELTER, it.kind)
        }
    }

    @Test
    fun `shelter ids are unique (they key the map pins)`() {
        assertEquals(curatedShelters.size, curatedShelters.map { it.id }.toSet().size)
    }

    @Test
    fun `every phone-only shelter has a valid number`() {
        assertTrue(confidentialShelterLines.isNotEmpty())
        confidentialShelterLines.forEach {
            assertTrue("${it.name}: ${it.phone}", phonePattern.matches(it.phone))
            assertTrue(it.name, it.serves.isNotBlank())
        }
    }

    @Test
    fun `confidential shelters are never also pinned`() {
        val pinned = curatedShelters.map { it.name.substringBefore(" (").lowercase() }.toSet()
        confidentialShelterLines.forEach {
            assertTrue(it.name, it.name.substringBefore(" (").lowercase() !in pinned)
        }
    }

    @Test
    fun `a pin's label shows who it serves and the number`() {
        val place = MapPlace("x", "Test", 53.5, -113.5, MapPlaceKind.SHELTER, phone = "780-000-0000", serves = "Women · 24/7")
        assertEquals("Women · 24/7 · 780-000-0000", place.details)
        assertEquals("780-000-0000", place.copy(serves = "").details)
    }
}
