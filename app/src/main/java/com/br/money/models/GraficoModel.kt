package com.br.money.models

import com.google.gson.annotations.SerializedName

class GraficoModel {
    @SerializedName("categoriaNome")
    var categoria_nome: String = ""

    @SerializedName("categoriaCor")
    var categoria_cor: String = ""

    @SerializedName("valorTotal")
    var valor_total: Double = 0.00
}