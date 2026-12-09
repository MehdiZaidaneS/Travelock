package com.example.travelock.data.repository

import com.example.travelock.data.model.FriendListItem
import com.example.travelock.data.model.Friendship
import com.example.travelock.data.model.ProfileSummary
import com.example.travelock.ui.screens.feed.RelationshipStatus
import com.example.travelock.ui.screens.feed.UserSearchResultItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class FriendsBundle(
    val friends: List<FriendListItem>,
    val incoming: List<Friendship>,
    val outgoing: List<Friendship>,
    val summaries: Map<String, ProfileSummary?>,
    val suggestedProfiles: List<ProfileSummary>,
)

/**
 * Composes existing live FriendshipRepository and ProfileRepository for the dedicated Friends view
 * without modifying any teammate backend repositories.
 */
class FriendsDetailsRepository(
    private val friendshipRepository: FriendshipRepository = FriendshipRepository(),
    private val profileRepository: ProfileRepository = ProfileRepository(),
) {
    private val profileCache = mutableMapOf<String, ProfileSummary?>()

    fun clearCache() {
        profileCache.clear()
    }

    suspend fun loadFriendsBundle(): FriendsBundle = coroutineScope {
        val friendsDeferred = async { friendshipRepository.getMyFriends() }
        val incomingDeferred = async { friendshipRepository.getIncomingFriendRequests() }
        val outgoingDeferred = async { friendshipRepository.getOutgoingFriendRequests() }
        val suggestedDeferred = async {
            try {
                profileRepository.getSuggestedProfiles(limit = 10)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyList()
            }
        }

        val friends = friendsDeferred.await()
        val incoming = incomingDeferred.await()
        val outgoing = outgoingDeferred.await()
        val suggested = suggestedDeferred.await()

        val neededUserIds = (incoming.map { it.requesterId } + outgoing.map { it.recipientId })
            .filter { it.isNotBlank() }
            .distinct()

        val summaries = mutableMapOf<String, ProfileSummary?>()
        for (userId in neededUserIds) {
            summaries[userId] = resolveProfileSummary(userId)
        }

        FriendsBundle(
            friends = friends,
            incoming = incoming,
            outgoing = outgoing,
            summaries = summaries,
            suggestedProfiles = suggested,
        )
    }

    suspend fun searchUsersWithStatus(
        query: String,
        friendIds: Set<String>,
        incomingByRequester: Map<String, String>,
        outgoingRecipientIds: Set<String>,
    ): List<UserSearchResultItem> {
        val profiles = profileRepository.searchProfiles(query)
        return profiles.map { profile ->
            val status = when {
                profile.userId in friendIds -> RelationshipStatus.FRIENDS
                profile.userId in outgoingRecipientIds -> RelationshipStatus.OUTGOING_PENDING
                profile.userId in incomingByRequester -> RelationshipStatus.INCOMING_PENDING
                else -> RelationshipStatus.NONE
            }
            UserSearchResultItem(
                profile = profile,
                relationshipStatus = status,
                incomingRequestId = incomingByRequester[profile.userId],
            )
        }
    }

    suspend fun getIncomingRequestCount(): Int =
        friendshipRepository.getIncomingFriendRequests().size

    suspend fun sendFriendRequest(targetUserId: String) {
        friendshipRepository.sendFriendRequest(targetUserId)
    }

    suspend fun acceptFriendRequest(friendshipId: String) {
        friendshipRepository.acceptFriendRequest(friendshipId)
    }

    suspend fun declineFriendRequest(friendshipId: String) {
        friendshipRepository.rejectFriendRequest(friendshipId)
    }

    suspend fun removeFriend(friendshipId: String): Boolean =
        friendshipRepository.removeFriend(friendshipId)

    private suspend fun resolveProfileSummary(userId: String): ProfileSummary? {
        if (profileCache.containsKey(userId)) {
            return profileCache[userId]
        }
        val summary = try {
            profileRepository.getProfileSummary(userId)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (summary != null) {
            profileCache[userId] = summary
        }
        return summary
    }
}
