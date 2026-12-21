package com.example.data.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.data.model.DiscoveredPc
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

class PcDiscoveryManager(context: Context) {
    private val nsdManager: NsdManager? =
        context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _discovered = MutableStateFlow<List<DiscoveredPc>>(emptyList())
    val discovered: StateFlow<List<DiscoveredPc>> = _discovered.asStateFlow()

    private val _discoveryError = MutableStateFlow<String?>(null)
    val discoveryError: StateFlow<String?> = _discoveryError.asStateFlow()

    private var activeListener: NsdManager.DiscoveryListener? = null
    private val resolveExecutor = Executors.newSingleThreadExecutor()

    fun startDiscovery() {
        val manager = nsdManager ?: run {
            _discoveryError.value = "El descubrimiento local no está disponible en este dispositivo."
            return
        }
        stopDiscovery()
        _discovered.value = emptyList()
        _discoveryError.value = null

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                _isScanning.value = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (serviceInfo.serviceType.contains("_deckpc._tcp")) {
                    resolveService(manager, serviceInfo)
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _discovered.update { list -> list.filterNot { it.name == serviceInfo.serviceName } }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _isScanning.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
                _discoveryError.value = "No se pudo iniciar la búsqueda en Wi-Fi (código $errorCode)."
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }
        }

        activeListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _isScanning.value = false
            activeListener = null
            _discoveryError.value = "Verifica tu conexión Wi-Fi e inténtalo de nuevo."
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveService(manager: NsdManager, info: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                manager.registerServiceInfoCallback(
                    info,
                    resolveExecutor,
                    object : NsdManager.ServiceInfoCallback {
                        override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                        override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                            val host = serviceInfo.hostAddresses.firstOrNull()?.hostAddress ?: return
                            addDiscovered(
                                DiscoveredPc(
                                    name = serviceInfo.serviceName.ifBlank { "DeckPC" },
                                    host = host,
                                    port = serviceInfo.port.takeIf { it in 1..65535 } ?: 8765
                                )
                            )
                            runCatching { manager.unregisterServiceInfoCallback(this) }
                        }
                        override fun onServiceLost() = Unit
                        override fun onServiceInfoCallbackUnregistered() = Unit
                    }
                )
            }
        } else {
            runCatching {
                manager.resolveService(
                    info,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val host = serviceInfo.host?.hostAddress ?: return
                            addDiscovered(
                                DiscoveredPc(
                                    name = serviceInfo.serviceName.ifBlank { "DeckPC" },
                                    host = host,
                                    port = serviceInfo.port.takeIf { it in 1..65535 } ?: 8765
                                )
                            )
                        }
                    }
                )
            }
        }
    }

    private fun addDiscovered(pc: DiscoveredPc) {
        _discovered.update { current ->
            val filtered = current.filterNot { it.host == pc.host && it.port == pc.port }
            filtered + pc
        }
    }

    fun stopDiscovery() {
        val listener = activeListener ?: return
        activeListener = null
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
        _isScanning.value = false
    }

    fun release() {
        stopDiscovery()
        resolveExecutor.shutdown()
    }

    companion object {
        const val SERVICE_TYPE = "_deckpc._tcp."
    }
}
