package com.example.iot

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper

object NetworkMonitor {

    interface ConnectivityListener {
        fun onConnectivityChanged(isConnected: Boolean)
    }

    private val listeners = mutableSetOf<ConnectivityListener>()
    private var isCurrentlyConnected = false
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        isInitialized = true

        val appContext = context.applicationContext
        val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        isCurrentlyConnected = checkInitialConnection(connectivityManager)

        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build()

        try {
            connectivityManager.registerNetworkCallback(networkRequest, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    super.onAvailable(network)
                    updateConnectionState(appContext, true)
                }

                override fun onLost(network: Network) {
                    super.onLost(network)
                    updateConnectionState(appContext, false)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    super.onCapabilitiesChanged(network, networkCapabilities)
                    val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                            networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    updateConnectionState(appContext, hasInternet)
                }
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkInitialConnection(cm: ConnectivityManager): Boolean {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun updateConnectionState(context: Context, isConnected: Boolean) {
        if (isCurrentlyConnected != isConnected) {
            isCurrentlyConnected = isConnected
            Handler(Looper.getMainLooper()).post {
                for (listener in listeners) {
                    listener.onConnectivityChanged(isConnected)
                }
                if (isConnected) {
                    SyncWorker.enqueueSync(context)
                }
            }
        }
    }

    fun isConnected(): Boolean = isCurrentlyConnected

    fun registerListener(listener: ConnectivityListener) {
        listeners.add(listener)
        listener.onConnectivityChanged(isCurrentlyConnected)
    }

    fun unregisterListener(listener: ConnectivityListener) {
        listeners.remove(listener)
    }
}
