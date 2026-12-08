package com.example.travelock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelock.data.repository.FriendProfileDetailsRepository
import com.example.travelock.data.repository.FriendProfileLoadResult
import com.example.travelock.ui.screens.profile.FriendProfileUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
     * Loads real achievements and unlocked destinations for a friend's profile (T-12, T-13).
    * Distinguishes non-friend access denial (42501) from transient network errors.
 */
class FriendProfileViewModel(
    private val repository: FriendProfileDetailsRepository = FriendProfileDetailsRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendProfileUiState())
    val uiState: StateFlow<FriendProfileUiState> = _uiState.asStateFlow()

    fun loadFriend(friendUserId: String, forceRefresh: Boolean = false) {
        if (friendUserId.isBlank()) return

        val current = _uiState.value
        val isNewFriend = current.friendUserId != friendUserId
        if (!isNewFriend && !forceRefresh && !current.isLoading && current.errorMessage == null) {
            return
        }

        if (isNewFriend) {
            _uiState.value = FriendProfileUiState(
                friendUserId = friendUserId,
                isLoading = true,
            )
        } else {
            val showInitialLoading = current.unlocks.isEmpty() && current.achievements.isEmpty() && current.hasAccess && !forceRefresh
            _uiState.update {
                it.copy(
                    isLoading = showInitialLoading,
                    isRefreshing = !showInitialLoading,
                    errorMessage = null,
                )
            }
        }

        viewModelScope.launch {
            try {
                when (val result = repository.loadFriendProfile(friendUserId)) {
                    is FriendProfileLoadResult.NoAccess -> {
                        if (_uiState.value.friendUserId != friendUserId) return@launch
                        val summary = result.summary
                        _uiState.value = FriendProfileUiState(
                            friendUserId = friendUserId,
                            isLoading = false,
                            isRefreshing = false,
                            displayName = summary?.name?.takeIf { it.isNotBlank() }
                                ?: summary?.username?.takeIf { it.isNotBlank() }
                                ?: "Traveler",
                            username = summary?.username.orEmpty(),
                            profileImage = summary?.profileImage.orEmpty(),
                            hasAccess = false,
                            unlocks = emptyList(),
                            achievements = emptyList(),
                            allLocations = emptyList(),
                            errorMessage = null,
                        )
                    }

                    is FriendProfileLoadResult.Loaded -> {
                        if (_uiState.value.friendUserId != friendUserId) return@launch
                        val summary = result.summary
                        val travelProfile = result.travelProfile
                        _uiState.value = FriendProfileUiState(
                            friendUserId = friendUserId,
                            isLoading = false,
                            isRefreshing = false,
                            displayName = summary?.name?.takeIf { it.isNotBlank() }
                                ?: summary?.username?.takeIf { it.isNotBlank() }
                                ?: "Traveler",
                            username = summary?.username.orEmpty(),
                            profileImage = summary?.profileImage.orEmpty(),
                            hasAccess = true,
                            unlocks = travelProfile?.unlocks.orEmpty(),
                            achievements = travelProfile?.achievements.orEmpty(),
                            allLocations = result.allLocations,
                            errorMessage = null,
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (_uiState.value.friendUserId != friendUserId) return@launch
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Unable to load friend's profile. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun clear() {
        _uiState.value = FriendProfileUiState()
    }
}
