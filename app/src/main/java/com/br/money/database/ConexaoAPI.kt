package com.br.money.database

import android.content.Context
import com.br.money.utils.LocalDateDeserializer
import com.br.money.utils.ResolvedorURL
import com.br.money.utils.StatusConexao
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object ConexaoAPI {

    var token = ""

    private fun buildRetrofit(): ApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()

                chain.proceed(request)
            }
            .build()

        val gson = GsonBuilder()
            .registerTypeAdapter(LocalDate::class.java, LocalDateDeserializer())
            .create()

        return Retrofit.Builder()
            .baseUrl(ResolvedorURL.urlBase)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    suspend fun <T> executar(context: Context, chamada: suspend (ApiService) -> Response<T>): T? {
        if (ResolvedorURL.status is StatusConexao.SemConexao)
            throw Exception("Sem conexão com a API!")

        val response = chamada(buildRetrofit())

        if (!response.isSuccessful) {
            val content = response.errorBody()?.string() ?: response.raw().message
            throw Exception(obterMensagemDeErro(content))
        }

        return response.body()
    }

    private fun obterMensagemDeErro(content: String): String{
        val trimmed = content.trim()

        if (!trimmed.startsWith("{") && !trimmed.startsWith("["))
            return trimmed.trim('"')

        return try {
            val json = org.json.JSONObject(content)

            if (json.has("erro") && !json.isNull("erro")){
                return json.getString("erro")
            }

            if (json.has("errors")){
                val erros = json.getJSONObject("errors")
                val mensagens = mutableListOf<String>()
                erros.keys().forEach { campo ->
                    val array = erros.getJSONArray(campo)
                    for (i in 0 until array.length())
                        mensagens.add(array.getString(i))
                }
                return mensagens.joinToString("\n")
            }

            if (json.getInt("status") == 401 && json.getString("title") == "Unauthorized"){
                return "Token expirado! Faça login novamente!"
            }

            "Erro inesperado da API"
        }
        catch (e: Exception){
            e.message ?: "Erro inesperado da API"
        }
    }
}