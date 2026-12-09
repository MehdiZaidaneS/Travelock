package com.example.travelock.ui.screens.friends

import com.example.travelock.data.model.FriendListItem
import com.example.travelock.data.model.Friendship
import com.example.travelock.data.model.ProfileSummary
import com.example.travelock.data.model.User
import com.example.travelock.ui.screens.feed.UserSearchResultItem
import java.time.Instant

data class FriendRequestItem(
    val friendship: Friendship,
    val otherUserId: String,
    val profile: ProfileSummary? = null,
    val isActionInFlight: Boolean = false,
) {
    val displayName: String
        get() = profile?.name?.takeIf { it.isNotBlank() }
            ?: profile?.username?.takeIf { it.isNotBlank() }
            ?: "Traveler"

    val username: String
        get() = profile?.username.orEmpty()

    val profileImage: String
        get() = profile?.profileImage.orEmpty()

    fun toDisplayUser(): User = User(
        userId = otherUserId,
        username = username,
        name = displayName,
        email = "",
        profileImage = profileImage,
        createdAt = friendship.createdAt,
    )
}

data class FriendRowItem(
    val friend: FriendListItem,
    val isActionInFlight: Boolean = false,
) {
    val displayName: String
        get() = friend.profile?.name?.takeIf { it.isNotBlank() }
            ?: friend.profile?.username?.takeIf { it.isNotBlank() }
            ?: "Traveler"

    val username: String
        get() = friend.profile?.username.orEmpty()

    val profileImage: String
        get() = friend.profile?.profileImage.orEmpty()

    fun toDisplayUser(): User = User(
        userId = friend.userId,
        username = username,
        name = displayName,
        email = "",
        profileImage = profileImage,
        createdAt = Instant.EPOCH,
    )
}

data class FriendsUiState(
    val userId: String = "",
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val friends: List<FriendRowItem> = emptyList(),
    val incomingRequests: List<FriendRequestItem> = emptyList(),
    val outgoingRequests: List<FriendRequestItem> = emptyList(),
    val suggestedProfiles: List<UserSearchResultItem> = emptyList(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<UserSearchResultItem> = emptyList(),
    val searchError: String? = null,
    val incomingRequestCount: Int = 0,
    val inFlightIds: Set<String> = emptySet(),
    val pendingRemoval: FriendRowItem? = null,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
) {
    val isAllEmpty: Boolean
        get() = friends.isEmpty() && incomingRequests.isEmpty() && outgoingRequests.isEmpty() && suggestedProfiles.isEmpty()
}
