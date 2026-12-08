package com.br.money

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.icu.text.DecimalFormat
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.adapters.GerenciarCartoesAdapter
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.ActivityCartaoBinding
import com.br.money.models.CartaoModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.Int
import kotlin.math.absoluteValue

class CartaoActivity : AppCompatActivity() {
    //binding pros campos
    private lateinit var binding: ActivityCartaoBinding
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCartaoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //variáveis
        var recyclerViewY = 0
        val keyboard: InputMethodManager = getSystemService(InputMethodManager::class.java) //controle do teclado
        val formatoMoeda = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda
        var dataSelecionada = 3 //0 -> fechamento 1 -> vencimento
        var dataFechamento: LocalDate = LocalDate.now()
        var dataVencimento: LocalDate = LocalDate.now()
        val calendar = Calendar.getInstance()
        var cartaoLimite = 0.00
        var cartaoLimiteDisp = 0.00
        var cartaoValorParcelado = 0.00
        var idCartao = 0
        var idConta = 0

        binding.vwFundo.visibility = View.GONE
        binding.cvCalendario.visibility = View.GONE

        lifecycleScope.launch(Dispatchers.Main) {
            try {
                val cartoesDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCartoes() } }
                val cartoes = cartoesDeferred.await()!!

                val cartaoAdapter = GerenciarCartoesAdapter(binding.root.context, cartoes)
                binding.rvMeusCartoes.adapter = cartaoAdapter
                binding.rvMeusCartoes.layoutManager = LinearLayoutManager(binding.root.context)
                binding.rvMeusCartoes.itemAnimator = DefaultItemAnimator()

                cartaoAdapter.onItemClick = {
                    val point = IntArray(2)
                    binding.rvMeusCartoes.getLocationOnScreen(point)
                    recyclerViewY = point[1]

                    idCartao = it.id
                    idConta = it.conta_id
                    dataFechamento = it.data_fechamento
                    dataVencimento = it.data_vencimento
                    cartaoLimite = it.limite
                    cartaoLimiteDisp = it.limite_disponivel
                    cartaoValorParcelado = it.valor_parcelado
                    binding.etIdCartao.setText(it.id.toString())
                    binding.etContaCartao.setText(it.nome_conta)
                    binding.etNome.setText(it.nome)
                    binding.etLimite.setText(formatoMoeda.format(it.limite))
                    binding.etLimiteDisp.setText(formatoMoeda.format(it.limite_disponivel))
                    binding.etValorParcelado.setText(formatoMoeda.format(it.valor_parcelado))
                    binding.etFechamento.setText(it.data_fechamento.format(formatoData))
                    binding.etVencimento.setText(it.data_vencimento.format(formatoData))

                    ObjectAnimator.ofFloat(binding.rvMeusCartoes, View.Y, display.height.toFloat() + 100f).apply {
                        duration = 400
                        start()
                    }

                    ObjectAnimator.ofFloat(binding.tvDescricaoCartao, View.ALPHA, 1f, 0f).apply{
                        duration = 300
                        start()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }

        binding.ivFechamento.setOnClickListener {
            dataSelecionada = 0
            calendar.set(dataFechamento.year, dataFechamento.monthValue - 1, dataFechamento.dayOfMonth)
            binding.cvCalendario.date = calendar.timeInMillis
            mostrarFundo()
        }

        binding.ivVencimento.setOnClickListener {
            dataSelecionada = 1
            calendar.set(dataVencimento.year, dataVencimento.monthValue - 1, dataVencimento.dayOfMonth)
            binding.cvCalendario.date = calendar.timeInMillis
            mostrarFundo()
        }

        binding.cvCalendario.setOnDateChangeListener { _, year, month, dayOfMonth ->
            when (dataSelecionada){
                0 -> {//fechamento
                    dataFechamento = LocalDate.parse("$dayOfMonth/${month+1}/$year", DateTimeFormatter.ofPattern("d/M/yyyy"))
                    binding.etFechamento.setText(dataFechamento.format(formatoData))
                }
                1 -> { //vencimento
                    dataVencimento = LocalDate.parse("$dayOfMonth/${month+1}/$year", DateTimeFormatter.ofPattern("d/M/yyyy"))
                    binding.etVencimento.setText(dataVencimento.format(formatoData))
                }
            }

            sumirFundo()
        }

        binding.btnVoltar.setOnClickListener {
            limpar()
            ObjectAnimator.ofFloat(binding.rvMeusCartoes, View.Y, recyclerViewY.toFloat()).apply {
                duration = 400
                start()
            }

            ObjectAnimator.ofFloat(binding.tvDescricaoCartao, View.ALPHA, 0f, 1f).apply{
                duration = 300
                start()
            }
        }

        binding.btnAlterar.setOnClickListener {
            binding.btnAlterar.isEnabled = false
            try {
                val cartaoUpdate = CartaoModel().apply {
                    id = idCartao
                    nome = binding.etNome.text.toString()
                    data_fechamento = LocalDate.parse(binding.etFechamento.text, formatoData)
                    data_vencimento = LocalDate.parse(binding.etVencimento.text, formatoData)
                    limite = cartaoLimite
                    limite_disponivel = cartaoLimiteDisp
                    valor_parcelado = cartaoValorParcelado
                    conta_id = idConta
                }

                lifecycleScope.launch(Dispatchers.Main) {
                    val resp = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.updateCartao(idCartao, cartaoUpdate) } } //alterando na api e aguardando a resposta
                    awaitAll(resp)

                    Snackbar.make(binding.root, "Cartão alterado com sucesso!", Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(this@CartaoActivity.getColor(R.color.verdeDestaque))
                        .setTextColor(this@CartaoActivity.getColor(R.color.cinzaFundo))
                        .show()
                    delay(1500)
                    limpar()
                    finish()
                }
            }
            catch (ex: Exception){ //se der algum erro, exibir na tela
                exibirErro(binding.root, "Erro ao alterar cartão: ${ex.message}", Snackbar.LENGTH_LONG)
                binding.btnAlterar.isEnabled = true
            }
        }

        binding.etLimite.setOnFocusChangeListener { _, focused -> //quando entrar no etValor
            if (focused){ //tem o foco
                if (binding.etLimite.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    binding.etLimite.setText(binding.etLimite.text.removeRange(0, 3)) //remover o R$ do et
                }
            }
            else{ //ta sem o foco
                if (binding.etLimite.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    if (binding.etLimite.text.contains(".") || binding.etLimite.text.contains(",")){
                        val aux = binding.etLimite.text.toString().replace(",","").replace(".","")
                        cartaoLimite = aux.replaceRange(aux.length - 2, aux.length - 2, ".").toDouble().absoluteValue //passar o valor digitado para a variável
                    }
                    else
                        cartaoLimite = binding.etLimite.text.toString().toDouble().absoluteValue

                    binding.etLimite.setText(formatoMoeda.format(cartaoLimite)) //formatar o valor
                }
            }
        }

        binding.etLimiteDisp.setOnFocusChangeListener { _, focused -> //quando entrar no etValor
            if (focused){ //tem o foco
                if (binding.etLimiteDisp.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    binding.etLimiteDisp.setText(binding.etLimiteDisp.text.removeRange(0, 3)) //remover o R$ do et
                }
            }
            else{ //ta sem o foco
                if (binding.etLimiteDisp.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    if (binding.etLimiteDisp.text.contains(".") || binding.etLimiteDisp.text.contains(",")){
                        val aux = binding.etLimiteDisp.text.toString().replace(",","").replace(".","")
                        cartaoLimiteDisp = aux.replaceRange(aux.length - 2, aux.length - 2, ".").toDouble().absoluteValue //passar o valor digitado para a variável
                    }
                    else
                        cartaoLimiteDisp = binding.etLimiteDisp.text.toString().toDouble().absoluteValue

                    binding.etLimiteDisp.setText(formatoMoeda.format(cartaoLimiteDisp)) //formatar o valor
                }
            }
        }

        binding.etValorParcelado.setOnFocusChangeListener { _, focused -> //quando entrar no etValor
            if (focused){ //tem o foco
                if (binding.etValorParcelado.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    binding.etValorParcelado.setText(binding.etValorParcelado.text.removeRange(0, 3)) //remover o R$ do et
                }
            }
            else{ //ta sem o foco
                if (binding.etValorParcelado.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    if (binding.etValorParcelado.text.contains(".") || binding.etValorParcelado.text.contains(",")){
                        val aux = binding.etValorParcelado.text.toString().replace(",","").replace(".","")
                        cartaoValorParcelado = aux.replaceRange(aux.length - 2, aux.length - 2, ".").toDouble().absoluteValue //passar o valor digitado para a variável
                    }
                    else
                        cartaoValorParcelado = binding.etValorParcelado.text.toString().toDouble().absoluteValue

                    binding.etValorParcelado.setText(formatoMoeda.format(cartaoValorParcelado)) //formatar o valor
                }
            }
        }

        binding.vwFundo.setOnClickListener {
            sumirFundo()
        }

        binding.main.setOnClickListener {
            limparFoco()
            keyboard.hideSoftInputFromWindow(binding.root.windowToken, 0)
        }

        binding.root.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(
            DISPATCH_MODE_STOP){
            override fun onProgress(
                p0: WindowInsets,
                p1: MutableList<WindowInsetsAnimation>
            ): WindowInsets {return p0}

            override fun onEnd(animation: WindowInsetsAnimation) {
                super.onEnd(animation)
                val keyboardShowing = window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime())
                if (!keyboardShowing)
                    limparFoco()
            }
        })
    }

    private fun sumirFundo(){
        for (v in listOf(binding.vwFundo, binding.cvCalendario)){
            v.animate()
                .alpha(0f)
                .setDuration(100L)
                .setListener(object : AnimatorListenerAdapter(){
                    override fun onAnimationEnd(animation: Animator) {
                        v.visibility = View.GONE
                    }
                })
        }
    }

    private fun mostrarFundo(){
        for (v in listOf(binding.vwFundo, binding.cvCalendario)){
            v.apply {
                alpha = 0f
                visibility = View.VISIBLE
                animate()
                    .alpha(1f)
                    .setDuration(100L)
                    .setListener(null)
            }
        }
    }

    private fun limpar(){
        binding.etIdCartao.text.clear()
        binding.etContaCartao.text.clear()
        binding.etNome.text.clear()
        binding.etLimite.text.clear()
        binding.etLimiteDisp.text.clear()
        binding.etValorParcelado.text.clear()
        binding.etFechamento.setText(LocalDate.now().format(formatoData))
        binding.etVencimento.setText(LocalDate.now().format(formatoData))
    }

    private fun limparFoco(){
        binding.etIdCartao.clearFocus()
        binding.etContaCartao.clearFocus()
        binding.etNome.clearFocus()
        binding.etLimite.clearFocus()
        binding.etLimiteDisp.clearFocus()
        binding.etValorParcelado.clearFocus()
        binding.etFechamento.clearFocus()
        binding.etVencimento.clearFocus()
    }

    private fun exibirErro(view: View, msg: String, duration: Int){ //exibindo erro na tela
        Snackbar.make(view, msg, duration)
            .setBackgroundTint(view.context.getColor(R.color.corErro))
            .setTextColor(Color.WHITE)
            .show()
    }
}