package com.example.travelock.ui.screens.feed

import com.example.travelock.data.model.Comment
import com.example.travelock.data.model.Destination
import com.example.travelock.data.model.Post
import com.example.travelock.data.model.PostInteractionSummary
import com.example.travelock.data.model.ProfileSummary

/**
    * Defines FeedFilter, RelationshipStatus, UserSearchResultItem,
    * FeedCommentItem, FeedPostItem, and FeedUiState
 */

enum class FeedFilter { FRIENDS, PUBLIC }

enum class PostAction { EDIT_CAPTION, DELETE }

data class PostActionState(
    val postId: String,
    val action: PostAction,
    val originalCaption: String,
    val caption: String = originalCaption,
    val isSubmitting: Boolean = false,
    val error: String? = null,
) {
    val canSubmit: Boolean
        get() = !isSubmitting && (action == PostAction.DELETE || caption.trim() != originalCaption.trim())
}

enum class RelationshipStatus { FRIENDS, OUTGOING_PENDING, INCOMING_PENDING, NONE }

data class UserSearchResultItem(
    val profile: ProfileSummary,
    val relationshipStatus: RelationshipStatus,
    val incomingRequestId: String? = null
)

data class FeedCommentItem(
    val comment: Comment,
    val author: ProfileSummary?
)

data class FeedPostItem(
    val post: Post,
    val author: ProfileSummary?,
    val destination: Destination?,
    val interaction: PostInteractionSummary,
    val comments: List<FeedCommentItem>,
    val achievementBadge: String? = null
)

data class FeedUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val feedFilter: FeedFilter = FeedFilter.FRIENDS,
    val posts: List<FeedPostItem> = emptyList(),
    val searchQuery: String = "",
    val isSearchingUsers: Boolean = false,
    val searchResults: List<UserSearchResultItem> = emptyList(),
    val suggestedProfiles: List<UserSearchResultItem> = emptyList(),
    val pendingFriendUserIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val postAction: PostActionState? = null,
    val postActionMessage: String? = null,
)
