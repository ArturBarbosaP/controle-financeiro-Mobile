package com.br.money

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
import com.br.money.adapters.GerenciarContasAdapter
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.ActivityContaBinding
import com.br.money.models.ContaModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.absoluteValue

class ContaActivity : AppCompatActivity() {
    //binding pros campos
    private lateinit var binding: ActivityContaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityContaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //variáveis
        var recyclerViewY = 0
        val keyboard: InputMethodManager = getSystemService(InputMethodManager::class.java) //controle do teclado
        val formatoMoeda = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda
        var contaSaldo = 0.00
        var contaId = 0

        lifecycleScope.launch(Dispatchers.Main) {
            try {
                val contasDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getContas() } }
                val contas = contasDeferred.await()!!

                val contaAdapter = GerenciarContasAdapter(binding.root.context, contas)
                binding.rvMinhasContas.adapter = contaAdapter
                binding.rvMinhasContas.layoutManager = LinearLayoutManager(binding.root.context)
                binding.rvMinhasContas.itemAnimator = DefaultItemAnimator()

                contaAdapter.onItemClick = {
                    val point = IntArray(2)
                    binding.rvMinhasContas.getLocationOnScreen(point)
                    recyclerViewY = point[1]

                    contaId = it.id
                    contaSaldo = it.saldo

                    binding.etIdConta.setText(it.id.toString())
                    binding.etNome.setText(it.nome)
                    binding.etSaldo.setText(formatoMoeda.format(it.saldo))

                    ObjectAnimator.ofFloat(binding.rvMinhasContas, View.Y, display.height.toFloat() + 100f).apply {
                        duration = 400
                        start()
                    }

                    ObjectAnimator.ofFloat(binding.tvDescricaoConta, View.ALPHA, 1f, 0f).apply{
                        duration = 300
                        start()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }

        }

        binding.btnVoltar.setOnClickListener {
            limpar()
            ObjectAnimator.ofFloat(binding.rvMinhasContas, View.Y, recyclerViewY.toFloat()).apply {
                duration = 400
                start()
            }

            ObjectAnimator.ofFloat(binding.tvDescricaoConta, View.ALPHA, 0f, 1f).apply{
                duration = 300
                start()
            }
        }

        binding.btnAlterar.setOnClickListener {
            binding.btnAlterar.isEnabled = false
            try {
                val contaUpdate = ContaModel().apply {
                    id = contaId
                    saldo = contaSaldo
                    nome = binding.etNome.text.toString()
                }

                lifecycleScope.launch(Dispatchers.Main){
                    val resp = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.updateConta(contaId, contaUpdate) } } //alterando na api e aguardando a resposta
                    awaitAll(resp)

                    Snackbar.make(binding.root, "Conta alterada com sucesso!", Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(this@ContaActivity.getColor(R.color.verdeDestaque))
                        .setTextColor(this@ContaActivity.getColor(R.color.cinzaFundo))
                        .show()
                    delay(1500)
                    limpar()
                    finish()
                }
            }
            catch (ex: Exception){ //se der algum erro, exibir na tela
                exibirErro(binding.root, "Erro ao alterar conta: ${ex.message}", Snackbar.LENGTH_LONG)
                binding.btnAlterar.isEnabled = true
            }
        }

        binding.etSaldo.setOnFocusChangeListener { _, focused -> //quando entrar no etValor
            if (focused){ //tem o foco
                if (binding.etSaldo.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    binding.etSaldo.setText(binding.etSaldo.text.removeRange(0, 3)) //remover o R$ do et
                }
            }
            else{ //ta sem o foco
                if (binding.etSaldo.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    if (binding.etSaldo.text.contains(".") || binding.etSaldo.text.contains(",")){
                        val aux = binding.etSaldo.text.toString().replace(",","").replace(".","")
                        contaSaldo = aux.replaceRange(aux.length - 2, aux.length - 2, ".").toDouble().absoluteValue //passar o valor digitado para a variável
                    }
                    else
                        contaSaldo = binding.etSaldo.text.toString().toDouble().absoluteValue

                    binding.etSaldo.setText(formatoMoeda.format(contaSaldo)) //formatar o valor
                }
            }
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

    private fun limpar(){
        binding.etIdConta.text.clear()
        binding.etNome.text.clear()
        binding.etSaldo.text.clear()
    }

    private fun limparFoco(){
        binding.etIdConta.clearFocus()
        binding.etSaldo.clearFocus()
        binding.etNome.clearFocus()
    }

    private fun exibirErro(view: View, msg: String, duration: Int){ //exibindo erro na tela
        Snackbar.make(view, msg, duration)
            .setBackgroundTint(view.context.getColor(R.color.corErro))
            .setTextColor(Color.WHITE)
            .show()
    }
}