package com.example.travelock.ui.screens.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.travelock.data.model.User
import com.example.travelock.data.model.Destination
import com.example.travelock.ui.components.AchievementBadgeCard
import com.example.travelock.ui.components.ProfilePhotoAvatar
import com.example.travelock.ui.components.ThemeSwitcher
import com.example.travelock.ui.components.primaryActionColors
import com.example.travelock.ui.theme.ThemeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * PBI-26 to PBI-30: Personal User Profile Screen backed by live Supabase state.
 * Displays user info, exploration stats, Achievements (unlocked vs locked),
 * Unlocked Destinations, Friends list, App Theme Switcher, Edit Profile button, and Logout button.
 */
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    currentThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onEditProfileClick: () -> Unit,
    onOpenFriendsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    incomingFriendRequestCount: Int = 0,
    onRefresh: () -> Unit = {},
    allowProfileEditing: Boolean = true,
    onOpenDestination: ((Destination) -> Unit)? = null,
) {
    val user = remember(uiState.userId, uiState.username, uiState.name, uiState.email, uiState.profileImage, uiState.createdAt) {
        uiState.toDisplayUser()
    }
    val allDestinations = remember(uiState.allLocations) {
        uiState.allLocations.flatMap { it.destinations }
    }
    val joinedText = remember(uiState.createdAt) {
        val formatter = DateTimeFormatter.ofPattern("MMM yyyy").withZone(ZoneId.systemDefault())
        "Joined ${formatter.format(uiState.createdAt)}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ProfileOverviewCard(
                displayName = uiState.name.ifBlank { "Travelock Traveler" },
                username = uiState.username,
                placesVisited = uiState.unlocks.size,
                badgesEarned = uiState.achievements.size,
                avatar = { ProfilePhotoAvatar(user = user, size = 56.dp) },
                joinedText = joinedText,
                friendCount = uiState.friends.size,
                onFriendsClick = onOpenFriendsClick,
            ) {
                Button(
                    onClick = onEditProfileClick,
                    enabled = allowProfileEditing && !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = primaryActionColors(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Text("Edit Profile")
                }
            }
        }

        // Loading / Error Banner
        if (uiState.isLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Loading profile from Supabase…")
                    }
                }
            }
        } else if (!uiState.errorMessage.isNullOrBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRefresh) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // Unlocked Destinations Section (PBI-26)
        item {
            Text(
                text = "Places visited (${uiState.unlocks.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.unlocks.isEmpty() && !uiState.isLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Text(
                        text = "Your verified visits will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(uiState.unlocks, key = { it.unlockId }) { unlock ->
                val destination = unlock.destination
                    ?: allDestinations.find { it.destinationId == unlock.destinationId }
                val destName = destination?.name ?: unlock.destinationId
                Card(
                    onClick = { destination?.let { onOpenDestination?.invoke(it) } },
                    enabled = destination != null && onOpenDestination != null,
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                        Text(
                            text = destName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (destination != null && onOpenDestination != null) "View visit" else "Visited",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (destination != null && onOpenDestination != null) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        }

        // Achievements Section (PBI-27)
        item {
            Text(
                text = "Location badges (${uiState.achievements.size}/${uiState.allLocations.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.allLocations.isEmpty() && !uiState.isLoading) {
            item {
                Text(
                    text = "No locations available yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(uiState.allLocations, key = { "ach-${it.locationId}" }) { location ->
                val unlocked = uiState.achievements.any { it.location.locationId == location.locationId }
                AchievementBadgeCard(
                    location = location,
                    isUnlocked = unlocked
                )
            }
        }

        // Compact Friends Entry Point Card (T-14, T-15)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFriendsClick),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Friends (${uiState.friends.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (incomingFriendRequestCount > 0) {
                                "Manage friends and pending requests"
                            } else {
                                "View friends list and requests"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (incomingFriendRequestCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = if (incomingFriendRequestCount == 1) {
                                    "1 request"
                                } else {
                                    "$incomingFriendRequestCount requests"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Friends",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Theme Mode Switcher Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Appearance & Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ThemeSwitcher(
                        currentMode = currentThemeMode,
                        onModeSelected = onThemeModeChange
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (uiState.email.isNotBlank()) {
                        Text(
                            text = uiState.email,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    TextButton(
                        onClick = onLogoutClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(end = 12.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Log Out")
                    }
                }
            }
        }
    }
}
