package com.dixlen.android

// GENERATED from design/tokens.json (6a4e26b81d03). Do not edit.
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object DesignTokens {
    interface Palette {
        val Accent: Color
        val AccentDark: Color
        val AccentHover: Color
        val AccentInk: Color
        val AccentLight: Color
        val AccentSoft: Color
        val Bg: Color
        val Border: Color
        val Danger: Color
        val DangerHover: Color
        val DangerSoft: Color
        val Divider: Color
        val Gold: Color
        val Highlight: Color
        val Like: Color
        val OnAccent: Color
        val OnDanger: Color
        val ProgressTrack: Color
        val Success: Color
        val Surface: Color
        val SurfaceAlt: Color
        val SurfaceHover: Color
        val Text: Color
        val TextFaint: Color
        val TextMuted: Color
        val Verified: Color
    }
    object Light : Palette {
        override val Accent = Color(0xFF615DFA)
        override val AccentDark = Color(0xFF45437F)
        override val AccentHover = Color(0xFF504CE0)
        override val AccentInk = Color(0xFF453FD6)
        override val AccentLight = Color(0xFFA5A1FF)
        override val AccentSoft = Color(0xFFEEEEFF)
        override val Bg = Color(0xFFFAFAFA)
        override val Border = Color(0xFFE2E2E8)
        override val Danger = Color(0xFFC81E2B)
        override val DangerHover = Color(0xFFB91F2C)
        override val DangerSoft = Color(0xFFFDF0F1)
        override val Divider = Color(0xFFECECF0)
        override val Gold = Color(0xFFFFC107)
        override val Highlight = Color(0xFFF0F0F3)
        override val Like = Color(0xFFFF2D55)
        override val OnAccent = Color(0xFFFFFFFF)
        override val OnDanger = Color(0xFFFFFFFF)
        override val ProgressTrack = Color(0xFFE6E6EC)
        override val Success = Color(0xFF1A9E4B)
        override val Surface = Color(0xFFFFFFFF)
        override val SurfaceAlt = Color(0xFFF5F5F7)
        override val SurfaceHover = Color(0xFFE9E9EE)
        override val Text = Color(0xFF17171C)
        override val TextFaint = Color(0xFF646874)
        override val TextMuted = Color(0xFF4F525E)
        override val Verified = Color(0xFF1D9BF0)
    }
    object Dark : Palette {
        override val Accent = Color(0xFF615DFA)
        override val AccentDark = Color(0xFF45437F)
        override val AccentHover = Color(0xFF504CE0)
        override val AccentInk = Color(0xFFA5A1FF)
        override val AccentLight = Color(0xFFA5A1FF)
        override val AccentSoft = Color(0xFF26244D)
        override val Bg = Color(0xFF0C0C0F)
        override val Border = Color(0xFF282830)
        override val Danger = Color(0xFFFF8A94)
        override val DangerHover = Color(0xFFFFB3BA)
        override val DangerSoft = Color(0xFF33161A)
        override val Divider = Color(0xFF282830)
        override val Gold = Color(0xFFFFC107)
        override val Highlight = Color(0xFF1F1F26)
        override val Like = Color(0xFFFF2D55)
        override val OnAccent = Color(0xFFFFFFFF)
        override val OnDanger = Color(0xFF17171C)
        override val ProgressTrack = Color(0xFF282830)
        override val Success = Color(0xFF1A9E4B)
        override val Surface = Color(0xFF141419)
        override val SurfaceAlt = Color(0xFF1F1F26)
        override val SurfaceHover = Color(0xFF26262E)
        override val Text = Color(0xFFF2F2F4)
        override val TextFaint = Color(0xFF9696A2)
        override val TextMuted = Color(0xFFB8B8C2)
        override val Verified = Color(0xFF1D9BF0)
    }
    val StoryRing = listOf(Color(0xFFFFB020), Color(0xFFFF2D78), Color(0xFF615DFA))
    val CoverGradient = listOf(Color(0xFF615DFA), Color(0xFFFA5DA8))
    object Type {
        val Body = 15.sp
        val BodyEmphasis = 16.sp
        val Caption = 12.sp
        val CardTitle = 18.sp
        val LargeTitle = 24.sp
        val PageTitle = 20.sp
        val Secondary = 13.sp
    }
    object Spacing {
        val S1 = 4.dp
        val S2 = 8.dp
        val S3 = 12.dp
        val S4 = 16.dp
        val S5 = 20.dp
        val S6 = 24.dp
        val S8 = 32.dp
        val S10 = 40.dp
        val S12 = 48.dp
    }
    object Radius {
        val Card = 14.dp
        val Control = 10.dp
        val Pill = 999.dp
        val Sheet = 20.dp
    }
    object Motion {
        const val BaseMs = 180
        const val FastMs = 120
        const val SlowMs = 320
    }
    object Component {
        val Avatar = 44.dp
        val AvatarLarge = 88.dp
        val AvatarSmall = 40.dp
        val BottomNavCapsuleHeight = 32.dp
        val BottomNavCapsuleWidth = 56.dp
        val BottomNavHeight = 56.dp
        val BottomNavIcon = 26.dp
        val ExploreGap = 2.dp
        val Icon = 26.dp
        val QuickShareAvatar = 56.dp
        val ReelsRailCount = 12.dp
        val ReelsRailGap = 18.dp
        val ReelsRailIcon = 28.dp
        val ReelsRailTarget = 48.dp
        val SheetHandleHeight = 5.dp
        val SheetHandleWidth = 36.dp
        val StoryProgressHeight = 2.dp
        val TouchTarget = 44.dp
    }
    object ComponentValue {
        const val IconStroke = 1.9f
        const val SheetSnapHalf = 0.45f
        const val SheetSnapFull = 0.92f
        const val ExploreColumns = 3
        const val ExploreAspectRatio = 0.75f
        const val StoryPreviousZone = 0.3f
        const val QuickShareScale = 1.15f
    }
}
