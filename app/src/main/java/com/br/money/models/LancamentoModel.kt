package com.br.money.models

import com.google.gson.annotations.SerializedName
import java.time.LocalDate

class LancamentoModel {
    @SerializedName("id")
    var id: Int = 0

    @SerializedName("categoriaId")
    var categoria_id: Int = 0

    @SerializedName("contaId")
    var conta_id: Int = 0

    @SerializedName("cartaoId")
    var cartao_id: Int = 0

    @SerializedName("tipo")
    var tipo: String = ""

    @SerializedName("valor")
    var valor: Double = 0.0

    @SerializedName("descricao")
    var descricao: String = ""

    @SerializedName("data")
    var data: LocalDate = LocalDate.now()

    @SerializedName("observacao")
    var observacao: String = ""

    @SerializedName("fixo")
    var fixo: Boolean = false

    @SerializedName("parcelas")
    var parcelas: Int = 0

    @SerializedName("preLancamento")
    var pre_lancamento: Boolean = false

    @SerializedName("contaNome")
    var conta_nome: String = ""

    @SerializedName("categoriaNome")
    var categoria_nome: String = ""

    @SerializedName("categoriaCor")
    var categoria_cor: String = ""

    @SerializedName("cartaoNome")
    var cartao_nome: String = ""

    @SerializedName("contaDestinoId")
    var conta_destino_id: Int = 0

    @SerializedName("contaDestinoNome")
    var conta_destino_nome: String = ""
}