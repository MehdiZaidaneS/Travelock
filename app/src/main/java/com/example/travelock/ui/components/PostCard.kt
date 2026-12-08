package com.example.travelock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.travelock.data.repository.FeedDetailsRepository
import com.example.travelock.ui.screens.feed.FeedPostItem

private val feedDetailsRepo = FeedDetailsRepository()
private val maxFeedPhotoHeight = 248.dp

@Composable
fun PostCard(
    feedPostItem: FeedPostItem,
    currentUserId: String,
    onLikeToggle: () -> Unit,
    onAddComment: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onEditCaption: () -> Unit,
    onDeletePost: () -> Unit,
    modifier: Modifier = Modifier
) {
    val post = feedPostItem.post
    val author = feedPostItem.author
    val authorLabel = author?.username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Traveler"
    val destination = feedPostItem.destination
    val interaction = feedPostItem.interaction
    val comments = feedPostItem.comments
    val achievementBadge = feedPostItem.achievementBadge

    var showComments by remember(post.postId) { mutableStateOf(false) }

    val postImageBytes by produceState<ByteArray?>(initialValue = null, key1 = post.image) {
        value = feedDetailsRepo.downloadPostImage(post.image)
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick(post.userId) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserAvatarCircle(
                        name = author?.name ?: "Traveler",
                        username = author?.username ?: "",
                        size = 36.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = authorLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatRelativeTimestamp(post.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (destination != null) {
                        Surface(
                            modifier = Modifier.widthIn(max = 112.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = destination.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (post.userId == currentUserId) {
                    OwnPostMenu(onEditCaption, onDeletePost, Modifier.padding(end = 4.dp))
                }
            }

            if (achievementBadge != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Recent Achievement",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = achievementBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            val imageBytes = postImageBytes
            if (imageBytes != null) {
                PostPhoto(
                    imageBytes = imageBytes,
                    contentDescription = destination?.name ?: "Post photo",
                )
            } else {
                HelsinkiIllustrationBanner(
                    imageKey = post.image,
                    title = destination?.name ?: "Destination Photo",
                    height = 210.dp
                )
            }

            Column(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onLikeToggle)
                    ) {
                        Icon(
                            imageVector = if (interaction.isLikedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (interaction.isLikedByMe) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${interaction.likeCount} likes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.heightIn(min = 48.dp).clickable { showComments = true }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Comment,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${interaction.commentCount} comments",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (post.imageDescription.isNotBlank()) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$authorLabel: ") }
                            append(post.imageDescription)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val preview = comments.maxByOrNull { it.comment.createdAt }
                if (preview != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(
                            text = "@${preview.author?.username ?: "user"}: ${preview.comment.content}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatRelativeTimestamp(preview.comment.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (interaction.commentCount > 1) {
                    TextButton(
                        onClick = { showComments = true },
                        contentPadding = PaddingValues(end = 12.dp),
                    ) {
                        Text("View all ${interaction.commentCount} comments")
                    }
                }
            }
        }
    }

    if (showComments) {
        PostCommentsSheet(
            comments = comments,
            onAddComment = onAddComment,
            onDismiss = { showComments = false },
        )
    }
}

@Composable
internal fun PostPhoto(imageBytes: ByteArray, contentDescription: String) {
    var aspectRatio by remember(imageBytes) { mutableFloatStateOf(4f / 3f) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        AsyncImage(
            model = imageBytes,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            onSuccess = { state ->
                val image = state.result.drawable
                if (image.intrinsicWidth > 0 && image.intrinsicHeight > 0) {
                    aspectRatio = (image.intrinsicWidth.toFloat() / image.intrinsicHeight).coerceIn(4f / 5f, 2f)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(minOf(maxWidth / aspectRatio, maxFeedPhotoHeight))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}
@Composable
private fun OwnPostMenu(
    onEditCaption: () -> Unit,
    onDeletePost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Post options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
        ) {
            DropdownMenuItem(
                text = { Text("Edit caption") },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEditCaption()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete post", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                    expanded = false
                    onDeletePost()
                },
            )
        }
    }
}
