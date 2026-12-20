package com.shibma.remote.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.shibma.remote.core.model.DiscoveredTv
import com.shibma.remote.core.model.TransportType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Discovers TVs on the local Wi-Fi using both:
 * 1) mDNS / NSD (_androidtvremote2._tcp. for Google/Android TV PIN pairing & _adb._tcp. for ADB)
 * 2) Fast parallel /24 subnet probe on ports 6466 (ATV v2) and 5555 (ADB)
 */
class TvDiscoveryManager(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    suspend fun discoverAll(timeoutMs: Long = 3500L): List<DiscoveredTv> = withContext(Dispatchers.IO) {
        val found = CopyOnWriteArrayList<DiscoveredTv>()
        val lock = runCatching {
            wifiManager?.createMulticastLock("shibma_remote_mdns")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        try {
            val mgr = nsdManager
            if (mgr != null) {
                listOf(
                    "_androidtvremote2._tcp." to TransportType.ATV_V2,
                    "_adb._tcp." to TransportType.WIFI_ADB
                ).forEach { (serviceType, transportType) ->
                    val listener = object : NsdManager.DiscoveryListener {
                        override fun onStartDiscoveryFailed(s: String?, code: Int) = Unit
                        override fun onStopDiscoveryFailed(s: String?, code: Int) = Unit
                        override fun onDiscoveryStarted(s: String?) = Unit
                        override fun onDiscoveryStopped(s: String?) = Unit
                        override fun onServiceLost(info: NsdServiceInfo?) = Unit

                        override fun onServiceFound(info: NsdServiceInfo) {
                            runCatching {
                                mgr.resolveService(info, object : NsdManager.ResolveListener {
                                    override fun onResolveFailed(si: NsdServiceInfo?, err: Int) = Unit
                                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                                        val ip = resolved.host?.hostAddress ?: return
                                        val port = resolved.port.takeIf { it > 0 }
                                            ?: if (transportType == TransportType.ATV_V2) 6466 else 5555
                                        val tv = DiscoveredTv(
                                            name = resolved.serviceName.ifBlank { ip },
                                            host = ip,
                                            port = port,
                                            type = transportType,
                                            detail = if (transportType == TransportType.ATV_V2) {
                                                "Android TV / Google TV"
                                            } else {
                                                "ADB Debugging"
                                            }
                                        )
                                        if (found.none { it.host == tv.host && it.type == tv.type }) {
                                            found += tv
                                        }
                                    }
                                })
                            }
                        }
                    }
                    listeners += listener
                    runCatching { mgr.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener) }
                }
            }

            // Also run parallel LAN subnet scan concurrently for boxes that suppress mDNS
            val subnetResults = scanSubnet()
            subnetResults.forEach { item ->
                if (found.none { it.host == item.host && it.type == item.type }) {
                    found += item
                }
            }
            val remaining = (timeoutMs - 1800L).coerceAtLeast(400L)
            delay(remaining)
        } finally {
            val mgr = nsdManager
            if (mgr != null) {
                listeners.forEach { l -> runCatching { mgr.stopServiceDiscovery(l) } }
            }
            runCatching { lock?.release() }
        }

        found.sortedWith(compareBy<DiscoveredTv>({ it.type.ordinal }, { it.name.lowercase() }))
    }

    private suspend fun scanSubnet(): List<DiscoveredTv> = coroutineScope {
        val prefix = findLocalSubnetPrefix() ?: return@coroutineScope emptyList()
        val semaphore = Semaphore(48)
        (1..254).map { octet ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val ip = "$prefix.$octet"
                    val hits = mutableListOf<DiscoveredTv>()
                    if (isPortOpen(ip, 6466, 260)) {
                        hits += DiscoveredTv(
                            name = "Android TV ($ip)",
                            host = ip,
                            port = 6466,
                            type = TransportType.ATV_V2,
                            detail = "PIN Pairing Ready"
                        )
                    }
                    if (isPortOpen(ip, 5555, 220)) {
                        hits += DiscoveredTv(
                            name = "Android Box / TV ($ip)",
                            host = ip,
                            port = 5555,
                            type = TransportType.WIFI_ADB,
                            detail = "ADB Port Open"
                        )
                    }
                    hits
                }
            }
        }.awaitAll().flatten()
    }

    private fun isPortOpen(host: String, port: Int, timeoutMs: Int): Boolean =
        runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(host, port), timeoutMs)
            }
            true
        }.getOrDefault(false)

    private fun findLocalSubnetPrefix(): String? = runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
        while (ifaces.hasMoreElements()) {
            val iface = ifaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val ip = addr.hostAddress ?: continue
                    val parts = ip.split(".")
                    if (parts.size == 4) {
                        return "${parts[0]}.${parts[1]}.${parts[2]}"
                    }
                }
            }
        }
        null
    }.getOrNull()
}
