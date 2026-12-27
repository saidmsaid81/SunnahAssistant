package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

interface NetworkManager {

    /** Null while there is no connection. */
    val networkCapabilitiesFlow: Flow<NetworkCapabilities?>
}

class DefaultNetworkManager(private val applicationContext: Context) : NetworkManager {

    override val networkCapabilitiesFlow: Flow<NetworkCapabilities?> = callbackFlow {
        val connectivityManager =
            applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val networkCallback: ConnectivityManager.NetworkCallback

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    trySend(networkCapabilities)
                }

                override fun onLost(network: Network) {
                    trySend(null)
                }
            }
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } else {
            val request = NetworkRequest.Builder().build()
            networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork))
                }

                override fun onLost(network: Network) {
                    trySend(null)
                }
            }
            connectivityManager.registerNetworkCallback(request, networkCallback)
        }

        awaitClose {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }.distinctUntilChanged()
}
