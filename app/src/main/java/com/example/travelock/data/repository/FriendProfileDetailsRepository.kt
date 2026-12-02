package com.example.travelock.data.repository

import com.example.travelock.data.model.FriendTravelProfile
import com.example.travelock.data.model.Location
import com.example.travelock.data.model.ProfileSummary
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

sealed interface FriendProfileLoadResult {
    data class Loaded(
        val summary: ProfileSummary?,
        val travelProfile: FriendTravelProfile?,
        val allLocations: List<Location>,
    ) : FriendProfileLoadResult

    data class NoAccess(
        val summary: ProfileSummary?,
    ) : FriendProfileLoadResult
}

/**
 * Composes existing live ProfileRepository and LocationRepository for FriendProfileScreen
 * without modifying any teammate backend repositories.
 */
class FriendProfileDetailsRepository(
    private val profileRepository: ProfileRepository = ProfileRepository(),
    private val locationRepository: LocationRepository = LocationRepository(),
) {
    suspend fun loadFriendProfile(friendUserId: String): FriendProfileLoadResult = coroutineScope {
        require(friendUserId.isNotBlank()) { "Friend user ID cannot be blank." }

        val summaryDeferred = async {
            safeCall(null) { profileRepository.getProfileSummary(friendUserId) }
        }

        val travelProfile = try {
            profileRepository.getFriendTravelProfile(friendUserId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: PostgrestRestException) {
            if (isAccessDenied(error)) {
                return@coroutineScope FriendProfileLoadResult.NoAccess(
                    summary = summaryDeferred.await(),
                )
            }
            throw error
        }

        val locationsDeferred = async {
            safeCall(emptyList()) { locationRepository.searchLocations("") }
        }

        val summary = travelProfile?.profile ?: summaryDeferred.await()
        val allLocations = locationsDeferred.await()

        FriendProfileLoadResult.Loaded(
            summary = summary,
            travelProfile = travelProfile,
            allLocations = allLocations,
        )
    }

    private fun isAccessDenied(error: PostgrestRestException): Boolean {
        if (error.code == "42501") return true
        val message = error.message.orEmpty().lowercase()
        return "42501" in message || "accepted friendship" in message
    }

    private suspend fun <T> safeCall(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        fallback
    }
}
