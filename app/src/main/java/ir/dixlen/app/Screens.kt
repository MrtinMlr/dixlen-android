package ir.dixlen.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(api: Api, openProfile: (String) -> Unit, openCreate: () -> Unit) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val posts = remember { mutableStateListOf<Post>() }
    val stories = remember { mutableStateListOf<Post>() }

    suspend fun load() {
        try {
            val scopeParam = if (tab == 1) "&scope=following" else ""
            val feed = api.call("GET", "/posts?limit=30$scopeParam")
            val tray = runCatching { api.call("GET", "/posts?kind=story&limit=30") }.getOrNull()
            posts.clear(); posts.addAll(parsePosts(feed.optJSONArray("posts")).filter { it.kind != "story" })
            stories.clear(); tray?.let { stories.addAll(parsePosts(it.optJSONArray("posts"))) }
            error = null
        } catch (e: Exception) { error = e.message }
        loading = false; refreshing = false
    }
    LaunchedEffect(tab) { loading = true; load() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = openCreate) { Icon(Icons.Filled.Add, "Create") }
            Text("Dixlen", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Violet,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.width(48.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            listOf("For you", "Following").forEachIndexed { i, label ->
                TextButton(onClick = { tab = i }) {
                    Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                        color = if (tab == i) Violet else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        ErrorBar(error) { scope.launch { load() } }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { refreshing = true; scope.launch { load() } }) {
            if (loading && posts.isEmpty()) LoadingBox()
            else if (posts.isEmpty() && stories.isEmpty()) EmptyBox("Nothing here yet", "Follow people or post the first thing.")
            else LazyColumn(Modifier.fillMaxSize()) {
                if (stories.isNotEmpty()) {
                    item {
                        LazyRow(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(stories, key = { it.id }) { story ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { openProfile(story.author.username) }) {
                                    Avatar(story.author.avatarUrl, story.author.displayName, 62, ring = true)
                                    Spacer(Modifier.height(4.dp))
                                    Text(story.author.username, fontSize = 11.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, modifier = Modifier.width(64.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                }
                            }
                        }
                    }
                }
                items(posts, key = { it.id }) { post ->
                    PostCard(api, post, openProfile) { updated ->
                        val idx = posts.indexOfFirst { it.id == updated.id }
                        if (idx >= 0) posts[idx] = updated
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostCard(api: Api, post: Post, openProfile: (String) -> Unit, onUpdate: (Post) -> Unit) {
    val scope = rememberCoroutineScope()
    var liked by remember(post.id) { mutableStateOf(post.likedByMe) }
    var likes by remember(post.id) { mutableStateOf(post.likeCount) }
    var saved by remember(post.id) { mutableStateOf(post.savedByMe) }
    var showComments by remember { mutableStateOf(false) }

    fun toggleLike() {
        val next = !liked
        liked = next; likes += if (next) 1 else -1
        scope.launch {
            runCatching {
                if (next) api.call("POST", "/posts/${post.id}/reactions", JSONObject().put("reaction", "like"))
                else api.call("DELETE", "/posts/${post.id}/reactions", JSONObject())
            }.onFailure { liked = !next; likes += if (next) -1 else 1 }
        }
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(post.author.avatarUrl, post.author.displayName, 40) { openProfile(post.author.username) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable { openProfile(post.author.username) }) {
                Text(post.author.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("@${post.author.username} · ${timeAgo(post.createdAt)}", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.MoreVert, "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        if (!post.mediaUrl.isNullOrEmpty()) {
            val isVideo = post.mediaType?.startsWith("video") == true || post.kind == "reel"
            Box(Modifier.fillMaxWidth().aspectRatio(if (post.kind == "reel") 4f / 5f else 1f)
                .background(Color.Black)
                .pointerInput(post.id) { detectTapGestures(onDoubleTap = { if (!liked) toggleLike() }) }) {
                if (isVideo) VideoPlayer(post.mediaUrl, autoPlay = false, loop = true)
                else AsyncImage(model = post.mediaUrl, contentDescription = post.caption,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { toggleLike() }) {
                Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Like",
                    tint = if (liked) Color(0xFFFF2D55) else MaterialTheme.colorScheme.onSurface)
            }
            Text(countLabel(likes), fontSize = 13.sp)
            IconButton(onClick = { showComments = !showComments }) {
                Text("💬", fontSize = 18.sp)
            }
            Text(countLabel(post.commentCount), fontSize = 13.sp)
            IconButton(onClick = {
                scope.launch { runCatching { api.call("POST", "/posts/${post.id}/share", JSONObject()) } }
            }) { Icon(Icons.Filled.Send, "Share") }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                val next = !saved; saved = next
                scope.launch {
                    runCatching {
                        if (next) api.call("POST", "/posts/${post.id}/save", JSONObject())
                        else api.call("DELETE", "/posts/${post.id}/save", JSONObject())
                    }.onFailure { saved = !next }
                }
            }) {
                Text(if (saved) "🔖" else "🏷️", fontSize = 20.sp)
            }
        }
        if (post.caption.isNotBlank()) {
            Text(post.caption, Modifier.padding(horizontal = 14.dp), fontSize = 14.sp)
        }
        if (showComments) CommentsSection(api, post.id)
    }
}

@Composable
fun CommentsSection(api: Api, postId: String) {
    val scope = rememberCoroutineScope()
    val comments = remember { mutableStateListOf<JSONObject>() }
    var draft by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(postId) {
        runCatching {
            val r = api.call("GET", "/posts/$postId/comments?limit=50")
            val arr = r.optJSONArray("comments")
            comments.clear()
            if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { comments.add(it) }
        }
        loaded = true
    }
    Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
        if (!loaded) Text("Loading comments…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        else if (comments.isEmpty()) Text("No comments yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        comments.forEach { c ->
            val author = parseUser(c.optJSONObject("author"))
            Row(Modifier.padding(vertical = 4.dp)) {
                Avatar(author.avatarUrl, author.displayName, 28)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(author.username, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(c.optString("body"), fontSize = 13.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(draft, { draft = it }, placeholder = { Text("Add a comment…") },
                modifier = Modifier.weight(1f), singleLine = true)
            TextButton(onClick = {
                val text = draft.trim(); if (text.isEmpty()) return@TextButton
                draft = ""
                scope.launch {
                    runCatching {
                        val r = api.call("POST", "/posts/$postId/comments", JSONObject().put("body", text))
                        (r.optJSONObject("comment") ?: r).let { comments.add(it) }
                    }
                }
            }) { Text("Post", color = Violet, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun VideoPlayer(url: String, autoPlay: Boolean, loop: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = if (loop) ExoPlayer.REPEAT_MODE_ONE else ExoPlayer.REPEAT_MODE_OFF
            playWhenReady = autoPlay
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(autoPlay) { player.playWhenReady = autoPlay }
    AndroidView(
        factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = !autoPlay } },
        modifier = modifier.fillMaxSize(),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReelsScreen(api: Api, openProfile: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val reels = remember { mutableStateListOf<Post>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            val r = api.call("GET", "/posts?kind=reel&limit=30")
            reels.clear(); reels.addAll(parsePosts(r.optJSONArray("posts")).filter { !it.mediaUrl.isNullOrEmpty() })
        } catch (e: Exception) { error = e.message }
        loading = false
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            loading -> LoadingBox("Loading reels…")
            reels.isEmpty() -> EmptyBox("No reels yet", error ?: "Reels from people will appear here.")
            else -> {
                val pager = rememberPagerState(pageCount = { reels.size })
                VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                    val reel = reels[page]
                    val active = pager.currentPage == page
                    var liked by remember(reel.id) { mutableStateOf(reel.likedByMe) }
                    var likes by remember(reel.id) { mutableStateOf(reel.likeCount) }
                    LaunchedEffect(active) {
                        if (active) runCatching { api.call("POST", "/posts/${reel.id}/view", JSONObject()) }
                    }
                    Box(Modifier.fillMaxSize()) {
                        reel.mediaUrl?.let { VideoPlayer(it, autoPlay = active, loop = true) }
                        Column(
                            Modifier.align(Alignment.CenterEnd).padding(end = 10.dp, bottom = 90.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(52.dp).clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .clickable {
                                        val next = !liked; liked = next; likes += if (next) 1 else -1
                                        scope.launch {
                                            runCatching {
                                                if (next) api.call("POST", "/posts/${reel.id}/reactions", JSONObject().put("reaction", "like"))
                                                else api.call("DELETE", "/posts/${reel.id}/reactions", JSONObject())
                                            }
                                        }
                                    }, contentAlignment = Alignment.Center) {
                                    Icon(if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        "Like", tint = if (liked) Color(0xFFFF2D55) else Color.White,
                                        modifier = Modifier.size(30.dp))
                                }
                                Text(countLabel(likes), color = Color.White, fontSize = 12.sp)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("💬", fontSize = 28.sp)
                                Text(countLabel(reel.commentCount), color = Color.White, fontSize = 12.sp)
                            }
                            Icon(Icons.Filled.Send, "Share", tint = Color.White, modifier = Modifier.size(30.dp))
                            Avatar(reel.author.avatarUrl, reel.author.displayName, 40) { openProfile(reel.author.username) }
                        }
                        Column(Modifier.align(Alignment.BottomStart).padding(14.dp).padding(bottom = 24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(reel.author.avatarUrl, reel.author.displayName, 34) { openProfile(reel.author.username) }
                                Spacer(Modifier.width(8.dp))
                                Text(reel.author.username, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            if (reel.caption.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(reel.caption, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            reel.audioTitle?.let {
                                Spacer(Modifier.height(4.dp))
                                Text("♪ $it", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreScreen(api: Api, openProfile: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val posts = remember { mutableStateListOf<Post>() }
    val users = remember { mutableStateListOf<User>() }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        try {
            val r = api.call("GET", "/posts?kind=reel&limit=60")
            posts.clear(); posts.addAll(parsePosts(r.optJSONArray("posts")))
            error = null
        } catch (e: Exception) { error = e.message }
        loading = false
    }
    LaunchedEffect(Unit) { load() }
    LaunchedEffect(query) {
        if (query.trim().length < 2) { users.clear(); return@LaunchedEffect }
        kotlinx.coroutines.delay(300)
        runCatching {
            val r = api.call("GET", "/users/search?q=${Uri.encode(query.trim())}")
            val arr = r.optJSONArray("users")
            users.clear()
            if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { users.add(parseUser(it)) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query, { query = it }, placeholder = { Text("Search people") },
            leadingIcon = { Icon(Icons.Filled.Search, "Search") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            shape = RoundedCornerShape(14.dp),
        )
        ErrorBar(error) { scope.launch { load() } }
        if (users.isNotEmpty()) {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(users, key = { it.id + it.username }) { u ->
                    Row(Modifier.fillMaxWidth().clickable { openProfile(u.username) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u.avatarUrl, u.displayName, 44)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(u.displayName, fontWeight = FontWeight.SemiBold)
                            Text("@${u.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else if (loading) LoadingBox()
        else if (posts.isEmpty()) EmptyBox("Nothing to explore yet", "Reels will fill this grid.")
        else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(posts, key = { it.id }) { post ->
                Box(Modifier.aspectRatio(3f / 4f).background(Color.Black)
                    .clickable { openProfile(post.author.username) }) {
                    val thumb = post.posterUrl ?: post.mediaUrl
                    if (!thumb.isNullOrEmpty() && post.mediaType?.startsWith("video") != true) {
                        AsyncImage(model = thumb, contentDescription = null,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else if (!post.posterUrl.isNullOrEmpty()) {
                        AsyncImage(model = post.posterUrl, contentDescription = null,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                        }
                    }
                    Row(Modifier.align(Alignment.BottomStart).padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(countLabel(post.viewCount), color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    api: Api, username: String, isMe: Boolean,
    openProfile: (String) -> Unit, onEdit: () -> Unit, onMessage: (User) -> Unit, onLogout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var user by remember(username) { mutableStateOf<User?>(if (isMe) api.me else null) }
    val posts = remember(username) { mutableStateListOf<Post>() }
    var tab by remember(username) { mutableStateOf(0) }
    var loading by remember(username) { mutableStateOf(true) }
    var error by remember(username) { mutableStateOf<String?>(null) }
    var following by remember(username) { mutableStateOf(false) }

    suspend fun load() {
        try {
            val r = api.call("GET", "/users/${Uri.encode(username.lowercase())}")
            user = parseUser(r.optJSONObject("user") ?: r)
            following = user?.isFollowing == true
            val kind = when (tab) { 1 -> "&kind=reel"; else -> "" }
            val pr = api.call("GET", "/users/${Uri.encode(username.lowercase())}/posts?limit=60$kind")
            posts.clear()
            posts.addAll(parsePosts(pr.optJSONArray("posts")).filter {
                when (tab) { 0 -> it.kind != "story"; 1 -> it.kind == "reel"; else -> true }
            })
            error = null
        } catch (e: Exception) { error = e.message }
        loading = false
    }
    LaunchedEffect(username, tab) { load() }

    Column(Modifier.fillMaxSize()) {
        ErrorBar(error) { scope.launch { load() } }
        val u = user
        if (u == null && loading) { LoadingBox(); return@Column }
        if (u == null) { EmptyBox("Profile not found", "This account may not exist."); return@Column }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Box(Modifier.fillMaxWidth().height(120.dp)
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Violet, Color(0xFFFA5DA8))))) {
                    u.coverUrl?.let {
                        AsyncImage(model = it, contentDescription = null,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Box(Modifier.padding(top = 0.dp)) {
                            Avatar(u.avatarUrl, u.displayName, 84, ring = true)
                        }
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Stat(u.postsCount, "Posts"); Stat(u.followersCount, "Followers")
                            Stat(u.followingCount, "Following"); Stat(u.likesCount, "Likes")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(u.displayName, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        if (u.pronouns.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(u.pronouns, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                    Text("@${u.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    if (u.bio.isNotBlank()) { Spacer(Modifier.height(6.dp)); Text(u.bio, fontSize = 14.sp) }
                    u.links.forEach { link ->
                        Text(link, color = Violet, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (u.createdAt > 0) {
                        val joined = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.US)
                            .format(java.util.Date(u.createdAt))
                        Text("Joined $joined", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (isMe) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onEdit, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Edit profile") }
                            Button(onClick = onLogout, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Log out") }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = {
                                val next = !following; following = next
                                scope.launch {
                                    runCatching {
                                        if (next) api.call("POST", "/users/${u.username}/follow", JSONObject())
                                        else api.call("DELETE", "/users/${u.username}/follow", JSONObject())
                                    }.onFailure { following = !next }
                                }
                            }, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (following) MaterialTheme.colorScheme.surfaceVariant else Violet,
                                    contentColor = if (following) MaterialTheme.colorScheme.onSurface else Color.White)) {
                                Text(if (following) "Following" else "Follow")
                            }
                            Button(onClick = { onMessage(u) }, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Message") }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Posts", "Reels", "Reposts", "Shop").forEachIndexed { i, label ->
                            TextButton(onClick = { tab = i }) {
                                Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                                    color = if (tab == i) Violet else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (tab == 3) {
                item { EmptyBox("Shop", "This creator has no shop items yet.") }
            } else if (posts.isEmpty() && !loading) {
                item { EmptyBox("No posts yet", "When ${u.username} posts, it shows here.") }
            } else {
                val rows = posts.chunked(3)
                items(rows) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { post ->
                            Box(Modifier.weight(1f).aspectRatio(3f / 4f).background(Color.Black)) {
                                val thumb = post.posterUrl ?: post.mediaUrl
                                if (!thumb.isNullOrEmpty() && (post.posterUrl != null || post.mediaType?.startsWith("video") != true)) {
                                    AsyncImage(model = thumb, contentDescription = null,
                                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else if (post.caption.isNotBlank()) {
                                    Text(post.caption, color = Color.White, fontSize = 11.sp,
                                        modifier = Modifier.padding(6.dp), maxLines = 5,
                                        overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(countLabel(value), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CreateScreen(api: Api, done: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("post") }
    var caption by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) mediaUri = uri
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Create", fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("post" to "Post", "reel" to "Reel", "story" to "Story").forEach { (k, label) ->
                Button(onClick = { kind = k },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kind == k) Violet else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (kind == k) Color.White else MaterialTheme.colorScheme.onSurface)) {
                    Text(label)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            }, contentAlignment = Alignment.Center) {
            val uri = mediaUri
            if (uri == null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(40.dp), tint = Violet)
                Text("Choose photo or video", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Full gallery access, no browser limits", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else AsyncImage(model = uri, contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(caption, { caption = it }, placeholder = { Text("Write a caption…") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)
        ErrorBar(error) { error = null }
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            if (busy) return@Button
            busy = true; error = null
            scope.launch {
                try {
                    var mediaKey: String? = null
                    var mediaType: String? = null
                    mediaUri?.let { uri ->
                        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                        val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                            ?: throw IllegalStateException("Could not read the selected file")
                        val up = api.uploadMedia(bytes, "upload", mime)
                        mediaKey = up.optString("key").ifEmpty { up.optJSONObject("media")?.optString("key") }
                        mediaType = mime
                    }
                    val body = JSONObject().put("kind", kind).put("caption", caption)
                    mediaKey?.let { body.put("media_key", it) }
                    mediaType?.let { body.put("media_type", it) }
                    api.call("POST", "/posts", body)
                    done()
                } catch (e: Exception) { error = e.message }
                busy = false
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text(if (busy) "Publishing…" else "Publish", fontWeight = FontWeight.Bold)
        }
    }
}
