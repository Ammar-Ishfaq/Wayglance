package com.ammarishfaq.wayglance.data.remote.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.ammarishfaq.wayglance.core.common.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class FoundDevice(val name: String, val host: String, val port: Int)

/**
 * Finds Wayglance boards on the local network. The firmware announces `_wayglance._tcp` over
 * mDNS, so the user doesn't have to read the IP off the panel and type it in.
 */
@Singleton
class DeviceDiscovery @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val nsd: NsdManager
        get() = context.getSystemService(Context.NSD_SERVICE) as NsdManager

    /** Browses for [scanMs], then resolves what was seen. Empty if nothing answered. */
    suspend fun scan(scanMs: Long = 4000): List<FoundDevice> {
        val seen = Collections.synchronizedList(mutableListOf<NsdServiceInfo>())
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                seen.add(info)
            }
            override fun onServiceLost(info: NsdServiceInfo) = Unit
            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        val started = runCatching {
            nsd.discoverServices(Constants.DEVICE_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.isSuccess
        if (!started) return emptyList()
        try {
            delay(scanMs)
        } finally {
            runCatching { nsd.stopServiceDiscovery(listener) }
        }
        // Resolve one at a time: older Android versions reject concurrent resolves.
        return seen.toList()
            .distinctBy { it.serviceName }
            .mapNotNull { withTimeoutOrNull(RESOLVE_TIMEOUT_MS) { resolve(it) } }
    }

    @Suppress("DEPRECATION") // resolveService is the only option below API 34.
    private suspend fun resolve(info: NsdServiceInfo): FoundDevice? =
        suspendCancellableCoroutine { cont ->
            val listener = object : NsdManager.ResolveListener {
                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    val host = resolved.host?.hostAddress
                    if (cont.isActive) {
                        cont.resume(host?.let { FoundDevice(resolved.serviceName, it, resolved.port) })
                    }
                }

                override fun onResolveFailed(failed: NsdServiceInfo, errorCode: Int) {
                    if (cont.isActive) cont.resume(null)
                }
            }
            runCatching { nsd.resolveService(info, listener) }
                .onFailure { if (cont.isActive) cont.resume(null) }
        }

    private companion object {
        const val RESOLVE_TIMEOUT_MS = 3000L
    }
}
