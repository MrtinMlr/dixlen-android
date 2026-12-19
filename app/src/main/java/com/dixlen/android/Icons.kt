package com.dixlen.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class DxIcon { Home, Reels, Chat, Search, Bell, Heart, Comment, Repost, Share, Bookmark, Plus, Dots, Send, Attach, Mic, Play, Check, Back, Settings, Music, Grid, User }

/**
 * Web icons on Android: every glyph is a vector drawable generated from the
 * same paths as web `frontend/components/icons.tsx`
 * (design/generate-icons.py -> design/icons.json -> res/drawable/ic_dx_*).
 * Full catalog: design/icons.html. Do not hand-draw replacements here.
 */
@Composable
fun DixlenIcon(icon: DxIcon, tint: Color, modifier: Modifier = Modifier, size: Dp = DesignTokens.Component.Icon, filled: Boolean = false) {
    val res = when (icon) {
        DxIcon.Home -> if (filled) R.drawable.ic_dx_ig_home_filled else R.drawable.ic_dx_ig_home
        DxIcon.Reels -> if (filled) R.drawable.ic_dx_reels_filled else R.drawable.ic_dx_reels
        DxIcon.Chat -> if (filled) R.drawable.ic_dx_ig_chat_filled else R.drawable.ic_dx_ig_chat
        DxIcon.Search -> if (filled) R.drawable.ic_dx_ig_search_filled else R.drawable.ic_dx_ig_search
        DxIcon.Bell -> R.drawable.ic_dx_bell
        DxIcon.Heart -> if (filled) R.drawable.ic_dx_ig_heart_filled else R.drawable.ic_dx_ig_heart
        DxIcon.Comment -> R.drawable.ic_dx_ig_comment
        DxIcon.Repost -> R.drawable.ic_dx_ig_repost
        DxIcon.Share -> R.drawable.ic_dx_share_nodes
        DxIcon.Bookmark -> if (filled) R.drawable.ic_dx_ig_bookmark_filled else R.drawable.ic_dx_ig_bookmark
        DxIcon.Plus -> R.drawable.ic_dx_plus
        DxIcon.Dots -> R.drawable.ic_dx_dots
        DxIcon.Send -> R.drawable.ic_dx_send
        DxIcon.Attach -> R.drawable.ic_dx_attach
        DxIcon.Mic -> R.drawable.ic_dx_mic
        DxIcon.Play -> R.drawable.ic_dx_ig_play
        DxIcon.Check -> R.drawable.ic_dx_check
        DxIcon.Back -> R.drawable.ic_dx_chevron_left
        DxIcon.Settings -> R.drawable.ic_dx_settings
        DxIcon.Music -> R.drawable.ic_dx_music
        DxIcon.Grid -> R.drawable.ic_dx_grid
        DxIcon.User -> R.drawable.ic_dx_user
    }
    Icon(painterResource(res), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

@Composable
fun VerifiedBadge(size: Dp = 17.dp) {
    Canvas(Modifier.size(size)) {
        val w=size.toPx(); val path=Path()
        for (i in 0 until 24) { val a=i*Math.PI/12; val r=if(i%2==0) w*.48f else w*.40f; val x=w/2+kotlin.math.cos(a).toFloat()*r; val y=w/2+kotlin.math.sin(a).toFloat()*r; if(i==0) path.moveTo(x,y) else path.lineTo(x,y) }
        path.close(); drawPath(path, DesignTokens.Light.Verified)
        drawLine(Color.White, Offset(w*.30f,w*.52f), Offset(w*.45f,w*.67f), w*.11f, StrokeCap.Round)
        drawLine(Color.White, Offset(w*.45f,w*.67f), Offset(w*.72f,w*.34f), w*.11f, StrokeCap.Round)
    }
}

@Composable
fun DixlenMark(size: Dp = 22.dp, tint: Color = Violet) {
    Canvas(Modifier.size(size)) {
        val w=this.size.width; val h=this.size.height
        val path=Path().apply { moveTo(w*.18f,h*.10f); lineTo(w*.52f,h*.10f); quadraticBezierTo(w*.92f,h*.18f,w*.88f,h*.52f); quadraticBezierTo(w*.84f,h*.86f,w*.50f,h*.90f); lineTo(w*.18f,h*.90f); close() }
        drawPath(path,tint)
        val cut=Path().apply { moveTo(w*.36f,h*.28f); lineTo(w*.50f,h*.28f); quadraticBezierTo(w*.68f,h*.34f,w*.66f,h*.52f); quadraticBezierTo(w*.64f,h*.70f,w*.48f,h*.72f); lineTo(w*.36f,h*.72f); close() }
        drawPath(cut, Color.White)
        drawLine(tint, Offset(w*.30f,h*.88f), Offset(w*.76f,h*.16f), w*.09f, StrokeCap.Round)
    }
}
