package org.tasks.location

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import org.tasks.data.entity.Place
import java.io.IOException

class MapSelectionTest {
    private val point = MapPosition(latitude = 48.0, longitude = 4.0)

    @Test
    fun keepsResolvedAddress() = runBlocking {
        val place = Place(name = "Example", latitude = 48.0, longitude = 4.0)
        assertSame(place, geocoder { place }.resolveMapSelection(point))
    }

    @Test
    fun missingAddressKeepsSelectedCoordinates() = runBlocking {
        val place = geocoder { null }.resolveMapSelection(point)
        assertEquals(point.latitude, place.latitude, 0.0)
        assertEquals(point.longitude, place.longitude, 0.0)
        assertNull(place.address)
    }

    @Test
    fun networkErrorStillAllowsSelection() = runBlocking {
        val error = IOException("Reverse geocoding unavailable")
        var reported: Exception? = null
        val place = geocoder { throw error }.resolveMapSelection(point) { reported = it }
        assertSame(error, reported)
        assertEquals(point.latitude, place.latitude, 0.0)
        assertEquals(point.longitude, place.longitude, 0.0)
        assertNull(place.address)
    }

    @Test
    fun cancellationIsNotConvertedToLocation() = runBlocking {
        val error = CancellationException("Selection cancelled")
        try {
            geocoder { throw error }.resolveMapSelection(point) {
                fail("Cancellation must not be reported as a geocoding error")
            }
            fail("Expected cancellation")
        } catch (e: CancellationException) {
            assertSame(error, e)
        }
    }

    private fun geocoder(resolve: suspend () -> Place?): Geocoder = object : Geocoder {
        override suspend fun reverseGeocode(mapPosition: MapPosition): Place? = resolve()
    }
}
