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

// Settings + Sky VPN ke baare mein.
@Composable
fun AboutScreen(version: String, onBack: () -> Unit, open: (String) -> Unit, openVpnSettings: () -> Unit) {
    var auto by remember { mutableStateOf(Prefs.autoConnect) }
    var smart by remember { mutableStateOf(Prefs.smart) }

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
        Text("Free sources inside", color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        LinkRow(I.GLOBE, C.blue2, "VPN Gate", "Volunteer OpenVPN servers in many countries, run by the University of Tsukuba, Japan") {
            open("https://www.vpngate.net/en/")
        }
        Spacer(Modifier.height(10.dp))
        LinkRow(I.GLOBE, C.cyan, "VPNBook", "Free OpenVPN servers in the US, Canada, UK, Germany, France and Poland") {
            open("https://www.vpnbook.com/freevpn/openvpn")
        }
        Spacer(Modifier.height(10.dp))
        LinkRow(I.BOLT, C.gold2, "Cloudflare WARP", "Cloudflare's free WireGuard tunnel on the nearest location") {
            open("https://one.one.one.one/")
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
        ChannelCard(open)
        MadeBy(open)
        Text(
            "Built on OpenVPN for Android (ics-openvpn) by Arne Schwabe, GPL v2. WireGuard library Apache 2.0.",
            color = C.dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        )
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
