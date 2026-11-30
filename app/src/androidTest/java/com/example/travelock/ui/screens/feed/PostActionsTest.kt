package com.example.travelock.ui.screens.feed

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.travelock.data.model.Comment
import com.example.travelock.data.model.Destination
import com.example.travelock.data.model.Post
import com.example.travelock.data.model.PostInteractionSummary
import com.example.travelock.data.model.PostVisibility
import com.example.travelock.data.model.ProfileSummary
import com.example.travelock.ui.components.PostPhoto
import com.example.travelock.ui.theme.ThemeMode
import com.example.travelock.ui.theme.TravelockTheme
import com.example.travelock.ui.viewmodel.FeedViewModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PostActionsTest {
    @get:Rule val compose = createComposeRule()

    private val initialPost = Post(
        "post", "author", "helsinki_oodi", "An afternoon at the library", "destination", Instant.EPOCH,
        visibility = PostVisibility.PUBLIC,
    )
    private val destination = Destination("destination", "city", "Oodi Library", "A visit", 0f, 60.0, 24.0, "", "QR")
    private val profile = ProfileSummary("author", "traveler", "Travelock Traveler", "")
    private val interaction = PostInteractionSummary(4, 0, false)
    private var savedPost: Post? = initialPost
    private var editFails = false
    private var editAttempts = 0
    private var deleteAttempts = 0
    private val completeDelete = CompletableDeferred<Unit>()

    private fun show(
        theme: ThemeMode,
        currentUserId: String = "author",
        fontScale: Float = 1f,
        friendsFeedEmpty: Boolean = false,
        onLoad: suspend (FeedFilter) -> Unit = {},
        comments: List<FeedCommentItem> = emptyList(),
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                val feed = remember {
                    FeedViewModel(
                        loadPosts = { filter, _ ->
                            onLoad(filter)
                            if (friendsFeedEmpty && filter == FeedFilter.FRIENDS) {
                                emptyList()
                            } else {
                                listOfNotNull(savedPost?.let {
                                    FeedPostItem(it, profile, destination, interaction.copy(commentCount = comments.size.toLong()), comments)
                                })
                            }
                        },
                        saveCaption = { id, caption ->
                            assertEquals(initialPost.postId, id)
                            editAttempts++
                            if (editFails) throw IOException("Synthetic test failure")
                            savedPost?.copy(imageDescription = caption.trim()).also { savedPost = it }
                        },
                        deletePost = { id ->
                            assertEquals(initialPost.postId, id)
                            deleteAttempts++
                            completeDelete.await()
                            savedPost = null
                            true
                        },
                    )
                }
                TravelockTheme(themeMode = theme) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        FeedScreen(currentUserId, onOpenUserProfile = {}, feedViewModel = feed)
                    }
                }
            }
        }
    }

    private fun openMenu() = compose.onNodeWithContentDescription("Post options").performClick()

    private fun caption(text: String = initialPost.imageDescription) =
        compose.onNodeWithText("@${profile.username}: $text")

    @Test fun ownerCanRetryEditAndClearCaptionInPublicFeed() {
        editFails = true
        show(ThemeMode.LIGHT)
        compose.onNodeWithText("Public Explore").performClick()
        openMenu()
        screenshot("post-menu-light")
        compose.onNodeWithText("Edit caption").performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Caption").performTextReplacement("A new caption")
        screenshot("edit-caption-light")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Could not save the caption. Try again.").assertIsDisplayed()
        compose.onNodeWithText("A new caption").assertExists()
        compose.runOnIdle { editFails = false }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Edit caption").assertDoesNotExist()
        caption("A new caption").assertIsDisplayed()
        compose.onNodeWithText("4 likes").assertIsDisplayed()

        openMenu()
        compose.onNodeWithText("Edit caption").performClick()
        compose.onNodeWithText("Caption").performTextReplacement("")
        compose.onNodeWithText("Save").performClick()
        caption("A new caption").assertDoesNotExist()
        compose.runOnIdle { assertEquals(3, editAttempts); assertEquals("", savedPost?.imageDescription) }
    }

    @Test fun deleteRequiresConfirmationAndRemovesTheCardAfterSuccess() {
        show(ThemeMode.DARK, fontScale = 1.5f)
        openMenu()
        compose.onNodeWithText("Delete post").performClick()
        compose.onNodeWithText("Delete this post?").assertIsDisplayed()
        screenshot("delete-post-dark-large-text")
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, deleteAttempts) }
        compose.onNodeWithContentDescription("Post options").assertExists()

        openMenu()
        compose.onNodeWithText("Delete post").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Deleting…").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        completeDelete.complete(Unit)
        compose.onNodeWithContentDescription("Post options").assertDoesNotExist()
        compose.onNodeWithText("Delete this post?").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, deleteAttempts) }
    }

    @Test fun anotherAccountCannotSeePostManagementOptions() {
        show(ThemeMode.LIGHT, currentUserId = "another-user")
        caption().assertIsDisplayed()
        compose.onNodeWithContentDescription("Post options").assertDoesNotExist()
        compose.onNodeWithText("View all", substring = true).assertDoesNotExist()
    }

    @Test fun emptyFriendsFeedCanOpenPublicPosts() {
        show(ThemeMode.DARK, friendsFeedEmpty = true)
        compose.onNodeWithText("Browse public posts").performClick()
        compose.onNodeWithText("Public Discovery Feed").assertIsDisplayed()
        caption().assertExists()
        compose.onNodeWithText("Browse public posts").assertDoesNotExist()
    }

    @Test fun latestCommentAppearsBelowCaptionAndSheetShowsBothComments() {
        val now = Instant.now()
        val oldest = Comment("old", initialPost.postId, profile.userId, "Earlier comment", now.minusSeconds(12_000))
        val newest = oldest.copy(commentId = "new", content = "Latest comment", createdAt = now.minusSeconds(7_500))
        show(ThemeMode.DARK, comments = listOf(FeedCommentItem(oldest, profile), FeedCommentItem(newest, profile)))
        val preview = compose.onNodeWithText("@${profile.username}: Latest comment").assertExists()
        assertTrue(caption().fetchSemanticsNode().boundsInRoot.top < preview.fetchSemanticsNode().boundsInRoot.top)
        compose.onNodeWithText("Earlier comment", substring = true).assertDoesNotExist()
        compose.onNodeWithText("2h ago").assertExists()
        val viewAll = compose.onNodeWithText("View all 2 comments")
        assertTrue(preview.fetchSemanticsNode().boundsInRoot.top < viewAll.fetchSemanticsNode().boundsInRoot.top)
        viewAll.performClick()
        compose.onNodeWithText("Earlier comment").assertIsDisplayed()
        compose.onNodeWithText("Latest comment").assertIsDisplayed()
        compose.onNodeWithContentDescription("Submit comment").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Close comments").performClick()
        compose.onNodeWithText("Earlier comment").assertDoesNotExist()
        caption().assertExists()
    }

    @Test fun pullingDownRefreshesTheSelectedFeedWithoutHidingPosts() {
        val refreshStarted = CompletableDeferred<Unit>()
        val finishRefresh = CompletableDeferred<Unit>()
        var pullStarted = false
        show(ThemeMode.DARK, onLoad = { filter ->
            if (pullStarted) {
                assertEquals(FeedFilter.PUBLIC, filter)
                refreshStarted.complete(Unit)
                finishRefresh.await()
            }
        })
        compose.onNodeWithText("Public Explore").performClick()
        caption().assertExists()
        compose.runOnIdle { pullStarted = true }

        compose.onRoot().performTouchInput { swipeDown() }

        compose.waitUntil(5_000) { refreshStarted.isCompleted }
        compose.onNodeWithText("Public Discovery Feed").assertExists()
        caption().assertExists()
        compose.runOnIdle {
            savedPost = initialPost.copy(imageDescription = "Updated after refresh")
            finishRefresh.complete(Unit)
        }
        caption("Updated after refresh").assertExists()
    }

    @Test fun portraitPhotoKeepsTheTopAndBottomVisible() {
        val bitmap = Bitmap.createBitmap(160, 320, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(160 * 320) { index ->
            when (index / 160) {
                in 0..15 -> android.graphics.Color.RED
                in 304..319 -> android.graphics.Color.BLUE
                else -> android.graphics.Color.WHITE
            }
        }
        bitmap.setPixels(pixels, 0, 160, 0, 0, 160, 320)
        val encoded = ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }
        bitmap.recycle()

        compose.setContent {
            TravelockTheme(themeMode = ThemeMode.LIGHT) {
                Box(Modifier.size(240.dp, 340.dp)) {
                    PostPhoto(encoded, "Portrait post photo")
                }
            }
        }
        val photo = compose.onNodeWithContentDescription("Portrait post photo")
        compose.waitUntil(5_000) {
            val bounds = photo.fetchSemanticsNode().boundsInRoot
            bounds.height > bounds.width
        }
        photo.assertHeightIsEqualTo(248.dp)
        val image = photo.captureToImage().toPixelMap()
        assertEquals(Color.Red, image[image.width / 2, 4])
        assertEquals(Color.Blue, image[image.width / 2, image.height - 5])
        screenshot("portrait-photo-light")
    }

    private fun screenshot(name: String) {
        if (InstrumentationRegistry.getArguments().getString("capturePostUi") != "true") return
        compose.waitForIdle()
        SystemClock.sleep(400)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val image = instrumentation.uiAutomation.takeScreenshot()
        try {
            val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "post-ui-review").apply { mkdirs() }
            File(directory, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            image.recycle()
        }
    }
}
