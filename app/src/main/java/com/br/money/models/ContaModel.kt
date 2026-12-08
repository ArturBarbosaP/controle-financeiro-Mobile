package com.br.money.models

import com.google.gson.annotations.SerializedName

class ContaModel {
    @SerializedName("id")
    var id: Int = 0

    @SerializedName("nome")
    var nome: String = ""

    @SerializedName("saldo")
    var saldo: Double = 0.00
}