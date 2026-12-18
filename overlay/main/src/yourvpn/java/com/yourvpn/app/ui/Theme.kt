package com.yourvpn.app.ui

import androidx.compose.ui.graphics.Color

// YOUR VPN ke rang: gehra raat jaisa peecha, sunehra (band), neela (jur raha), hara (mehfooz). Jamni koi nahi.
object C {
    val bg = Color(0xFF070B14)
    val bg2 = Color(0xFF0B1222)
    val s1 = Color(0xFF111A2E)
    val s2 = Color(0xFF17223A)
    val s3 = Color(0xFF1E2B47)
    val edge = Color(0xFF05080F)
    val line = Color(0xFF243352)
    val ink = Color(0xFFF4F7FF)
    val ink2 = Color(0xFFCBD5EA)
    val mute = Color(0xFF8D9BB8)
    val dim = Color(0xFF5F6E8C)

    val gold1 = Color(0xFFFFD45C)
    val gold2 = Color(0xFFFFB21E)
    val gold3 = Color(0xFFE08A00)
    val goldEdge = Color(0xFF8A5200)

    val green1 = Color(0xFF4DF0B4)
    val green2 = Color(0xFF16C98A)
    val green3 = Color(0xFF0A9566)
    val greenEdge = Color(0xFF04563A)

    val blue1 = Color(0xFF7CC4FF)
    val blue2 = Color(0xFF3D94FF)
    val blue3 = Color(0xFF1F63D6)
    val blueEdge = Color(0xFF0D357A)

    val red1 = Color(0xFFFF8A94)
    val red2 = Color(0xFFFF4D5E)
    val red3 = Color(0xFFD62A3D)
    val redEdge = Color(0xFF7A1220)

    val yt = Color(0xFFFF2D2D)
    val ytEdge = Color(0xFF8E0E0E)
    val cyan = Color(0xFF2DE2E6)
}

// Har source ka apna rang
fun srcColor(s: com.yourvpn.app.Source): Color = when (s) {
    com.yourvpn.app.Source.VPNGATE -> C.blue2
    com.yourvpn.app.Source.VPNBOOK -> C.cyan
    com.yourvpn.app.Source.WARP -> C.gold2
    com.yourvpn.app.Source.MINE -> C.green2
    com.yourvpn.app.Source.SUBS -> C.red2
}
