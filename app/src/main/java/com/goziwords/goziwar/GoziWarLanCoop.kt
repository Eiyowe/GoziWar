package com.goziwords.goziwar

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference

private const val LAN_DISCOVERY_PORT = 47777
private const val LAN_TCP_PORT = 47778
private const val LAN_UDP_GAME_PORT = 47779

internal data class LanRoomInfo(
    val hostIp: String,
    val hostName: String,
    val shipId: String,
    val modeLabel: String,
    val stageId: String,
    val diffId: String,
    val lastSeenMs: Long
)

internal fun getLocalIpv4Address(): String {
    return try {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
        for (iface in ifaces) {
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val s = addr.hostAddress ?: continue
                    if (!s.startsWith("169.254.")) return s
                }
            }
        }
        "127.0.0.1"
    } catch (_: Exception) {
        "127.0.0.1"
    }
}

private fun getAllBroadcastAddresses(): List<InetAddress> {
    val result = LinkedHashSet<InetAddress>()
    try {
        val ifaces = NetworkInterface.getNetworkInterfaces()
        if (ifaces != null) {
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (iAddr in iface.interfaceAddresses) {
                    val bc = iAddr.broadcast
                    if (bc != null) result.add(bc)
                }
            }
        }
        result.add(InetAddress.getByName("255.255.255.255"))
    } catch (_: Exception) {
    }
    return result.toList()
}

internal fun encodeStatsHandshake(prefix: String, st: WarPlayerStats): String {
    return listOf(
        prefix,
        st.shipId,
        st.weaponModeTag,
        st.maxHp.toString(),
        st.maxShield.toString(),
        st.defense.toString(),
        st.damage.toString(),
        String.format(Locale.US, "%.3f", st.fireInterval),
        String.format(Locale.US, "%.3f", st.critChance),
        String.format(Locale.US, "%.3f", st.hitboxScale),
        String.format(Locale.US, "%.2f", st.shieldRegenRate),
        String.format(Locale.US, "%.2f", st.ultChargeMul)
    ).joinToString("|")
}

internal fun decodePeerStats(parts: List<String>, startIdx: Int): WarPlayerStats? {
    if (parts.size < startIdx + 11) return null
    val shipId = parts[startIdx]
    val ship = WAR_SHIPS.firstOrNull { it.id == shipId } ?: WAR_SHIPS.first()
    return WarPlayerStats(
        shipId = ship.id,
        shipName = ship.name,
        shipShortName = ship.shortName,
        isDeveloperShip = ship.isDeveloperShip,
        isSuperDeveloperShip = ship.isSuperDeveloperShip,
        shipLevel = 1,
        weaponId = weaponsForShip(ship.id).firstOrNull()?.id ?: "",
        weaponName = ship.normalName,
        weaponLevel = 1,
        weaponModeTag = parts[startIdx + 1],
        ultName = ship.ultName,
        maxHp = parts[startIdx + 2].toIntOrNull() ?: 120,
        maxShield = parts[startIdx + 3].toIntOrNull() ?: 0,
        defense = parts[startIdx + 4].toIntOrNull() ?: 2,
        damage = parts[startIdx + 5].toIntOrNull() ?: 14,
        fireInterval = parts[startIdx + 6].toFloatOrNull() ?: 0.2f,
        specialCooldown = ship.specialCooldown,
        critChance = parts[startIdx + 7].toFloatOrNull() ?: 0.1f,
        hasMagnet = false,
        shieldRegenRate = parts[startIdx + 8].toFloatOrNull() ?: 3f,
        hitboxScale = parts[startIdx + 9].toFloatOrNull() ?: 0.9f,
        ultChargeMul = parts[startIdx + 10].toFloatOrNull() ?: 1f
    )
}

internal class LanCoopSession(
    val isHost: Boolean,
    private var serverSocket: ServerSocket?,
    private var socket: Socket?
) {
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private val priorityQueue = ConcurrentLinkedQueue<String>()
    private val latestSnapshotRef = AtomicReference<String?>(null)
    private val latestUdpBinaryRef = AtomicReference<ByteArray?>(null)
    private var udpSocket: DatagramSocket? = null
    private var peerInetAddr: InetAddress? = null
    @Volatile
    private var peerUdpPort: Int = LAN_UDP_GAME_PORT
    private var wifiLock: WifiManager.WifiLock? = null
    @Volatile
    var connected: Boolean = socket?.isConnected == true
        private set

    fun attachSocket(sock: Socket, context: Context? = null) {
        socket = sock
        sock.tcpNoDelay = true
        sock.sendBufferSize = 65536
        sock.receiveBufferSize = 65536
        peerInetAddr = sock.inetAddress
        reader = BufferedReader(InputStreamReader(sock.getInputStream()), 32768)
        writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()), 32768)

        try {
            udpSocket?.close()
        } catch (_: Exception) {
        }
        udpSocket = try {
            DatagramSocket(null).apply {
                reuseAddress = true
                sendBufferSize = 65536
                receiveBufferSize = 65536
                soTimeout = 450
                bind(InetSocketAddress(LAN_UDP_GAME_PORT))
            }
        } catch (_: Exception) {
            try {
                DatagramSocket(0).apply {
                    sendBufferSize = 65536
                    receiveBufferSize = 65536
                    soTimeout = 450
                }
            } catch (_: Exception) {
                null
            }
        }

        if (context != null) {
            try {
                wifiLock?.let { if (it.isHeld) it.release() }
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "goziwar_coop_low_latency")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (_: Exception) {
            }
        }

        connected = true
        val boundPort = udpSocket?.localPort ?: LAN_UDP_GAME_PORT
        sendPriority("UDP_PORT|$boundPort")
    }

    fun setPeerUdpPort(port: Int) {
        if (port in 1..65535) {
            peerUdpPort = port
        }
    }

    fun offerLatestUdpBinary(data: ByteArray) {
        latestUdpBinaryRef.set(data)
    }

    fun flushOutgoingUdp(): Boolean {
        val data = latestUdpBinaryRef.getAndSet(null) ?: return false
        return sendUdpBinary(data, data.size)
    }

    fun sendUdpBinary(data: ByteArray, length: Int = data.size): Boolean {
        val us = udpSocket ?: return false
        val addr = peerInetAddr ?: return false
        if (!connected || us.isClosed) return false
        return try {
            us.send(DatagramPacket(data, length, addr, peerUdpPort))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun receiveUdpPacket(buf: ByteArray): Int {
        val us = udpSocket ?: return -1
        if (!connected || us.isClosed) return -1
        return try {
            val pkt = DatagramPacket(buf, buf.size)
            us.receive(pkt)
            pkt.length
        } catch (_: SocketTimeoutException) {
            0
        } catch (_: Exception) {
            -1
        }
    }

    fun sendLine(line: String) {
        val w = writer ?: return
        try {
            synchronized(w) {
                w.write(line)
                w.newLine()
                w.flush()
            }
        } catch (_: Exception) {
            connected = false
        }
    }

    fun sendPriority(line: String) {
        priorityQueue.offer(line)
    }

    fun offerLatestState(line: String) {
        latestSnapshotRef.set(line)
    }

    fun flushOutgoingTick(): Boolean {
        val w = writer ?: return false
        var sentAny = false
        try {
            synchronized(w) {
                while (true) {
                    val p = priorityQueue.poll() ?: break
                    w.write(p)
                    w.newLine()
                    sentAny = true
                }
                val latest = latestSnapshotRef.getAndSet(null)
                if (latest != null) {
                    w.write(latest)
                    w.newLine()
                    sentAny = true
                }
                if (sentAny) w.flush()
            }
        } catch (_: Exception) {
            connected = false
        }
        return sentAny
    }

    fun readLineBlocking(): String? {
        return try {
            reader?.readLine()
        } catch (_: Exception) {
            connected = false
            null
        }
    }

    fun close() {
        connected = false
        priorityQueue.clear()
        latestSnapshotRef.set(null)
        latestUdpBinaryRef.set(null)
        try { reader?.close() } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        try { udpSocket?.close() } catch (_: Exception) {}
        try { if (wifiLock?.isHeld == true) wifiLock?.release() } catch (_: Exception) {}
        reader = null
        writer = null
        socket = null
        serverSocket = null
        udpSocket = null
        wifiLock = null
    }
}

@Composable
internal fun LanCoopScreen(
    save: GoziWarSave,
    localStats: WarPlayerStats,
    artCache: BattleArtCache,
    onBack: () -> Unit,
    onStartCoopSession: (
        session: LanCoopSession,
        mode: GameMode,
        stage: StageDef?,
        difficulty: GameDifficulty,
        peerStats: WarPlayerStats
    ) -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf("join") }
    var hostMode by remember { mutableStateOf(GameMode.STAGE) }
    var hostStageIdx by remember { mutableStateOf(0) }
    var hostDiff by remember { mutableStateOf(GameDifficulty.fromId(save.selectedDifficulty)) }
    var isHosting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("正在自动搜索同 Wi-Fi 下的队友…") }
    var manualIp by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }
    val localIp = remember { getLocalIpv4Address() }
    val rooms = remember { mutableStateListOf<LanRoomInfo>() }

    var activeSession by remember { mutableStateOf<LanCoopSession?>(null) }
    var launchedIntoGame by remember { mutableStateOf(false) }

    val availableStages = remember(save.clearedStages) {
        WAR_STAGES.filter { isStageUnlocked(save, it.id) }.ifEmpty { listOf(WAR_STAGES.first()) }
    }
    val chosenStage = availableStages[hostStageIdx.coerceIn(0, availableStages.lastIndex)]

    DisposableEffect(Unit) {
        onDispose {
            if (!launchedIntoGame) {
                activeSession?.close()
            }
        }
    }

    // UDP Broadcast & Discovery Loop (acquires Wi-Fi MulticastLock)
    LaunchedEffect(tab, isHosting, hostMode, hostStageIdx, hostDiff, localStats.shipId) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = try {
            wifi?.createMulticastLock("goziwar_lan_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
            null
        }

        val myIps = try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .mapNotNull { (it as? Inet4Address)?.hostAddress }
                .toSet()
        } catch (_: Exception) {
            setOf(localIp)
        }

        var udpSock: DatagramSocket? = null
        val jobs = mutableListOf<Job>()
        try {
            withContext(Dispatchers.IO) {
                udpSock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 450
                    bind(InetSocketAddress(LAN_DISCOVERY_PORT))
                }
                val sock = udpSock!!

                // Listener job
                jobs += launch(Dispatchers.IO) {
                    val buf = ByteArray(512)
                    val pkt = DatagramPacket(buf, buf.size)
                    while (isActive) {
                        try {
                            sock.receive(pkt)
                            val senderIp = pkt.address?.hostAddress ?: continue
                            if (senderIp in myIps) continue
                            val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8).trim()
                            if (msg == "GOZIWAR_PING" && isHosting) {
                                val announce = "GOZIWAR_ROOM|${localStats.shipShortName}|${localStats.shipId}|${if (hostMode == GameMode.ENDLESS) "无尽" else chosenStage.id}|${chosenStage.id}|${hostDiff.id}"
                                val bytes = announce.toByteArray(Charsets.UTF_8)
                                sock.send(DatagramPacket(bytes, bytes.size, pkt.address, LAN_DISCOVERY_PORT))
                            } else if (msg.startsWith("GOZIWAR_ROOM|")) {
                                val p = msg.split('|')
                                if (p.size >= 6) {
                                    val info = LanRoomInfo(
                                        hostIp = senderIp,
                                        hostName = p[1],
                                        shipId = p[2],
                                        modeLabel = p[3],
                                        stageId = p[4],
                                        diffId = p[5],
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                    withContext(Dispatchers.Main) {
                                        val idx = rooms.indexOfFirst { it.hostIp == senderIp }
                                        if (idx >= 0) rooms[idx] = info else rooms.add(info)
                                    }
                                }
                            }
                        } catch (_: Exception) {
                        }
                    }
                }

                // Broadcaster / Pinger loop
                while (isActive) {
                    val payload = if (isHosting) {
                        "GOZIWAR_ROOM|${localStats.shipShortName}|${localStats.shipId}|${if (hostMode == GameMode.ENDLESS) "无尽" else chosenStage.id}|${chosenStage.id}|${hostDiff.id}"
                    } else {
                        "GOZIWAR_PING"
                    }
                    val bytes = payload.toByteArray(Charsets.UTF_8)
                    for (bc in getAllBroadcastAddresses()) {
                        try {
                            sock.send(DatagramPacket(bytes, bytes.size, bc, LAN_DISCOVERY_PORT))
                        } catch (_: Exception) {
                        }
                    }
                    if (!isHosting) {
                        val now = System.currentTimeMillis()
                        withContext(Dispatchers.Main) {
                            rooms.removeAll { now - it.lastSeenMs > 4500L }
                        }
                    }
                    delay(650L)
                }
            }
        } catch (e: Exception) {
            statusText = "网络搜索初始化中 (${e.message ?: "UDP"})"
        } finally {
            jobs.forEach { it.cancel() }
            try { udpSock?.close() } catch (_: Exception) {}
            try { if (lock?.isHeld == true) lock.release() } catch (_: Exception) {}
        }
    }

    // Host TCP Server listen when isHosting == true
    LaunchedEffect(isHosting) {
        if (!isHosting) return@LaunchedEffect
        activeSession?.close()
        activeSession = null
        statusText = "等待队友加入… 本机IP $localIp"
        try {
            val result = withContext(Dispatchers.IO) {
                val srv = ServerSocket()
                srv.reuseAddress = true
                srv.bind(InetSocketAddress(LAN_TCP_PORT))
                val session = LanCoopSession(true, srv, null)
                activeSession = session
                val client = srv.accept()
                session.attachSocket(client, context.applicationContext)
                val hello = session.readLineBlocking() ?: ""
                val hParts = hello.split('|')
                val peerStats = if (hParts.isNotEmpty() && hParts[0] == "HELLO") {
                    decodePeerStats(hParts, 1)
                } else null
                if (peerStats != null) {
                    val startMsg = encodeStatsHandshake(
                        "START|${hostMode.name}|${chosenStage.id}|${hostDiff.id}",
                        localStats
                    )
                    session.sendLine(startMsg)
                }
                session to peerStats
            }
            val (session, peerStats) = result
            if (peerStats != null) {
                haptics?.success()
                audio?.play(GwSfx.POWERUP)
                launchedIntoGame = true
                onStartCoopSession(
                    session,
                    hostMode,
                    if (hostMode == GameMode.STAGE) chosenStage else null,
                    hostDiff,
                    peerStats
                )
            } else {
                session.close()
                isHosting = false
                statusText = "队友连接握手失败，请重试"
            }
        } catch (e: Exception) {
            if (isHosting) {
                isHosting = false
                statusText = "建房已取消 (${e.message ?: ""})"
            }
        }
    }

    fun joinHost(ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        statusText = "正在连接 $cleanIp ..."
        scope.launch {
            try {
                val joined = withContext(Dispatchers.IO) {
                    val sock = Socket()
                    sock.connect(InetSocketAddress(cleanIp, LAN_TCP_PORT), 3500)
                    val session = LanCoopSession(false, null, sock)
                    session.attachSocket(sock, context.applicationContext)
                    session.sendLine(encodeStatsHandshake("HELLO", localStats))
                    val startLine = session.readLineBlocking() ?: ""
                    val p = startLine.split('|')
                    if (p.size >= 15 && p[0] == "START") {
                        val gMode = if (p[1] == GameMode.ENDLESS.name) GameMode.ENDLESS else GameMode.STAGE
                        val stId = p[2]
                        val df = GameDifficulty.fromId(p[3])
                        val hostStats = decodePeerStats(p, 4)
                        val stage = if (gMode == GameMode.STAGE) WAR_STAGES.firstOrNull { it.id == stId } ?: WAR_STAGES.first() else null
                        Triple(session, Triple(gMode, stage, df), hostStats)
                    } else {
                        session.close()
                        null
                    }
                }
                if (joined != null && joined.third != null) {
                    activeSession = joined.first
                    launchedIntoGame = true
                    haptics?.success()
                    audio?.play(GwSfx.POWERUP)
                    onStartCoopSession(
                        joined.first,
                        joined.second.first,
                        joined.second.second,
                        joined.second.third,
                        joined.third!!
                    )
                } else {
                    haptics?.softWarn()
                    statusText = "无法加入房间，请确认两台手机在同一 Wi-Fi"
                }
            } catch (e: Exception) {
                haptics?.softWarn()
                statusText = "连接失败：${e.message ?: "超时"}"
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(c.bgBase.copy(alpha = 0.84f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelButton(
                    text = "返回",
                    bgColor = c.surfaceElevated,
                    textColor = c.textPrimary,
                    fontSize = 12.sp,
                    verticalPadding = 6.dp,
                    horizontalPadding = 10.dp,
                    leadingIcon = { GoziWarIconChevronLeft(Modifier.size(14.dp), c.textPrimary) },
                    onClick = {
                        isHosting = false
                        activeSession?.close()
                        haptics?.tap()
                        audio?.play(GwSfx.UI_CLICK)
                        onBack()
                    }
                )
                PixelText("双人局域网联机", fontSize = 16.sp, color = c.mint)
                PixelBadge(
                    text = localIp,
                    bgColor = c.surface,
                    borderColor = c.borderStrong,
                    textColor = c.signal,
                    fontSize = 10.sp
                )
            }

            PixelSegmentedBar(
                options = listOf("join" to "加入队友", "host" to "创建房间"),
                selectedKey = tab,
                onSelect = {
                    if (isHosting && it != "host") {
                        isHosting = false
                        activeSession?.close()
                    }
                    tab = it
                },
                modifier = Modifier.fillMaxWidth(),
                activeColor = c.mint,
                activeTextColor = c.bgBase
            )

            PixelText(statusText, fontSize = 11.sp, color = c.warning, shadow = false)

            if (tab == "join") {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rooms.isEmpty()) {
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            fillColor = c.surfaceElevated,
                            borderColor = c.borderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PixelText("搜索同 Wi-Fi 队友中…", fontSize = 13.sp, color = c.signal)
                                PixelText("请让队友在「创建房间」开启房间", fontSize = 11.sp, color = c.textSecondary, shadow = false)
                            }
                        }
                    } else {
                        rooms.forEach { room ->
                            PixelPanel(
                                modifier = Modifier.fillMaxWidth(),
                                fillColor = c.surfaceElevated,
                                borderColor = c.mint,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ShipAvatarView(room.shipId, artCache, Modifier.size(42.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        PixelText(room.hostName, fontSize = 13.5.sp, color = c.textPrimary)
                                        PixelText(
                                            text = "${room.modeLabel} · ${GameDifficulty.fromId(room.diffId).label} · ${room.hostIp}",
                                            fontSize = 10.5.sp,
                                            color = c.signal,
                                            mono = true,
                                            shadow = false
                                        )
                                    }
                                    PixelButton(
                                        text = "加入",
                                        bgColor = c.mint,
                                        textColor = c.bgBase,
                                        fontSize = 12.sp,
                                        verticalPadding = 7.dp,
                                        horizontalPadding = 14.dp,
                                        onClick = { joinHost(room.hostIp) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    PixelText(
                        text = if (showManual) "收起手动 IP" else "手动输入队友 IP 直连",
                        fontSize = 11.sp,
                        color = c.textTertiary,
                        shadow = false,
                        modifier = Modifier.clickable { showManual = !showManual }
                    )
                    if (showManual) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .background(c.bgRaised)
                                    .border(1.5.dp, c.borderStrong, RectangleShape)
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (manualIp.isEmpty()) {
                                    PixelText("如 192.168.1.105", fontSize = 11.sp, color = c.textTertiary, shadow = false)
                                }
                                BasicTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(c.signal),
                                    textStyle = TextStyle(color = c.textPrimary, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            PixelButton(
                                text = "直连",
                                bgColor = c.signal,
                                textColor = c.onSignal,
                                fontSize = 12.sp,
                                verticalPadding = 8.dp,
                                horizontalPadding = 12.dp,
                                onClick = { joinHost(manualIp) }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        fillColor = c.surfaceElevated,
                        borderColor = c.borderStrong,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PixelText("联机模式", fontSize = 12.sp, color = c.signal)
                            PixelSegmentedBar(
                                options = listOf(GameMode.STAGE.name to "合作闯关", GameMode.ENDLESS.name to "合作无尽"),
                                selectedKey = hostMode.name,
                                onSelect = { if (!isHosting) hostMode = GameMode.valueOf(it) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (hostMode == GameMode.STAGE) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PixelText("关卡：${chosenStage.id} ${chosenStage.name}", fontSize = 12.sp, color = c.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PixelButton(
                                            text = "上一关",
                                            bgColor = c.bgRaised,
                                            textColor = c.textPrimary,
                                            enabled = !isHosting && hostStageIdx > 0,
                                            fontSize = 10.5.sp,
                                            verticalPadding = 5.dp,
                                            horizontalPadding = 8.dp,
                                            onClick = { hostStageIdx-- }
                                        )
                                        PixelButton(
                                            text = "下一关",
                                            bgColor = c.bgRaised,
                                            textColor = c.textPrimary,
                                            enabled = !isHosting && hostStageIdx < availableStages.lastIndex,
                                            fontSize = 10.5.sp,
                                            verticalPadding = 5.dp,
                                            horizontalPadding = 8.dp,
                                            onClick = { hostStageIdx++ }
                                        )
                                    }
                                }
                            }

                            PixelText("难度", fontSize = 12.sp, color = c.signal)
                            PixelSegmentedBar(
                                options = listOf(
                                    GameDifficulty.NORMAL.id to "普通",
                                    GameDifficulty.HARD.id to "困难",
                                    GameDifficulty.HELL.id to "地狱"
                                ),
                                selectedKey = hostDiff.id,
                                onSelect = { if (!isHosting) hostDiff = GameDifficulty.fromId(it) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    PixelButton(
                        text = if (isHosting) "取消等待" else "开启房间并等待队友",
                        modifier = Modifier.fillMaxWidth(),
                        bgColor = if (isHosting) c.danger else c.mint,
                        textColor = if (isHosting) c.onDanger else c.bgBase,
                        fontSize = 14.sp,
                        verticalPadding = 12.dp,
                        onClick = {
                            haptics?.success()
                            audio?.play(GwSfx.UI_CLICK)
                            if (isHosting) {
                                isHosting = false
                                activeSession?.close()
                                activeSession = null
                                statusText = "已关闭房间"
                            } else {
                                isHosting = true
                            }
                        }
                    )
                }
            }
        }
    }
}
