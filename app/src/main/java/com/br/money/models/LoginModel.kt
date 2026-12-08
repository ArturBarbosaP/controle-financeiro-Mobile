package com.br.money.models

import com.google.gson.annotations.SerializedName

class LoginModel {

    @SerializedName("usuarioId")
    var usuario_id: Int = 0

    @SerializedName("nome")
    var nome: String = ""

    @SerializedName("token")
    var token: String = ""

    @SerializedName("nomeUsuario")
    var usuario: String = ""

    @SerializedName("senha")
    var senha: String = ""
}