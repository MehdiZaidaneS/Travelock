package com.example.travelock.data.repository

import com.example.travelock.data.SupabaseProvider
import com.example.travelock.data.model.FriendTravelProfile
import com.example.travelock.data.model.Profile
import com.example.travelock.data.model.ProfileSummary
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Database errors are left for the caller to handle, such as a username already in use.
class ProfileRepository {
    private val supabase = SupabaseProvider.client

    // Pass an uploaded Storage path, a supported preset avatar ID, or "" to clear.
    // Other profile fields stay unchanged; the database validates the selection.
    suspend fun updateMyProfilePhoto(photoPath: String): Profile {
        supabase.auth.awaitInitialization()
        checkNotNull(supabase.auth.currentUserOrNull()) { "Sign in before saving a profile photo." }
        return supabase.postgrest.rpc("set_my_profile_photo", buildJsonObject {
            put("photo_path", photoPath)
        }).decodeAs<Profile>()
    }

    // Only accepted friends can load this summary. Visit evidence stays private.
    // Returns null when the friend has not created their profile yet.
    suspend fun getFriendTravelProfile(userId: String): FriendTravelProfile? {
        require(userId.isNotBlank()) { "User ID cannot be blank." }
        supabase.auth.awaitInitialization()
        checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before viewing a friend's travel history."
        }
        val result = supabase.postgrest.rpc("get_friend_travel_profile", buildJsonObject {
            put("profile_user_id", userId)
        })
        return if (result.data.trim() == "null") null else result.decodeAs<FriendTravelProfile>()
    }

    // The server searches basic profile fields and returns up to 20 other users.
    suspend fun searchProfiles(query: String): List<ProfileSummary> {
        supabase.auth.awaitInitialization()
        checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before searching for users."
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        return supabase.postgrest.rpc("search_profiles", buildJsonObject {
            put("search_query", trimmed)
        }).decodeList<ProfileSummary>()
    }

    // Returns up to 20 other travelers who are not yet friends or pending requests.
    suspend fun getSuggestedProfiles(limit: Int = 10): List<ProfileSummary> {
        require(limit in 1..20) { "Suggested profiles limit must be between 1 and 20." }
        supabase.auth.awaitInitialization()
        checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before loading suggested profiles."
        }

        return supabase.postgrest.rpc("get_suggested_profiles", buildJsonObject {
            put("max_results", limit)
        }).decodeList<ProfileSummary>()
    }

    // A missing profile returns null. This does not load their posts or history.
    suspend fun getProfileSummary(userId: String): ProfileSummary? {
        require(userId.isNotBlank()) { "User ID cannot be blank." }
        supabase.auth.awaitInitialization()
        checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before viewing a profile."
        }

        return supabase.postgrest.rpc("get_profile_summary", buildJsonObject {
            put("profile_user_id", userId)
        }).decodeList<ProfileSummary>().singleOrNull()
    }

    // A signed-in user may not have completed their profile yet, so this can return null.
    suspend fun getMyProfile(): Profile? {
        // Let Auth finish loading a saved session before checking who is signed in.
        supabase.auth.awaitInitialization()

        val user = checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before loading your profile."
        }

        return supabase.from("profiles")
            .select {
                filter {
                    eq("user_id", user.id)
                }
            }
            .decodeSingleOrNull<Profile>()
    }

    // Creates a profile once; an existing profile or username will cause an error.
    suspend fun createMyProfile(
        username: String,
        name: String,
        profileImage: String = "",
    ): Profile {
        require(username.isNotBlank()) { "Username cannot be blank." }
        require(name.isNotBlank()) { "Name cannot be blank." }

        supabase.auth.awaitInitialization()

        val user = checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before creating your profile."
        }

        // Use the Auth account's ID. The database supplies created_at.
        val data = buildJsonObject {
            put("user_id", user.id)
            put("username", username.trim())
            put("name", name.trim())
            put("profile_image", profileImage)
        }

        return supabase.from("profiles")
            .insert(data) {
                select()
            }
            .decodeSingle<Profile>()
    }

    // Supply all three editable fields. Pass the current image to keep it, or "" to clear it.
    suspend fun updateMyProfile(
        username: String,
        name: String,
        profileImage: String,
    ): Profile {
        require(username.isNotBlank()) { "Username cannot be blank." }
        require(name.isNotBlank()) { "Name cannot be blank." }

        supabase.auth.awaitInitialization()

        val user = checkNotNull(supabase.auth.currentUserOrNull()) {
            "You must sign in before updating your profile."
        }

        val data = buildJsonObject {
            put("username", username.trim())
            put("name", name.trim())
            put("profile_image", profileImage)
        }

        // Target this user's row; RLS also checks ownership on the database side.
        return supabase.from("profiles")
            .update(data) {
                filter {
                    eq("user_id", user.id)
                }
                select()
            }
            .decodeSingle<Profile>()
    }
}
