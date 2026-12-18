package com.yourvpn.app.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourvpn.app.Prefs
import com.yourvpn.app.SPLIT_APPS

// Settings + Sky VPN ke baare mein.
@Composable
fun AboutScreen(version: String, onBack: () -> Unit, open: (String) -> Unit, openVpnSettings: () -> Unit) {
    var auto by remember { mutableStateOf(Prefs.autoConnect) }
    var smart by remember { mutableStateOf(Prefs.smart) }
    var dns by remember { mutableStateOf(Prefs.dns) }
    var proto by remember { mutableStateOf(Prefs.protocol) }
    var cap by remember { mutableStateOf(Prefs.dataCapMb) }
    var theme by remember { mutableStateOf(Prefs.theme) }
    var split by remember { mutableStateOf(Prefs.splitApps) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Slab(radius = 15.dp, depth = 4.dp, onClick = onBack) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(I.BACK, C.ink2, 20.dp) }
            }
            Spacer(Modifier.width(12.dp))
            Text("Settings", color = C.ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(54.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Sky VPN", color = C.ink, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text(
                    if (version.isNotEmpty()) "Version $version · Made by Anees" else "Made by Anees",
                    color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "A free, open source VPN. No account, no sign up, no data limit, and no server of its own. " +
                "Sky VPN collects free public VPN servers and connects to them with one tap.",
            color = C.ink2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        )

        Spacer(Modifier.height(18.dp))
        ToggleRow("Connect when the app opens", "Sky VPN connects by itself on launch", auto) {
            auto = it; Prefs.autoConnect = it
        }
        Spacer(Modifier.height(10.dp))
        ToggleRow("Smart connect", "If a server does not answer in 25 seconds, try the next one in the same country", smart) {
            smart = it; Prefs.smart = it
        }
        Spacer(Modifier.height(10.dp))
        LinkRow(I.LOCK, C.gold2, "Always-on and kill switch", "Android VPN settings: keep Sky VPN always on, block traffic if it drops") {
            openVpnSettings()
        }

        Spacer(Modifier.height(20.dp))
        Text("Connection", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        ChoiceRow("DNS", dns) {
            val opts = listOf("Cloudflare 1.1.1.1", "Google 8.8.8.8", "AdGuard", "Quad9")
            dns = opts[(opts.indexOf(dns) + 1) % opts.size]; Prefs.dns = dns
        }
        Spacer(Modifier.height(10.dp))
        ChoiceRow("Protocol", proto) {
            val opts = listOf("Auto", "OpenVPN", "WireGuard")
            proto = opts[(opts.indexOf(proto) + 1) % opts.size]; Prefs.protocol = proto
        }
        Spacer(Modifier.height(10.dp))
        ChoiceRow("Data cap alert", if (cap == 0) "Off" else "$cap MB") {
            val opts = listOf(0, 100, 500, 1000, 5000)
            cap = opts[(opts.indexOf(cap) + 1) % opts.size]; Prefs.dataCapMb = cap
        }

        Spacer(Modifier.height(20.dp))
        Text("Split tunneling", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(4.dp))
        Text("Apps switched on skip the VPN and use your normal connection.",
            color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        SPLIT_APPS.forEach { (name, _) ->
            ToggleRow(name, if (name in split) "Skips the VPN" else "Uses the VPN", name in split) { on ->
                split = if (on) split + name else split - name
                Prefs.splitApps = split
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(10.dp))
        Text("Appearance", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        ChoiceRow("Theme", theme) {
            val opts = listOf("Auto", "Dark", "Light")
            theme = opts[(opts.indexOf(theme) + 1) % opts.size]; Prefs.theme = theme
        }
        Text("Theme changes apply when you reopen the app.",
            color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp))

        Spacer(Modifier.height(20.dp))
        Text("Free sources inside", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        LinkRow(I.GLOBE, C.blue2, "VPN Gate", "Volunteer OpenVPN servers in many countries, run by the University of Tsukuba, Japan") {
            
        }
        Spacer(Modifier.height(10.dp))
        LinkRow(I.GLOBE, C.cyan, "VPNBook", "Free OpenVPN servers in the US, Canada, UK, Germany, France and Poland") {
            
        }
        Spacer(Modifier.height(10.dp))
        LinkRow(I.BOLT, C.gold2, "Cloudflare WARP", "Cloudflare's free WireGuard tunnel on the nearest location") {
            
        }
        Spacer(Modifier.height(10.dp))
        Slab(Modifier.fillMaxWidth(), radius = 16.dp, depth = 4.dp) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(I.FILE, C.green2, 20.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("My configs", color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text("Add any .ovpn or WireGuard .conf from the server list, or paste an https server-list link",
                        color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Slab(Modifier.fillMaxWidth(), top = Color(0xFF2A1416), bottom = Color(0xFF1A0E12),
            edge = Color(0xFF0E0608), border = Color(0xFF4A2326), radius = 16.dp, depth = 4.dp) {
            Text(
                "Good to know: these are free public servers run by other people. They are good for opening " +
                    "blocked sites and for public WiFi. The server you pick can see your traffic like any VPN can, " +
                    "so keep banking on HTTPS. Sky VPN keeps no logs and has no backend.",
                color = C.ink2, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(14.dp),
            )
        }

        Spacer(Modifier.height(18.dp))
        MadeBy()
        Text(
            "Built on OpenVPN for Android (ics-openvpn) by Arne Schwabe, GPL v2. WireGuard library Apache 2.0.",
            color = C.dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        )
    }
}

@Composable
private fun ChoiceRow(title: String, value: String, onTap: () -> Unit) {
    Slab(Modifier.fillMaxWidth(), radius = 16.dp, depth = 4.dp, onClick = onTap) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Text(value, color = C.gold2, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text("  \u25BE", color = C.mute, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, on: Boolean, change: (Boolean) -> Unit) {
    Slab(Modifier.fillMaxWidth(), radius = 16.dp, depth = 4.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                Text(sub, color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = on, onCheckedChange = change,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF1B1300), checkedTrackColor = C.gold2,
                    uncheckedThumbColor = C.mute, uncheckedTrackColor = C.s3,
                    uncheckedBorderColor = C.line,
                ),
            )
        }
    }
}

@Composable
private fun LinkRow(icon: I, col: Color, title: String, sub: String, click: () -> Unit) {
    Slab(Modifier.fillMaxWidth(), radius = 16.dp, depth = 4.dp, onClick = click) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(icon, col, 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = C.ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                Text(sub, color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Ico(I.CHEV, C.dim, 18.dp)
        }
    }
}
