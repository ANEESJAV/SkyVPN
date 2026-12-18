package com.yourvpn.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourvpn.app.ListState
import com.yourvpn.app.Prefs
import com.yourvpn.app.Server
import com.yourvpn.app.Source
import com.yourvpn.app.speedText

@Composable
fun ServersScreen(
    list: ListState, current: String?,
    onBack: () -> Unit, onPick: (Server) -> Unit, onRefresh: () -> Unit,
    onImport: () -> Unit, onPaste: () -> Unit, onDelete: (Server) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf("all") }
    var q by rememberSaveable { mutableStateOf("") }
    var favs by remember { mutableStateOf(Prefs.favs) }

    val shown = remember(list.servers, tab, q, favs) {
        list.servers.filter { s ->
            (tab == "all" || (tab == "fav" && s.id in favs) || s.source.name == tab) &&
                (q.isBlank() || s.country.contains(q, true) || s.name.contains(q, true) || s.cc.equals(q, true))
        }.sortedWith(compareByDescending<Server> { it.id in favs }.thenBy { it.source.ordinal }.thenBy { if (it.live > 0) it.live else if (it.live == -2) 200_000 else 99_999 })
    }

    Column(Modifier.fillMaxSize()) {
        // ---- sar ----
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Slab(radius = 15.dp, depth = 4.dp, onClick = onBack) { Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(I.BACK, C.ink2, 20.dp) } }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pick a server", color = C.ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("${list.servers.size} free servers from ${list.counts.size} sources", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            val inf = rememberInfiniteTransition(label = "r")
            val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "s")
            Slab(radius = 15.dp, depth = 4.dp, onClick = onRefresh) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(I.REFRESH, C.gold2, 20.dp, if (list.loading) Modifier.rotate(spin) else Modifier) }
            }
        }

        // ---- talash ----
        Slab(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), top = C.s1, bottom = C.s1, radius = 16.dp, depth = 3.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(I.SEARCH, C.mute, 18.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (q.isEmpty()) Text("Search a country", color = C.dim, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    BasicTextField(q, { q = it }, singleLine = true, cursorBrush = SolidColor(C.gold2),
                        textStyle = TextStyle(color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold), modifier = Modifier.fillMaxWidth())
                }
                if (q.isNotEmpty()) Ico(I.CLOSE, C.mute, 16.dp, Modifier.clickable { q = "" })
            }
        }

        // ---- source ke chips ----
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TabChip("All", list.servers.size, tab == "all", C.gold2) { tab = "all" }
            TabChip("Favorites", favs.size, tab == "fav", C.gold2) { tab = "fav" }
            Source.entries.forEach { s -> TabChip(s.label, list.counts[s] ?: 0, tab == s.name, srcColor(s)) { tab = s.name } }
        }

        LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ghaltiyan
            list.errors.forEach { (src, msg) ->
                if (tab == "all" || tab == src.name) item(key = "e" + src.name) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.red2.copy(alpha = .1f)).border(1.dp, C.red2.copy(alpha = .35f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                        Text("$msg. Tap the refresh button to try again.", color = C.red1, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (tab == "all" || tab == Source.MINE.name) item(key = "imp") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Slab(Modifier.weight(1f), top = Color(0xFF123526), bottom = Color(0xFF0C2419), edge = Color(0xFF04140D), border = C.green2.copy(alpha = .35f), radius = 16.dp, depth = 5.dp, onClick = onImport) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ico(I.FILE, C.green1, 18.dp); Spacer(Modifier.width(8.dp))
                            Column { Text("Add a file", color = C.ink, fontWeight = FontWeight.Black, fontSize = 13.5.sp); Text(".ovpn or WireGuard .conf", color = C.mute, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Slab(Modifier.weight(1f), radius = 16.dp, depth = 5.dp, onClick = onPaste) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ico(I.CODE, C.gold2, 18.dp); Spacer(Modifier.width(8.dp))
                            Column { Text("Paste a config", color = C.ink, fontWeight = FontWeight.Black, fontSize = 13.5.sp); Text("From any free provider", color = C.mute, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
            if (list.loading && list.servers.size <= 1) item(key = "load") {
                Text("Loading free servers from VPN Gate and VPNBook…", color = C.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
            }
            if (!list.loading && shown.isEmpty()) item(key = "none") {
                Text(if (tab == "fav") "Tap the star on any server to keep it here." else "Nothing here yet.", color = C.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
            }
            items(shown, key = { it.id }) { s ->
                ServerRow(s, s.id == current, s.id in favs,
                    onPick = { onPick(s) },
                    onFav = { favs = if (s.id in favs) favs - s.id else favs + s.id; Prefs.favs = favs },
                    onDelete = if (s.source == Source.MINE) ({ onDelete(s) }) else null)
            }
        }
    }
}

@Composable
private fun TabChip(label: String, n: Int, on: Boolean, col: Color, click: () -> Unit) {
    Slab(top = if (on) col else C.s2, bottom = if (on) col.copy(alpha = .8f) else C.s1, edge = if (on) col.copy(alpha = .45f) else C.edge,
        border = if (on) Color.Transparent else C.line, radius = 13.dp, depth = 4.dp, onClick = click) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (on) Color(0xFF14110A) else C.ink2, fontWeight = FontWeight.Black, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            Text("$n", color = if (on) Color(0xFF14110A).copy(alpha = .7f) else C.dim, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ServerRow(s: Server, on: Boolean, fav: Boolean, onPick: () -> Unit, onFav: () -> Unit, onDelete: (() -> Unit)?) {
    Slab(Modifier.fillMaxWidth(), top = if (on) Color(0xFF1C2E28) else C.s2, bottom = if (on) Color(0xFF12201B) else C.s1,
        border = if (on) C.green2.copy(alpha = .6f) else C.line, radius = 18.dp, depth = 5.dp, onClick = onPick) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ServerFlag(s, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.country, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(s.source.short, srcColor(s.source))
                    Spacer(Modifier.width(6.dp))
                    val info = listOfNotNull(
                        s.name.takeIf { s.source != Source.WARP },
                        speedText(s.speedBps).takeIf { it.isNotEmpty() },
                        if (s.ping > 0) "${s.ping} ms" else null,
                        if (s.source == Source.WARP) "WireGuard, unlimited" else null,
                    ).joinToString("  ·  ")
                    Text(info, color = C.mute, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            if (on) { Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(C.green2), contentAlignment = Alignment.Center) { Ico(I.CHECK, Color(0xFF032417), 14.dp) }; Spacer(Modifier.width(8.dp)) }
            Bars(s.bars, if (s.bars >= 3) C.green2 else if (s.bars == 2) C.gold2 else C.red2)
            Spacer(Modifier.width(10.dp))
            if (onDelete != null) Ico(I.TRASH, C.red1, 20.dp, Modifier.clickable { onDelete() }.padding(2.dp))
            else Ico(if (fav) I.STAR_ON else I.STAR, if (fav) C.gold2 else C.dim, 22.dp, Modifier.clickable { onFav() }.padding(2.dp))
        }
    }
}
