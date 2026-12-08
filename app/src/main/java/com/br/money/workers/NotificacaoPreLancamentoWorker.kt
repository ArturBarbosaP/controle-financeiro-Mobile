package com.br.money.workers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.br.money.R
import com.br.money.database.ConexaoAPI
import com.br.money.database.TokenStorage
import com.br.money.utils.ResolvedorURL
import com.br.money.utils.StatusConexao

class NotificacaoPreLancamentoWorker(
    private val appContext: Context,
    private val params: WorkerParameters
): CoroutineWorker(appContext, params) {

    private lateinit var notificacao: NotificationCompat.Builder

    override suspend fun doWork(): Result {

        notificacao = NotificationCompat.Builder(appContext, "notify") //criando a notificacao
            .setSmallIcon(R.drawable.icon_dinheiro_notification)
            .setShowWhen(true)
            .setContentTitle("Pré Lançamentos")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)

        try {
            val text: String

            ResolvedorURL.resolver(appContext)

            if (ConexaoAPI.token.isEmpty()){
                val tokenSalvo = TokenStorage.obter(appContext)
                if (tokenSalvo.isNullOrEmpty()){
                    notificacao.setContentText("Faça login novamente para obter as notificações!")
                    exibirNotificacao(1)
                    return Result.retry()
                }
                ConexaoAPI.token = tokenSalvo
            }

            if (ResolvedorURL.status != StatusConexao.SemConexao){ //verificando a conexão com a API
                val notificacoes = ConexaoAPI.executar(appContext) { api -> api.getNotificacoes() }!! //pegando as notificações

                if (notificacoes.isNotEmpty()) { //se não for vazio, pego a primeira linha e mando pra primeira linha da notificação
                    text = notificacoes.first().replace("\n", "")

                    notificacao.setStyle( //estilo da notificação pra caber mais texto
                        NotificationCompat.BigTextStyle()
                            .bigText(notificacoes.joinToString(""))
                    )
                }
                else { //sem notificações
                    text = "Não há pré lançamentos para hoje"
                }

                notificacao.setContentText(text)
                exibirNotificacao(1)
                try {
                    ConexaoAPI.executar(appContext) { api -> api.deleteNotificacoes() } //deletando as notificações exibidas
                } catch(_: Exception){}
                return Result.success()
            }
            else{
                notificacao.setContentText("Sem conexão com a API!")
                exibirNotificacao(1)
                return Result.retry()
            }
        }
        catch (ex: Exception){
            notificacao.setContentText("Erro: ${ex.message}, ${ex.localizedMessage}")
            exibirNotificacao(2)
            return Result.failure()
        }
    }

    private fun exibirNotificacao(id: Int){
        with(NotificationManagerCompat.from(appContext)){ //exibindo ela
            if (ActivityCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            )
            {
                return@with
            }
            notify(id,notificacao.build())
        }
    }
}