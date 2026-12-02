package com.example.travelock.ui.screens.profile

import com.example.travelock.data.model.Location
import com.example.travelock.data.model.User
import com.example.travelock.data.model.UserAchievement
import com.example.travelock.data.model.UserUnlock
import java.time.Instant

data class FriendProfileUiState(
    val friendUserId: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val displayName: String = "Traveler",
    val username: String = "",
    val profileImage: String = "",
    val hasAccess: Boolean = true,
    val unlocks: List<UserUnlock> = emptyList(),
    val achievements: List<UserAchievement> = emptyList(),
    val allLocations: List<Location> = emptyList(),
    val errorMessage: String? = null,
) {
    fun toDisplayUser(): User = User(
        userId = friendUserId,
        username = username,
        name = displayName,
        email = "",
        profileImage = profileImage,
        createdAt = Instant.EPOCH,
    )
}
