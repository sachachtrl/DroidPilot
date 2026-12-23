package io.github.sachachtrl.droidpilot.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.network.NetworkInfo
import io.github.sachachtrl.droidpilot.collectors.network.PrivateDns
import io.github.sachachtrl.droidpilot.collectors.network.Transport

@Composable
fun NetworkScreen(state: CollectorState<NetworkInfo>, onRefresh: () -> Unit) {
    ScreenColumn(R.string.nav_network) {
        CollectedContent(state, onRefresh) { info ->
            val active = info.active
            if (active == null) {
                Text(stringResource(R.string.no_network))
                return@CollectedContent
            }
            Section(R.string.section_connection) {
                ReadingRow(R.string.connection_type, active.transports) { transportNames(it) }
                ReadingRow(R.string.internet_validated, active.internetValidated) { yesNo(it) }
                ReadingRow(R.string.captive_portal, active.captivePortal) { yesNo(it) }
                ReadingRow(R.string.metered, active.metered) { yesNo(it) }
                ReadingRow(R.string.signal, active.signalStrengthDbm) {
                    stringResource(R.string.dbm, it)
                }
            }
            Section(R.string.section_addresses) {
                ReadingRow(R.string.interface_name, active.interfaceName)
                ReadingRow(R.string.ip_addresses, active.addresses) { it.joinToString("\n") }
                ReadingRow(R.string.gateways, active.gateways) { it.joinToString("\n") }
                ReadingRow(R.string.mtu, active.mtu)
            }
            Section(R.string.section_dns) {
                ReadingRow(R.string.dns_servers, active.dnsServers) { it.joinToString("\n") }
                ReadingRow(R.string.private_dns, active.privateDns) { privateDnsText(it) }
            }
        }
    }
}

@Composable
fun transportNames(transports: Set<Transport>): String = transports.map {
    stringResource(
        when (it) {
            Transport.WIFI -> R.string.transport_wifi
            Transport.CELLULAR -> R.string.transport_cellular
            Transport.ETHERNET -> R.string.transport_ethernet
            Transport.BLUETOOTH -> R.string.transport_bluetooth
            Transport.VPN -> R.string.transport_vpn
        },
    )
}.joinToString(" + ")

@Composable
private fun privateDnsText(dns: PrivateDns): String {
    val server = dns.serverName
    return when {
        server != null && dns.active -> stringResource(R.string.private_dns_named, server)
        server != null -> stringResource(R.string.private_dns_named_inactive, server)
        dns.active -> stringResource(R.string.private_dns_auto)
        else -> stringResource(R.string.private_dns_off)
    }
}
