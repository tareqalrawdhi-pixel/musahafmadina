package alrawdhi.mushaf1405.sync

import android.bluetooth.BluetoothManager
import android.content.Context
import android.location.LocationManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets

data class DiscoveredDevice(
    val endpointId: String,
    val name: String,
    val hostAddress: String? = null,
    val port: Int = 0
)

sealed interface NearbySyncStatus {
    data object Idle : NearbySyncStatus
    data object Advertising : NearbySyncStatus
    data object Discovering : NearbySyncStatus
    data class Connecting(val deviceName: String) : NearbySyncStatus
    data class Connected(val endpointId: String, val deviceName: String) : NearbySyncStatus
    data class Success(val message: String) : NearbySyncStatus
    data class Error(val message: String) : NearbySyncStatus
}

data class NearbySyncUiState(
    val status: NearbySyncStatus = NearbySyncStatus.Idle,
    val discoveredDevices: List<DiscoveredDevice> = emptyList(),
    val pendingIncomingJson: String? = null
)

class NearbySyncManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client: ConnectionsClient by lazy { Nearby.getConnectionsClient(context) }
    private val nsdManager: NsdManager? by lazy { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }
    private val serviceId = "alrawdhi.mushaf1405.nearby"
    private val nsdServiceType = "_mushaf1405._tcp."
    private val localDeviceName = "${Build.MANUFACTURER} ${Build.MODEL}".replace(":", " ").take(32)

    private val _uiState = MutableStateFlow(NearbySyncUiState())
    val uiState: StateFlow<NearbySyncUiState> = _uiState.asStateFlow()

    private var outgoingJsonPayload: String? = null
    private var connectedEndpointId: String? = null

    // NSD Wi-Fi fallback state
    private var nsdServerSocket: ServerSocket? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var isNsdAdvertisingActive = false
    private var isNsdDiscoveringActive = false

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                val json = String(bytes, StandardCharsets.UTF_8)
                _uiState.update {
                    it.copy(
                        pendingIncomingJson = json,
                        status = NearbySyncStatus.Success("تم استلام بيانات المزامنة من الجهاز القريب")
                    )
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.SUCCESS && outgoingJsonPayload != null) {
                _uiState.update {
                    it.copy(status = NearbySyncStatus.Success("تم إرسال العلامات والملاحظات وموضع القراءة بنجاح"))
                }
                outgoingJsonPayload = null
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            _uiState.update { it.copy(status = NearbySyncStatus.Connecting(connectionInfo.endpointName)) }
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                connectedEndpointId = endpointId
                _uiState.update {
                    it.copy(status = NearbySyncStatus.Connected(endpointId, "جهاز قريب متصل"))
                }
                outgoingJsonPayload?.let { json ->
                    val payload = Payload.fromBytes(json.toByteArray(StandardCharsets.UTF_8))
                    client.sendPayload(endpointId, payload)
                }
            } else {
                _uiState.update {
                    it.copy(status = NearbySyncStatus.Error("تعذر إتمام الاتصال بالجهاز القريب"))
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (connectedEndpointId == endpointId) connectedEndpointId = null
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            _uiState.update { state ->
                val updated = (state.discoveredDevices.filterNot { it.endpointId == endpointId } +
                    DiscoveredDevice(endpointId, info.endpointName))
                state.copy(discoveredDevices = updated)
            }
        }

        override fun onEndpointLost(endpointId: String) {
            _uiState.update { state ->
                state.copy(discoveredDevices = state.discoveredDevices.filterNot { it.endpointId == endpointId })
            }
        }
    }

    fun checkHardwareRadios(): String? {
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val btMgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = btMgr?.adapter

        val isWifiOn = wifiMgr?.isWifiEnabled ?: true
        val isBtOn = btAdapter?.isEnabled ?: true

        if (!isWifiOn && !isBtOn) {
            return "يرجى تشغيل الواي فاي أو البلوتوث لتتمكن من المزامنة مع الأجهزة القريبة."
        }

        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            val locMgr = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val isLocOn = locMgr?.isLocationEnabled ?: true
            if (!isLocOn && !isWifiOn) {
                return "يتطلب أندرويد تفعيل «خدمات الموقع (GPS)» والواي فاي للمزامنة مع الأجهزة القريبة."
            }
        }
        return null
    }

    private fun parseNearbyError(err: Throwable, action: String): String {
        val msg = err.localizedMessage.orEmpty()
        return when {
            msg.contains("8007", ignoreCase = true) || msg.contains("STATUS_RADIO_ERROR", ignoreCase = true) ->
                "تم التحويل تلقائياً إلى المزامنة عبر الواي فاي المحلي (تأكد من اتصال الجهازين بنفس الشبكة أو نقطة الاتصال، أو فعّل البلوتوث والموقع للمزامنة المباشرة)."
            msg.contains("8008", ignoreCase = true) || msg.contains("STATUS_ALREADY_ADVERTISING", ignoreCase = true) ->
                "جاري البث بالفعل للجهاز الآخر..."
            msg.contains("8009", ignoreCase = true) || msg.contains("STATUS_ALREADY_DISCOVERING", ignoreCase = true) ->
                "جاري البحث بالفعل عن الأجهزة القريبة..."
            msg.contains("8003", ignoreCase = true) || msg.contains("STATUS_ALREADY_CONNECTED_TO_ENDPOINT", ignoreCase = true) ->
                "متصل بالفعل بالجهاز القريب."
            else ->
                "تعذر $action: ${err.localizedMessage ?: "تأكد من تشغيل الواي فاي والبلوتوث"}"
        }
    }

    fun startSending(exportJson: String) {
        stopAll()
        val radioIssue = checkHardwareRadios()
        if (radioIssue != null) {
            _uiState.update { it.copy(status = NearbySyncStatus.Error(radioIssue)) }
            return
        }
        outgoingJsonPayload = exportJson

        // Always start local Wi-Fi NSD server as seamless parallel channel
        startNsdAdvertising(exportJson)

        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setDisruptiveUpgrade(false)
            .build()
        client.startAdvertising(localDeviceName, serviceId, connectionLifecycleCallback, options)
            .addOnSuccessListener {
                _uiState.update { it.copy(status = NearbySyncStatus.Advertising) }
            }
            .addOnFailureListener { err ->
                // If NSD Wi-Fi sync is running, remain in Advertising state instead of failing with STATUS_RADIO_ERROR
                if (isNsdAdvertisingActive) {
                    _uiState.update { it.copy(status = NearbySyncStatus.Advertising) }
                } else {
                    _uiState.update {
                        it.copy(status = NearbySyncStatus.Error(parseNearbyError(err, "بدء البث القريب")))
                    }
                }
            }
    }

    fun startReceiving() {
        stopAll()
        val radioIssue = checkHardwareRadios()
        if (radioIssue != null) {
            _uiState.update { it.copy(status = NearbySyncStatus.Error(radioIssue)) }
            return
        }
        outgoingJsonPayload = null

        // Always start local Wi-Fi NSD discovery in parallel
        startNsdDiscovery()

        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()
        client.startDiscovery(serviceId, endpointDiscoveryCallback, options)
            .addOnSuccessListener {
                _uiState.update { it.copy(status = NearbySyncStatus.Discovering) }
            }
            .addOnFailureListener { err ->
                if (isNsdDiscoveringActive) {
                    _uiState.update { it.copy(status = NearbySyncStatus.Discovering) }
                } else {
                    _uiState.update {
                        it.copy(status = NearbySyncStatus.Error(parseNearbyError(err, "البحث عن أجهزة قريبة")))
                    }
                }
            }
    }

    fun connectToDevice(device: DiscoveredDevice) {
        if (device.endpointId.startsWith("nsd:") && !device.hostAddress.isNullOrBlank() && device.port > 0) {
            connectViaNsdSocket(device)
            return
        }
        _uiState.update { it.copy(status = NearbySyncStatus.Connecting(device.name)) }
        client.requestConnection(localDeviceName, device.endpointId, connectionLifecycleCallback)
            .addOnFailureListener { err ->
                _uiState.update { it.copy(status = NearbySyncStatus.Error(parseNearbyError(err, "طلب الاتصال بالجهاز ${device.name}"))) }
            }
    }

    private fun startNsdAdvertising(exportJson: String) {
        val mgr = nsdManager ?: return
        runCatching {
            val server = ServerSocket(0)
            nsdServerSocket = server
            val port = server.localPort
            isNsdAdvertisingActive = true
            _uiState.update { it.copy(status = NearbySyncStatus.Advertising) }

            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "Mushaf-$localDeviceName"
                serviceType = nsdServiceType
                setPort(port)
            }

            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            nsdRegistrationListener = listener
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)

            scope.launch {
                while (!server.isClosed) {
                    val socket = runCatching { server.accept() }.getOrNull() ?: break
                    runCatching {
                        socket.use { s ->
                            val out = DataOutputStream(s.getOutputStream())
                            val bytes = exportJson.toByteArray(StandardCharsets.UTF_8)
                            out.writeInt(bytes.size)
                            out.write(bytes)
                            out.flush()
                        }
                        _uiState.update {
                            it.copy(status = NearbySyncStatus.Success("تم إرسال العلامات والملاحظات وموضع القراءة بنجاح"))
                        }
                    }
                }
            }
        }
    }

    private fun startNsdDiscovery() {
        val mgr = nsdManager ?: return
        runCatching {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    isNsdDiscoveringActive = true
                    _uiState.update { it.copy(status = NearbySyncStatus.Discovering) }
                }

                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("mushafsync")) return
                    if (service.serviceName == "Mushaf-$localDeviceName") return
                    @Suppress("DEPRECATION")
                    mgr.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val host = resolved.host?.hostAddress ?: return
                            val port = resolved.port
                            val displayName = resolved.serviceName.removePrefix("Mushaf-") + " (Wi-Fi)"
                            val id = "nsd:$host:$port"
                            _uiState.update { state ->
                                val updated = state.discoveredDevices.filterNot { it.endpointId == id } +
                                    DiscoveredDevice(id, displayName, host, port)
                                state.copy(discoveredDevices = updated)
                            }
                        }
                    })
                }

                override fun onServiceLost(service: NsdServiceInfo) {
                    val prefixName = service.serviceName.removePrefix("Mushaf-")
                    _uiState.update { state ->
                        state.copy(discoveredDevices = state.discoveredDevices.filterNot { it.name.startsWith(prefixName) })
                    }
                }

                override fun onDiscoveryStopped(serviceType: String) {
                    isNsdDiscoveringActive = false
                }

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    isNsdDiscoveringActive = false
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    isNsdDiscoveringActive = false
                }
            }
            nsdDiscoveryListener = listener
            mgr.discoverServices(nsdServiceType, NsdManager.PROTOCOL_DNS_SD, listener)
            isNsdDiscoveringActive = true
        }
    }

    private fun connectViaNsdSocket(device: DiscoveredDevice) {
        _uiState.update { it.copy(status = NearbySyncStatus.Connecting(device.name)) }
        scope.launch {
            runCatching {
                Socket(InetAddress.getByName(device.hostAddress), device.port).use { socket ->
                    val input = DataInputStream(socket.getInputStream())
                    val length = input.readInt()
                    if (length in 1..2_000_000) {
                        val bytes = ByteArray(length)
                        input.readFully(bytes)
                        val json = String(bytes, StandardCharsets.UTF_8)
                        _uiState.update {
                            it.copy(
                                pendingIncomingJson = json,
                                status = NearbySyncStatus.Success("تم استلام بيانات المزامنة من ${device.name}")
                            )
                        }
                    } else {
                        error("بيانات غير صالحة")
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(status = NearbySyncStatus.Error("تعذر استلام البيانات عبر الواي فاي: ${err.localizedMessage ?: ""}"))
                }
            }
        }
    }

    fun consumePendingIncomingJson() {
        _uiState.update { it.copy(pendingIncomingJson = null) }
    }

    fun stopAll() {
        runCatching {
            client.stopAdvertising()
            client.stopDiscovery()
            client.stopAllEndpoints()
        }
        runCatching { nsdRegistrationListener?.let { nsdManager?.unregisterService(it) } }
        runCatching { nsdDiscoveryListener?.let { nsdManager?.stopServiceDiscovery(it) } }
        runCatching { nsdServerSocket?.close() }
        nsdRegistrationListener = null
        nsdDiscoveryListener = null
        nsdServerSocket = null
        isNsdAdvertisingActive = false
        isNsdDiscoveringActive = false
        connectedEndpointId = null
        _uiState.update { it.copy(status = NearbySyncStatus.Idle, discoveredDevices = emptyList()) }
    }
}
