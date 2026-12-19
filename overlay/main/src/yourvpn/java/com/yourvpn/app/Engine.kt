package com.yourvpn.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.StringReader

// App ki ek hi haalat, dono engines (OpenVPN + WireGuard) ke liye.
enum class Phase { OFF, CONNECTING, ON, ERROR }

data class VpnUi(
    val phase: Phase = Phase.OFF,
    val server: Server? = null,
    val message: String = "",
    val since: Long = 0L,          // kab connect hua (epoch ms), timer ke liye
    val downBps: Long = 0L,        // bytes per second
    val upBps: Long = 0L,
    val downTotal: Long = 0L,      // kul bytes
    val upTotal: Long = 0L,
    val ip: String = "",           // duniya ko dikhne wala public IP
)

// Ek engine, do raaste: OpenVPN (ics-openvpn) aur WireGuard (wireguard-android).
// Smart connect: server 25 second mein jawab na de to usi mulk ka agla, zyada se zyada 3 koshishein.
object Engine : VpnStatus.StateListener, VpnStatus.ByteCountListener {

    val ui = MutableStateFlow(VpnUi())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var app: Context
    private var inited = false

    @Volatile private var token = 0          // har koshish ka number, purani khabar radd karne ke liye
    @Volatile private var userStop = false
    @Volatile private var activeKind: Kind? = null
    private var queue: List<Server> = emptyList()
    private var attempts = 0
    private var timeoutJob: Job? = null
    private var statsJob: Job? = null

    private val wgBackend: GoBackend by lazy { GoBackend(app) }
    private val wgTunnel = object : Tunnel {
        override fun getName(): String = "skyvpn"
        override fun onStateChange(newState: Tunnel.State) { /* haalat hum khud sambhalte hain */ }
    }

    fun init(c: Context) {
        app = c.applicationContext
        Prefs.init(app)
        if (!inited) {
            inited = true
            VpnStatus.addStateListener(this)
            VpnStatus.addByteCountListener(this)
        }
    }

    fun connect(server: Server, backups: List<Server>) {
        userStop = false
        attempts = 0
        queue = backups
        scope.launch { attempt(server) }
    }

    fun disconnect() {
        userStop = true
        token++
        timeoutJob?.cancel(); statsJob?.cancel()
        scope.launch {
            stopWireGuard()
            stopOpenVpn()
            activeKind = null
            ui.value = VpnUi(message = "Disconnected")
        }
    }

    // ---------------- koshish ----------------

    private suspend fun attempt(server: Server) {
        val my = ++token
        attempts++
        activeKind = server.kind
        ui.value = VpnUi(
            phase = Phase.CONNECTING, server = server,
            message = if (attempts > 1) "Trying another server in ${server.country}…" else "Connecting to ${server.country}…",
        )
        try {
            val config = resolveConfig(server)
            if (my != token || userStop) return
            when (server.kind) {
                Kind.WIREGUARD -> {
                    stopOpenVpn()
                    val (dns1, dns2) = dnsPair()
                    var wgConf = config.replace(Regex("(?im)^DNS =.*$"), "DNS = $dns1, $dns2")
                    val split = splitPackages()
                    if (split.isNotEmpty()) {
                        wgConf = wgConf.replace("[Interface]", "[Interface]\nExcludedApplications = " + split.joinToString(", "))
                    }
                    val cfg = Config.parse(BufferedReader(StringReader(wgConf)))
                    wgBackend.setState(wgTunnel, Tunnel.State.UP, cfg)
                    if (my != token || userStop) { stopWireGuard(); return }
                    onConnected(server)
                }
                Kind.OPENVPN -> {
                    stopWireGuard()
                    val parser = ConfigParser()
                    parser.parseConfig(StringReader(config))
                    val profile = parser.convertProfile()
                    profile.mName = "Sky VPN · ${server.country}"
                    if (!server.user.isNullOrEmpty()) profile.mUsername = server.user
                    if (!server.pass.isNullOrEmpty()) profile.mPassword = server.pass
                    val (dns1, dns2) = dnsPair()
                    profile.mOverrideDNS = true; profile.mDNS1 = dns1; profile.mDNS2 = dns2
                    val split = splitPackages()
                    if (split.isNotEmpty()) {
                        profile.mAllowedAppsVpn = java.util.HashSet(split)
                        profile.mAllowedAppsVpnAreDisallowed = true
                    }
                    val pm = ProfileManager.getInstance(app)
                    pm.addProfile(profile)
                    ProfileManager.saveProfile(app, profile)
                    VPNLaunchHelper.startOpenVpn(profile, app, "Sky VPN connect", true)
                    armTimeout(my, server)
                }
            }
        } catch (e: Exception) {
            if (my == token && !userStop) fail(server, friendly(e))
        }
    }

    private fun resolveConfig(server: Server): String = when {
        server.source == Source.WARP -> Sources.warpConfig()
        server.source == Source.VPNBOOK && server.config == null -> Sources.vpnBookConfig(server.host)
        else -> server.config ?: throw RuntimeException("This server has no config")
    }

    // 25 second mein jawab na aaye to agla server (smart connect), warna ghalti dikhao.
    private fun armTimeout(my: Int, server: Server) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(18_000)
            if (my != token || userStop) return@launch
            if (ui.value.phase == Phase.CONNECTING) {
                if (Prefs.smart && attempts < 3 && queue.isNotEmpty()) {
                    val next = queue.first(); queue = queue.drop(1)
                    stopOpenVpn()
                    attempt(next)
                } else {
                    fail(server, "Server did not answer. Pick another server and try again.")
                }
            }
        }
    }

    private fun fail(server: Server, msg: String) {
        timeoutJob?.cancel(); statsJob?.cancel()
        if (Prefs.smart && attempts < 3 && queue.isNotEmpty() && !userStop) {
            val next = queue.first(); queue = queue.drop(1)
            scope.launch { attempt(next) }
            return
        }
        scope.launch { stopWireGuard(); stopOpenVpn() }
        activeKind = null
        ui.value = VpnUi(phase = Phase.ERROR, server = server, message = msg)
    }

    private fun onConnected(server: Server) {
        capAlerted = false
        timeoutJob?.cancel()
        ui.update {
            it.copy(phase = Phase.ON, server = server, message = "Protected", since = System.currentTimeMillis(), ip = "")
        }
        fetchIp()
        if (server.kind == Kind.WIREGUARD) startWgStats()
    }

    private fun friendly(e: Exception): String {
        val m = e.message ?: ""
        return when {
            m.contains("VPNBook", true) -> "VPNBook did not send a config. Try again or pick another server."
            m.contains("cloudflare", true) || m.contains("HTTP", true) -> "Could not reach the server list. Check your internet and try again."
            m.isNotBlank() && m.length < 120 -> m
            else -> "Could not connect. Pick another server and try again."
        }
    }

    // ---------------- OpenVPN ki khabar ----------------

    override fun updateState(state: String?, logmessage: String?, localizedResId: Int, level: ConnectionStatus?, intent: Intent?) {
        if (activeKind != Kind.OPENVPN || userStop) return
        val server = ui.value.server ?: return
        when (level) {
            ConnectionStatus.LEVEL_CONNECTED -> if (ui.value.phase != Phase.ON) onConnected(server)
            ConnectionStatus.LEVEL_AUTH_FAILED ->
                if (ui.value.phase == Phase.CONNECTING) fail(server, "Login was refused by this server.")
            ConnectionStatus.LEVEL_NOTCONNECTED ->
                if (ui.value.phase == Phase.ON) {
                    statsJob?.cancel(); activeKind = null
                    ui.value = VpnUi(message = "Disconnected")
                }
            else -> {
                // Connecting ke doran asli haalat dikhao taake pata chale kahan atka hai
                if (ui.value.phase == Phase.CONNECTING && !logmessage.isNullOrBlank()) {
                    ui.update { it.copy(message = logmessage.take(90)) }
                }
            }
        }
    }

    override fun setConnectedVPN(uuid: String?) { /* zaroorat nahi */ }

    private var lastIn = 0L; private var lastOut = 0L; private var lastAt = 0L

    override fun updateByteCount(`in`: Long, out: Long, diffIn: Long, diffOut: Long) {
        if (activeKind != Kind.OPENVPN || ui.value.phase != Phase.ON) return
        val now = System.currentTimeMillis()
        val dt = (now - lastAt).coerceAtLeast(1)
        val down = if (lastAt == 0L) 0 else ((`in` - lastIn).coerceAtLeast(0) * 1000 / dt)
        val up = if (lastAt == 0L) 0 else ((out - lastOut).coerceAtLeast(0) * 1000 / dt)
        lastIn = `in`; lastOut = out; lastAt = now
        ui.update { it.copy(downBps = down, upBps = up, downTotal = `in`, upTotal = out) }
        checkCap(`in` + out)
    }

    private var capAlerted = false
    private fun checkCap(total: Long) {
        val cap = Prefs.dataCapMb
        if (cap > 0 && !capAlerted && total > cap * 1024L * 1024L) {
            capAlerted = true
            ui.update { it.copy(message = "Data cap reached: $cap MB used this session") }
        }
    }

    // ---------------- WireGuard ki raftaar ----------------

    private fun startWgStats() {
        statsJob?.cancel()
        statsJob = scope.launch {
            var pRx = 0L; var pTx = 0L; var pAt = System.currentTimeMillis()
            while (ui.value.phase == Phase.ON && activeKind == Kind.WIREGUARD && !userStop) {
                delay(1000)
                try {
                    val st = wgBackend.getStatistics(wgTunnel)
                    val now = System.currentTimeMillis()
                    val dt = (now - pAt).coerceAtLeast(1)
                    val rx = st.totalRx(); val tx = st.totalTx()
                    ui.update {
                        it.copy(
                            downBps = (rx - pRx).coerceAtLeast(0) * 1000 / dt,
                            upBps = (tx - pTx).coerceAtLeast(0) * 1000 / dt,
                            downTotal = rx, upTotal = tx,
                        )
                    }
                    pRx = rx; pTx = tx; pAt = now
                } catch (_: Exception) { /* tunnel band ho raha hoga */ }
            }
        }
    }

    // ---------------- band karna ----------------

    private fun stopWireGuard() {
        try {
            if (::app.isInitialized && wgBackend.getState(wgTunnel) != Tunnel.State.DOWN)
                wgBackend.setState(wgTunnel, Tunnel.State.DOWN, null)
        } catch (_: Exception) { }
    }

    private fun stopOpenVpn() {
        if (!::app.isInitialized) return
        try { ProfileManager.setConnectedVpnProfileDisconnected(app) } catch (_: Exception) { }
        val intent = Intent(app, OpenVPNService::class.java).setAction(OpenVPNService.START_SERVICE)
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                try { IOpenVPNServiceInternal.Stub.asInterface(binder)?.stopVPN(false) } catch (_: Exception) { }
                try { app.unbindService(this) } catch (_: Exception) { }
            }
            override fun onServiceDisconnected(name: ComponentName?) { }
        }
        try { app.bindService(intent, conn, Context.BIND_AUTO_CREATE) } catch (_: Exception) { }
    }

    // ---------------- public IP ----------------

    private fun fetchIp() {
        scope.launch {
            repeat(4) {
                if (ui.value.phase != Phase.ON) return@launch
                try {
                    val ip = Sources.http("https://api.ipify.org", timeout = 8000).trim()
                    if (ip.isNotEmpty() && ip.length < 64) {
                        ui.update { s -> if (s.phase == Phase.ON) s.copy(ip = ip) else s }
                        return@launch
                    }
                } catch (_: Exception) { }
                delay(2500)
            }
        }
    }
}
