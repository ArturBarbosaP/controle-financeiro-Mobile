package com.br.money.utils

import com.br.money.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed class StatusConexao {
    object Conectado : StatusConexao()
    object SemConexao : StatusConexao()
}

object ResolvedorURL {
    private const val HOST = BuildConfig.API_HOST
    private const val PORTA = 5246
    private const val TIMEOUT_SEGUNDOS = 5L

    private var urlBase: String = "http://$HOST:$PORTA"

    var urlApi: String = "$urlBase/api/"
    var urlCheck: String = "$urlBase/health"

    var status: StatusConexao = StatusConexao.SemConexao
        private set

    private val clientTest = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SEGUNDOS, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SEGUNDOS, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    suspend fun resolver() = withContext(Dispatchers.IO) {
        status = if (testarConexao()) StatusConexao.Conectado else StatusConexao.SemConexao
    }

    private fun testarConexao(): Boolean {
        return try {
            val request = Request.Builder().url(urlCheck).build()
            clientTest.newCall(request).execute().use { true }
        } catch (_: Exception) {
            false
        }
    }
}