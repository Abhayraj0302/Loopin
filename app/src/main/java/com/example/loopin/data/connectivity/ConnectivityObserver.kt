package com.example.loopin.data.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject
import javax.inject.Singleton

/** A brief drop (switching from Wi-Fi to mobile data, for example) is not worth reporting. */
private const val OFFLINE_GRACE_MILLIS = 2_000L

/** Reports whether the device currently has a working internet connection. */
@Singleton
class ConnectivityObserver @Inject constructor(
    @ApplicationContext context: Context
) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isOnline: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.isUsable())
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }

        trySend(manager?.getNetworkCapabilities(manager.activeNetwork)?.isUsable() == true)
        // Without the system service there is nothing to observe; assume the best.
        if (manager == null) trySend(true) else manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager?.unregisterNetworkCallback(callback) }
    }
        .distinctUntilChanged()
        .mapLatest { online ->
            if (!online) delay(OFFLINE_GRACE_MILLIS)
            online
        }
        .distinctUntilChanged()

    private fun NetworkCapabilities.isUsable(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
