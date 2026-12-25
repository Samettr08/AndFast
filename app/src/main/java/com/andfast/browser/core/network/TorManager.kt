package com.andfast.browser.core.network

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.freehaven.tor.control.RawEventListener
import net.freehaven.tor.control.TorControlCommands
import org.torproject.jni.TorService
import java.net.InetSocketAddress
import java.net.Socket

sealed interface TorState {
    data class Connecting(
        val progress: Int,
        val phaseIndex: Int, // 1 = Giriş Düğümü, 2 = Orta Röle, 3 = Çıkış & .onion
        val summary: String
    ) : TorState

    data class Connected(
        val httpTunnelPort: Int,
        val socksPort: Int,
        val telemetry: TorTelemetry = TorTelemetry()
    ) : TorState

    data class KillSwitchLocked(
        val reason: String,
        val isAutoReconnecting: Boolean
    ) : TorState
}

data class TorTelemetry(
    val activeCircuits: Int = 0,
    val bytesRead: Long = 0L,
    val bytesWritten: Long = 0L,
    val connectedSeconds: Long = 0L,
    val healthCheckPassed: Boolean = true,
    val networkAvailable: Boolean = true
)

/**
 * Continuous Tor Network Controller & Kill-Switch Watchdog.
 * - Monitors TorService lifecycle + TorControlConnection circuit/liveness status
 * - Probes local HTTPTunnelPort health every 2.5s
 * - Listens to ConnectivityManager for instant Wi-Fi / Mobile drop detection
 * - Triggers fail-closed KillSwitchLocked the millisecond Tor or network drops
 * - Runs an automatic recovery pulse in the background to re-establish circuits
 */
class TorManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _state = MutableStateFlow<TorState>(
        TorState.Connecting(progress = 0, phaseIndex = 1, summary = "Tor çekirdeği hazırlanıyor...")
    )
    val state: StateFlow<TorState> = _state.asStateFlow()

    private val _controllerBanner = MutableStateFlow<String?>(null)
    val controllerBanner: StateFlow<String?> = _controllerBanner.asStateFlow()

    @Volatile
    private var torService: TorService? = null

    @Volatile
    private var isBound = false

    @Volatile
    private var receiversRegistered = false

    @Volatile
    private var networkCallbackRegistered = false

    @Volatile
    private var hasConnectedOnce = false

    @Volatile
    private var connectedAtMs = 0L

    @Volatile
    private var consecutiveFailures = 0

    private var controlAttachJob: Job? = null
    private var watchdogJob: Job? = null
    private var autoRecoverJob: Job? = null

    private val bootstrapRegex = Regex("""BOOTSTRAP\s+PROGRESS=(\d+).*?(?:SUMMARY="([^"]*)")?""")

    private val rawEventListener = RawEventListener { keyword, data ->
        if (TorControlCommands.EVENT_STATUS_CLIENT == keyword && !data.isNullOrBlank()) {
            parseBootstrapLine(data)
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (_state.value is TorState.KillSwitchLocked) {
                scope.launch {
                    triggerReconnectNow("Ağ algılandı, Tor devresi yeniden kuruluyor...")
                }
            }
        }

        override fun onLost(network: Network) {
            if (!isDeviceNetworkAvailable()) {
                engageKillSwitch(
                    reason = "İnternet bağlantısı koptu. Trafik sızıntısını önlemek için tarayıcı kilitlendi.",
                    autoRecover = true
                )
            }
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                TorService.ACTION_STATUS -> {
                    when (intent.getStringExtra(TorService.EXTRA_STATUS)) {
                        TorService.STATUS_STARTING -> {
                            if (_state.value !is TorState.Connected) {
                                _state.value = TorState.Connecting(
                                    progress = 8,
                                    phaseIndex = 1,
                                    summary = "Tor giriş düğümüne bağlanılıyor..."
                                )
                            }
                        }
                        TorService.STATUS_ON -> {
                            val svc = torService
                            val httpPort = svc?.httpTunnelPort ?: 8118
                            val socksPort = svc?.socksPort ?: 9050
                            if (httpPort > 0 && isDeviceNetworkAvailable()) {
                                markConnected(httpPort, socksPort)
                            }
                        }
                        TorService.STATUS_STOPPING, TorService.STATUS_OFF -> {
                            if (hasConnectedOnce) {
                                engageKillSwitch(
                                    reason = "Tor servisi durduruldu veya devre dışı kaldı.",
                                    autoRecover = true
                                )
                            }
                        }
                    }
                }
                TorService.ACTION_ERROR -> {
                    val err = intent.getStringExtra(Intent.EXTRA_TEXT) ?: "Tor bağlantı hatası"
                    engageKillSwitch(
                        reason = "Tor hatası: $err",
                        autoRecover = true
                    )
                }
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? TorService.LocalBinder ?: return
            val svc = binder.service
            torService = svc
            attachControlListener(svc)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            torService = null
            isBound = false
            engageKillSwitch(
                reason = "Tor servis bağlantısı kesildi. Kill-Switch devreye alındı.",
                autoRecover = true
            )
        }
    }

    fun startTor() {
        registerNetworkCallbackIfNeeded()
        registerReceiversIfNeeded()

        if (!isDeviceNetworkAvailable()) {
            engageKillSwitch(
                reason = "Aktif internet bağlantısı yok. Bağlantı geldiğinde Tor otomatik başlatılacak.",
                autoRecover = true
            )
            return
        }

        val current = _state.value
        if (current is TorState.Connected) return

        consecutiveFailures = 0
        _state.value = TorState.Connecting(
            progress = 3,
            phaseIndex = 1,
            summary = "Tor çekirdeği başlatılıyor..."
        )

        if (!isBound) {
            val intent = Intent(appContext, TorService::class.java)
            isBound = appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } else {
            val svc = torService
            if (svc != null && svc.httpTunnelPort > 0) {
                scope.launch(Dispatchers.IO) {
                    val established = runCatching {
                        svc.getInfo("status/circuit-established")?.trim() == "1"
                    }.getOrDefault(false)
                    if (established) {
                        scope.launch(Dispatchers.Main.immediate) {
                            markConnected(svc.httpTunnelPort, svc.socksPort)
                        }
                    }
                }
            }
        }
        startWatchdog()
    }

    fun triggerReconnectNow(banner: String? = null) {
        if (!banner.isNullOrBlank()) {
            _controllerBanner.value = banner
        }
        autoRecoverJob?.cancel()
        val svc = torService
        val ctrl = svc?.torControlConnection
        if (isBound && svc != null && ctrl != null && isDeviceNetworkAvailable()) {
            scope.launch(Dispatchers.IO) {
                val ok = runCatching {
                    ctrl.signal("NEWNYM")
                    true
                }.getOrDefault(false)
                if (!ok) {
                    scope.launch(Dispatchers.Main.immediate) {
                        restartTorBinding()
                    }
                } else {
                    delay(1200)
                    val established = runCatching {
                        svc.getInfo("status/circuit-established")?.trim() == "1"
                    }.getOrDefault(false)
                    if (established && svc.httpTunnelPort > 0) {
                        scope.launch(Dispatchers.Main.immediate) {
                            markConnected(svc.httpTunnelPort, svc.socksPort)
                        }
                    } else {
                        scope.launch(Dispatchers.Main.immediate) {
                            restartTorBinding()
                        }
                    }
                }
            }
        } else {
            restartTorBinding()
        }
    }

    private fun restartTorBinding() {
        controlAttachJob?.cancel()
        if (isBound) {
            runCatching { appContext.unbindService(serviceConnection) }
            isBound = false
        }
        torService = null
        hasConnectedOnce = false
        startTor()
    }

    fun stopTor() {
        watchdogJob?.cancel()
        autoRecoverJob?.cancel()
        controlAttachJob?.cancel()
        runCatching {
            torService?.torControlConnection?.removeRawEventListener(rawEventListener)
        }
        if (isBound) {
            runCatching { appContext.unbindService(serviceConnection) }
            isBound = false
        }
        torService = null
        unregisterReceiversIfNeeded()
        unregisterNetworkCallbackIfNeeded()
    }

    fun requestNewIdentity() {
        scope.launch(Dispatchers.IO) {
            val ctrl = torService?.torControlConnection
            if (ctrl != null && _state.value is TorState.Connected) {
                runCatching {
                    ctrl.signal("NEWNYM")
                    _controllerBanner.value = "Yeni Tor devresi ve çıkış IP'si oluşturuldu"
                }.onFailure {
                    _controllerBanner.value = "Devre yenileme kısa süre beklemede"
                }
            } else {
                _controllerBanner.value = "Tor devresi henüz aktif değil"
            }
        }
    }

    fun clearBanner() {
        _controllerBanner.value = null
    }

    fun isDeviceNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun markConnected(httpPort: Int, socksPort: Int) {
        hasConnectedOnce = true
        consecutiveFailures = 0
        autoRecoverJob?.cancel()
        if (connectedAtMs == 0L) {
            connectedAtMs = System.currentTimeMillis()
        }
        val prevTelemetry = (_state.value as? TorState.Connected)?.telemetry ?: TorTelemetry()
        _state.value = TorState.Connected(
            httpTunnelPort = httpPort,
            socksPort = socksPort,
            telemetry = prevTelemetry.copy(healthCheckPassed = true, networkAvailable = true)
        )
        startWatchdog()
    }

    private fun engageKillSwitch(reason: String, autoRecover: Boolean) {
        connectedAtMs = 0L
        val alreadyLocked = _state.value is TorState.KillSwitchLocked
        _state.value = TorState.KillSwitchLocked(
            reason = reason,
            isAutoReconnecting = autoRecover
        )
        if (autoRecover && (!alreadyLocked || autoRecoverJob?.isActive != true)) {
            startAutoRecoveryPulse()
        }
    }

    private fun startAutoRecoveryPulse() {
        autoRecoverJob?.cancel()
        autoRecoverJob = scope.launch {
            while (isActive && _state.value is TorState.KillSwitchLocked) {
                delay(4500)
                if (isDeviceNetworkAvailable()) {
                    triggerReconnectNow()
                    break
                }
            }
        }
    }

    private fun startWatchdog() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(2500)
                val current = _state.value
                val netUp = isDeviceNetworkAvailable()

                if (!netUp) {
                    scope.launch(Dispatchers.Main.immediate) {
                        engageKillSwitch(
                            reason = "Cihaz ağ bağlantısı kesildi. Kill-Switch tüm trafiği kapattı.",
                            autoRecover = true
                        )
                    }
                    continue
                }

                if (current is TorState.Connected) {
                    val svc = torService
                    val ctrlOk = runCatching {
                        svc?.getInfo("status/circuit-established")?.trim() == "1"
                    }.getOrDefault(false)
                    val livenessOk = runCatching {
                        svc?.getInfo("network-liveness")?.trim()?.equals("up", ignoreCase = true) != false
                    }.getOrDefault(false)
                    val tunnelSocketOk = probeLocalPort(current.httpTunnelPort)

                    if (ctrlOk && livenessOk && tunnelSocketOk) {
                        consecutiveFailures = 0
                        val readBytes = runCatching { svc?.getInfo("traffic/read")?.trim()?.toLongOrNull() ?: 0L }.getOrDefault(0L)
                        val writtenBytes = runCatching { svc?.getInfo("traffic/written")?.trim()?.toLongOrNull() ?: 0L }.getOrDefault(0L)
                        val circuitsRaw = runCatching { svc?.getInfo("circuit-status") }.getOrNull().orEmpty()
                        val builtCircuits = circuitsRaw.lines().count { it.contains(" BUILT ") }
                        val uptimeSec = ((System.currentTimeMillis() - connectedAtMs).coerceAtLeast(0L)) / 1000L

                        val updated = TorTelemetry(
                            activeCircuits = builtCircuits.coerceAtLeast(1),
                            bytesRead = readBytes,
                            bytesWritten = writtenBytes,
                            connectedSeconds = uptimeSec,
                            healthCheckPassed = true,
                            networkAvailable = true
                        )
                        scope.launch(Dispatchers.Main.immediate) {
                            if (_state.value is TorState.Connected) {
                                _state.value = current.copy(telemetry = updated)
                            }
                        }
                    } else {
                        consecutiveFailures++
                        if (consecutiveFailures >= 2) {
                            scope.launch(Dispatchers.Main.immediate) {
                                engageKillSwitch(
                                    reason = "Tor devresi yanıt vermedi. Sızıntıyı önlemek için internet kapatıldı.",
                                    autoRecover = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun probeLocalPort(port: Int): Boolean {
        if (port <= 0) return false
        return runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", port), 800)
            }
            true
        }.getOrDefault(false)
    }

    private fun attachControlListener(svc: TorService) {
        controlAttachJob?.cancel()
        controlAttachJob = scope.launch(Dispatchers.IO) {
            var attempts = 0
            while (isActive && attempts < 80) {
                val ctrl = svc.torControlConnection
                if (ctrl != null) {
                    runCatching {
                        ctrl.addRawEventListener(rawEventListener)
                        val phase = svc.getInfo("status/bootstrap-phase")
                        if (!phase.isNullOrBlank()) {
                            parseBootstrapLine(phase)
                        }
                        if (svc.httpTunnelPort > 0 && phase?.contains("PROGRESS=100") == true) {
                            scope.launch(Dispatchers.Main.immediate) {
                                markConnected(svc.httpTunnelPort, svc.socksPort)
                            }
                        }
                    }
                    break
                }
                attempts++
                delay(150)
            }
        }
    }

    private fun parseBootstrapLine(line: String) {
        val match = bootstrapRegex.find(line) ?: return
        val progress = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return
        val rawSummary = match.groupValues.getOrNull(2).orEmpty()
        val phaseIdx = when {
            progress < 40 -> 1
            progress < 80 -> 2
            else -> 3
        }
        val trSummary = translateBootstrapSummary(progress, rawSummary)

        if (progress >= 100) {
            val svc = torService
            val httpPort = svc?.httpTunnelPort ?: 0
            val socksPort = svc?.socksPort ?: 0
            if (httpPort > 0 && isDeviceNetworkAvailable()) {
                scope.launch(Dispatchers.Main.immediate) {
                    markConnected(httpPort, socksPort)
                }
            } else {
                _state.value = TorState.Connecting(99, 3, "Tor tünel portları hazırlanıyor...")
            }
        } else if (_state.value !is TorState.Connected) {
            _state.value = TorState.Connecting(
                progress = progress.coerceIn(1, 99),
                phaseIndex = phaseIdx,
                summary = trSummary
            )
        }
    }

    private fun translateBootstrapSummary(progress: Int, raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("starting") -> "Tor çekirdeği başlatılıyor..."
            lower.contains("connecting to a relay") || lower.contains("conn") ->
                "1. Durak: Giriş düğümüne şifreli bağlantı kuruluyor..."
            lower.contains("handshake") -> "TLS el sıkışması ve kimlik doğrulama yapılıyor..."
            lower.contains("consensus") || lower.contains("descriptors") ->
                "2. Durak: Tor röle haritası doğrulanıyor..."
            lower.contains("circuit") -> "3. Durak: Uçtan uca çıkış devresi örülüyor..."
            progress >= 90 -> "Devre tamamlanıyor, neredeyse hazır..."
            raw.isNotBlank() -> raw
            else -> "Tor ağına bağlanılıyor (%$progress)"
        }
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (networkCallbackRegistered) return
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun unregisterNetworkCallbackIfNeeded() {
        if (!networkCallbackRegistered) return
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
    }

    private fun registerReceiversIfNeeded() {
        if (receiversRegistered) return
        val filter = IntentFilter().apply {
            addAction(TorService.ACTION_STATUS)
            addAction(TorService.ACTION_ERROR)
        }
        LocalBroadcastManager.getInstance(appContext).registerReceiver(statusReceiver, filter)
        ContextCompat.registerReceiver(
            appContext,
            statusReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiversRegistered = true
    }

    private fun unregisterReceiversIfNeeded() {
        if (!receiversRegistered) return
        runCatching {
            LocalBroadcastManager.getInstance(appContext).unregisterReceiver(statusReceiver)
        }
        runCatching {
            appContext.unregisterReceiver(statusReceiver)
        }
        receiversRegistered = false
    }
}
