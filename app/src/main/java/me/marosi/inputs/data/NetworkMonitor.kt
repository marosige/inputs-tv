package me.marosi.inputs.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the TV can reach the internet right now (a network that Android has checked works). */
class NetworkMonitor(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val _isOnline = MutableStateFlow(checkNow())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        runCatching {
            connectivity.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    _isOnline.value = capabilities.isUsable()
                }

                override fun onLost(network: Network) {
                    _isOnline.value = false
                }

                // Data Saver or a firewall can block this app even while the network itself works.
                override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                    _isOnline.value = !blocked && checkNow()
                }
            })
        }
    }

    private fun checkNow(): Boolean = runCatching {
        val network = connectivity.activeNetwork ?: return@runCatching false
        val blocked = connectivity.getNetworkInfo(network)?.let { @Suppress("DEPRECATION") it.detailedState == android.net.NetworkInfo.DetailedState.BLOCKED } == true
        !blocked && connectivity.getNetworkCapabilities(network)?.isUsable() == true
    }.getOrDefault(false)

    private fun NetworkCapabilities.isUsable(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
