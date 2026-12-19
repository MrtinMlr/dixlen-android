package ir.dixlen.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DixlenTheme(dark = isSystemInDarkTheme()) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Root()
                }
            }
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data object Reels : Screen
    data object Explore : Screen
    data object Messages : Screen
    data object Create : Screen
    data object EditProfile : Screen
    data class Profile(val username: String) : Screen
    data class Thread(val conv: Conversation) : Screen
}

@Composable
fun Root() {
    val context = LocalContext.current
    val app = remember { context.app() }
    val api = app.api
    var loggedIn by remember { mutableStateOf(api.accessToken != null && api.me != null) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val scope = rememberCoroutineScope()

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        runCatching { api.me() }
        // Unread polling -> local notification (push server comes with FCM later).
        var lastUnread = -1
        while (true) {
            delay(30000)
            runCatching {
                val r = api.call("GET", "/notifications/unread-count")
                val count = r.optInt("count", r.optInt("unread", 0))
                if (lastUnread >= 0 && count > lastUnread) {
                    Notifications.show(context, 1001, "Dixlen", "You have $count unread notifications")
                }
                lastUnread = count
            }
        }
    }

    if (!loggedIn) {
        AuthScreen(api) { loggedIn = true; screen = Screen.Home }
        return
    }

    val mainTabs = listOf(
        Screen.Home to ("Home" to Icons.Filled.Home),
        Screen.Reels to ("Reels" to Icons.Filled.PlayArrow),
        Screen.Explore to ("Search" to Icons.Filled.Search),
        Screen.Messages to ("Messages" to Icons.Filled.Send),
    )
    val showBar = screen !is Screen.Thread && screen !is Screen.EditProfile

    Scaffold(
        bottomBar = {
            if (showBar) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    mainTabs.forEach { (target, labelIcon) ->
                        val (label, icon) = labelIcon
                        val active = screen == target
                        Column(
                            Modifier.clip(RoundedCornerShape(20.dp))
                                .background(if (active) Violet.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { screen = target }
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(icon, label, tint = if (active) Violet else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp))
                            Text(label, fontSize = 10.sp,
                                color = if (active) Violet else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    Column(
                        Modifier.clip(RoundedCornerShape(20.dp))
                            .clickable { api.me?.username?.let { screen = Screen.Profile(it) } }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Avatar(api.me?.avatarUrl, api.me?.displayName ?: "Me", 26)
                        Text("Profile", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        floatingActionButton = {
            if (screen == Screen.Home) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(Violet)
                    .clickable { screen = Screen.Create }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, "Create", tint = Color.White)
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(api, { screen = Screen.Profile(it) }, { screen = Screen.Create })
                Screen.Reels -> ReelsScreen(api) { screen = Screen.Profile(it) }
                Screen.Explore -> ExploreScreen(api) { screen = Screen.Profile(it) }
                Screen.Messages -> MessagesScreen(api,
                    openThread = { screen = Screen.Thread(it) },
                    openProfile = { screen = Screen.Profile(it) })
                Screen.Create -> Column {
                    BackRow("Create") { screen = Screen.Home }
                    CreateScreen(api) { screen = Screen.Home }
                }
                Screen.EditProfile -> EditProfileScreen(api, app.store) { screen = Screen.Profile(api.me?.username ?: "") }
                is Screen.Profile -> Column {
                    if (s.username != api.me?.username) BackRow("@${s.username}") { screen = Screen.Home }
                    ProfileScreen(api, s.username, isMe = s.username == api.me?.username,
                        openProfile = { screen = Screen.Profile(it) },
                        onEdit = { screen = Screen.EditProfile },
                        onMessage = { user ->
                            scope.launch {
                                runCatching {
                                    val r = api.call("POST", "/conversations/dm",
                                        JSONObject().put("username", user.username))
                                    val conv = r.optJSONObject("conversation")?.let(::parseConversation)
                                        ?: Conversation(r.optString("conversation_id"), "dm", null, null,
                                            0, null, false, 0, user.id, user.username,
                                            user.displayName, user.avatarUrl, 2)
                                    screen = Screen.Thread(conv)
                                }
                            }
                        },
                        onLogout = {
                            scope.launch {
                                runCatching { api.call("POST", "/auth/logout", JSONObject()) }
                                api.logoutLocal(); loggedIn = false
                            }
                        })
                }
                is Screen.Thread -> ThreadScreen(api, app.store, s.conv) { screen = Screen.Messages }
            }
        }
    }
}

@Composable
private fun BackRow(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.Filled.ArrowBack, "Back") }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable
fun AuthScreen(api: Api, done: () -> Unit) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("login") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var ageOk by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var challenge by remember { mutableStateOf<String?>(null) }
    var totp by remember { mutableStateOf("") }
    var recoveryCode by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(Violet),
            contentAlignment = Alignment.Center) {
            Text("D", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Text("Dixlen", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Violet)
        Text("Your DM text, readable by exactly two people.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))

        when {
            recoveryCode != null -> {
                Text("Save your recovery code", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                Text(recoveryCode!!, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Violet)
                Spacer(Modifier.height(8.dp))
                Text("It is shown once. Without it, a lost password cannot be recovered.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Button(onClick = done, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("I saved it", fontWeight = FontWeight.Bold)
                }
            }
            challenge != null -> {
                Text("Two-factor code", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(totp, { totp = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("6-digit code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ErrorBar(error) { error = null }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    busy = true
                    scope.launch {
                        try { api.loginTotp(challenge!!, totp); done() }
                        catch (e: Exception) { error = e.message }
                        busy = false
                    }
                }, enabled = !busy && totp.length == 6, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text(if (busy) "Checking…" else "Verify", fontWeight = FontWeight.Bold)
                }
            }
            else -> {
                if (mode == "register") {
                    OutlinedTextField(displayName, { displayName = it }, label = { Text("Name") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedTextField(username, { username = it.trim() }, label = { Text("Username") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(password, { password = it }, label = { Text("Password") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth())
                if (mode == "register") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(ageOk, { ageOk = it })
                        Text("I am 13 or older", fontSize = 13.sp)
                    }
                }
                ErrorBar(error) { error = null }
                Spacer(Modifier.height(14.dp))
                Button(onClick = {
                    busy = true; error = null
                    scope.launch {
                        try {
                            if (mode == "login") {
                                val r = api.login(username, password)
                                if (r.optBoolean("requires_totp")) {
                                    challenge = r.optString("challenge_token")
                                } else done()
                            } else {
                                val r = api.register(username, password, displayName.ifBlank { username })
                                val code = r.optString("recovery_code")
                                if (code.isNotEmpty()) recoveryCode = code else done()
                            }
                        } catch (e: Exception) { error = e.message }
                        busy = false
                    }
                }, enabled = !busy && username.isNotBlank() && password.length >= 8 &&
                    (mode == "login" || ageOk),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text(if (busy) "Please wait…" else if (mode == "login") "Log in" else "Create account",
                        fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    busy = true; error = null
                    scope.launch {
                        try { api.guest(); done() }
                        catch (e: Exception) { error = e.message }
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text("Continue as guest", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { mode = if (mode == "login") "register" else "login"; error = null }) {
                    Text(if (mode == "login") "New here? Create an account" else "Already have an account? Log in",
                        color = Violet)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Dixlen 1.0.0", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EditProfileScreen(api: Api, store: SecureStore, done: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = api.me
    var name by remember { mutableStateOf(me?.displayName ?: "") }
    var bio by remember { mutableStateOf(me?.bio ?: "") }
    var pronouns by remember { mutableStateOf(me?.pronouns ?: "") }
    var links by remember { mutableStateOf((me?.links ?: emptyList()).joinToString("\n")) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var avatarUrl by remember { mutableStateOf(me?.avatarUrl) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                    ?: throw IllegalStateException("Could not read photo")
                val square = cropSquareJpeg(bytes)
                val r = api.uploadAvatar(square, "image/jpeg")
                avatarUrl = r.optJSONObject("user")?.optString("avatar_url")?.takeIf { it.isNotEmpty() }
                    ?: r.optString("avatar_url").takeIf { it.isNotEmpty() } ?: avatarUrl
                runCatching { api.me() }
            } catch (e: Exception) { error = e.message }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        BackRow("Edit profile", done)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(avatarUrl, name.ifBlank { "Me" }, 96)
            TextButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text("Edit picture", color = Violet, fontWeight = FontWeight.Bold) }
            Text("Square crop is applied automatically.", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(name, { name = it }, label = { Text("Name") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(me?.username ?: "", {}, label = { Text("Username") },
            singleLine = true, enabled = false, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(pronouns, { pronouns = it }, label = { Text("Pronouns") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(bio, { bio = it }, label = { Text("Bio") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(links, { links = it }, label = { Text("Links (one per line, up to 5)") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)
        ErrorBar(error) { error = null }
        Spacer(Modifier.height(18.dp))
        Button(onClick = {
            busy = true; error = null
            scope.launch {
                try {
                    val linkArr = JSONArray()
                    links.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(5)
                        .forEach { linkArr.put(it) }
                    api.call("PATCH", "/me", JSONObject()
                        .put("display_name", name).put("bio", bio)
                        .put("pronouns", pronouns).put("links", linkArr))
                    runCatching { api.me() }
                    done()
                } catch (e: Exception) { error = e.message }
                busy = false
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text(if (busy) "Saving…" else "Save", fontWeight = FontWeight.Bold)
        }
    }
}

fun cropSquareJpeg(bytes: ByteArray): ByteArray {
    val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        ?: return bytes
    val side = minOf(bmp.width, bmp.height)
    val x = (bmp.width - side) / 2
    val y = (bmp.height - side) / 2
    val cropped = android.graphics.Bitmap.createBitmap(bmp, x, y, side, side)
    val scaled = android.graphics.Bitmap.createScaledBitmap(cropped, 512, 512, true)
    val out = java.io.ByteArrayOutputStream()
    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
    return out.toByteArray()
}
