package com.br.money.workers

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

class AgendamentoNotificacaoWorker(appContext: Context, workerParameters: WorkerParameters) :
    Worker(appContext, workerParameters) {
    override fun doWork(): Result {

        val oneTimeWorkRequest = OneTimeWorkRequestBuilder<NotificacaoPreLancamentoWorker>()
            .addTag("oneTimeWork")
            .setBackoffCriteria(BackoffPolicy.LINEAR, 5, TimeUnit.MINUTES) //se não tiver wifi, vai tentar novamente após 5 minutos
            .build()

        val workManager = WorkManager.getInstance(applicationContext)

        workManager.enqueueUniqueWork(
            "preLancamentos",
            ExistingWorkPolicy.KEEP,
            oneTimeWorkRequest
        )

        agendarProximaExecucao()

        return Result.success()
    }

    private fun agendarProximaExecucao(){
        val horario = Calendar.getInstance().apply { //horario que o worker vai rodar
            timeInMillis = System.currentTimeMillis()
            add(Calendar.DAY_OF_MONTH, 1) //amanha
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(false)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<AgendamentoNotificacaoWorker>() //criando o worker pra rodar todo dia
            .setInitialDelay(horario.timeInMillis - System.currentTimeMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag("periodicWork") //tag para pegar o status do worker
            .build()

        val workManager = WorkManager.getInstance(applicationContext)
        workManager.enqueueUniqueWork(
            "agendamentoPreLancamentos",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )//iniciando o worker
    }
}