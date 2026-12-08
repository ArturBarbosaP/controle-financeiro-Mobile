package com.br.money

import android.app.Application
import java.time.LocalDate

class Money : Application() {
    companion object{
        var lancamentoPosition = 0
        var lancamentoData: LocalDate = LocalDate.now()
        var usuario_nome: String = ""
    }
}