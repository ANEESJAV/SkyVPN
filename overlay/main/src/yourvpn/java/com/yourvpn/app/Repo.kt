package com.yourvpn.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class ListState(
    val servers: List<Server> = emptyList(),
    val loading: Boolean = false,
    val errors: Map<Source, String> = emptyMap(),
    val counts: Map<Source, Int> = emptyMap(),
)

// Saare sources ek saath laata hai. Ek source gire to baqi phir bhi dikhte hain.
// List aate hi peeche se asli ping naapta hai, murda servers neeche chale jaate hain.
object Repo {
    val state = MutableStateFlow(ListState())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var app: Context

    fun init(c: Context) { app = c.applicationContext; if (state.value.servers.isEmpty()) refresh(false) }

    fun find(id: String): Server? = state.value.servers.firstOrNull { it.id == id }

    fun refresh(force: Boolean = true) {
        if (state.value.loading) return
        state.update { it.copy(loading = true) }
        scope.launch {
            // Pehle save ki hui list foran dikhao, phir purani ho to peeche se taza lao
            val stale = force ||
                Sources.gateCacheAgeMs(app) > 6 * 60 * 60_000L ||
                Sources.bookCacheAgeMs(app) > 24 * 60 * 60_000L
            load(force = false)
            if (stale) load(force = true)
        }
    }

    private suspend fun load(force: Boolean) = coroutineScope {
            val gate = async { runCatching { Sources.vpnGate(app, force) } }
            val book = async { runCatching { Sources.vpnBook(app, force) } }
            val extra = async { runCatching { Sources.extraLists() } }
            val mine = runCatching { Sources.mine(app) }
            val errs = HashMap<Source, String>()
            val all = ArrayList<Server>()
            all += Sources.WARP_SERVER
            gate.await().onSuccess { all += it }.onFailure { errs[Source.VPNGATE] = "VPN Gate list did not load" }
            book.await().onSuccess { all += it }.onFailure { errs[Source.VPNBOOK] = "VPNBook did not answer" }
            extra.await().onSuccess {
                all += it
                if (it.isEmpty() && Prefs.subs.isNotEmpty()) errs[Source.SUBS] = "Your extra list links gave no servers"
            }
            mine.onSuccess { all += it }
            publish(all.distinctBy { it.id }, errs)
            // ab asli ping
            val pings = runCatching { pingAll(state.value.servers) }.getOrDefault(emptyMap())
            if (pings.isNotEmpty()) publish(state.value.servers.map { s -> pings[s.id]?.let { s.copy(live = it) } ?: s }, errs)
    }

    private fun publish(list: List<Server>, errs: Map<Source, String>) {
        state.value = ListState(
            servers = list, loading = false, errors = errs,
            counts = list.groupingBy { it.source }.eachCount(),
        )
    }

    fun reloadMine() {
        val others = state.value.servers.filter { it.source != Source.MINE }
        val all = others + Sources.mine(app)
        state.update { it.copy(servers = all, counts = all.groupingBy { s -> s.source }.eachCount()) }
    }

    // ---------- asli ping ----------
    // TCP server: connect ka waqt. UDP server: ICMP jawab (kai server ICMP band rakhte hain, to wo "pata nahi" rehte hain, murda nahi).
    private suspend fun pingAll(list: List<Server>): Map<String, Int> = coroutineScope {
        val gate = Semaphore(48)
        list.filter { it.kind == Kind.OPENVPN && it.config != null && it.source != Source.MINE }
            .sortedByDescending { it.score }.take(500)
            .map { s -> async { gate.withPermit { s.id to measure(s) } } }
            .awaitAll().toMap()
    }

    private fun measure(s: Server): Int {
        val cfg = s.config ?: return -1
        val m = Regex("(?im)^\\s*remote\\s+(\\S+)\\s+(\\d+)(?:\\s+(tcp|udp)\\S*)?").find(cfg)
        val host = m?.groupValues?.get(1)?.ifEmpty { null } ?: s.host
        val port = m?.groupValues?.get(2)?.toIntOrNull() ?: 443
        val proto = m?.groupValues?.get(3)?.ifEmpty { null }
            ?: Regex("(?im)^\\s*proto\\s+(\\w+)").find(cfg)?.groupValues?.get(1) ?: "udp"
        val t0 = System.nanoTime()
        return try {
            if (proto.startsWith("tcp", true)) {
                Socket().use { it.connect(InetSocketAddress(host, port), 1500) }
            } else if (!InetAddress.getByName(host).isReachable(1500)) {
                return -1
            }
            ((System.nanoTime() - t0) / 1_000_000).toInt().coerceAtLeast(1)
        } catch (e: Exception) {
            if (proto.startsWith("tcp", true)) -2 else -1
        }
    }

    private fun rank(s: Server): Int = if (s.live > 0) s.live else 99_999

    // Sab se acha server: VPN Gate ke top 80 mein se jis ki naapi hui ping sab se kam, warna top score, warna VPNBook, warna WARP
    fun best(cc: String? = null): Server {
        if (Prefs.protocol == "WireGuard") return Sources.WARP_SERVER
        val list = state.value.servers
        val top = list.filter { it.source == Source.VPNGATE && it.live != -2 && (cc == null || it.cc == cc) }
            .sortedByDescending { it.score }.take(80)
        val fast = top.filter { it.live > 0 }.minByOrNull { it.live }
        return fast ?: top.firstOrNull()
            ?: list.filter { it.source == Source.VPNBOOK && it.live != -2 && (cc == null || it.cc == cc) }.minByOrNull { rank(it) }
            ?: if (Prefs.protocol == "OpenVPN") list.firstOrNull { it.kind == Kind.OPENVPN } ?: Sources.WARP_SERVER
               else Sources.WARP_SERVER
    }

    // Smart connect ke liye usi mulk ke agle server, jinhon ne jawab diya woh pehle
    fun backupsFor(s: Server): List<Server> {
        val same = state.value.servers.filter { it.source == s.source && it.cc == s.cc && it.id != s.id && it.live != -2 }
        return when (s.source) {
            Source.VPNGATE, Source.SUBS -> same.sortedWith(compareBy<Server> { rank(it) }.thenByDescending { it.score })
            Source.VPNBOOK -> same.sortedBy { rank(it) }
            else -> emptyList()
        }
    }
}
