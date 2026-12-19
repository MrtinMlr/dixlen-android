package com.dixlen.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class DxIcon { Home, Reels, Chat, Search, Bell, Heart, Comment, Repost, Share, Bookmark, Plus, Dots, Send, Attach, Mic, Play, Check, Back, Settings, Music, Grid, User }

@Composable
fun DixlenIcon(icon: DxIcon, tint: Color, modifier: Modifier = Modifier, size: Dp = DesignTokens.Component.Icon, filled: Boolean = false) {
    Canvas(modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun p(x: Float, y: Float) = Offset(w * x, h * y)
        val stroke = Stroke(width = DesignTokens.ComponentValue.IconStroke.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(a: Offset, b: Offset, width: Float = .085f) = drawLine(tint, a, b, w * width, StrokeCap.Round)
        fun path(fill: Boolean = filled, block: Path.() -> Unit) {
            val path = Path().apply(block)
            if (fill) drawPath(path, tint) else drawPath(path, tint, style = stroke)
        }
        when (icon) {
            DxIcon.Home -> path { moveTo(w*.14f,h*.48f); lineTo(w*.5f,h*.14f); lineTo(w*.86f,h*.48f); lineTo(w*.86f,h*.86f); lineTo(w*.62f,h*.86f); lineTo(w*.62f,h*.62f); lineTo(w*.38f,h*.62f); lineTo(w*.38f,h*.86f); lineTo(w*.14f,h*.86f); close() }
            DxIcon.Reels -> { drawRoundRect(tint, p(.16f,.12f), Size(w*.68f,h*.76f), CornerRadius(w*.18f), style = stroke); line(p(.16f,.32f),p(.84f,.32f)); line(p(.36f,.12f),p(.26f,.32f)); line(p(.62f,.12f),p(.52f,.32f)); path(true) { moveTo(w*.43f,h*.48f); lineTo(w*.43f,h*.72f); lineTo(w*.65f,h*.60f); close() } }
            DxIcon.Chat -> path { moveTo(w*.16f,h*.18f); lineTo(w*.84f,h*.18f); quadraticBezierTo(w*.92f,h*.18f,w*.92f,h*.30f); lineTo(w*.92f,h*.62f); quadraticBezierTo(w*.92f,h*.74f,w*.80f,h*.74f); lineTo(w*.42f,h*.74f); lineTo(w*.20f,h*.90f); lineTo(w*.20f,h*.74f); quadraticBezierTo(w*.08f,h*.74f,w*.08f,h*.62f); lineTo(w*.08f,h*.30f); quadraticBezierTo(w*.08f,h*.18f,w*.16f,h*.18f); close() }
            DxIcon.Search -> { drawCircle(tint, w*.30f, p(.43f,.43f), style = stroke); line(p(.65f,.65f),p(.88f,.88f),.10f) }
            DxIcon.Bell -> { path { moveTo(w*.28f,h*.76f); lineTo(w*.28f,h*.44f); quadraticBezierTo(w*.28f,h*.20f,w*.50f,h*.16f); quadraticBezierTo(w*.72f,h*.20f,w*.72f,h*.44f); lineTo(w*.72f,h*.76f); lineTo(w*.82f,h*.84f); lineTo(w*.18f,h*.84f); close() }; drawCircle(tint,w*.07f,p(.5f,.92f)) }
            DxIcon.Heart -> path { moveTo(w*.5f,h*.86f); cubicTo(w*.18f,h*.62f,w*.10f,h*.42f,w*.18f,h*.26f); cubicTo(w*.27f,h*.10f,w*.46f,h*.14f,w*.5f,h*.30f); cubicTo(w*.54f,h*.14f,w*.73f,h*.10f,w*.82f,h*.26f); cubicTo(w*.90f,h*.42f,w*.82f,h*.62f,w*.5f,h*.86f); close() }
            DxIcon.Comment -> { path { moveTo(w*.18f,h*.16f); lineTo(w*.82f,h*.16f); quadraticBezierTo(w*.90f,h*.16f,w*.90f,h*.26f); lineTo(w*.90f,h*.62f); quadraticBezierTo(w*.90f,h*.72f,w*.80f,h*.72f); lineTo(w*.38f,h*.72f); lineTo(w*.18f,h*.88f); close() }; listOf(.34f,.5f,.66f).forEach { drawCircle(tint,w*.045f,p(it,.44f)) } }
            DxIcon.Repost -> { line(p(.28f,.34f),p(.72f,.34f)); line(p(.62f,.22f),p(.74f,.34f)); line(p(.62f,.46f),p(.74f,.34f)); line(p(.72f,.68f),p(.28f,.68f)); line(p(.38f,.56f),p(.26f,.68f)); line(p(.38f,.80f),p(.26f,.68f)) }
            DxIcon.Share -> path { moveTo(w*.84f,h*.16f); quadraticBezierTo(w*.58f,h*.42f,w*.30f,h*.50f); quadraticBezierTo(w*.18f,h*.54f,w*.14f,h*.86f); quadraticBezierTo(w*.34f,h*.66f,w*.58f,h*.66f); quadraticBezierTo(w*.78f,h*.66f,w*.86f,h*.82f); lineTo(w*.86f,h*.30f); close() }
            DxIcon.Bookmark -> path { moveTo(w*.28f,h*.14f); lineTo(w*.72f,h*.14f); quadraticBezierTo(w*.80f,h*.14f,w*.80f,h*.24f); lineTo(w*.80f,h*.86f); lineTo(w*.5f,h*.66f); lineTo(w*.20f,h*.86f); lineTo(w*.20f,h*.24f); quadraticBezierTo(w*.20f,h*.14f,w*.28f,h*.14f); close() }
            DxIcon.Plus -> { line(p(.5f,.16f),p(.5f,.84f),.075f); line(p(.16f,.5f),p(.84f,.5f),.075f) }
            DxIcon.Dots -> listOf(.24f,.5f,.76f).forEach { drawCircle(tint,w*.055f,p(it,.5f)) }
            DxIcon.Send -> path { moveTo(w*.10f,h*.50f); lineTo(w*.88f,h*.14f); lineTo(w*.62f,h*.88f); lineTo(w*.48f,h*.62f); close(); line(p(.48f,.62f),p(.88f,.14f)) }
            DxIcon.Attach -> path(false) { moveTo(w*.68f,h*.24f); lineTo(w*.34f,h*.58f); quadraticBezierTo(w*.20f,h*.72f,w*.34f,h*.84f); quadraticBezierTo(w*.48f,h*.94f,w*.62f,h*.80f); lineTo(w*.84f,h*.56f); quadraticBezierTo(w*.94f,h*.44f,w*.82f,h*.34f); quadraticBezierTo(w*.70f,h*.24f,w*.58f,h*.36f); lineTo(w*.38f,h*.58f) }
            DxIcon.Mic -> { drawRoundRect(tint,p(.38f,.10f),Size(w*.24f,h*.48f),CornerRadius(w*.12f),style=stroke); path(false){ moveTo(w*.24f,h*.46f); quadraticBezierTo(w*.24f,h*.76f,w*.5f,h*.76f); quadraticBezierTo(w*.76f,h*.76f,w*.76f,h*.46f)}; line(p(.5f,.76f),p(.5f,.90f)) }
            DxIcon.Play -> path(true) { moveTo(w*.34f,h*.20f); lineTo(w*.34f,h*.80f); lineTo(w*.82f,h*.50f); close() }
            DxIcon.Check -> { line(p(.18f,.54f),p(.42f,.76f),.10f); line(p(.42f,.76f),p(.84f,.26f),.10f) }
            DxIcon.Back -> { line(p(.78f,.5f),p(.24f,.5f)); line(p(.42f,.28f),p(.22f,.5f)); line(p(.42f,.72f),p(.22f,.5f)) }
            DxIcon.Settings -> { drawCircle(tint,w*.16f,p(.5f,.5f),style=stroke); for (i in 0 until 8) { val a=i*Math.PI/4; line(p(.5f+kotlin.math.cos(a).toFloat()*.27f,.5f+kotlin.math.sin(a).toFloat()*.27f),p(.5f+kotlin.math.cos(a).toFloat()*.40f,.5f+kotlin.math.sin(a).toFloat()*.40f),.09f) } }
            DxIcon.Music -> { line(p(.62f,.78f),p(.62f,.22f)); line(p(.62f,.22f),p(.84f,.30f)); drawCircle(tint,w*.14f,p(.48f,.80f),style=stroke) }
            DxIcon.Grid -> { listOf(.16f,.40f,.64f).forEach { x -> listOf(.16f,.40f,.64f).forEach { y -> drawRoundRect(tint,p(x,y),Size(w*.20f,h*.20f),CornerRadius(w*.04f),style=stroke) } } }
            DxIcon.User -> { drawCircle(tint,w*.18f,p(.5f,.34f),style=stroke); path(false){ moveTo(w*.18f,h*.86f); quadraticBezierTo(w*.24f,h*.62f,w*.5f,h*.62f); quadraticBezierTo(w*.76f,h*.62f,w*.82f,h*.86f)} }
        }
    }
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
