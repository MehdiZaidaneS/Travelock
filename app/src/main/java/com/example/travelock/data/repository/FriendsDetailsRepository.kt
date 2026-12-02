package com.example.travelock.data.repository

import com.example.travelock.data.model.FriendListItem
import com.example.travelock.data.model.Friendship
import com.example.travelock.data.model.ProfileSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class FriendsBundle(
    val friends: List<FriendListItem>,
    val incoming: List<Friendship>,
    val outgoing: List<Friendship>,
    val summaries: Map<String, ProfileSummary?>,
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

        val friends = friendsDeferred.await()
        val incoming = incomingDeferred.await()
        val outgoing = outgoingDeferred.await()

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
        )
    }

    suspend fun getIncomingRequestCount(): Int =
        friendshipRepository.getIncomingFriendRequests().size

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
