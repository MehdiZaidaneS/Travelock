
package com.example.travelock.data.repository

import android.location.Location as AndroidLocation
import com.example.travelock.data.SupabaseProvider
import com.example.travelock.data.model.Location
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

class LocationRepository {

    private val supabase = SupabaseProvider.client

    // Get one location
    suspend fun getLocation(locationId: String): Location? {
        require(locationId.isNotBlank()) {
            "Location ID cannot be blank."
        }

        return supabase.from("locations")
            .select {
                filter {
                    eq("location_id", locationId)
                }
            }
            .decodeSingleOrNull<Location>()
    }

    // Get all locations
    suspend fun getLocations(): List<Location> {
        return supabase.from("locations")
            .select()
            .decodeList<Location>()
    }

    // Sort locations based on distance from the user's current position
    private fun sortLocationsByDistance(
        locations: List<Location>,
        userLatitude: Double,
        userLongitude: Double
    ): List<Location> {

        return locations.sortedBy { location ->

            val results = FloatArray(1)
            AndroidLocation.distanceBetween(
                userLatitude,
                userLongitude,
                location.latitude,
                location.longitude,
                results
            )
            results[0]
        }
    }

    // Include the complete destination list for each matching location.
    suspend fun searchLocations(
        query: String,
        userLatitude: Double? = null,
        userLongitude: Double? = null
    ): List<Location> {

        val searchTerm = query.trim()

        val locationsWithDestinations = supabase.from("locations")
            .select(Columns.raw("*,destinations(*)"))
            .decodeList<Location>()
            .filter { location ->
                location.name.contains(searchTerm, ignoreCase = true) ||
                    location.destinations.any { it.name.contains(searchTerm, ignoreCase = true) }
            }

        // Sort by distance if coordinates are available
        if (userLatitude != null && userLongitude != null) {
            return sortLocationsByDistance(
                locationsWithDestinations,
                userLatitude,
                userLongitude
            )
        }

        return locationsWithDestinations
    }
}
