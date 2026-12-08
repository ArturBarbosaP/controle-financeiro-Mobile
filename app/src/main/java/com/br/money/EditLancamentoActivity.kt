package com.br.money

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.res.ColorStateList
import android.graphics.Color
import android.icu.text.DecimalFormat
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.adapters.CategoriaAdapter
import com.br.money.adapters.LancamentoAdapter
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.ActivityEditLancamentoBinding
import com.br.money.models.CartaoModel
import com.br.money.models.ContaModel
import com.br.money.models.LancamentoModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.absoluteValue

class EditLancamentoActivity : AppCompatActivity() {
    //binding pros campos
    private lateinit var binding: ActivityEditLancamentoBinding

    //variáveis
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private lateinit var lancamentosFatura: List<LancamentoModel>
    private lateinit var cartaoFatura: CartaoModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityEditLancamentoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //pegando o lancamento selecionado
        val id = intent.getIntExtra("id", 0)

        if (id == 0)
            throw Exception("Erro ao selecionar lançamento! Id 0 ao chegar na tela de editar lançamento")

        //variáveis
        val keyboard: InputMethodManager = getSystemService(InputMethodManager::class.java) //controle do teclado
        val formatoMoeda = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        var valor = 0.00
        var idCategoria = 0
        var idConta = 0
        var idContaDestino = 0
        var idCartao = 0
        var data: LocalDate = LocalDate.now()
        var lancamentoFatura = false

        var lancamentoSelecionado = LancamentoModel()
        var contas = ArrayList<ContaModel>()
        var cartoes = ArrayList<CartaoModel>()
        var categoriaFatura = 0

        //sumindo com os campos de escolha da data e escolha de categoria
        binding.vwFundo.visibility = View.GONE
        binding.cvCalendario.visibility = View.GONE
        binding.rvCategorias.visibility = View.GONE
        binding.spCartao.visibility = View.GONE
        binding.vwSpinnerCartao.visibility = View.GONE
        binding.etParcelas.isEnabled = false

        lifecycleScope.launch(Dispatchers.Main) {
            try {
                val lancamentoDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getLancamento(id) } }
                val categoriaFaturaDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCategoriasTipo("Despesa") } }
                val contasDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getContas() } }
                val cartoesDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCartoes() } }

                lancamentoSelecionado = lancamentoDeferred.await()!!
                contas = contasDeferred.await()!!
                cartoes = cartoesDeferred.await()!!
                categoriaFatura = categoriaFaturaDeferred.await()!!.first { c -> c.nome == "Pagamento de fatura" }.id //pegando o id da categoria de fatura

                if (lancamentoSelecionado.categoria_id == categoriaFatura){
                    cartaoFatura = cartoes.first { c -> c.nome == lancamentoSelecionado.descricao }
                    val idCartaoFatura = cartaoFatura.id
                    val lancamentosFaturaDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getLancamentosNaFatura(idCartaoFatura, lancamentoSelecionado.data) } }
                    lancamentosFatura = lancamentosFaturaDeferred.await()!!
                }

                valor = lancamentoSelecionado.valor.absoluteValue
                idCategoria = lancamentoSelecionado.categoria_id
                idConta = lancamentoSelecionado.conta_id
                idContaDestino = lancamentoSelecionado.conta_destino_id
                idCartao = lancamentoSelecionado.cartao_id
                data = lancamentoSelecionado.data
                lancamentoFatura = lancamentoSelecionado.categoria_id == categoriaFatura

                //inicializando o spinner da conta
                val adapterSpinnerConta = ArrayAdapter(binding.root.context, R.layout.spinner_item_money, contas.map { c -> c.nome})
                adapterSpinnerConta.setDropDownViewResource(R.layout.spnner_item_dropdown_money)
                binding.spConta.adapter = adapterSpinnerConta
                binding.spConta.setSelection(adapterSpinnerConta.getPosition(lancamentoSelecionado.conta_nome))

                //inserindo os dados do lancamento selecionado nos campos
                when(lancamentoSelecionado.tipo){
                    "Despesa" -> binding.rbDespesa.isChecked = true
                    "Receita" -> binding.rbReceita.isChecked = true
                    "Transf." -> {
                        binding.rbTransf.isChecked = true
                        binding.spConta.isEnabled = false
                        binding.rbTransf.isEnabled = false
                        binding.rbDespesa.isEnabled = false
                        binding.rbReceita.isEnabled = false
                        binding.etParcelas.isEnabled = false
                        binding.switchFixo.isEnabled = false
                        binding.btnCategoria.isEnabled = false
                    }
                }

                binding.etValor.setText(formatoMoeda.format(valor))
                binding.etDescricao.setText(lancamentoSelecionado.descricao)
                binding.btnCategoria.text = lancamentoSelecionado.categoria_nome
                binding.btnCategoria.setTextColor(binding.root.context.getColor(R.color.white))
                binding.btnCategoria.backgroundTintList = ColorStateList.valueOf(lancamentoSelecionado.categoria_cor.toColorInt())

                binding.etData.setText(data.format(formatoData))
                val calendar = Calendar.getInstance()
                calendar.set(data.year, data.monthValue - 1, data.dayOfMonth)
                binding.cvCalendario.date = calendar.timeInMillis
                val rgx = Regex("^\\d+\\/\\d+ ")
                binding.etParcelas.setText(if (rgx.containsMatchIn(lancamentoSelecionado.descricao)) lancamentoSelecionado.descricao[0].toString() else "" )
                binding.switchFixo.isChecked = lancamentoSelecionado.fixo
                binding.etObservacoes.setText(lancamentoSelecionado.observacao)
                binding.tvId.text = lancamentoSelecionado.id.toString()

                if (lancamentoFatura){ //lancamento de fatura, desabilitando os campos
                    binding.rbTransf.isEnabled = false
                    binding.rbReceita.isEnabled = false
                    binding.rbDespesa.isEnabled = false
                    binding.etValor.isEnabled = false
                    binding.etDescricao.isEnabled = false
                    binding.spConta.isEnabled = false
                    binding.spCartao.visibility = View.GONE
                    binding.spCartao.isEnabled = false
                    binding.ivData.isEnabled = false
                    binding.etParcelas.isEnabled = false
                    binding.switchFixo.isEnabled = false
                    binding.btnDeletar.text = "Pagar"
                }

            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }

        binding.radioGroup.setOnCheckedChangeListener { radioGroup, _ -> //quando mudar o tipo resetar a categoria
            binding.btnCategoria.text = "Categoria"
            binding.btnCategoria.setTextColor(radioGroup.context.getColor(R.color.cinzaSecundarios))
            binding.btnCategoria.backgroundTintList = ColorStateList.valueOf(radioGroup.context.getColor(R.color.verdeBtns))
        }

        binding.btnCategoria.setOnClickListener { view ->
            sumirTeclado(keyboard)
            if (!lancamentoFatura){
                if (binding.rbDespesa.isChecked || binding.rbReceita.isChecked || binding.rbTransf.isChecked){ //verificando se tem um tipo selecionado
                    lifecycleScope.launch(Dispatchers.Main) {
                        try {
                            //inicializando o adapter, filtrando as categorias pelo tipo
                            val tipo = if (binding.rbDespesa.isChecked) "Despesa" else if (binding.rbReceita.isChecked) "Receita" else "Transf."

                            val categoriasDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCategoriasTipo(tipo) } }
                            val categorias = categoriasDeferred.await()!!

                            val catAdapter = CategoriaAdapter(view.context, categorias.filter { c -> c.nome != "Pagamento de fatura"})
                            binding.rvCategorias.adapter = catAdapter //colocando o adapter no recycler view
                            binding.rvCategorias.layoutManager = LinearLayoutManager(view.context)
                            binding.rvCategorias.itemAnimator = DefaultItemAnimator()
                            //exibindo o fundo e o recycler view
                            mostrarFundo(binding.rvCategorias)

                            //pegando a acao de itemClick
                            catAdapter.onItemClick = {
                                idCategoria = it.id //adicionando na variável id o id da categoria clicada, mudando o button da categoria e sumindo com o fundo e o recycler view
                                binding.btnCategoria.text = it.nome
                                binding.btnCategoria.setTextColor(view.context.getColor(R.color.white))
                                binding.btnCategoria.backgroundTintList = ColorStateList.valueOf(it.cor.toColorInt())
                                sumirFundo()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                else{ //se não tiver selecionando nenhum tipo, exibir esse aviso
                    Snackbar.make(view, "Selecione o tipo do lançamento!", Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(Color.WHITE)
                        .setTextColor(view.context.getColor(R.color.cinzaFundo))
                        .show()
                }
            }
            else{
                val lancamentoAdapter = LancamentoAdapter(view.context, lancamentosFatura, true)
                binding.rvCategorias.adapter = lancamentoAdapter //colocando o adapter no recycler view
                binding.rvCategorias.layoutManager = LinearLayoutManager(view.context)
                binding.rvCategorias.itemAnimator = DefaultItemAnimator()
                //exibindo o fundo e o recycler view
                mostrarFundo(binding.rvCategorias)
            }
        }

        binding.spConta.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{ //quando mudar o item na conta
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (binding.rbDespesa.isChecked || (binding.rbReceita.isChecked && binding.btnCategoria.text == "Estorno")) { //mostrando os cartoes so quando o lancamento for despesa
                    //filtrando a lista de cartao pela conta selecionada. Buscando o id da conta direto do db para pegar o dado mais atualizado
                    idConta = contas.first { co -> co.nome == binding.spConta.getItemAtPosition(position) }.id
                    val listaCartao = cartoes.filter { ca -> ca.conta_id == idConta }
                    if (cartoes.isNotEmpty() && listaCartao.isNotEmpty()){//se tiver cartao na conta selecionada, mostrar o spinner do cartao
                        val cartaoVazio = CartaoModel() //adicionando a opção de nenhum cartão no spinner
                        cartaoVazio.nome = "Nenhum"
                        cartaoVazio.id = 0
                        val cartaoModificado = listaCartao.plus(cartaoVazio).sortedBy { c -> c.id } //ordenando para o nenhum ser a primeira opção
                        val cartaoSpinnerAdapter = ArrayAdapter(this@EditLancamentoActivity, R.layout.spinner_item_money, cartaoModificado.map { m -> m.nome }) //adapter do cartao
                        cartaoSpinnerAdapter.setDropDownViewResource(R.layout.spnner_item_dropdown_money)
                        binding.spCartao.adapter = cartaoSpinnerAdapter
                        if (idCartao != 0){ //se for 0, sem cartao no lancamento
                            val cartaoSelecionado = cartoes.first { c -> c.id == idCartao }
                            binding.spCartao.setSelection(cartaoSpinnerAdapter.getPosition(cartaoSelecionado.nome), true) //selecionando o cartao do lancamento
                        }

                        //mostrando o spinner
                        binding.spCartao.visibility = View.VISIBLE
                        binding.vwSpinnerCartao.visibility = View.VISIBLE
                    }
                    else{ //escondendo o spinner
                        binding.spCartao.visibility = View.GONE
                        binding.vwSpinnerCartao.visibility = View.GONE
                    }
                }
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        binding.spCartao.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (!binding.rbTransf.isChecked){
                    idCartao = if (position != 0){ //posição 0 sempre vai ser o nenhum do cartao
                        cartoes.first { c -> c.nome == binding.spCartao.getItemAtPosition(position) }.id //pegando o id do cartao selecionado direto do db
                    } else
                        0
                }
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        //quando clicar no ícone de calendário, aparecer o campo do calendário
        binding.ivData.setOnClickListener {
            mostrarFundo(binding.cvCalendario)
        }

        //quando clicar em uma data no calendário, adicionar essa data na variável e sumir com os campos
        binding.cvCalendario.setOnDateChangeListener { _, year, month, dayOfMonth ->
            data = LocalDate.parse("$dayOfMonth/${month+1}/$year", DateTimeFormatter.ofPattern("d/M/yyyy"))
            binding.etData.setText(data.format(formatoData))
            sumirFundo()
        }

        binding.vwFundo.setOnClickListener {
            sumirFundo()
        }

        binding.btnAlterar.setOnClickListener {
            binding.btnAlterar.isEnabled = false //desabilitando o botão para não clicar duas vezes
            try {

                val lancamentoUpdate = LancamentoModel().apply {
                    this.id = id
                    this.tipo = if (binding.rbReceita.isChecked) "Receita" else if (binding.rbDespesa.isChecked) "Despesa" else if (binding.rbTransf.isChecked) "Transf." else ""
                    this.valor = valor
                    this.descricao = binding.etDescricao.text.toString()
                    this.categoria_id = idCategoria
                    this.conta_id = idConta
                    this.conta_destino_id = idContaDestino
                    this.cartao_id = idCartao
                    this.data = LocalDate.parse(binding.etData.text.toString(), formatoData)
                    this.fixo = binding.switchFixo.isChecked
                    this.observacao = binding.etObservacoes.text.toString()
                }

                lifecycleScope.launch(Dispatchers.Main) {
                    try {
                        ConexaoAPI.executar(binding.root.context) { api -> api.updateLancamento(id, lancamentoUpdate) } //alterando na api e aguardando a resposta

                        Snackbar.make(binding.root, "Lançamento alterado com sucesso!", Snackbar.LENGTH_SHORT)
                            .setBackgroundTint(this@EditLancamentoActivity.getColor(R.color.verdeDestaque))
                            .setTextColor(this@EditLancamentoActivity.getColor(R.color.cinzaFundo))
                            .show()

                        delay(1500)
                        finish()
                    } catch (ex: Exception){ //se der algum erro, exibir na tela
                        exibirErro(binding.root, "Erro ao alterar lançamento: ${ex.message}", Snackbar.LENGTH_LONG)
                        binding.btnAlterar.isEnabled = true
                    }
                }
            }
            catch (ex: Exception){ //se der algum erro, exibir na tela
                exibirErro(binding.root, "Erro ao alterar lançamento: ${ex.message}", Snackbar.LENGTH_LONG)
                binding.btnAlterar.isEnabled = true
            }
        }

        binding.btnDeletar.setOnClickListener {
            binding.btnDeletar.isEnabled = false //desabilitando o botão para não clicar duas vezes
            try {
                if (lancamentoFatura && !binding.etObservacoes.text.contains("Data de pagamento") && data > LocalDate.now()){
                    lifecycleScope.launch(Dispatchers.Main) {
                        try {
                            ConexaoAPI.executar(binding.root.context) { api -> api.pagarFatura(cartaoFatura.id, cartaoFatura) }

                            Snackbar.make(binding.root, "Fatura paga com sucesso!", Snackbar.LENGTH_SHORT)
                                .setBackgroundTint(this@EditLancamentoActivity.getColor(R.color.verdeDestaque))
                                .setTextColor(this@EditLancamentoActivity.getColor(R.color.cinzaFundo))
                                .show()

                            delay(1500)
                            finish()
                        } catch (ex: Exception){
                            exibirErro(binding.root, "Erro ao excluir lançamento: ${ex.message}", Snackbar.LENGTH_LONG)
                            binding.btnDeletar.isEnabled = true
                        }
                    }
                }
                else if (!lancamentoFatura){
                    lifecycleScope.launch(Dispatchers.Main){
                        try {
                            ConexaoAPI.executar(binding.root.context) { api -> api.deleteLancamento(id) }

                            Snackbar.make(binding.root, "Lançamento excluído com sucesso!", Snackbar.LENGTH_SHORT)
                                .setBackgroundTint(this@EditLancamentoActivity.getColor(R.color.verdeDestaque))
                                .setTextColor(this@EditLancamentoActivity.getColor(R.color.cinzaFundo))
                                .show()

                            delay(1500)
                            finish()
                        } catch (ex: Exception){
                            exibirErro(binding.root, "Erro ao excluir lançamento: ${ex.message}", Snackbar.LENGTH_LONG)
                            binding.btnDeletar.isEnabled = true
                        }
                    }
                }
                else{
                    exibirErro(binding.root, "Erro: Fatura já paga!", Snackbar.LENGTH_LONG)
                }
            }
            catch (ex: Exception){
                exibirErro(binding.root, "Erro ao excluir lançamento: ${ex.message}", Snackbar.LENGTH_LONG)
                binding.btnDeletar.isEnabled = true
            }
        }

        binding.etValor.setOnFocusChangeListener { _, focused -> //quando entrar no etValor
            if (focused){ //tem o foco
                if (binding.etValor.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    binding.etValor.setText(binding.etValor.text.removeRange(0, 3)) //remover o R$ do et
                }
            }
            else{ //ta sem o foco
                if (binding.etValor.text.isNotBlank()){ //se o texto estiver vazio, não fazer nada
                    if (binding.etValor.text.contains(".") || binding.etValor.text.contains(",")){
                        val aux = binding.etValor.text.toString().replace(",","").replace(".","")
                        valor = aux.replaceRange(aux.length - 2, aux.length - 2, ".").toDouble().absoluteValue //passar o valor digitado para a variável
                    }
                    else
                        valor = binding.etValor.text.toString().toDouble().absoluteValue

                    binding.etValor.setText(formatoMoeda.format(valor)) //formatar o valor
                }
            }
        }

        binding.main.setOnClickListener {
            sumirTeclado(keyboard)
        }

        binding.root.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(
            DISPATCH_MODE_STOP
        ){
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
        for (v in listOf(binding.vwFundo, binding.cvCalendario, binding.rvCategorias)){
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

    private fun mostrarFundo(view: View){
        for (v in listOf(binding.vwFundo, view)){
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

    private fun limparFoco(){
        binding.etValor.clearFocus()
        binding.etDescricao.clearFocus()
        binding.etParcelas.clearFocus()
        binding.etObservacoes.clearFocus()
    }

    private fun sumirTeclado(keyboard : InputMethodManager){
        limparFoco()
        keyboard.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private fun exibirErro(view: View, msg: String, duration: Int){ //exibindo erro na tela
        Snackbar.make(view, msg, duration)
            .setBackgroundTint(view.context.getColor(R.color.corErro))
            .setTextColor(Color.WHITE)
            .show()
    }
}