package ir.dixlen.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

val Violet = Color(0xFF615DFA)
val VioletDark = Color(0xFF4A47D6)

@Composable
fun DixlenTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(
        primary = Violet, onPrimary = Color.White,
        background = Color(0xFF0B0B12), surface = Color(0xFF15151F),
        surfaceVariant = Color(0xFF1E1E2B), onBackground = Color(0xFFF2F2F7),
        onSurface = Color(0xFFF2F2F7), onSurfaceVariant = Color(0xFF9A9AB0),
        outline = Color(0xFF2A2A3A),
    ) else lightColorScheme(
        primary = Violet, onPrimary = Color.White,
        background = Color.White, surface = Color.White,
        surfaceVariant = Color(0xFFF2F2F7), onBackground = Color(0xFF111118),
        onSurface = Color(0xFF111118), onSurfaceVariant = Color(0xFF6B6B7E),
        outline = Color(0xFFE3E3EC),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun Avatar(url: String?, name: String, size: Int = 44, ring: Boolean = false, onClick: (() -> Unit)? = null) {
    val mod = Modifier.size(size.dp)
        .then(if (ring) Modifier.background(Brush.linearGradient(listOf(Violet, Color(0xFFFA5DA8))), CircleShape).padding(2.5.dp) else Modifier)
        .clip(CircleShape)
        .background(Violet.copy(alpha = 0.25f))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    Box(mod, contentAlignment = Alignment.Center) {
        if (!url.isNullOrEmpty()) {
            AsyncImage(model = url, contentDescription = name, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        } else {
            Text(name.take(1).uppercase().ifEmpty { "D" }, fontWeight = FontWeight.Bold,
                color = Violet, fontSize = (size * 0.42).sp)
        }
    }
}

@Composable
fun LoadingBox(text: String = "Loading…") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Violet)
            Spacer(Modifier.height(12.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyBox(title: String, subtitle: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ErrorBar(message: String?, onRetry: () -> Unit) {
    if (message == null) return
    Row(
        Modifier.fillMaxWidth().padding(12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable { onRetry() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text("Retry", fontWeight = FontWeight.Bold, color = Violet)
    }
}

fun timeAgo(ts: Long): String {
    if (ts <= 0) return ""
    val diff = System.currentTimeMillis() - ts
    val min = diff / 60000
    return when {
        min < 1 -> "now"
        min < 60 -> "${min}m"
        min < 1440 -> "${min / 60}h"
        min < 10080 -> "${min / 1440}d"
        else -> "${min / 10080}w"
    }
}

fun clockTime(ts: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(ts))

fun countLabel(n: Int): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format("%.1fK", n / 1_000f)
    else -> n.toString()
}
