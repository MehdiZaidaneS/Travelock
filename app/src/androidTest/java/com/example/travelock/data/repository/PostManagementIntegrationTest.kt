package com.example.travelock.data.repository

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.travelock.data.SupabaseProvider
import com.example.travelock.data.model.Post
import com.example.travelock.data.model.PostVisibility
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PostManagementIntegrationTest {
    // Creates and deletes a dedicated public test post. Its synthetic photo stays in private Storage.
    @Test
    fun onlyTheAuthorCanEditTheCaptionAndDeleteThePost() = runBlocking {
        val arguments = InstrumentationRegistry.getArguments()
        fun argument(name: String) = requireNotNull(arguments.getString(name)) { "Add local $name." }
        val auth = AuthRepository()
        val repository = PostRepository()
        val supabase = SupabaseProvider.client

        suspend fun signIn(prefix: String) = auth.loginWithEmail(
            argument("${prefix}Email"), argument("${prefix}Password"),
        )

        try {
            val destinationId = argument("supabaseTestDestinationId")
            auth.logout()
            val viewer = signIn("supabaseSecondTest")
            auth.logout()
            val author = signIn("supabaseTest")
            assertNotEquals(author.userId, viewer.userId)
            val jpeg = syntheticPhoto()
            val visit = CompletedVisitFixture.getOrCreate(destinationId, jpeg)
            val postId = UUID.randomUUID().toString()
            val image = PostPhotoRepository().uploadPostPhoto(postId, jpeg)
            val original = repository.createPost(postId, visit.visitId, image, "Original", PostVisibility.PUBLIC)

            auth.logout()
            signIn("supabaseSecondTest")
            suspend fun visiblePost() = supabase.from("posts").select {
                filter { eq("post_id", postId) }
            }.decodeSingleOrNull<Post>()

            assertEquals(original, visiblePost())
            assertNull(repository.updateMyPostCaption(postId, "Changed by another account"))
            assertFalse(repository.deleteMyPost(postId))

            // Omit the repository's user filter to exercise the server boundary directly.
            assertTrue(supabase.from("posts").update(buildJsonObject { put("image_description", "Direct edit") }) {
                filter { eq("post_id", postId) }
                select()
            }.decodeList<Post>().isEmpty())
            assertTrue(supabase.from("posts").delete {
                filter { eq("post_id", postId) }
                select()
            }.decodeList<Post>().isEmpty())
            assertEquals(original, visiblePost())

            auth.logout()
            signIn("supabaseTest")
            try {
                supabase.from("posts").update(buildJsonObject { put("visibility", "friends") }) {
                    filter { eq("post_id", postId) }
                }
                fail("Caption permissions must not allow a visibility change.")
            } catch (error: PostgrestRestException) {
                assertEquals("42501", error.code)
            }

            val edited = original.copy(imageDescription = "Edited caption")
            assertEquals(edited, repository.updateMyPostCaption(postId, "  Edited caption\n"))
            assertEquals(edited, repository.getMyPost(postId))
            assertEquals(edited.copy(imageDescription = ""), repository.updateMyPostCaption(postId, "  "))
            assertTrue(repository.deleteMyPost(postId))
            assertFalse(repository.deleteMyPost(postId))
            assertNull(repository.getMyPost(postId))
            assertNull(repository.updateMyPostCaption(postId, "Already deleted"))

            auth.logout()
            signIn("supabaseSecondTest")
            assertNull(visiblePost())
        } finally {
            auth.logout()
        }
    }

    private fun syntheticPhoto(): ByteArray {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        return try {
            bitmap.eraseColor(Color.GREEN)
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }
}
