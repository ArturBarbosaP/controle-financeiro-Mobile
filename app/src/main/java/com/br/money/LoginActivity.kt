package com.br.money

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.br.money.database.ConexaoAPI
import com.br.money.database.TokenStorage
import com.br.money.utils.ResolvedorURL
import com.br.money.utils.StatusConexao
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import com.br.money.Money.Companion.usuario_nome
import com.br.money.models.LoginModel
import kotlinx.coroutines.Dispatchers

class LoginActivity : AppCompatActivity() {
    private lateinit var ivMostrarSenha: ImageView
    private lateinit var etUsuario: EditText
    private lateinit var etSenha: EditText
    private lateinit var switchLogado: SwitchCompat
    private lateinit var btnEntrar: Button
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    private data class Permissao(
        val nome: String,
        val descricao: String,
        val apiMinima: Int
    )
    private val permissoesNecessarias = listOf( //adicionar novas permissões aqui
        Permissao(
            nome = "android.permission.ACCESS_LOCAL_NETWORK",
            descricao = "Acesso à rede local, necessário para conexão com a API na rede local.",
            apiMinima = 37
        )
    )

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { resultados ->

            if (resultados.values.all { it }) {
                entrar(biometricPrompt, promptInfo, true)
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Permissões obrigatórias")
                    .setMessage(
                        "Você precisa conceder todas as permissões necessárias para utilizar o aplicativo."
                    )
                    .setCancelable(false)
                    .setPositiveButton("Tentar novamente") { _, _ ->
                        verificarPermissoes()
                    }
                    .setNegativeButton("Sair") { _, _ ->
                        finish()
                    }
                    .show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installSplashScreen()
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        ivMostrarSenha = findViewById(R.id.ivMostrarSenha)
        etUsuario = findViewById(R.id.etUsuario)
        etSenha = findViewById(R.id.etSenha)
        switchLogado = findViewById(R.id.switchLogado)
        btnEntrar = findViewById(R.id.btnEntrar)

        var mostrarSenha = false

        val executor = ContextCompat.getMainExecutor(this)

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Money")
            .setSubtitle("Insira a digital ou a senha do dispositivo para entrar no app")
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()

        biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback(){
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Toast.makeText(applicationContext, "Erro na autenticação: $errString", Toast.LENGTH_SHORT).show()
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Toast.makeText(applicationContext, "Falha na autenticação!", Toast.LENGTH_SHORT).show()
            }

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                startActivity(Intent(applicationContext, MainActivity::class.java))
                finish()
            }
        })

        verificarPermissoes()

        ivMostrarSenha.setOnClickListener {//escondendo e mostrando a senha
            mostrarSenha = !mostrarSenha
            ivMostrarSenha.setImageResource(if (mostrarSenha) R.drawable.icon_olho else R.drawable.icon_olho_fechado)
            etSenha.transformationMethod = if (mostrarSenha) HideReturnsTransformationMethod.getInstance() else PasswordTransformationMethod.getInstance()
            etSenha.setSelection(etSenha.text.length)
        }

        btnEntrar.setOnClickListener {
            entrar(biometricPrompt, promptInfo, false)
        }
    }

    private fun verificarPermissoes() {

        val permissoesPendentes = permissoesNecessarias
            .filter { Build.VERSION.SDK_INT >= it.apiMinima }
            .filter {
                ContextCompat.checkSelfPermission(
                    this,
                    it.nome
                ) != PackageManager.PERMISSION_GRANTED
            }

        if (permissoesPendentes.isEmpty()) {
            entrar(biometricPrompt, promptInfo, true)
            return
        }

        val descricoes = permissoesPendentes.joinToString("\n\n") {
            "• ${it.descricao}"
        }

        AlertDialog.Builder(this)
            .setTitle("Permissões necessárias")
            .setMessage(
                "Para utilizar o aplicativo, precisamos das seguintes permissões:\n\n" +
                        "$descricoes\n\n" +
                        "Essas permissões são essenciais para o funcionamento do aplicativo."
            )
            .setCancelable(false)
            .setPositiveButton("Continuar") { _, _ ->
                permissionLauncher.launch(
                    permissoesPendentes.map { it.nome }.toTypedArray()
                )
            }
            .setNegativeButton("Sair") { _, _ ->
                finish()
            }
            .show()
    }

    private fun entrar(biometricPrompt: BiometricPrompt, promptInfo: BiometricPrompt.PromptInfo, vemLoad: Boolean) {
        manipularControles(false)

        val login = LoginModel().apply {
            this.usuario = etUsuario.text.toString()
            this.senha = etSenha.text.toString()
        }

        lifecycleScope.launch(Dispatchers.Main) {
           try {
               ResolvedorURL.resolver()

               if (ResolvedorURL.status == StatusConexao.SemConexao) { //exibindo erro se não tiver conexão com a api
                   exibirErro(findViewById(R.id.main), "Sem conexão com a API!", Snackbar.LENGTH_LONG)
                   return@launch
               }

               val token = TokenStorage.obter(applicationContext)

               if (token.isNullOrBlank()) { //sem token, fazer login
                   if (vemLoad) return@launch //retornando pra não dar erro de login e senha não preenchidos
                   try {
                       val ret = ConexaoAPI.executar(applicationContext) { api -> api.login(login) }!!
                       usuario_nome = ret.nome
                       ConexaoAPI.token = ret.token

                       if (switchLogado.isChecked)
                           TokenStorage.salvar(applicationContext, ret.token)
                       else
                           TokenStorage.limpar(applicationContext)

                       biometricPrompt.authenticate(promptInfo)
                   } catch (e: Exception){
                       exibirErro(findViewById(R.id.main), e.message ?: "Erro ao logar", Snackbar.LENGTH_LONG)
                   }
               }
               else {
                   try {
                       ConexaoAPI.token = token
                       val usuario = ConexaoAPI.executar(applicationContext) { api -> api.validarToken() }!! //validando token
                       usuario_nome = usuario.nome
                       biometricPrompt.authenticate(promptInfo)
                   } catch (e: Exception) {
                       if (e.message == "Sessão inválida ou expirada!"){
                           TokenStorage.limpar(applicationContext)
                           ConexaoAPI.token = ""
                           exibirErro(findViewById(R.id.main), "Faça login novamente!", Snackbar.LENGTH_SHORT)
                       }
                       else{
                           Toast.makeText(applicationContext, e.message, Toast.LENGTH_LONG).show()
                       }
                   }
               }
           } catch (e: Exception) {
               Toast.makeText(applicationContext, e.message, Toast.LENGTH_LONG).show()
           } finally {
               manipularControles(true)
           }
        }
    }

    private fun exibirErro(view: View, msg: String, duration: Int){ //exibindo erro na tela
        Snackbar.make(view, msg, duration)
            .setBackgroundTint(view.context.getColor(R.color.corErro))
            .setTextColor(Color.WHITE)
            .show()
    }

    private fun manipularControles(enabled: Boolean){
        ivMostrarSenha.isEnabled = enabled
        etUsuario.isEnabled = enabled
        etSenha.isEnabled = enabled
        switchLogado.isEnabled = enabled
        btnEntrar.isEnabled = enabled
    }
}