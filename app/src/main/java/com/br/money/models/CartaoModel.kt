package com.br.money.models

import com.google.gson.annotations.SerializedName
import java.time.LocalDate

class CartaoModel {
    @SerializedName("id")
    var id: Int = 0

    @SerializedName("nome")
    var nome: String = ""

    @SerializedName("dataFechamento")
    var data_fechamento: LocalDate = LocalDate.now()

    @SerializedName("dataVencimento")
    var data_vencimento: LocalDate = LocalDate.now()

    @SerializedName("limite")
    var limite: Double = 00.00

    @SerializedName("limiteDisponivel")
    var limite_disponivel: Double = 00.00

    @SerializedName("valorParcelado")
    var valor_parcelado: Double = 00.00

    @SerializedName("contaId")
    var conta_id: Int = 0

    @SerializedName("fatura")
    var fatura_atual: Double = 00.00

    @SerializedName("contaNome")
    var nome_conta: String = ""
}