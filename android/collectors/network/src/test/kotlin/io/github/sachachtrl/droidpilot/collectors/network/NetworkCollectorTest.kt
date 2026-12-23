package io.github.sachachtrl.droidpilot.collectors.network

import android.Manifest
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import java.net.InetAddress
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class NetworkCollectorTest {
    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    @Before
    fun grant() = shadowOf(context).grantPermissions(Manifest.permission.ACCESS_NETWORK_STATE)

    @Test
    fun `reads the active network`() = runTest {
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        shadowOf(capabilities).addTransportType(NetworkCapabilities.TRANSPORT_VPN)
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
        shadowOf(manager).setLinkProperties(
            manager.activeNetwork,
            LinkProperties().apply {
                interfaceName = "wlan0"
                setDnsServers(listOf(InetAddress.getByName("192.0.2.1")))
            },
        )

        val active = collect().active!!

        assertEquals(Reading.Available(setOf(Transport.WIFI, Transport.VPN)), active.transports)
        assertEquals(Reading.Available(true), active.internetValidated)
        assertEquals(Reading.Available("wlan0"), active.interfaceName)
        assertEquals(Reading.Available(listOf("192.0.2.1")), active.dnsServers)
        assertEquals(Reading.Available(PrivateDns(false, null)), active.privateDns)
        assertEquals(Reading.Unavailable(UnavailableReason.NOT_REPORTED), active.gateways)
        assertEquals(Reading.Unavailable(UnavailableReason.NOT_REPORTED), active.mtu)
    }

    @Test
    fun `no active network is not an error`() = runTest {
        shadowOf(manager).setDefaultNetworkActive(false)
        shadowOf(manager).setActiveNetworkInfo(null)
        assertNull(collect().active)
    }

    @Test
    fun `missing permission is reported`() = runTest {
        shadowOf(context).denyPermissions(Manifest.permission.ACCESS_NETWORK_STATE)
        assertEquals(
            Reading.Unavailable(
                UnavailableReason.RESTRICTED,
                Manifest.permission.ACCESS_NETWORK_STATE,
            ),
            NetworkCollector(context).collect(),
        )
    }

    private suspend fun collect() =
        (NetworkCollector(context).collect() as Reading.Available).value.data
}
