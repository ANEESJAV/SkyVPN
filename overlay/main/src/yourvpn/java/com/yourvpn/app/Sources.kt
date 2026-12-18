package com.yourvpn.app

import android.content.Context
import android.util.Base64
import com.wireguard.crypto.KeyPair
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Saare muft VPN sources ek jagah. Har source apni list deta hai, koi apna server nahi.
object Sources {

    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130 Mobile Safari/537.36"

    fun http(url: String, body: String? = null, headers: Map<String, String> = emptyMap(), timeout: Int = 20000): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeout; c.readTimeout = timeout
        c.setRequestProperty("User-Agent", UA)
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) {
            c.requestMethod = "POST"; c.doOutput = true
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = c.responseCode
        val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        c.disconnect()
        if (code !in 200..299) throw RuntimeException("HTTP $code")
        return txt
    }

    // ---------------- VPN Gate (University of Tsukuba, Japan) ----------------
    // Duniya bhar ke volunteers ke OpenVPN servers. List ek CSV hai jis mein har server ki config base64 mein.
    // Pehle https, na chale to http. Dono na chalen to purani cache.
    fun gateCacheAgeMs(ctx: Context): Long {
        val cache = File(ctx.filesDir, "vpngate.csv")
        return if (cache.exists()) System.currentTimeMillis() - cache.lastModified() else Long.MAX_VALUE
    }

    fun vpnGate(ctx: Context, force: Boolean = false): List<Server> {
        val cache = File(ctx.filesDir, "vpngate.csv")
        val csv = if (cache.exists() && !force) cache.readText() else {
            var got: String? = null
            for (u in listOf(
                "https://www.vpngate.net/api/iphone/",
                // Mirror list (har ghante update hoti hai) — jahan vpngate.net band ho wahan ye chalti hai
                "https://cdn.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/data/vpngate.csv",
                "https://fastly.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/data/vpngate.csv",
                "https://raw.githubusercontent.com/GeorgeXie2333/vpngate-list-mirror/main/data/vpngate.csv",
                "http://www.vpngate.net/api/iphone/",
            )) {
                try {
                    val r = http(u, timeout = 30000)
                    if (r.length > 1000) { got = r; break }
                } catch (e: Exception) { }
            }
            val g = got
            if (g != null) { cache.writeText(g); g }
            else if (cache.exists()) cache.readText()
            else throw RuntimeException("VPN Gate unreachable")
        }
        return parseGate(csv, "vg", Source.VPNGATE).sortedByDescending { it.score }
    }

    // VPN Gate ka CSV format. Koi bhi aisi list (apni ya mirror) isi se padhi jaati hai.
    fun parseGate(csv: String, idp: String, src: Source): List<Server> {
        val out = ArrayList<Server>()
        for (line in csv.lineSequence()) {
            if (line.isBlank() || line.startsWith("*") || line.startsWith("#")) continue
            val p = line.split(',')
            if (p.size < 15) continue
            val b64 = p.last().trim()
            if (b64.length < 100) continue
            val conf = try { String(Base64.decode(b64, Base64.DEFAULT)) } catch (e: Exception) { continue }
            val cc = p[6].trim().uppercase()
            out += Server(
                id = idp + ":" + p[0].trim() + ":" + p[1].trim(),
                source = src, kind = Kind.OPENVPN,
                name = p[0].trim(), country = p[5].trim().ifEmpty { cc }, cc = cc,
                host = p[1].trim(),
                ping = p[3].trim().toIntOrNull() ?: 0,
                speedBps = p[4].trim().toLongOrNull() ?: 0,
                sessions = p[7].trim().toIntOrNull() ?: 0,
                score = p[2].trim().toLongOrNull() ?: 0,
                config = fixOvpn(conf),
            )
        }
        return out
    }

    // ---------------- Extra lists ----------------
    // User koi bhi https link jod sakta hai: VPN Gate jaisi CSV list, ya ek seedhi .ovpn. Servers ki koi had nahi.
    fun addList(url: String): Boolean {
        val u = url.trim()
        if (!u.startsWith("https://") || u.length > 500 || u.any { it.isWhitespace() }) return false
        Prefs.subs = Prefs.subs + u
        return true
    }

    fun extraLists(): List<Server> {
        val out = ArrayList<Server>()
        for (u in Prefs.subs) {
            try {
                val txt = http(u, timeout = 20000)
                if (txt.length > 8_000_000) continue
                val tag = Integer.toHexString(u.hashCode())
                if (txt.contains("#HostName") || txt.lineSequence().any { it.startsWith("*vpn_servers") }) {
                    out += parseGate(txt, "ex$tag", Source.SUBS)
                } else if (Regex("(?im)^\\s*remote\\s+\\S+").containsMatchIn(txt)) {
                    val host = Regex("(?im)^\\s*remote\\s+(\\S+)").find(txt)?.groupValues?.get(1) ?: "Extra"
                    out += Server(
                        id = "ex$tag:one", source = Source.SUBS, kind = Kind.OPENVPN,
                        name = host, country = "Extra list", cc = "", host = host, config = fixOvpn(txt),
                    )
                }
            } catch (e: Exception) { }
        }
        return out
    }

    // Purani configs ko naye OpenVPN 2.6 ke saath chalane ke liye cipher ki fehrist
    private fun fixOvpn(conf: String): String {
        val lines = conf.lines().filterNot { it.trim().startsWith("#") || it.trim().startsWith(";") }
        val sb = StringBuilder(lines.joinToString("\n"))
        if (!conf.contains("data-ciphers")) sb.append("\ndata-ciphers AES-256-GCM:AES-128-GCM:CHACHA20-POLY1305:AES-128-CBC:AES-256-CBC\n")
        return sb.toString()
    }

    // ---------------- VPNBook ----------------
    // Muft OpenVPN, ek hi login (vpnbook) aur password jo un ke safhe par likha hota hai aur badalta rehta hai.
    private val VB_COUNTRY = mapOf(
        "us" to ("United States" to "US"), "ca" to ("Canada" to "CA"), "uk" to ("United Kingdom" to "GB"),
        "de" to ("Germany" to "DE"), "fr" to ("France" to "FR"), "pl" to ("Poland" to "PL"),
    )

    fun bookCacheAgeMs(ctx: Context): Long {
        val cache = File(ctx.filesDir, "vpnbook.txt")
        return if (cache.exists()) System.currentTimeMillis() - cache.lastModified() else Long.MAX_VALUE
    }

    fun vpnBook(ctx: Context, force: Boolean = false): List<Server> {
        val cache = File(ctx.filesDir, "vpnbook.txt")
        if (cache.exists() && !force) {
            val lines = cache.readLines()
            val pass = lines.firstOrNull().orEmpty()
            val hosts = lines.drop(1).filter { it.isNotBlank() }
            if (pass.isNotEmpty() && hosts.isNotEmpty()) return bookServers(hosts, pass)
        }
        val page = http("https://www.vpnbook.com/freevpn/openvpn")
        val pass = Regex("Password:\\s*([A-Za-z0-9]{4,20})").findAll(page).map { it.groupValues[1] }
            .firstOrNull { it.lowercase() != "password" } ?: throw RuntimeException("VPNBook password not found")
        val hosts = Regex("\\b([a-z]{2})(\\d{1,4})\\.vpnbook\\.com").findAll(page)
            .map { it.value }.distinct().toList()
        if (hosts.isNotEmpty()) cache.writeText(pass + "\n" + hosts.joinToString("\n"))
        return bookServers(hosts, pass)
    }

    private fun bookServers(hosts: List<String>, pass: String): List<Server> {
        return hosts.mapNotNull { h ->
            val pre = h.take(2)
            val (country, cc) = VB_COUNTRY[pre] ?: return@mapNotNull null
            Server(
                id = "vb:$h", source = Source.VPNBOOK, kind = Kind.OPENVPN,
                name = h.substringBefore('.').uppercase(), country = country, cc = cc, host = h,
                user = "vpnbook", pass = pass,
            )
        }
    }

    // Connect ke waqt VPNBook ki taza config
    fun vpnBookConfig(host: String): String =
        http("https://www.vpnbook.com/api/openvpn?hostname=$host&protocol=tcp443")
            .let { if (!it.contains("<ca>")) throw RuntimeException("VPNBook did not send a config") else it }

    // ---------------- Cloudflare WARP ----------------
    // Cloudflare ka muft WARP. Har phone apni WireGuard chabi bana kar khud register hota hai (ek dafa).
    val WARP_SERVER = Server(
        id = "warp", source = Source.WARP, kind = Kind.WIREGUARD,
        name = "Cloudflare WARP", country = "Fastest nearby", cc = "",
        host = "engage.cloudflareclient.com",
    )

    fun warpConfig(): String {
        Prefs.warp?.let { return it }
        val kp = KeyPair()
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val body = JSONObject()
            .put("key", kp.publicKey.toBase64())
            .put("install_id", "").put("fcm_token", "")
            .put("tos", fmt.format(Date()))
            .put("model", "Android").put("type", "Android").put("locale", "en_US")
            .toString()
        val res = JSONObject(
            http(
                "https://api.cloudflareclient.com/v0a2158/reg", body,
                mapOf("Content-Type" to "application/json", "CF-Client-Version" to "a-6.10-2158"),
            )
        )
        val cfg = res.getJSONObject("config")
        val addr = cfg.getJSONObject("interface").getJSONObject("addresses")
        val peer = cfg.getJSONArray("peers").getJSONObject(0)
        val ep = peer.getJSONObject("endpoint").optString("host", "engage.cloudflareclient.com:2408")
        val conf = """
            [Interface]
            PrivateKey = ${kp.privateKey.toBase64()}
            Address = ${addr.getString("v4")}/32, ${addr.getString("v6")}/128
            DNS = 1.1.1.1, 1.0.0.1, 2606:4700:4700::1111
            MTU = 1280

            [Peer]
            PublicKey = ${peer.getString("public_key")}
            AllowedIPs = 0.0.0.0/0, ::/0
            Endpoint = $ep
        """.trimIndent()
        Prefs.warp = conf
        return conf
    }

    // ---------------- Apni configs ----------------
    // Koi bhi muft provider (ProtonVPN free, apna server, dost ki config): .ovpn ya WireGuard .conf
    private fun mineDir(ctx: Context) = File(ctx.filesDir, "mine").apply { mkdirs() }

    fun mine(ctx: Context): List<Server> = mineDir(ctx).listFiles().orEmpty().sortedBy { it.name }.map { f ->
        val txt = f.readText()
        val wg = txt.contains("[Interface]")
        val host = Regex(if (wg) "(?im)^\\s*Endpoint\\s*=\\s*([^:\\s]+)" else "(?im)^\\s*remote\\s+(\\S+)").find(txt)?.groupValues?.get(1) ?: ""
        Server(
            id = "my:" + f.name, source = Source.MINE, kind = if (wg) Kind.WIREGUARD else Kind.OPENVPN,
            name = f.nameWithoutExtension, country = if (wg) "WireGuard" else "OpenVPN", cc = "",
            host = host, config = txt,
        )
    }

    fun addMine(ctx: Context, name: String, text: String): Server? {
        val wg = text.contains("[Interface]") && text.contains("[Peer]")
        val ovpn = Regex("(?im)^\\s*remote\\s+\\S+").containsMatchIn(text)
        if (!wg && !ovpn) return null
        val clean = name.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(40).ifEmpty { "My VPN" }
        var f = File(mineDir(ctx), clean + if (wg) ".conf" else ".ovpn")
        var i = 2
        while (f.exists()) { f = File(mineDir(ctx), "$clean $i" + if (wg) ".conf" else ".ovpn"); i++ }
        f.writeText(text)
        return mine(ctx).firstOrNull { it.id == "my:" + f.name }
    }

    fun removeMine(ctx: Context, s: Server) { File(mineDir(ctx), s.id.removePrefix("my:")).delete() }
}
