package com.yourvpn.app

import android.content.Context
import android.content.SharedPreferences

// Har server kahan se aaya
enum class Source(val label: String, val short: String) {
    VPNGATE("VPN Gate", "VPN Gate"),
    VPNBOOK("VPNBook", "VPNBook"),
    WARP("Cloudflare WARP", "WARP"),
    MINE("My configs", "Mine"),
    SUBS("Extra lists", "Extra"), // user ke jode hue https server-list links
}

// Engine: OpenVPN (VPN Gate, VPNBook, apni .ovpn) ya WireGuard (WARP, apni .conf)
enum class Kind { OPENVPN, WIREGUARD }

data class Server(
    val id: String,
    val source: Source,
    val kind: Kind,
    val name: String,          // dikhane wala naam
    val country: String,
    val cc: String,            // do harf ka mulk code, jhande ke liye
    val host: String = "",
    val ping: Int = 0,         // ms, server ki apni report
    val speedBps: Long = 0,    // VPN Gate ki naapi hui raftar
    val sessions: Int = 0,
    val score: Long = 0,
    val config: String? = null, // OpenVPN ya WireGuard ka poora matn (VPNBook par connect ke waqt aata hai)
    val user: String? = null,
    val pass: String? = null,
    val live: Int = -1,        // app ki apni naapi hui ping (ms). -1 = pata nahi, -2 = jawab nahi diya
) {
    // 0 se 4 tak signal ki pattiyan
    val bars: Int get() = when {
        source == Source.WARP -> 4
        live == -2 -> 0
        else -> {
            val p = if (live > 0) live else ping
            when {
                p <= 0 -> 2
                p < 40 -> 4
                p < 90 -> 3
                p < 180 -> 2
                else -> 1
            }
        }
    }
}

fun flagOf(cc: String): String {
    val c = cc.uppercase()
    if (c.length != 2 || !c.all { it in 'A'..'Z' }) return "🌐" // globe
    return String(Character.toChars(0x1F1E6 + (c[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (c[1] - 'A')))
}

fun speedText(bps: Long): String = when {
    bps <= 0 -> ""
    bps >= 1_000_000 -> "${bps / 1_000_000} Mbps"
    else -> "${bps / 1000} Kbps"
}

fun bytesText(b: Long): String = when {
    b >= 1L shl 30 -> String.format("%.2f GB", b / 1073741824.0)
    b >= 1L shl 20 -> String.format("%.1f MB", b / 1048576.0)
    b >= 1024 -> String.format("%.0f KB", b / 1024.0)
    else -> "$b B"
}

// Chhoti si settings (aakhri server, pasandida, WARP ki chabi)
object Prefs {
    lateinit var p: SharedPreferences
    fun init(c: Context) { p = c.getSharedPreferences("yourvpn", Context.MODE_PRIVATE) }
    var lastServer: String?
        get() = p.getString("last", null)
        set(v) { p.edit().putString("last", v).apply() }
    var favs: Set<String>
        get() = p.getStringSet("favs", emptySet()) ?: emptySet()
        set(v) { p.edit().putStringSet("favs", v).apply() }
    var warp: String?
        get() = p.getString("warp", null)
        set(v) { p.edit().putString("warp", v).apply() }
    var autoConnect: Boolean
        get() = p.getBoolean("auto", false)
        set(v) { p.edit().putBoolean("auto", v).apply() }
    var subs: Set<String>
        get() = p.getStringSet("subs", emptySet()) ?: emptySet()
        set(v) { p.edit().putStringSet("subs", v).apply() }
    var smart: Boolean
        get() = p.getBoolean("smart", true)
        set(v) { p.edit().putBoolean("smart", v).apply() }
    var dns: String
        get() = p.getString("dns", "Cloudflare 1.1.1.1") ?: "Cloudflare 1.1.1.1"
        set(v) { p.edit().putString("dns", v).apply() }
    var protocol: String
        get() = p.getString("protocol", "Auto") ?: "Auto"
        set(v) { p.edit().putString("protocol", v).apply() }
    var dataCapMb: Int
        get() = p.getInt("cap", 0)
        set(v) { p.edit().putInt("cap", v).apply() }
    var splitApps: Set<String>
        get() = p.getStringSet("split", emptySet()) ?: emptySet()
        set(v) { p.edit().putStringSet("split", v).apply() }
    var theme: String
        get() = p.getString("theme", "Auto") ?: "Auto"
        set(v) { p.edit().putString("theme", v).apply() }
}

// Split tunneling: ye apps VPN se bahar rahengi jab switch on ho
val SPLIT_APPS: List<Pair<String, List<String>>> = listOf(
    "WhatsApp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
    "Bank app" to listOf(
        "com.alrajhibank.newapp", "sa.com.alrajhi", "com.alahli.mobile", "com.snb.mobile",
        "com.riyadbank.mobile", "com.alinma.mobile", "com.bankalbilad.mobile", "com.sabb.mobile",
        "com.meem.mobile", "com.stcpay.app", "com.urpay.app",
    ),
    "YouTube" to listOf("com.google.android.youtube"),
    "Chrome" to listOf("com.android.chrome"),
    "Play Store" to listOf("com.android.vending"),
    "TikTok" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
)

fun splitPackages(): Set<String> =
    SPLIT_APPS.filter { it.first in Prefs.splitApps }.flatMap { it.second }.toSet()

fun dnsPair(): Pair<String, String> = when (Prefs.dns) {
    "Google 8.8.8.8" -> "8.8.8.8" to "8.8.4.4"
    "AdGuard" -> "94.140.14.14" to "94.140.15.15"
    "Quad9" -> "9.9.9.9" to "149.112.112.112"
    else -> "1.1.1.1" to "1.0.0.1"
}
