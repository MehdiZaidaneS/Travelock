package com.example.travelock.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.travelock.data.model.ProfileSummary
import com.example.travelock.data.model.User
import com.example.travelock.ui.screens.feed.RelationshipStatus
import java.time.Instant

/**
 * Shared full-width traveler card used for search results and suggested profiles
 * on both FriendsScreen and FeedScreen.
 */
@Composable
fun TravelerDiscoveryRow(
    profile: ProfileSummary,
    relationshipStatus: RelationshipStatus,
    isActionInFlight: Boolean = false,
    onOpenProfile: () -> Unit,
    onAddFriend: () -> Unit,
    onAcceptRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = profile.name.takeIf { it.isNotBlank() }
        ?: profile.username.takeIf { it.isNotBlank() }
        ?: "Traveler"
    val user = remember(profile.userId, displayName, profile.username, profile.profileImage) {
        User(
            userId = profile.userId,
            username = profile.username,
            name = displayName,
            email = "",
            profileImage = profile.profileImage,
            createdAt = Instant.EPOCH,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isActionInFlight, onClick = onOpenProfile),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePhotoAvatar(user = user, size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (profile.username.isNotBlank()) {
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            when (relationshipStatus) {
                RelationshipStatus.FRIENDS -> {
                    OutlinedButton(
                        onClick = onOpenProfile,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp),
                        )
                        Text("Friends")
                    }
                }

                RelationshipStatus.OUTGOING_PENDING -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassEmpty,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp),
                        )
                        Text("Requested")
                    }
                }

                RelationshipStatus.INCOMING_PENDING -> {
                    Button(
                        onClick = onAcceptRequest,
                        enabled = !isActionInFlight,
                        colors = primaryActionColors(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        if (isActionInFlight) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Accept")
                        }
                    }
                }

                RelationshipStatus.NONE -> {
                    Button(
                        onClick = onAddFriend,
                        enabled = !isActionInFlight,
                        colors = primaryActionColors(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        if (isActionInFlight) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 4.dp),
                            )
                            Text("Add")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact horizontal suggestion card used in FeedScreen's suggested travelers carousel.
 */
@Composable
fun SuggestedTravelerCard(
    profile: ProfileSummary,
    relationshipStatus: RelationshipStatus,
    isActionInFlight: Boolean = false,
    onOpenProfile: () -> Unit,
    onAddFriend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = profile.name.takeIf { it.isNotBlank() }
        ?: profile.username.takeIf { it.isNotBlank() }
        ?: "Traveler"
    val user = remember(profile.userId, displayName, profile.username, profile.profileImage) {
        User(
            userId = profile.userId,
            username = profile.username,
            name = displayName,
            email = "",
            profileImage = profile.profileImage,
            createdAt = Instant.EPOCH,
        )
    }

    Card(
        modifier = modifier
            .width(152.dp)
            .clickable(enabled = !isActionInFlight, onClick = onOpenProfile),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ProfilePhotoAvatar(user = user, size = 48.dp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (profile.username.isNotBlank()) {
                Text(
                    text = "@${profile.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            when (relationshipStatus) {
                RelationshipStatus.OUTGOING_PENDING -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text("Requested", maxLines = 1)
                    }
                }

                RelationshipStatus.FRIENDS -> {
                    OutlinedButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text("Friends", maxLines = 1)
                    }
                }

                else -> {
                    Button(
                        onClick = onAddFriend,
                        enabled = !isActionInFlight,
                        colors = primaryActionColors(),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        if (isActionInFlight) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Add Friend", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
