package com.dixlen.android

import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

fun parseConversation(o: JSONObject): Conversation = with(Json) {
    Conversation(
        id = o.str("conversation_id").ifEmpty { o.str("id") },
        kind = o.str("kind").ifEmpty { "dm" }, title = o.strOrNull("title"),
        avatarUrl = o.strOrNull("avatar_url"), unread = o.int("unread"),
        lastBody = o.strOrNull("last_body"), lastEnc = o.bool("last_enc"),
        lastAt = o.long("last_at"), otherId = o.strOrNull("other_id"),
        otherUsername = o.strOrNull("other_username"),
        otherName = o.strOrNull("other_display_name"),
        otherAvatar = o.strOrNull("other_avatar_url"),
        memberCount = o.int("member_count"),
    )
}

fun parseMessage(o: JSONObject): Message = with(Json) {
    Message(
        id = o.str("id"), senderId = o.str("sender_id"), body = o.strOrNull("body"),
        kind = o.str("kind").ifEmpty { "text" }, mediaUrl = o.strOrNull("media_url"),
        mediaName = o.strOrNull("media_name"), mediaMime = o.strOrNull("media_mime"),
        enc = o.bool("enc"), iv = o.strOrNull("iv"), createdAt = o.long("created_at"),
        senderName = o.strOrNull("sender_username") ?: o.optJSONObject("sender")?.strOrNull("username"),
    )
}

@Composable
fun MessagesScreen(api: Api, openThread: (Conversation) -> Unit, openProfile: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val convs = remember { mutableStateListOf<Conversation>() }
    var folder by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val found = remember { mutableStateListOf<User>() }

    suspend fun load() {
        try {
            val r = api.call("GET", "/conversations")
            val arr = r.optJSONArray("conversations")
            convs.clear()
            if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { convs.add(parseConversation(it)) }
            error = null
        } catch (e: Exception) { error = e.message }
        loading = false
    }
    LaunchedEffect(Unit) { load() }
    LaunchedEffect(query) {
        if (query.trim().length < 2) { found.clear(); return@LaunchedEffect }
        delay(300)
        runCatching {
            val r = api.call("GET", "/users/search?q=${Uri.encode(query.trim())}")
            val arr = r.optJSONArray("users"); found.clear()
            if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { found.add(parseUser(it)) }
        }
    }

    val shown = convs.filter {
        when (folder) {
            "Unread" -> it.unread > 0
            "Groups" -> it.kind == "group"
            "Channels" -> it.kind == "channel"
            else -> true
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text("Messages", fontWeight = FontWeight.Bold, fontSize = 20.sp,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        OutlinedTextField(query, { query = it }, placeholder = { Text("Search people to message") },
            leadingIcon = { DixlenIcon(DxIcon.Search,MaterialTheme.colorScheme.onSurfaceVariant,size=22.dp) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), shape = RoundedCornerShape(22.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("All","Unread","Groups","Channels").forEach{f->Box(Modifier.clip(RoundedCornerShape(18.dp)).background(if(folder==f)Violet else MaterialTheme.colorScheme.surfaceVariant).clickable{folder=f}.padding(horizontal=14.dp,vertical=8.dp)){Text(f,fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=if(folder==f)Color.White else MaterialTheme.colorScheme.onSurfaceVariant)}}
        }
        ErrorBar(error) { scope.launch { load() } }
        if (found.isNotEmpty()) {
            LazyColumn {
                items(found, key = { it.username }) { u ->
                    Row(Modifier.fillMaxWidth().clickable {
                        scope.launch {
                            runCatching {
                                val r = api.call("POST", "/conversations/dm",
                                    JSONObject().put("username", u.username))
                                val conv = r.optJSONObject("conversation")?.let(::parseConversation)
                                    ?: Conversation(
                                        id = r.optString("conversation_id"), kind = "dm", title = null,
                                        avatarUrl = null, unread = 0, lastBody = null, lastEnc = false,
                                        lastAt = 0, otherId = u.id, otherUsername = u.username,
                                        otherName = u.displayName, otherAvatar = u.avatarUrl, memberCount = 2)
                                openThread(conv)
                            }
                        }
                    }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u.avatarUrl, u.displayName, 46)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(u.displayName, fontWeight = FontWeight.SemiBold)
                            Text("@${u.username}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else if (loading) LoadingBox()
        else if (shown.isEmpty()) EmptyBox("No conversations", "Search a person above to start one.")
        else LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { conv ->
                Row(Modifier.fillMaxWidth().clickable { openThread(conv) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Avatar(conv.displayAvatar, conv.displayTitle, 52)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(conv.displayTitle, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(
                            when {
                                conv.lastEnc -> "Encrypted message"
                                !conv.lastBody.isNullOrBlank() -> conv.lastBody
                                conv.kind == "group" -> "${conv.memberCount} members"
                                conv.kind == "channel" -> "Channel"
                                else -> "Say hello"
                            },
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (conv.lastAt > 0) Text(timeAgo(conv.lastAt), fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (conv.unread > 0) {
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.clip(CircleShape).background(Violet)
                                .padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Text(conv.unread.toString(), color = Color.White, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadScreen(api: Api, store: SecureStore, conv: Conversation, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember(conv.id) { mutableStateListOf<Message>() }
    var draft by remember(conv.id) { mutableStateOf("") }
    var loading by remember(conv.id) { mutableStateOf(true) }
    var error by remember(conv.id) { mutableStateOf<String?>(null) }
    var showAttach by remember { mutableStateOf(false) }
    var peerKey by remember(conv.id) { mutableStateOf<JSONObject?>(null) }
    var myKey by remember(conv.id) { mutableStateOf<Pair<java.security.interfaces.ECPrivateKey, JSONObject>?>(null) }
    val listState = rememberLazyListState()
    val me = api.me
    val isDm = conv.kind == "dm" && !conv.otherUsername.isNullOrEmpty()

    suspend fun load() {
        try {
            val r = api.call("GET", "/conversations/${conv.id}/messages?limit=60")
            val arr = r.optJSONArray("messages")
            messages.clear()
            if (arr != null) for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { messages.add(parseMessage(it)) }
            error = null
            runCatching { api.call("POST", "/conversations/${conv.id}/read", JSONObject()) }
        } catch (e: Exception) { error = e.message }
        loading = false
    }

    LaunchedEffect(conv.id) {
        // E2E device key: create locally, publish public half, fetch peer's.
        if (isDm && me != null) {
            withContext(Dispatchers.Default) {
                runCatching {
                    val key = E2E.deviceKey(store, me.username)
                    myKey = key
                    api.call("PUT", "/me/public-key", JSONObject().put("public_key", key.second))
                    val peer = api.call("GET", "/users/${Uri.encode(conv.otherUsername!!.lowercase())}/public-key")
                    peerKey = peer.optJSONObject("public_key")
                }
            }
        }
        load()
        // Light polling for new messages (WS ticket flow is a later step).
        while (true) { delay(6000); runCatching { load() } }
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun displayBody(m: Message): String {
        if (!m.enc) return m.body ?: ""
        val key = myKey; val peer = peerKey
        if (key == null || peer == null || m.body == null || m.iv == null) return "Encrypted message"
        return E2E.decrypt(key.first, peer, conv.id, m.body, m.iv) ?: "Can't decrypt on this device"
    }

    suspend fun sendPayload(payload: JSONObject) {
        payload.put("client_id", UUID.randomUUID().toString())
        val r = api.call("POST", "/conversations/${conv.id}/messages", payload)
        (r.optJSONObject("message") ?: r).let { messages.add(parseMessage(it)) }
    }

    fun sendText(text: String) {
        val trimmed = text.trim(); if (trimmed.isEmpty()) return
        draft = ""
        scope.launch {
            try {
                val key = myKey; val peer = peerKey
                if (isDm && key != null && peer != null) {
                    val (ct, iv) = withContext(Dispatchers.Default) {
                        E2E.encrypt(key.first, peer, conv.id, trimmed)
                    }
                    sendPayload(JSONObject().put("body", ct).put("enc", 1).put("iv", iv).put("kind", "text"))
                } else {
                    sendPayload(JSONObject().put("body", trimmed).put("kind", "text"))
                }
            } catch (e: Exception) { error = e.message }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface.copy(alpha=.94f)).padding(horizontal=6.dp,vertical=7.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { DixlenIcon(DxIcon.Back,MaterialTheme.colorScheme.onSurface,size=25.dp) }
            Avatar(conv.displayAvatar, conv.displayTitle, 40)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(conv.displayTitle, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    when {
                        isDm && peerKey != null -> "online"
                        conv.kind == "group" -> "${conv.memberCount} members"
                        conv.kind == "channel" -> "Channel"
                        else -> "@${conv.otherUsername ?: ""}"
                    },
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ErrorBar(error) { scope.launch { load() } }
        if (loading && messages.isEmpty()) Box(Modifier.weight(1f)) { LoadingBox() }
        else LazyColumn(state = listState, modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(messages, key = { it.id }) { m ->
                val mine = m.senderId == me?.id
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Column(
                        Modifier.clip(RoundedCornerShape(topStart=18.dp,topEnd=18.dp,bottomStart=if(mine)18.dp else 5.dp,bottomEnd=if(mine)5.dp else 18.dp))
                            .background(if (mine) Violet else MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .widthInMax(300),
                    ) {
                        if (!mine && conv.kind != "dm" && m.senderName != null) {
                            Text(m.senderName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Violet)
                        }
                        if (!m.mediaUrl.isNullOrEmpty()) {
                            val mime = m.mediaMime ?: ""
                            when {
                                mime.startsWith("image") -> AsyncImage(model = m.mediaUrl,
                                    contentDescription = m.mediaName, contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                                        .clip(RoundedCornerShape(12.dp)))
                                mime.startsWith("video") -> Box(Modifier.fillMaxWidth().height(220.dp)
                                    .clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
                                    VideoPlayer(m.mediaUrl, autoPlay = false, loop = false)
                                }
                                else -> Text(m.mediaName ?: "File",
                                    color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        val body = displayBody(m)
                        if (body.isNotBlank()) Text(body,
                            color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                        Text(clockTime(m.createdAt), fontSize = 10.sp,
                            color = if (mine) Color.White.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { showAttach = true }) {
                DixlenIcon(DxIcon.Attach,MaterialTheme.colorScheme.onSurfaceVariant,size=DesignTokens.Component.Icon)
            }
            OutlinedTextField(draft, { draft = it }, placeholder = { Text("Message") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), maxLines = 4)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(DesignTokens.Component.ReelsRailTarget).clip(CircleShape).background(Violet)
                .clickable { sendText(draft) }, contentAlignment = Alignment.Center) {
                DixlenIcon(DxIcon.Send,Color.White,size=23.dp,filled=true)
            }
        }
    }

    if (showAttach) {
        ModalBottomSheet(onDismissRequest = { showAttach = false }) {
            AttachSheet(api,
                onSendText = { text -> showAttach = false; sendText(text) },
                onSendMedia = { uri, mime, name ->
                    showAttach = false
                    scope.launch {
                        try {
                            val bytes = withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.readBytes()
                            } ?: throw IllegalStateException("Could not read file")
                            val up = api.uploadMedia(bytes, name, mime)
                            val key = up.optString("key").ifEmpty { up.optJSONObject("media")?.optString("key") ?: "" }
                            sendPayload(JSONObject()
                                .put("kind", when {
                                    mime.startsWith("image") -> "image"
                                    mime.startsWith("video") -> "video"
                                    mime.startsWith("audio") -> "audio"
                                    else -> "file"
                                })
                                .put("media_key", key).put("media_name", name)
                                .put("media_mime", mime).put("media_size", bytes.size))
                        } catch (e: Exception) { error = e.message }
                    }
                })
        }
    }
}

private fun Modifier.widthInMax(max: Int): Modifier =
    this.then(Modifier.padding(0.dp)).let { it }

@Composable
fun AttachSheet(api: Api, onSendText: (String) -> Unit, onSendMedia: (Uri, String, String) -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Gallery") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        uris.firstOrNull()?.let { uri ->
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            onSendMedia(uri, mime, "media")
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val mime = context.contentResolver.getType(it) ?: "application/octet-stream"
            onSendMedia(it, mime, "file")
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val mime = context.contentResolver.getType(it) ?: "audio/mpeg"
            onSendMedia(it, mime, "music")
        }
    }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { onSendMedia(it, "image/jpeg", "photo.jpg") }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    fun has(perm: String) = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 240.dp).padding(horizontal = 16.dp)) {
            when (tab) {
                "Gallery" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gallery", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Real gallery access: every photo and video on this phone, with durations and multi-select in the system picker.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Button(onClick = {
                        if (!has(Manifest.permission.READ_MEDIA_IMAGES) && !has(Manifest.permission.READ_MEDIA_VIDEO)) {
                            permission.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO))
                        }
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Choose from gallery") }
                    Button(onClick = {
                        if (!has(Manifest.permission.CAMERA)) permission.launch(arrayOf(Manifest.permission.CAMERA))
                        val file = java.io.File(context.cacheDir, "camera").apply { mkdirs() }
                        val photo = java.io.File(file, "photo_${System.currentTimeMillis()}.jpg")
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context, "${context.packageName}.fileprovider", photo)
                        cameraUri = uri
                        camera.launch(uri)
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Take photo") }
                }
                "File" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("File", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Browse internal storage and send any file without compression.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Button(onClick = { filePicker.launch("*/*") }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Browse files") }
                }
                "Location" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Location", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(status ?: "Share where you are right now.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Button(onClick = {
                        if (!has(Manifest.permission.ACCESS_FINE_LOCATION)) {
                            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            status = "Allow location, then tap again."
                        } else {
                            scope.launch {
                                val loc = withContext(Dispatchers.IO) {
                                    val lm = context.getSystemService(LocationManager::class.java)
                                    listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                                        .firstNotNullOfOrNull { p ->
                                            runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                                        }
                                }
                                if (loc != null) {
                                    onSendText("https://maps.google.com/?q=${loc.latitude},${loc.longitude}")
                                } else status = "Location not available yet. Turn GPS on and retry."
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Send my location") }
                }
                "Contact" -> ContactTab(api, onSendText) { permission.launch(arrayOf(Manifest.permission.READ_CONTACTS)) }
                "Music" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Music", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Your phone's music library, searchable in the system picker.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Button(onClick = {
                        if (!has(Manifest.permission.READ_MEDIA_AUDIO)) {
                            permission.launch(arrayOf(Manifest.permission.READ_MEDIA_AUDIO))
                        }
                        audioPicker.launch("audio/*")
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Choose music") }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Gallery" to DxIcon.Grid, "File" to DxIcon.Attach, "Location" to DxIcon.Search, "Contact" to DxIcon.User, "Music" to DxIcon.Music)
                .forEach { (label, icon) ->
                    Column(
                        Modifier.clip(RoundedCornerShape(22.dp))
                            .background(if (tab == label) Violet.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { tab = label }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DixlenIcon(icon,if(tab==label)Violet else MaterialTheme.colorScheme.onSurfaceVariant,size=22.dp)
                        Text(label, fontSize = 11.sp,
                            fontWeight = if (tab == label) FontWeight.Bold else FontWeight.Normal,
                            color = if (tab == label) Violet else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
        }
    }
}

@Composable
private fun ContactTab(api: Api, onSendText: (String) -> Unit, requestPermission: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val contacts = remember { mutableStateListOf<Pair<String, String>>() }
    var loaded by remember { mutableStateOf(false) }
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

    LaunchedEffect(granted) {
        if (!granted) { loaded = true; return@LaunchedEffect }
        withContext(Dispatchers.IO) {
            val list = mutableListOf<Pair<String, String>>()
            runCatching {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER),
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
                )?.use { cursor ->
                    while (cursor.moveToNext() && list.size < 300) {
                        val name = cursor.getString(0) ?: continue
                        val number = cursor.getString(1) ?: continue
                        list.add(name to number)
                    }
                }
            }
            contacts.clear(); contacts.addAll(list.distinctBy { it.second })
        }
        loaded = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Contact", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        if (!granted) {
            Text("Allow contacts to send a contact card from your phone book.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Button(onClick = requestPermission, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Allow contacts") }
        } else {
            OutlinedTextField(query, { query = it }, placeholder = { Text("Search contacts") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp))
            if (!loaded) Text("Loading contacts…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(contacts.filter { query.isBlank() || it.first.contains(query, true) },
                    key = { it.second }) { (name, number) ->
                    Row(Modifier.fillMaxWidth().clickable { onSendText("$name\n$number") }
                        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(null, name, 42)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(name, fontWeight = FontWeight.SemiBold)
                            Text(number, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
