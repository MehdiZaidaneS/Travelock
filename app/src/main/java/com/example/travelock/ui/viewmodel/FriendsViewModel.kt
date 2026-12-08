package com.example.travelock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelock.data.repository.FriendsDetailsRepository
import com.example.travelock.ui.screens.friends.FriendRequestItem
import com.example.travelock.ui.screens.friends.FriendRowItem
import com.example.travelock.ui.screens.friends.FriendsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
    * Shared ViewModel for the dedicated Friends view (T-14, T-15) and Profile pending-request badge.
    * Scoped at TravelockNavGraph and reset on sign-out.
 */
class FriendsViewModel(
    private val repository: FriendsDetailsRepository = FriendsDetailsRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    fun syncWithAuthUser(userId: String?) {
        if (userId.isNullOrBlank()) {
            repository.clearCache()
            _uiState.value = FriendsUiState()
            return
        }
        if (userId != _uiState.value.userId) {
            repository.clearCache()
            _uiState.value = FriendsUiState(
                userId = userId,
                isLoading = true,
            )
            loadFriends(forceRefresh = false)
        }
    }

    fun refreshIncomingCount() {
        val currentUserId = _uiState.value.userId
        if (currentUserId.isBlank()) return

        viewModelScope.launch {
            try {
                val count = repository.getIncomingRequestCount()
                if (_uiState.value.userId == currentUserId) {
                    _uiState.update { it.copy(incomingRequestCount = count) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Keep existing count on transient network failure.
            }
        }
    }

    fun loadFriends(forceRefresh: Boolean = false) {
        val currentUserId = _uiState.value.userId
        if (currentUserId.isBlank()) return

        val showInitialLoading = _uiState.value.isAllEmpty && !forceRefresh
        _uiState.update {
            it.copy(
                isLoading = showInitialLoading,
                isRefreshing = !showInitialLoading,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val bundle = repository.loadFriendsBundle()
                if (_uiState.value.userId != currentUserId) return@launch

                _uiState.update { state ->
                    val friendRows = bundle.friends.map { friend ->
                        FriendRowItem(
                            friend = friend,
                            isActionInFlight = friend.friendshipId in state.inFlightIds,
                        )
                    }
                    val incomingItems = bundle.incoming.map { req ->
                        FriendRequestItem(
                            friendship = req,
                            otherUserId = req.requesterId,
                            profile = bundle.summaries[req.requesterId],
                            isActionInFlight = req.friendshipId in state.inFlightIds,
                        )
                    }
                    val outgoingItems = bundle.outgoing.map { req ->
                        FriendRequestItem(
                            friendship = req,
                            otherUserId = req.recipientId,
                            profile = bundle.summaries[req.recipientId],
                            isActionInFlight = req.friendshipId in state.inFlightIds,
                        )
                    }
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        friends = friendRows,
                        incomingRequests = incomingItems,
                        outgoingRequests = outgoingItems,
                        incomingRequestCount = incomingItems.size,
                        errorMessage = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (_uiState.value.userId != currentUserId) return@launch
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Unable to load friends. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun respondToRequest(
        friendshipId: String,
        accept: Boolean,
        onCompleted: () -> Unit = {},
    ) {
        val currentUserId = _uiState.value.userId
        if (currentUserId.isBlank() || friendshipId.isBlank()) return
        if (friendshipId in _uiState.value.inFlightIds) return

        markInFlight(friendshipId, inFlight = true)

        viewModelScope.launch {
            try {
                if (accept) {
                    repository.acceptFriendRequest(friendshipId)
                } else {
                    repository.declineFriendRequest(friendshipId)
                }
                if (_uiState.value.userId != currentUserId) return@launch

                _uiState.update {
                    it.copy(
                        snackbarMessage = if (accept) "Friend request accepted" else "Friend request declined",
                    )
                }
                loadFriends(forceRefresh = true)
                onCompleted()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (_uiState.value.userId != currentUserId) return@launch
                if (isAlreadyResolvedError(error)) {
                    _uiState.update {
                        it.copy(snackbarMessage = "This friend request was already handled.")
                    }
                    loadFriends(forceRefresh = true)
                    onCompleted()
                } else {
                    _uiState.update {
                        it.copy(snackbarMessage = "Could not update friend request. Please try again.")
                    }
                }
            } finally {
                if (_uiState.value.userId == currentUserId) {
                    markInFlight(friendshipId, inFlight = false)
                }
            }
        }
    }

    fun requestRemoveFriend(item: FriendRowItem) {
        if (item.friend.friendshipId in _uiState.value.inFlightIds) return
        _uiState.update { it.copy(pendingRemoval = item) }
    }

    fun dismissRemoveFriend() {
        _uiState.update { it.copy(pendingRemoval = null) }
    }

    fun confirmRemoveFriend(onRemoved: () -> Unit = {}) {
        val currentUserId = _uiState.value.userId
        val target = _uiState.value.pendingRemoval ?: return
        val friendshipId = target.friend.friendshipId

        _uiState.update { it.copy(pendingRemoval = null) }
        if (currentUserId.isBlank() || friendshipId.isBlank()) return
        if (friendshipId in _uiState.value.inFlightIds) return

        markInFlight(friendshipId, inFlight = true)

        viewModelScope.launch {
            try {
                val removed = repository.removeFriend(friendshipId)
                if (_uiState.value.userId != currentUserId) return@launch

                _uiState.update {
                    it.copy(
                        snackbarMessage = if (removed) {
                            "Removed ${target.displayName} from friends"
                        } else {
                            "This friend was already removed."
                        },
                    )
                }
                loadFriends(forceRefresh = true)
                onRemoved()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (_uiState.value.userId != currentUserId) return@launch
                _uiState.update {
                    it.copy(snackbarMessage = "Could not remove friend. Please try again.")
                }
            } finally {
                if (_uiState.value.userId == currentUserId) {
                    markInFlight(friendshipId, inFlight = false)
                }
            }
        }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun markInFlight(friendshipId: String, inFlight: Boolean) {
        _uiState.update { state ->
            val updated = if (inFlight) state.inFlightIds + friendshipId else state.inFlightIds - friendshipId
            state.copy(
                inFlightIds = updated,
                friends = state.friends.map { row ->
                    if (row.friend.friendshipId == friendshipId) row.copy(isActionInFlight = inFlight) else row
                },
                incomingRequests = state.incomingRequests.map { req ->
                    if (req.friendship.friendshipId == friendshipId) req.copy(isActionInFlight = inFlight) else req
                },
            )
        }
    }

    private fun isAlreadyResolvedError(error: Exception): Boolean {
        val message = error.message.orEmpty().lowercase()
        return "already" in message ||
            "not found" in message ||
            "no longer pending" in message ||
            "22023" in message ||
            "responded" in message
    }
}
