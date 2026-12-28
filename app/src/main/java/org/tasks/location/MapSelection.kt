package org.tasks.location

import kotlinx.coroutines.CancellationException
import org.tasks.data.entity.Place

/**
 * A map selection is already a valid location; reverse geocoding only supplies
 * optional address metadata. Keep the selected coordinates when it is unavailable.
 */
internal suspend fun Geocoder.resolveMapSelection(
    position: MapPosition,
    onGeocodingError: (Exception) -> Unit = {},
): Place {
    val resolved = try {
        reverseGeocode(position)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onGeocodingError(e)
        null
    }
    return resolved ?: Place(
        latitude = position.latitude,
        longitude = position.longitude,
    )
}
