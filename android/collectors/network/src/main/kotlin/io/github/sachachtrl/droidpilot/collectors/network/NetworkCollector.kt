package io.github.sachachtrl.droidpilot.collectors.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the state Android already knows. It never sends traffic. */
class NetworkCollector(context: Context) : Collector<NetworkInfo> {
    private val context = context.applicationContext

    override val requiredPermissions = setOf(Manifest.permission.ACCESS_NETWORK_STATE)

    override fun checkAvailability(): Reading.Unavailable? = requiredPermissions
        .firstOrNull { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        ?.let { Reading.Unavailable(UnavailableReason.RESTRICTED, it) }

    override suspend fun collect(): Reading<Snapshot<NetworkInfo>> = withContext(Dispatchers.IO) {
        checkAvailability() ?: readingOf { Snapshot(NetworkInfo(readActive()), System.currentTimeMillis()) }
    }

    private fun readActive(): ActiveNetwork? {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val network = manager.activeNetwork ?: return null
        val capabilities = manager.getNetworkCapabilities(network)
        val link = manager.getLinkProperties(network)
        return ActiveNetwork(
            transports = readingOf {
                capabilities?.let { c -> TRANSPORTS.filterKeys(c::hasTransport).values.toSet() }
                    ?.ifEmpty { null }
            },
            internetValidated = capability(capabilities, NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            captivePortal = capability(capabilities, NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL),
            metered = readingOf {
                capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)?.not()
            },
            signalStrengthDbm = readingOf {
                capabilities?.signalStrength
                    ?.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED }
            },
            interfaceName = readingOf { link?.interfaceName },
            addresses = list(link) { it.linkAddresses.map { address -> address.toString() } },
            gateways = list(link) {
                it.routes.filter { route -> route.isDefaultRoute && route.hasGateway() }
                    .mapNotNull { route -> route.gateway?.hostAddress }
                    .distinct()
            },
            dnsServers = list(link) { it.dnsServers.mapNotNull { server -> server.hostAddress } },
            privateDns = readingOf {
                link?.let { PrivateDns(it.isPrivateDnsActive, it.privateDnsServerName) }
            },
            mtu = readingOf { link?.mtu?.takeIf { it > 0 } },
        )
    }

    private fun capability(capabilities: NetworkCapabilities?, id: Int): Reading<Boolean> =
        readingOf { capabilities?.hasCapability(id) }

    private fun list(
        link: LinkProperties?,
        read: (LinkProperties) -> List<String>,
    ): Reading<List<String>> = readingOf { link?.let(read)?.ifEmpty { null } }

    private companion object {
        val TRANSPORTS = mapOf(
            NetworkCapabilities.TRANSPORT_WIFI to Transport.WIFI,
            NetworkCapabilities.TRANSPORT_CELLULAR to Transport.CELLULAR,
            NetworkCapabilities.TRANSPORT_ETHERNET to Transport.ETHERNET,
            NetworkCapabilities.TRANSPORT_BLUETOOTH to Transport.BLUETOOTH,
            NetworkCapabilities.TRANSPORT_VPN to Transport.VPN,
        )
    }
}
