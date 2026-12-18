package com.yourvpn.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourvpn.app.ListState
import com.yourvpn.app.Phase
import com.yourvpn.app.Repo
import com.yourvpn.app.Server
import com.yourvpn.app.Source
import com.yourvpn.app.Sources
import com.yourvpn.app.VpnUi
import com.yourvpn.app.bytesText
import com.yourvpn.app.flagOf
import com.yourvpn.app.speedText
import kotlinx.coroutines.delay

// Server ka jhanda gol dabbe mein; WARP ke liye sunehra bijli wala nishan.
@Composable
fun ServerFlag(s: Server, size: Dp = 44.dp) {
    if (s.source == Source.WARP || s.cc.length != 2) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(C.gold1, C.gold3)))
                .border(2.dp, C.goldEdge, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Ico(if (s.source == Source.WARP) I.BOLT else I.GLOBE, Color(0xFF2A1A00), size * .5f) }
    } else {
        FlagBadge(flagOf(s.cc), size)
    }
}

@Composable
fun HomeScreen(
    st: VpnUi, list: ListState, picked: Server?,
    onPower: () -> Unit, onServers: () -> Unit, onSettings: () -> Unit,
    onQuick: (Server) -> Unit, open: (String) -> Unit,
) {
    val server = if (st.phase != Phase.OFF) st.server else picked
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(st.phase) {
        while (st.phase == Phase.ON) { now = System.currentTimeMillis(); delay(1000) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ---- sar: logo, naam, settings ----
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Logo(42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Sky VPN", color = C.ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("Free · No account · No limit", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Slab(radius = 15.dp, depth = 4.dp, onClick = onSettings) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(I.GEAR, C.ink2, 20.dp) }
            }
        }

        Spacer(Modifier.height(18.dp))

        // ---- haalat ----
        val (title, sub, col) = when (st.phase) {
            Phase.ON -> Triple("Protected", server?.let { "${it.country} · ${it.source.label}" } ?: "", C.green2)
            Phase.CONNECTING -> Triple("Connecting…", st.message, C.blue2)
            Phase.ERROR -> Triple("Could not connect", st.message, C.red2)
            Phase.OFF -> Triple("Not protected", "Tap the button to connect", C.gold2)
        }
        Text(title, color = col, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        if (sub.isNotEmpty())
            Text(sub, color = C.mute, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp))

        PowerButton(st.phase, onPower)

        // ---- chuna hua server ----
        Slab(Modifier.fillMaxWidth(), radius = 20.dp, depth = 5.dp, onClick = onServers) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (server != null) ServerFlag(server, 48.dp)
                else Box(Modifier.size(48.dp).clip(CircleShape).background(C.s3), contentAlignment = Alignment.Center) {
                    Ico(I.GLOBE, C.gold2, 24.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(server?.country ?: "Fastest server", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text(
                        when {
                            server == null -> if (list.loading) "Loading free servers…" else "Best server will be picked for you"
                            server.source == Source.WARP -> "Cloudflare WARP · WireGuard"
                            else -> listOfNotNull(
                                server.name.takeIf { it.isNotEmpty() },
                                speedText(server.speedBps).takeIf { it.isNotEmpty() },
                                if (server.ping > 0) "${server.ping} ms" else null,
                            ).joinToString("  ·  ").ifEmpty { server.source.label }
                        },
                        color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                if (server != null) Bars(server.bars, if (server.bars >= 3) C.green2 else if (server.bars == 2) C.gold2 else C.red2)
                Spacer(Modifier.width(8.dp))
                Ico(I.CHEV, C.dim, 18.dp)
            }
        }

        // ---- connect hone par raftaar, data, waqt, IP ----
        if (st.phase == Phase.ON) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Modifier.weight(1f), I.DOWN, C.green2, speedText(st.downBps * 8).ifEmpty { "0 Kbps" }, "Download")
                StatCard(Modifier.weight(1f), I.UP, C.blue2, speedText(st.upBps * 8).ifEmpty { "0 Kbps" }, "Upload")
                StatCard(Modifier.weight(1f), I.CLOCK, C.gold2, timerText(now - st.since), "Time")
            }
            Spacer(Modifier.height(10.dp))
            Slab(Modifier.fillMaxWidth(), radius = 16.dp, depth = 4.dp) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ico(I.SHIELD, C.green2, 18.dp)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        buildString {
                            append("Data used ${bytesText(st.downTotal + st.upTotal)}")
                            if (st.ip.isNotEmpty()) append("  ·  Your IP ${st.ip}")
                        },
                        color = C.ink2, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // ---- jaldi connect: WARP + behtareen mulk ----
        Spacer(Modifier.height(16.dp))
        Text("Quick connect", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickChip(Sources.WARP_SERVER, "WARP", onQuick)
            listOf("JP" to "Japan", "US" to "USA", "GB" to "UK", "DE" to "Germany", "NL" to "Netherlands", "SG" to "Singapore")
                .forEach { (cc, label) ->
                    if (list.servers.any { it.cc == cc }) QuickChip(Repo.best(cc), label, onQuick)
                }
        }

        Spacer(Modifier.height(18.dp))
        ChannelCard(open)
        MadeBy(open)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StatCard(modifier: Modifier, icon: I, col: Color, value: String, label: String) {
    Slab(modifier, radius = 16.dp, depth = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Ico(icon, col, 18.dp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text(label, color = C.mute, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun QuickChip(s: Server, label: String, onQuick: (Server) -> Unit) {
    Slab(radius = 16.dp, depth = 4.dp, onClick = { onQuick(s) }) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            ServerFlag(s, 30.dp)
            Spacer(Modifier.width(8.dp))
            Text(label, color = C.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
        }
    }
}

private fun timerText(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    val h = sec / 3600; val m = (sec % 3600) / 60; val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
