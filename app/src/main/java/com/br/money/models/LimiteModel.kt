package com.br.money.models

import java.time.LocalDate

class LimiteModel {
    var id: Int = 0
    var valor_limite: Double = 0.00
    var data: LocalDate = LocalDate.now()
    var categoria_id: Int = 0
    var insert: Boolean = false
    var update: Boolean = false
    var delete: Boolean = false
}