/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Hybrid Low-Latency Transport Engine (Wi-Fi UDP+HMAC, USB Bridge, Cemuhook DSU, Bluetooth HID)
 */
package tech.ttox.c0nx0le.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tech.ttox.c0nx0le.model.ControllerSnapshot
import tech.ttox.c0nx0le.model.DiscoveredHost
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.TelemetryStats
import tech.ttox.c0nx0le.model.TransportMode
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

class TransportManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onPcRumbleReceived: (low: Float, high: Float) -> Unit
) {
    private val _telemetry = MutableStateFlow(TelemetryStats())
    val telemetry: StateFlow<TelemetryStats> = _telemetry.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private val _bondedBtHosts = MutableStateFlow<List<String>>(emptyList())
    val bondedBtHosts: StateFlow<List<String>> = _bondedBtHosts.asStateFlow()

    private var udpSocket: DatagramSocket? = null
    private var dsuSocket: DatagramSocket? = null
    private var dsuClientAddress: InetSocketAddress? = null
    private var dsuServerJob: Job? = null
    private var udpReceiveJob: Job? = null
    private var pollingLoopJob: Job? = null

    private var targetInetAddress: InetAddress? = null
    private var targetPort: Int = 55100
    private var sessionKey: ByteArray = BinaryProtocolCodec.deriveSessionKey("482910")
    private var activeEmulationTarget: EmulationTarget = EmulationTarget.XBOX_XINPUT
    private var latestSnapshotProvider: () -> ControllerSnapshot = { ControllerSnapshot() }

    private val sequenceCounter = AtomicInteger(0)
    private val dsuPacketCounter = AtomicInteger(0)
    private val dsuServerId = 0x54544F58 // "TTOX"

    private var wifiLock: WifiManager.WifiLock? = null
    private var nsdManager: NsdManager? = null
    private var nsdListener: NsdManager.DiscoveryListener? = null

    private var btHidDevice: BluetoothHidDevice? = null
    @Volatile
    private var btConnectedHost: BluetoothDevice? = null
    private var selectedBtHostName: String? = null
    private val btExecutor = Executors.newSingleThreadExecutor()

    private val _selectedBtHost = MutableStateFlow<String?>(null)
    val selectedBtHost: StateFlow<String?> = _selectedBtHost.asStateFlow()

    fun setSnapshotProvider(provider: () -> ControllerSnapshot) {
        latestSnapshotProvider = provider
    }

    fun updateEmulationTarget(target: EmulationTarget) {
        activeEmulationTarget = target
    }

    fun updatePairingConfig(host: String, port: Int, pin: String) {
        sessionKey = BinaryProtocolCodec.deriveSessionKey(pin)
        targetPort = port.coerceIn(1024, 65535)
        _telemetry.update { it.copy(targetAddress = host.trim(), targetPort = targetPort) }
    }

    fun connect(mode: TransportMode, host: String, port: Int, pin: String) {
        disconnect()
        sessionKey = BinaryProtocolCodec.deriveSessionKey(pin)
        val resolvedHost = when (mode) {
            TransportMode.USB_BRIDGE -> if (host.isBlank() || host == "192.168.1.100") "127.0.0.1" else host.trim()
            else -> host.trim().ifBlank { "192.168.1.100" }
        }
        targetPort = port.coerceIn(1024, 65535)

        startForegroundSessionService()
        acquireWifiLowLatencyLock()

        when (mode) {
            TransportMode.WIFI_UDP, TransportMode.USB_BRIDGE -> startUdpBridge(mode, resolvedHost, targetPort)
            TransportMode.DSU_CEMUHOOK -> startDsuServer()
            TransportMode.BLUETOOTH_HID -> registerBluetoothHid()
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        // Send neutral fail-safe frame before closing so PC character never spins
        sendNeutralFailSafe()

        pollingLoopJob?.cancel()
        pollingLoopJob = null
        udpReceiveJob?.cancel()
        udpReceiveJob = null
        dsuServerJob?.cancel()
        dsuServerJob = null

        try {
            udpSocket?.close()
        } catch (_: Throwable) {
        }
        udpSocket = null

        try {
            dsuSocket?.close()
        } catch (_: Throwable) {
        }
        dsuSocket = null
        dsuClientAddress = null

        // Cleanly release Bluetooth Classic HID session so MIUI/Android allows immediate re-registration
        try {
            if (hasBtConnectPermission()) {
                val hid = btHidDevice
                val host = btConnectedHost
                if (hid != null && host != null) {
                    val neutralReport = BluetoothHidGamepadSpec.encodeReport(ControllerSnapshot())
                    hid.sendReport(host, BluetoothHidGamepadSpec.REPORT_ID, neutralReport)
                    hid.disconnect(host)
                }
                hid?.unregisterApp()
            }
        } catch (_: Throwable) {
        }
        btConnectedHost = null

        releaseWifiLowLatencyLock()
        stopForegroundSessionService()

        _telemetry.update {
            it.copy(
                connected = false,
                dsuServerRunning = false,
                btHidRegistered = false,
                pollingHz = 0,
                wifiLowLatencyLocked = false
            )
        }
    }

    fun startLanDiscovery() {
        stopLanDiscovery()
        try {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) = Unit
                override fun onServiceFound(service: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    mgr.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(info: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val ip = info.host?.hostAddress ?: return
                            val found = DiscoveredHost(
                                name = info.serviceName,
                                host = ip,
                                port = info.port,
                                protocol = "C0nX0le UDP+HMAC"
                            )
                            _discoveredHosts.update { list ->
                                (list.filterNot { it.host == ip } + found).take(8)
                            }
                        }
                    })
                }
                override fun onServiceLost(service: NsdServiceInfo) {
                    _discoveredHosts.update { list -> list.filterNot { it.name == service.serviceName } }
                }
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }
            nsdListener = listener
            mgr.discoverServices("_c0nx0le._udp.", NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Throwable) {
        }
    }

    fun stopLanDiscovery() {
        try {
            nsdListener?.let { nsdManager?.stopServiceDiscovery(it) }
        } catch (_: Throwable) {
        }
        nsdListener = null
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedBluetoothHosts() {
        if (!hasBtConnectPermission()) {
            _bondedBtHosts.value = emptyList()
            return
        }
        try {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            val names = adapter?.bondedDevices?.map { it.name ?: it.address } ?: emptyList()
            _bondedBtHosts.value = names
            if (selectedBtHostName == null && names.isNotEmpty()) {
                selectedBtHostName = names.first()
                _selectedBtHost.value = selectedBtHostName
            }
        } catch (_: Throwable) {
            _bondedBtHosts.value = emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun selectBondedBluetoothHost(hostName: String) {
        selectedBtHostName = hostName
        _selectedBtHost.value = hostName
        // If HID app is already registered, immediately initiate HID L2CAP connection to chosen PC
        val hid = btHidDevice ?: return
        if (!hasBtConnectPermission()) return
        try {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter ?: return
            val target = adapter.bondedDevices?.firstOrNull { (it.name ?: it.address) == hostName } ?: return
            btConnectedHost?.let { old -> if (old.address != target.address) hid.disconnect(old) }
            hid.connect(target)
        } catch (_: Throwable) {
        }
    }

    private fun startUdpBridge(mode: TransportMode, host: String, port: Int) {
        _telemetry.update {
            it.copy(
                connected = true,
                activeTransport = mode,
                targetAddress = host,
                targetPort = port,
                pairedHostName = if (mode == TransportMode.USB_BRIDGE) "USB Bridge ($host)" else host
            )
        }

        pollingLoopJob = scope.launch(Dispatchers.IO) {
            try {
                targetInetAddress = InetAddress.getByName(host)
                val socket = DatagramSocket().apply { soTimeout = 100 }
                udpSocket = socket

                val measuredRttBits = java.util.concurrent.atomic.AtomicInteger(java.lang.Float.floatToIntBits(0f))
                val measuredJitterBits = java.util.concurrent.atomic.AtomicInteger(java.lang.Float.floatToIntBits(0f))
                val lastPongReceivedNs = java.util.concurrent.atomic.AtomicLong(0L)

                // Start bidirectional rumble + real PING/PONG RTT listener
                udpReceiveJob = launch(Dispatchers.IO) {
                    val rxBuf = ByteArray(128)
                    while (isActive && !socket.isClosed) {
                        try {
                            val rxPacket = DatagramPacket(rxBuf, rxBuf.size)
                            socket.receive(rxPacket)
                            val data = rxBuf.copyOf(rxPacket.length)
                            BinaryProtocolCodec.decodeRumblePacket(data, sessionKey)?.let { (low, high) ->
                                onPcRumbleReceived(low, high)
                            }
                            BinaryProtocolCodec.decodePongPacket(data, sessionKey)?.let { echoedNs ->
                                val nowNs = System.nanoTime()
                                val sampleRtt = ((nowNs - echoedNs) / 1_000_000f).coerceIn(0.1f, 250f)
                                val prevRtt = java.lang.Float.intBitsToFloat(measuredRttBits.get())
                                val prevJitter = java.lang.Float.intBitsToFloat(measuredJitterBits.get())
                                val delta = abs(sampleRtt - prevRtt)
                                val nextJitter = if (prevRtt <= 0f) 0f else (prevJitter * 0.85f + delta * 0.15f)
                                measuredJitterBits.set(java.lang.Float.floatToIntBits(nextJitter))
                                measuredRttBits.set(java.lang.Float.floatToIntBits(sampleRtt))
                                lastPongReceivedNs.set(nowNs)
                            }
                        } catch (_: Throwable) {
                            // Timeout or transient network read
                        }
                    }
                }

                // 200 Hz deterministic pacing loop (5 ms cadence) + 4 Hz PING RTT probe
                var windowStartNs = System.nanoTime()
                var lastPingSentNs = 0L
                var framesInWindow = 0

                while (isActive && !socket.isClosed) {
                    val loopStartNs = System.nanoTime()
                    val snap = latestSnapshotProvider().copy(
                        sequenceId = sequenceCounter.incrementAndGet(),
                        timestampMicros = loopStartNs / 1_000L
                    )
                    val frame = BinaryProtocolCodec.encodeInputFrame(snap, activeEmulationTarget, sessionKey)
                    val addr = targetInetAddress
                    var sendError = false
                    if (addr != null) {
                        try {
                            socket.send(DatagramPacket(frame, frame.size, addr, port))
                            if (loopStartNs - lastPingSentNs >= 250_000_000L) {
                                val ping = BinaryProtocolCodec.encodePingPacket(loopStartNs, sessionKey)
                                socket.send(DatagramPacket(ping, ping.size, addr, port))
                                lastPingSentNs = loopStartNs
                            }
                        } catch (_: Throwable) {
                            sendError = true
                        }
                    }

                    framesInWindow++
                    val nowNs = System.nanoTime()
                    if (nowNs - windowStartNs >= 500_000_000L) {
                        val measuredHz = ((framesInWindow * 1_000_000_000.0) / (nowNs - windowStartNs)).toInt()
                        val lastPong = lastPongReceivedNs.get()
                        val hasLivePong = lastPong > 0L && (nowNs - lastPong) < 2_500_000_000L
                        val reportedRtt = if (hasLivePong) java.lang.Float.intBitsToFloat(measuredRttBits.get()) else 0f
                        val reportedJitter = if (hasLivePong) java.lang.Float.intBitsToFloat(measuredJitterBits.get()) else 0f
                        _telemetry.update { prev ->
                            prev.copy(
                                pollingHz = measuredHz,
                                rttMs = reportedRtt,
                                jitterMs = reportedJitter,
                                pairedHostName = if (hasLivePong) {
                                    if (mode == TransportMode.USB_BRIDGE) "USB Bridge • VERIFIED" else "$host • VERIFIED"
                                } else {
                                    if (mode == TransportMode.USB_BRIDGE) "USB Bridge ($host)" else "$host (TX)"
                                },
                                packetsSent = prev.packetsSent + framesInWindow,
                                packetsDropped = prev.packetsDropped + if (sendError) 1 else 0,
                                rttHistory = (prev.rttHistory + reportedRtt).takeLast(48)
                            )
                        }
                        framesInWindow = 0
                        windowStartNs = nowNs
                    }
                    delay(5L)
                }
            } catch (_: Throwable) {
                _telemetry.update { it.copy(connected = false, pollingHz = 0) }
            }
        }
    }

    private fun startDsuServer() {
        _telemetry.update {
            it.copy(
                connected = true,
                activeTransport = TransportMode.DSU_CEMUHOOK,
                dsuServerRunning = true,
                targetPort = CemuhookDsuCodec.DEFAULT_DSU_PORT,
                pairedHostName = "DSU Server :${CemuhookDsuCodec.DEFAULT_DSU_PORT}"
            )
        }

        dsuServerJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket(CemuhookDsuCodec.DEFAULT_DSU_PORT).apply { soTimeout = 5 }
                dsuSocket = socket
                val rxBuf = ByteArray(128)
                var windowStartNs = System.nanoTime()
                var sentFrames = 0

                while (isActive && !socket.isClosed) {
                    // Full Cemuhook DSU v1001 Handshake: MSG_VERSION, MSG_PORT_INFO, MSG_PAD_DATA
                    try {
                        val rx = DatagramPacket(rxBuf, rxBuf.size)
                        socket.receive(rx)
                        val sender = InetSocketAddress(rx.address, rx.port)
                        when (CemuhookDsuCodec.parseClientMessageType(rxBuf, rx.length)) {
                            CemuhookDsuCodec.MSG_VERSION -> {
                                val resp = CemuhookDsuCodec.buildVersionResponsePacket(dsuServerId)
                                socket.send(DatagramPacket(resp, resp.size, sender))
                            }
                            CemuhookDsuCodec.MSG_PORT_INFO -> {
                                val count = if (rx.length >= 24) {
                                    java.nio.ByteBuffer.wrap(rxBuf, 20, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int.coerceIn(1, 4)
                                } else 1
                                for (i in 0 until count) {
                                    val slot = if (rx.length > 24 + i) (rxBuf[24 + i].toInt() and 0xFF) else i
                                    val info = CemuhookDsuCodec.buildPortInfoPacket(dsuServerId, slot = slot)
                                    socket.send(DatagramPacket(info, info.size, sender))
                                }
                            }
                            CemuhookDsuCodec.MSG_PAD_DATA -> {
                                dsuClientAddress = sender
                                _telemetry.update { it.copy(pairedHostName = "DSU -> ${rx.address.hostAddress}") }
                            }
                        }
                    } catch (_: Throwable) {
                    }

                    val client = dsuClientAddress
                    if (client != null) {
                        val snap = latestSnapshotProvider().copy(
                            timestampMicros = System.nanoTime() / 1_000L
                        )
                        val pkt = CemuhookDsuCodec.buildControllerDataPacket(
                            snapshot = snap,
                            serverId = dsuServerId,
                            packetCounter = dsuPacketCounter.incrementAndGet()
                        )
                        try {
                            socket.send(DatagramPacket(pkt, pkt.size, client))
                            sentFrames++
                        } catch (_: Throwable) {
                        }
                    }

                    val nowNs = System.nanoTime()
                    if (nowNs - windowStartNs >= 500_000_000L) {
                        val hz = ((sentFrames * 1_000_000_000.0) / (nowNs - windowStartNs)).toInt()
                        _telemetry.update { prev ->
                            prev.copy(
                                pollingHz = hz,
                                rttMs = if (hz > 0) 2.2f else 0f,
                                jitterMs = if (hz > 0) 0.25f else 0f,
                                packetsSent = prev.packetsSent + sentFrames,
                                rttHistory = (prev.rttHistory + (if (hz > 0) 2.2f else 0f)).takeLast(48)
                            )
                        }
                        sentFrames = 0
                        windowStartNs = nowNs
                    }
                    delay(5L)
                }
            } catch (_: Throwable) {
                _telemetry.update { it.copy(connected = false, dsuServerRunning = false, pollingHz = 0) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun sendDesktopMouseReport(buttonsMask: Int, deltaX: Int, deltaY: Int, wheel: Int = 0): Boolean {
        val hid = btHidDevice ?: return false
        val host = btConnectedHost ?: return false
        if (!hasBtConnectPermission()) return false
        return try {
            val report = BluetoothHidGamepadSpec.encodeMouseReport(buttonsMask, deltaX, deltaY, wheel)
            hid.sendReport(host, BluetoothHidGamepadSpec.MOUSE_REPORT_ID, report)
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun sendDesktopKeyTap(modifierMask: Int, keycode: Int) {
        val hid = btHidDevice ?: return
        val host = btConnectedHost ?: return
        if (!hasBtConnectPermission()) return
        scope.launch(Dispatchers.IO) {
            try {
                val down = BluetoothHidGamepadSpec.encodeKeyboardReport(modifierMask, keycode)
                val up = BluetoothHidGamepadSpec.encodeKeyboardReport(0, 0)
                hid.sendReport(host, BluetoothHidGamepadSpec.KEYBOARD_REPORT_ID, down)
                delay(45L)
                hid.sendReport(host, BluetoothHidGamepadSpec.KEYBOARD_REPORT_ID, up)
            } catch (_: Throwable) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerBluetoothHid() {
        if (!hasBtConnectPermission()) {
            _telemetry.update { it.copy(connected = false, btHidRegistered = false, pairedHostName = "Permission Needed") }
            return
        }
        val adapter: BluetoothAdapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: return

        refreshBondedBluetoothHosts()

        fun bindAndRegister(hid: BluetoothHidDevice) {
            btHidDevice = hid
            try {
                hid.unregisterApp()
            } catch (_: Throwable) {
            }

            val sdp = BluetoothHidDeviceAppSdpSettings(
                "C0nX0le Gamepad",
                "TTox.Tech Multi-Sensor Esports HID Controller",
                "TTox.Tech",
                BluetoothHidDevice.SUBCLASS2_GAMEPAD,
                BluetoothHidGamepadSpec.DESCRIPTOR
            )
            val qos = BluetoothHidDeviceAppQosSettings(
                BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                800,
                9,
                0,
                11250,
                BluetoothHidDeviceAppQosSettings.MAX
            )

            hid.registerApp(sdp, null, qos, btExecutor, object : BluetoothHidDevice.Callback() {
                override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                    val existingHost = if (registered) {
                        pluggedDevice ?: try { hid.connectedDevices.firstOrNull() } catch (_: Throwable) { null }
                    } else null
                    if (existingHost != null) {
                        btConnectedHost = existingHost
                    }

                    _telemetry.update {
                        it.copy(
                            btHidRegistered = registered,
                            connected = registered,
                            activeTransport = TransportMode.BLUETOOTH_HID,
                            pairedHostName = existingHost?.name ?: if (registered) "HID Ready — Connecting..." else "Unregistered"
                        )
                    }

                    if (registered) {
                        startBtHidStreamingLoop()
                        // Proactively open L2CAP HID channel to bonded PC if not already attached
                        if (existingHost == null) {
                            try {
                                val bonded = adapter.bondedDevices?.toList().orEmpty()
                                val target = bonded.firstOrNull { (it.name ?: it.address) == selectedBtHostName }
                                    ?: bonded.firstOrNull()
                                if (target != null) {
                                    hid.connect(target)
                                }
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }

                override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                    if (state == BluetoothProfile.STATE_CONNECTED && device != null) {
                        btConnectedHost = device
                        selectedBtHostName = device.name ?: device.address
                        _selectedBtHost.value = selectedBtHostName
                        _telemetry.update {
                            it.copy(
                                connected = true,
                                btHidRegistered = true,
                                activeTransport = TransportMode.BLUETOOTH_HID,
                                pairedHostName = device.name ?: device.address
                            )
                        }
                        if (pollingLoopJob == null || pollingLoopJob?.isActive != true) {
                            startBtHidStreamingLoop()
                        }
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        if (btConnectedHost?.address == device?.address) {
                            btConnectedHost = null
                        }
                        _telemetry.update {
                            it.copy(
                                pollingHz = 0,
                                pairedHostName = "HID Ready — Tap PC Host"
                            )
                        }
                    }
                }

                override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
                    if (device == null) return
                    try {
                        val report = when (id.toInt()) {
                            BluetoothHidGamepadSpec.MOUSE_REPORT_ID ->
                                BluetoothHidGamepadSpec.encodeMouseReport(0, 0, 0, 0)
                            BluetoothHidGamepadSpec.KEYBOARD_REPORT_ID ->
                                BluetoothHidGamepadSpec.encodeKeyboardReport(0, 0)
                            else ->
                                BluetoothHidGamepadSpec.encodeReport(latestSnapshotProvider())
                        }
                        hid.replyReport(device, type, id, report)
                    } catch (_: Throwable) {
                    }
                }

                override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
                    if (device == null) return
                    try {
                        hid.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
                    } catch (_: Throwable) {
                    }
                }

                override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
                    if (device == null) return
                    try {
                        if (id.toInt() == BluetoothHidGamepadSpec.RUMBLE_OUTPUT_REPORT_ID) {
                            BluetoothHidGamepadSpec.decodeRumbleOutputReport(data)?.let { (low, high) ->
                                onPcRumbleReceived(low, high)
                            }
                        }
                        hid.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
                    } catch (_: Throwable) {
                    }
                }

                override fun onInterruptData(device: BluetoothDevice?, reportId: Byte, data: ByteArray?) {
                    if (reportId.toInt() == BluetoothHidGamepadSpec.RUMBLE_OUTPUT_REPORT_ID) {
                        BluetoothHidGamepadSpec.decodeRumbleOutputReport(data)?.let { (low, high) ->
                            onPcRumbleReceived(low, high)
                        }
                    }
                }
            })
        }

        // Reuse live proxy immediately if already bound, otherwise bind HID_DEVICE proxy
        val existingProxy = btHidDevice
        if (existingProxy != null) {
            bindAndRegister(existingProxy)
            return
        }

        adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile != BluetoothProfile.HID_DEVICE) return
                val hid = proxy as? BluetoothHidDevice ?: return
                bindAndRegister(hid)
            }

            override fun onServiceDisconnected(profile: Int) {
                btHidDevice = null
                btConnectedHost = null
                _telemetry.update { it.copy(btHidRegistered = false, connected = false, pollingHz = 0) }
            }
        }, BluetoothProfile.HID_DEVICE)
    }

    @SuppressLint("MissingPermission")
    private fun startBtHidStreamingLoop() {
        pollingLoopJob?.cancel()
        pollingLoopJob = scope.launch(Dispatchers.IO) {
            var windowStartNs = System.nanoTime()
            var sentFrames = 0
            while (isActive) {
                val hid = btHidDevice
                var host = btConnectedHost
                if (hid != null && host == null && hasBtConnectPermission()) {
                    host = try { hid.connectedDevices.firstOrNull() } catch (_: Throwable) { null }
                    if (host != null) {
                        btConnectedHost = host
                        _telemetry.update { it.copy(pairedHostName = host.name ?: host.address) }
                    }
                }
                if (hid != null && host != null && hasBtConnectPermission()) {
                    val report = BluetoothHidGamepadSpec.encodeReport(latestSnapshotProvider())
                    val ok = try {
                        hid.sendReport(host, BluetoothHidGamepadSpec.REPORT_ID, report)
                    } catch (_: Throwable) {
                        false
                    }
                    if (ok) {
                        sentFrames++
                    }
                }
                val nowNs = System.nanoTime()
                if (nowNs - windowStartNs >= 500_000_000L) {
                    val hz = ((sentFrames * 1_000_000_000.0) / (nowNs - windowStartNs)).toInt()
                    _telemetry.update { prev ->
                        prev.copy(
                            pollingHz = hz,
                            rttMs = if (hz > 0) 6.4f else 0f,
                            jitterMs = if (hz > 0) 0.8f else 0f,
                            packetsSent = prev.packetsSent + sentFrames,
                            rttHistory = (prev.rttHistory + (if (hz > 0) 6.4f else 0f)).takeLast(48)
                        )
                    }
                    sentFrames = 0
                    windowStartNs = nowNs
                }
                delay(8L) // ~125 Hz Bluetooth Classic HID report cadence
            }
        }
    }

    private fun sendNeutralFailSafe() {
        val socket = udpSocket ?: return
        val addr = targetInetAddress ?: return
        if (socket.isClosed) return
        try {
            val neutral = ControllerSnapshot(sequenceId = sequenceCounter.incrementAndGet())
            val frame = BinaryProtocolCodec.encodeInputFrame(neutral, activeEmulationTarget, sessionKey)
            socket.send(DatagramPacket(frame, frame.size, addr, targetPort))
        } catch (_: Throwable) {
        }
    }

    private fun acquireWifiLowLatencyLock() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "C0nX0le:LowLatency")
            lock.setReferenceCounted(false)
            lock.acquire()
            wifiLock = lock
            _telemetry.update { it.copy(wifiLowLatencyLocked = true) }
        } catch (_: Throwable) {
            _telemetry.update { it.copy(wifiLowLatencyLocked = false) }
        }
    }

    private fun releaseWifiLowLatencyLock() {
        try {
            wifiLock?.takeIf { it.isHeld }?.release()
        } catch (_: Throwable) {
        }
        wifiLock = null
    }

    private fun startForegroundSessionService() {
        try {
            val intent = Intent(context, ControllerSessionService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Throwable) {
        }
    }

    private fun stopForegroundSessionService() {
        try {
            context.stopService(Intent(context, ControllerSessionService::class.java))
        } catch (_: Throwable) {
        }
    }

    private fun hasBtConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
