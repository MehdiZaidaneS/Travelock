package com.example.travelock.ui.screens.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.travelock.ui.components.ProfilePhotoAvatar
import com.example.travelock.ui.components.TravelerDiscoveryRow
import com.example.travelock.ui.components.TravelockSearchBar
import com.example.travelock.ui.components.formatRelativeTimestamp
import com.example.travelock.ui.components.primaryActionColors

/**
 * Dedicated Friends view (T-14, T-15):
 * - Displays incoming requests (Accept / Decline), outgoing requests (Pending), and accepted friends.
 * - Supports opening any friend's profile and removing friends with confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    uiState: FriendsUiState,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onOpenFriendProfile: (String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRequestRemoveFriend: (FriendRowItem) -> Unit,
    onConfirmRemoveFriend: () -> Unit,
    onDismissRemoveFriend: () -> Unit,
) {
    uiState.pendingRemoval?.let { target ->
        val handle = if (target.username.isNotBlank()) " (@${target.username})" else ""
        AlertDialog(
            onDismissRequest = onDismissRemoveFriend,
            title = { Text("Remove friend?") },
            text = {
                Text(
                    "Remove ${target.displayName}$handle from your friends? " +
                        "You'll need a new request to be friends again."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmRemoveFriend,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRemoveFriend) {
                    Text("Cancel")
                }
            },
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            uiState.isLoading && uiState.isAllEmpty -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading friends...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            uiState.errorMessage != null && uiState.isAllEmpty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRefresh, colors = primaryActionColors()) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Friends & Requests",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = onRefresh,
                                enabled = !uiState.isLoading && !uiState.isRefreshing,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh friends",
                                )
                            }
                        }
                    }

                    if (!uiState.errorMessage.isNullOrBlank() && !uiState.isAllEmpty) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onRefresh) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TravelockSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholderText = "Search travelers...",
                        )
                    }

                    if (uiState.searchQuery.isNotBlank()) {
                        when {
                            uiState.isSearching -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Searching travelers...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            !uiState.searchError.isNullOrBlank() -> {
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                        ),
                                    ) {
                                        Text(
                                            text = uiState.searchError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }

                            uiState.searchResults.isEmpty() -> {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                        ),
                                    ) {
                                        Text(
                                            text = "No travelers found for \"${uiState.searchQuery.trim()}\".",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(14.dp),
                                        )
                                    }
                                }
                            }

                            else -> {
                                item {
                                    Text(
                                        text = "Search results (${uiState.searchResults.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                items(
                                    items = uiState.searchResults,
                                    key = { "friends-search-${it.profile.userId}" },
                                ) { result ->
                                    val busy = result.profile.userId in uiState.inFlightIds ||
                                        (result.incomingRequestId != null && result.incomingRequestId in uiState.inFlightIds)
                                    TravelerDiscoveryRow(
                                        profile = result.profile,
                                        relationshipStatus = result.relationshipStatus,
                                        isActionInFlight = busy,
                                        onOpenProfile = { onOpenFriendProfile(result.profile.userId) },
                                        onAddFriend = { onSendFriendRequest(result.profile.userId) },
                                        onAcceptRequest = {
                                            result.incomingRequestId?.let(onAcceptRequest)
                                        },
                                    )
                                }
                            }
                        }
                    } else if (uiState.isAllEmpty) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No friends yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Search for travelers in the Feed tab to connect and share journeys.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        // Incoming Requests Section
                        if (uiState.incomingRequests.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Requests received (${uiState.incomingRequests.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            items(
                                items = uiState.incomingRequests,
                                key = { "in-${it.friendship.friendshipId}" },
                            ) { item ->
                                IncomingRequestCard(
                                    item = item,
                                    onClick = { onOpenFriendProfile(item.otherUserId) },
                                    onAccept = { onAcceptRequest(item.friendship.friendshipId) },
                                    onDecline = { onDeclineRequest(item.friendship.friendshipId) },
                                )
                            }
                        }

                        // Outgoing Requests Section (display-only "Pending")
                        if (uiState.outgoingRequests.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Requests sent (${uiState.outgoingRequests.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            items(
                                items = uiState.outgoingRequests,
                                key = { "out-${it.friendship.friendshipId}" },
                            ) { item ->
                                OutgoingRequestCard(
                                    item = item,
                                    onClick = { onOpenFriendProfile(item.otherUserId) },
                                )
                            }
                        }

                        // Accepted Friends Section
                        item {
                            Text(
                                text = "Friends (${uiState.friends.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        if (uiState.friends.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ),
                                ) {
                                    Text(
                                        text = "No accepted friends yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        } else {
                            items(
                                items = uiState.friends,
                                key = { "friend-${it.friend.friendshipId}" },
                            ) { item ->
                                FriendItemCard(
                                    item = item,
                                    onClick = { onOpenFriendProfile(item.friend.userId) },
                                    onRemoveClick = { onRequestRemoveFriend(item) },
                                )
                            }
                        }

                        // Suggested Travelers Section
                        if (uiState.suggestedProfiles.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Suggested travelers",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(
                                items = uiState.suggestedProfiles,
                                key = { "friends-suggested-${it.profile.userId}" },
                            ) { suggestion ->
                                TravelerDiscoveryRow(
                                    profile = suggestion.profile,
                                    relationshipStatus = suggestion.relationshipStatus,
                                    isActionInFlight = suggestion.profile.userId in uiState.inFlightIds,
                                    onOpenProfile = { onOpenFriendProfile(suggestion.profile.userId) },
                                    onAddFriend = { onSendFriendRequest(suggestion.profile.userId) },
                                    onAcceptRequest = {},
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingRequestCard(
    item: FriendRequestItem,
    onClick: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val user = remember(item.otherUserId, item.displayName, item.username, item.profileImage) {
        item.toDisplayUser()
    }
    val sentTime = remember(item.friendship.createdAt) {
        formatRelativeTimestamp(item.friendship.createdAt)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !item.isActionInFlight, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfilePhotoAvatar(user = user, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.username.isNotBlank()) {
                        Text(
                            text = "@${item.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "Requested $sentTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onAccept,
                    enabled = !item.isActionInFlight,
                    colors = primaryActionColors(),
                    modifier = Modifier.weight(1f),
                ) {
                    if (item.isActionInFlight) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Accept")
                    }
                }
                OutlinedButton(
                    onClick = onDecline,
                    enabled = !item.isActionInFlight,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Decline")
                }
            }
        }
    }
}

@Composable
private fun OutgoingRequestCard(
    item: FriendRequestItem,
    onClick: () -> Unit,
) {
    val user = remember(item.otherUserId, item.displayName, item.username, item.profileImage) {
        item.toDisplayUser()
    }
    val sentTime = remember(item.friendship.createdAt) {
        formatRelativeTimestamp(item.friendship.createdAt)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePhotoAvatar(user = user, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.username.isNotBlank()) {
                    Text(
                        text = "@${item.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Sent $sentTime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = "Pending",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun FriendItemCard(
    item: FriendRowItem,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val user = remember(item.friend.userId, item.displayName, item.username, item.profileImage) {
        item.toDisplayUser()
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !item.isActionInFlight, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePhotoAvatar(user = user, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.username.isNotBlank()) {
                    Text(
                        text = "@${item.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(
                onClick = onRemoveClick,
                enabled = !item.isActionInFlight,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                if (item.isActionInFlight) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Remove")
                }
            }
        }
    }
}
