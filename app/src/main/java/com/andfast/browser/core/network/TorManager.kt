package com.andfast.browser.core.network

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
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

sealed interface TorState {
    data object Disconnected : TorState
    data class Bootstrapping(val progress: Int, val summary: String) : TorState
    data class Connected(val httpTunnelPort: Int, val socksPort: Int) : TorState
    data class Error(val message: String) : TorState
}

class TorManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<TorState>(TorState.Disconnected)
    val state: StateFlow<TorState> = _state.asStateFlow()

    private val _circuitRefreshMessage = MutableStateFlow<String?>(null)
    val circuitRefreshMessage: StateFlow<String?> = _circuitRefreshMessage.asStateFlow()

    private var torService: TorService? = null
    private var isBound = false
    private var receiversRegistered = false
    private var controlAttachJob: Job? = null

    private val bootstrapRegex = Regex("""BOOTSTRAP\s+PROGRESS=(\d+).*?(?:SUMMARY="([^"]*)")?""")

    private val rawEventListener = RawEventListener { keyword, data ->
        if (TorControlCommands.EVENT_STATUS_CLIENT == keyword && !data.isNullOrBlank()) {
            parseBootstrapLine(data)
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                TorService.ACTION_STATUS -> {
                    val status = intent.getStringExtra(TorService.EXTRA_STATUS)
                    when (status) {
                        TorService.STATUS_STARTING -> {
                            if (_state.value !is TorState.Bootstrapping) {
                                _state.value = TorState.Bootstrapping(5, "Tor motoru başlatılıyor...")
                            }
                        }
                        TorService.STATUS_ON -> {
                            val svc = torService
                            val httpPort = svc?.httpTunnelPort ?: 8118
                            val socksPort = svc?.socksPort ?: 9050
                            if (httpPort > 0) {
                                _state.value = TorState.Connected(httpPort, socksPort)
                            }
                        }
                        TorService.STATUS_STOPPING, TorService.STATUS_OFF -> {
                            _state.value = TorState.Disconnected
                        }
                    }
                }
                TorService.ACTION_ERROR -> {
                    val err = intent.getStringExtra(Intent.EXTRA_TEXT) ?: "Tor bağlantı hatası"
                    _state.value = TorState.Error(err)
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
            _state.value = TorState.Disconnected
        }
    }

    fun startTor() {
        if (_state.value is TorState.Connected || _state.value is TorState.Bootstrapping) {
            return
        }
        registerReceiversIfNeeded()
        _state.value = TorState.Bootstrapping(2, "Tor çekirdeği hazırlanıyor...")
        if (!isBound) {
            val intent = Intent(appContext, TorService::class.java)
            isBound = appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    fun stopTor() {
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
        _state.value = TorState.Disconnected
    }

    fun requestNewIdentity() {
        scope.launch(Dispatchers.IO) {
            val ctrl = torService?.torControlConnection
            if (ctrl != null) {
                runCatching {
                    ctrl.signal("NEWNYM")
                    _circuitRefreshMessage.value = "Yeni Tor devresi ve çıkış IP'si oluşturuldu"
                }.onFailure {
                    _circuitRefreshMessage.value = "Devre yenileme beklemede (hız limiti)"
                }
            } else {
                _circuitRefreshMessage.value = "Tor bağlantısı henüz hazır değil"
            }
        }
    }

    fun clearRefreshMessage() {
        _circuitRefreshMessage.value = null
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
                            _state.value = TorState.Connected(svc.httpTunnelPort, svc.socksPort)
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
        val trSummary = translateBootstrapSummary(progress, rawSummary)
        if (progress >= 100) {
            val svc = torService
            val httpPort = svc?.httpTunnelPort ?: 0
            val socksPort = svc?.socksPort ?: 0
            if (httpPort > 0) {
                _state.value = TorState.Connected(httpPort, socksPort)
            } else {
                _state.value = TorState.Bootstrapping(99, "Tor tünel portları açılıyor...")
            }
        } else if (_state.value !is TorState.Connected) {
            _state.value = TorState.Bootstrapping(progress.coerceIn(1, 99), trSummary)
        }
    }

    private fun translateBootstrapSummary(progress: Int, raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("starting") -> "Tor başlatılıyor..."
            lower.contains("connecting to a relay") || lower.contains("conn") ->
                "İlk Tor giriş düğümüne bağlanılıyor..."
            lower.contains("handshake") -> "TLS şifreli el sıkışma yapılıyor..."
            lower.contains("consensus") || lower.contains("descriptors") ->
                "Tor ağ dizini ve röleler doğrulanıyor..."
            lower.contains("circuit") -> "3 katmanlı şifreli devre kuruluyor..."
            progress >= 90 -> "Devre tamamlanıyor..."
            raw.isNotBlank() -> raw
            else -> "Tor tüneli kuruluyor (%$progress)"
        }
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
