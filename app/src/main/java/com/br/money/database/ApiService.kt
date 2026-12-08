package com.br.money.database

import com.br.money.models.*
import retrofit2.Response
import retrofit2.http.*
import java.time.LocalDate

interface ApiService {
    //Auth
    @POST("usuario/Auth/Login")
    suspend fun login(@Body dto: LoginModel): Response<LoginModel>

    @GET("usuario/Auth/Verify")
    suspend fun validarToken(): Response<LoginModel>

    @GET("usuario/Auth/Logout")
    suspend fun logout(): Response<Void>

    //Usuário


    //Categoria
    @GET("categoria")
    suspend fun getCategorias(): Response<ArrayList<CategoriaModel>>

    @GET("categoria/{id}")
    suspend fun getCategoria(@Path("id") id: Int): Response<CategoriaModel>

    @GET("categoria/tipo/{tipo}")
    suspend fun getCategoriasTipo(@Path("tipo") tipo: String): Response<ArrayList<CategoriaModel>>

    @PUT("categoria/{id}")
    suspend fun updateCategoria(@Path("id") id: Int, @Body dto: CategoriaModel): Response<ResponseModel>

    //Conta
    @GET("conta")
    suspend fun getContas(): Response<ArrayList<ContaModel>>

    @GET("conta/{id}")
    suspend fun getConta(@Path("id") id: Int): Response<ContaModel>

    @PUT("conta/{id}")
    suspend fun updateConta(@Path("id") id: Int, @Body dto: ContaModel): Response<ResponseModel>


    //Cartao
    @GET("cartao")
    suspend fun getCartoes(): Response<ArrayList<CartaoModel>>

    @PUT("cartao/{id}")
    suspend fun updateCartao(@Path("id") id: Int, @Body dto: CartaoModel): Response<ResponseModel>

    @PUT("cartao/{id}/PagarFatura")
    suspend fun pagarFatura(@Path("id") id: Int, @Body dto: CartaoModel): Response<Void>

    //Limite


    //Lancamento
    @GET("lancamento/mes/{data}")
    suspend fun getLancamentos(@Path("data") data: LocalDate): Response<ArrayList<LancamentoModel>>

    @GET("lancamento/{id}")
    suspend fun getLancamento(@Path("id") id: Int): Response<LancamentoModel>

    @GET("lancamento/saldoAcumulado/{data}")
    suspend fun getSaldoAnual(@Path("data") data: LocalDate): Response<Double>

    @GET("lancamento/cartao/{cartaoId}/{data}")
    suspend fun getLancamentosNaFatura(@Path("cartaoId") cartaoId: Int, @Path("data") data: LocalDate): Response<ArrayList<LancamentoModel>>

    @GET("lancamento/relatorioMensal/mes/{data}")
    suspend fun getLancamentosGraficoMensal(@Path("data") data: LocalDate): Response<ArrayList<GraficoModel>>

    @POST("lancamento")
    suspend fun createLancamento(@Body dto: LancamentoModel): Response<Void>

    @PUT("lancamento/{id}")
    suspend fun updateLancamento(@Path("id") id: Int, @Body dto: LancamentoModel): Response<Void>

    @DELETE("lancamento/{id}")
    suspend fun deleteLancamento(@Path("id") id: Int): Response<Void>

    //Notificação
    @GET("notificacao")
    suspend fun getNotificacoes(): Response<ArrayList<String>>

    @DELETE("notificacao")
    suspend fun deleteNotificacoes(): Response<Void>

}