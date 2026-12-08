package com.br.money.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed class StatusConexao {
    object Debug : StatusConexao()
    object RedeLocal : StatusConexao()
    object Tailscale : StatusConexao()
    object SemConexao : StatusConexao()
}

object ResolvedorURL {
    private const val SSID_DEBUG = "AndroidWifi"
    private const val IP_DEBUG = "10.0.2.2"

    private const val SSID_CASA = "ARTURSOFIA"
    private const val IP_LOCAL = "192.168.3.100"
    private const val IP_TAILSCALE = "clodomiro"

    private const val PORTA = 5246

    var urlBase: String = "http://$IP_LOCAL:$PORTA/api/"
        private  set

    var status: StatusConexao = StatusConexao.SemConexao
        private set

    suspend fun resolver(context: Context) = withContext(Dispatchers.IO) {
        status = verificarConexao(context)
        urlBase = when (status){
            is StatusConexao.Debug -> "http://$IP_DEBUG:$PORTA/api/"
            is StatusConexao.RedeLocal -> "http://$IP_LOCAL:$PORTA/api/"
            is StatusConexao.Tailscale -> "http://$IP_TAILSCALE:$PORTA/api/"
            is StatusConexao.SemConexao -> ""
        }
    }

    private suspend fun verificarConexao(context: Context): StatusConexao = suspendCancellableCoroutine { cont ->
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val activeNetwork = connectivityManager.activeNetwork
        val activeCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)

        //se for VPN já retorna conexão com o Tailscale
        if (activeCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true){
            cont.resume(StatusConexao.Tailscale)
            return@suspendCancellableCoroutine
        }

        //sem VPN verifica o SSID
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .build()

        val callback = @RequiresApi(Build.VERSION_CODES.S)
        object : ConnectivityManager.NetworkCallback(
            FLAG_INCLUDE_LOCATION_INFO
        ) {
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                connectivityManager.unregisterNetworkCallback(this)
                super.onCapabilitiesChanged(network, networkCapabilities)
                val wifiInfo = networkCapabilities.transportInfo as WifiInfo?
                val ssid = wifiInfo?.ssid?.removeSurrounding("\"") ?: ""

                val status = when (ssid) {
                    SSID_DEBUG -> StatusConexao.Debug
                    SSID_CASA -> StatusConexao.RedeLocal
                    else -> StatusConexao.SemConexao
                }

                cont.resume(status)
            }

            override fun onUnavailable() {
                connectivityManager.unregisterNetworkCallback(this)
                cont.resume(StatusConexao.SemConexao)
                super.onUnavailable()
            }
        }

        connectivityManager.registerNetworkCallback(request, callback)
    }
}