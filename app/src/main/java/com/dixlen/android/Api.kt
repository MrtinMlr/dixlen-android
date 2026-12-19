package com.dixlen.android

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

const val API_BASE = "https://dixlen-api.dixlen.workers.dev"

data class User(
    val id: String = "", val username: String = "", val displayName: String = "",
    val bio: String = "", val avatarUrl: String? = null, val coverUrl: String? = null,
    val isBot: Boolean = false, val isPrivate: Boolean = false,
    val postsCount: Int = 0, val followersCount: Int = 0, val followingCount: Int = 0,
    val likesCount: Int = 0, val createdAt: Long = 0, val pronouns: String = "",
    val links: List<String> = emptyList(), val isFollowing: Boolean = false, val isVerified: Boolean = false,
)

data class Post(
    val id: String, val kind: String, val caption: String,
    val mediaUrl: String?, val mediaType: String?, val posterUrl: String?,
    val likeCount: Int, val likedByMe: Boolean, val commentCount: Int,
    val viewCount: Int, val createdAt: Long, val author: User,
    val savedByMe: Boolean = false, val audioTitle: String? = null,
)

data class Conversation(
    val id: String, val kind: String, val title: String?, val avatarUrl: String?,
    val unread: Int, val lastBody: String?, val lastEnc: Boolean, val lastAt: Long,
    val otherId: String?, val otherUsername: String?, val otherName: String?,
    val otherAvatar: String?, val memberCount: Int,
) {
    val displayTitle: String get() = title?.takeIf { it.isNotBlank() } ?: otherName ?: otherUsername ?: "Chat"
    val displayAvatar: String? get() = avatarUrl ?: otherAvatar
}

data class Message(
    val id: String, val senderId: String, val body: String?, val kind: String,
    val mediaUrl: String?, val mediaName: String?, val mediaMime: String?,
    val enc: Boolean, val iv: String?, val createdAt: Long, val senderName: String?,
)

class ApiException(val status: Int, message: String) : IOException(message)

object Json {
    fun obj(s: String?): JSONObject = try { JSONObject(s ?: "{}") } catch (e: Exception) { JSONObject() }
    fun JSONObject.str(k: String): String = optString(k, "")
    fun JSONObject.strOrNull(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() && it != "null" }
    fun JSONObject.int(k: String): Int = optInt(k, 0)
    fun JSONObject.long(k: String): Long = optLong(k, 0)
    fun JSONObject.bool(k: String): Boolean = optBoolean(k, false) || optInt(k, 0) == 1
}

fun parseUser(o: JSONObject?): User {
    if (o == null) return User()
    with(Json) {
        val links = mutableListOf<String>()
        o.optJSONArray("links")?.let { arr ->
            for (i in 0 until arr.length()) {
                val v = arr.opt(i)
                when (v) {
                    is String -> links.add(v)
                    is JSONObject -> (v.strOrNull("url") ?: v.strOrNull("href"))?.let { links.add(it) }
                }
            }
        }
        o.strOrNull("bio_link")?.let { if (links.isEmpty()) links.add(it) }
        return User(
            id = o.str("id"), username = o.str("username"),
            displayName = o.str("display_name").ifEmpty { o.str("username") },
            bio = o.str("bio"), avatarUrl = o.strOrNull("avatar_url"),
            coverUrl = o.strOrNull("cover_url") ?: o.strOrNull("banner_url"),
            isBot = o.bool("is_bot"), isPrivate = o.bool("is_private"),
            postsCount = o.int("posts_count").takeIf { it > 0 } ?: o.int("post_count"),
            followersCount = o.int("followers_count").takeIf { it > 0 } ?: o.int("follower_count"),
            followingCount = o.int("following_count"),
            likesCount = o.int("likes_count"),
            createdAt = o.long("created_at"), pronouns = o.str("pronouns"),
            links = links, isFollowing = o.bool("is_following"), isVerified = o.bool("is_verified") || o.bool("verified") || o.str("badge")=="verified",
        )
    }
}

fun parsePost(o: JSONObject): Post = with(Json) {
    Post(
        id = o.str("id"), kind = o.str("kind").ifEmpty { "post" }, caption = o.str("caption"),
        mediaUrl = o.strOrNull("media_url"), mediaType = o.strOrNull("media_type"),
        posterUrl = o.strOrNull("poster_url"),
        likeCount = o.int("like_count"), likedByMe = o.bool("liked_by_me") || o.str("my_reaction") == "like",
        commentCount = o.int("comment_count").takeIf { it > 0 } ?: o.int("comments_count"),
        viewCount = o.int("view_count").takeIf { it > 0 } ?: o.int("views"),
        createdAt = o.long("created_at"), author = parseUser(o.optJSONObject("author")),
        savedByMe = o.bool("saved_by_me"),
        audioTitle = o.optJSONObject("audio")?.strOrNull("title"),
    )
}

fun parsePosts(arr: JSONArray?): List<Post> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parsePost) }
}

class Api(private val store: SecureStore) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS).build()

    @Volatile var accessToken: String? = null
    @Volatile var refreshToken: String? = null
    @Volatile var me: User? = null

    fun restore() {
        accessToken = store.get("access"); refreshToken = store.get("refresh")
        store.get("me")?.let { me = parseUser(Json.obj(it)) }
    }

    private fun saveSession(o: JSONObject) {
        with(Json) {
            o.strOrNull("token")?.let { accessToken = it; store.put("access", it) }
            o.strOrNull("refresh_token")?.let { refreshToken = it; store.put("refresh", it) }
            o.optJSONObject("user")?.let { me = parseUser(it); store.put("me", it.toString()) }
        }
    }

    fun logoutLocal() {
        accessToken = null; refreshToken = null; me = null
        store.remove("access"); store.remove("refresh"); store.remove("me")
    }

    private suspend fun raw(method: String, path: String, body: JSONObject?, auth: Boolean): Pair<Int, JSONObject> =
        withContext(Dispatchers.IO) {
            val rb = body?.toString()?.toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(API_BASE + path)
                .header("Accept", "application/json")
                .apply {
                    if (auth) accessToken?.let { header("Authorization", "Bearer $it") }
                    when (method) {
                        "GET" -> get(); "DELETE" -> if (rb != null) delete(rb) else delete()
                        "POST" -> post(rb ?: "{}".toRequestBody("application/json".toMediaType()))
                        "PUT" -> put(rb ?: "{}".toRequestBody("application/json".toMediaType()))
                        "PATCH" -> patch(rb ?: "{}".toRequestBody("application/json".toMediaType()))
                    }
                }.build()
            client.newCall(req).execute().use { res ->
                res.code to Json.obj(res.body?.string())
            }
        }

    suspend fun call(method: String, path: String, body: JSONObject? = null, auth: Boolean = true): JSONObject {
        var (code, json) = raw(method, path, body, auth)
        if (code == 401 && auth && refreshToken != null && !path.startsWith("/auth/")) {
            if (refresh()) { val r = raw(method, path, body, auth); code = r.first; json = r.second }
        }
        if (code !in 200..299) {
            with(Json) {
                throw ApiException(code, json.strOrNull("message") ?: json.strOrNull("error") ?: "Request failed ($code)")
            }
        }
        return json
    }

    private suspend fun refresh(): Boolean = try {
        val (code, json) = raw("POST", "/auth/refresh", JSONObject().put("refresh_token", refreshToken), false)
        if (code in 200..299) { saveSession(json); true } else false
    } catch (e: Exception) { false }

    suspend fun login(username: String, password: String): JSONObject {
        val r = call("POST", "/auth/login", JSONObject().put("username", username.lowercase()).put("password", password), auth = false)
        if (!r.optBoolean("requires_totp")) saveSession(r)
        return r
    }

    suspend fun loginTotp(challenge: String, code: String): JSONObject {
        val r = call("POST", "/auth/login/totp", JSONObject().put("challenge_token", challenge).put("code", code), auth = false)
        saveSession(r); return r
    }

    suspend fun register(username: String, password: String, displayName: String): JSONObject {
        val r = call("POST", "/auth/register", JSONObject()
            .put("username", username.lowercase()).put("password", password)
            .put("display_name", displayName).put("age_confirmed", true), auth = false)
        saveSession(r); return r
    }

    suspend fun guest(): JSONObject {
        val r = call("POST", "/auth/guest", JSONObject(), auth = false)
        saveSession(r); return r
    }

    suspend fun me(): User {
        val r = call("GET", "/me")
        val u = parseUser(r.optJSONObject("user") ?: r)
        me = u; return u
    }

    suspend fun uploadMedia(bytes: ByteArray, name: String, mime: String): JSONObject = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", name, bytes.toRequestBody(mime.toMediaType())).build()
        val req = Request.Builder().url("$API_BASE/media").post(body)
            .apply { accessToken?.let { header("Authorization", "Bearer $it") } }.build()
        client.newCall(req).execute().use { res ->
            val json = Json.obj(res.body?.string())
            if (res.code !in 200..299) throw ApiException(res.code, "Upload failed (${res.code})")
            json
        }
    }

    suspend fun uploadAvatar(bytes: ByteArray, mime: String): JSONObject = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "avatar.jpg", bytes.toRequestBody(mime.toMediaType())).build()
        val req = Request.Builder().url("$API_BASE/me/avatar").post(body)
            .apply { accessToken?.let { header("Authorization", "Bearer $it") } }.build()
        client.newCall(req).execute().use { res ->
            val json = Json.obj(res.body?.string())
            if (res.code !in 200..299) throw ApiException(res.code, "Avatar upload failed (${res.code})")
            json
        }
    }
}

class DixlenApp : android.app.Application() {
    lateinit var store: SecureStore
    lateinit var api: Api
    override fun onCreate() {
        super.onCreate()
        store = SecureStore(this)
        api = Api(store).apply { restore() }
        Notifications.ensureChannel(this)
    }
}

fun Context.app(): DixlenApp = applicationContext as DixlenApp
