package com.resepharian.app.core.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pemantau status koneksi internet perangkat secara reaktif.
 */
interface ConnectivityObserver {
    val isOnline: Flow<Boolean>
}

/**
 * Menentukan apakah koneksi dianggap online berdasarkan kapabilitas jaringan aktif atau jaringan valid yang terlacak.
 */
internal fun computeOnlineState(
    activeHasInternet: Boolean,
    activeIsValidated: Boolean,
    trackedValidNetworkCount: Int
): Boolean = (activeHasInternet && activeIsValidated) || trackedValidNetworkCount > 0

/**
 * Implementasi [ConnectivityObserver] berbasis [ConnectivityManager] dan [callbackFlow].
 */
@Singleton
class AndroidConnectivityObserver @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ConnectivityObserver {

    override val isOnline: Flow<Boolean> = callbackFlow {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager == null) {
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }

        val validNetworks = LinkedHashSet<Network>()

        fun currentActiveState(): Pair<Boolean, Boolean> {
            val active = connectivityManager.activeNetwork ?: return false to false
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return false to false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) to
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        fun emitState() {
            val (hasInternet, isValidated) = currentActiveState()
            trySend(
                computeOnlineState(
                    activeHasInternet = hasInternet,
                    activeIsValidated = isValidated,
                    trackedValidNetworkCount = validNetworks.size
                )
            )
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = connectivityManager.getNetworkCapabilities(network)
                if (caps != null &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    validNetworks.add(network)
                }
                emitState()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val isValid =
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (isValid) {
                    validNetworks.add(network)
                } else {
                    validNetworks.remove(network)
                }
                emitState()
            }

            override fun onLost(network: Network) {
                validNetworks.remove(network)
                emitState()
            }

            override fun onUnavailable() {
                validNetworks.clear()
                trySend(false)
            }
        }

        emitState()
        val registered = try {
            connectivityManager.registerDefaultNetworkCallback(callback)
            true
        } catch (_: SecurityException) {
            trySend(false)
            false
        }

        awaitClose {
            if (registered) {
                connectivityManager.unregisterNetworkCallback(callback)
            }
        }
    }.distinctUntilChanged()
}

/**
 * Modul Hilt untuk menyediakan [ConnectivityObserver].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ConnectivityModule {

    @Binds
    @Singleton
    abstract fun bindConnectivityObserver(
        impl: AndroidConnectivityObserver
    ): ConnectivityObserver
}
