package io.github.sachachtrl.droidpilot.collectors.network

import io.github.sachachtrl.droidpilot.core.Reading

/** [active] is null when Android exposes no active network to this app. */
data class NetworkInfo(val active: ActiveNetwork?)

data class ActiveNetwork(
    val transports: Reading<Set<Transport>>,
    /** Whether Android itself confirmed that this network reaches the internet. */
    val internetValidated: Reading<Boolean>,
    val captivePortal: Reading<Boolean>,
    val metered: Reading<Boolean>,
    val signalStrengthDbm: Reading<Int>,
    val interfaceName: Reading<String>,
    val addresses: Reading<List<String>>,
    val gateways: Reading<List<String>>,
    val dnsServers: Reading<List<String>>,
    val privateDns: Reading<PrivateDns>,
    val mtu: Reading<Int>,
)

enum class Transport { WIFI, CELLULAR, ETHERNET, BLUETOOTH, VPN }

/** [serverName] is set only when the user chose a specific private DNS provider. */
data class PrivateDns(val active: Boolean, val serverName: String?)
