package com.br.money

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.icu.text.DecimalFormat
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat.getSystemService
import androidx.core.graphics.toColorInt
import androidx.core.view.GravityCompat
import androidx.core.widget.doOnTextChanged
import androidx.drawerlayout.widget.DrawerLayout.DrawerListener
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.Money.Companion.lancamentoPosition
import com.br.money.adapters.CategoriaAdapter
import com.br.money.adapters.LancamentoAdapter
import com.br.money.databinding.FragmentPesquisarBinding
import com.br.money.models.CartaoModel
import com.br.money.models.ContaModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class PesquisarFragment : Fragment() {
    //binding pros campos
    private lateinit var binding: FragmentPesquisarBinding

    //filtros
    private var descricaoFiltro: String? = null
    private var tipoFiltro: String? = null
    private var categoriaFiltro: Int = 0
    private var contaFiltro: Int = 0
    private var cartaoFiltro: Int = 0
    private var observacaoFiltro: String? = null
    private var dataInicioFiltro: LocalDate? = null
    private var dataFimFiltro: LocalDate? = null

    private var temLancamento: Boolean? = null
    private var tecladoAberto: Boolean = false
    private var bottomSheetAberto: Boolean = false
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private var filterJob: Job? = null
    private var dataEditada: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentPesquisarBinding.inflate(inflater, container, false)

        val keyboard: InputMethodManager? = getSystemService(binding.root.context, InputMethodManager::class.java)

        //sumindo com os campos de sem lançamento
        binding.tvNotFindLancamento.visibility = View.GONE
        binding.crlBottomSheet.visibility = View.INVISIBLE

        //sumindo com o fundo
        binding.vwFundo.visibility = View.GONE
        binding.cvCalendario.visibility = View.GONE
        binding.rvCategorias.visibility = View.GONE

        //colocando a data atual no txt
        binding.etDataDe.setText(LocalDate.now().format(formatoData))
        binding.etDataAte.setText(LocalDate.now().format(formatoData))

        //inicializando o spinner da conta
        /*val contaVazia = ContaModel() //adicionando a opção de nenhum cartão no spinner
        contaVazia.nome = "Nenhuma conta"
        contaVazia.id = 0
        val contaModificado = FirebaseDB.getConta().plus(contaVazia).sortedBy { c -> c.id }
        val adapterSpinnerConta = ArrayAdapter(binding.root.context, R.layout.spinner_item_money, contaModificado.map { c -> c.nome})
        adapterSpinnerConta.setDropDownViewResource(R.layout.spnner_item_dropdown_money)
        binding.spConta.adapter = adapterSpinnerConta*/

        //inicializando o spinner do cartão
        /*val cartaoVazio = CartaoModel()
        cartaoVazio.nome = "Nenhum cartão"
        cartaoVazio.id = 0
        val cartaoModificado = FirebaseDB.getCartao().plus(cartaoVazio).sortedBy { c -> c.id }
        val adapterSpinnerCartao = ArrayAdapter(binding.root.context, R.layout.spinner_item_money, cartaoModificado.map { m -> m.nome })
        adapterSpinnerCartao.setDropDownViewResource(R.layout.spnner_item_dropdown_money)
        binding.spCartao.adapter = adapterSpinnerCartao*/

        //pegando a view que o bottom sheet ta
        val behavior = BottomSheetBehavior.from(binding.bottomSheet)

        //quando o bottom sheet mudar de posicao, alterar o icone e o texto do total
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback(){
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                if (newState == BottomSheetBehavior.STATE_EXPANDED || newState == BottomSheetBehavior.STATE_COLLAPSED){
                    controleBottomSheet(newState)
                    bottomSheetAberto = newState == BottomSheetBehavior.STATE_EXPANDED
                }
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {}
        })

        behavior.isHideable = false
        behavior.peekHeight = 5
        behavior.state = BottomSheetBehavior.STATE_COLLAPSED

        binding.ivMostrarBottomSheet.setOnClickListener { //inverter o estado do bottom sheet
            behavior.state = if (behavior.state == BottomSheetBehavior.STATE_COLLAPSED) BottomSheetBehavior.STATE_EXPANDED else BottomSheetBehavior.STATE_COLLAPSED
        }

        binding.ivFiltro.setOnClickListener { //mostrando o side drawer
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.ivDataDe.setOnClickListener {
            dataEditada = 1
            mostrarFundo(binding.cvCalendario)
        }

        binding.ivDataAte.setOnClickListener {
            dataEditada = 2
            mostrarFundo(binding.cvCalendario)
        }

        binding.vwFundo.setOnClickListener {
            sumirFundo()
        }

        binding.clNavigationView.setOnClickListener {
            limparFoco()
            keyboard?.hideSoftInputFromWindow(binding.root.windowToken, 0)
        }

        binding.clTop.setOnClickListener {
            limparFoco()
            keyboard?.hideSoftInputFromWindow(binding.root.windowToken, 0)
        }

        binding.drawerLayout.addDrawerListener(object : DrawerListener {
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {}

            override fun onDrawerOpened(drawerView: View) {
                limparFoco()
                keyboard?.hideSoftInputFromWindow(binding.root.windowToken, 0)
            }

            override fun onDrawerClosed(drawerView: View) {
                limparFoco()
                keyboard?.hideSoftInputFromWindow(binding.root.windowToken, 0)
            }

            override fun onDrawerStateChanged(newState: Int) {}
        })

        binding.root.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(
            DISPATCH_MODE_STOP
        ){
            override fun onPrepare(animation: WindowInsetsAnimation) {
                super.onPrepare(animation)
                tecladoAberto = requireActivity().window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime())
                controleBottomSheet(tecladoAberto)
            }

            override fun onProgress(
                p0: WindowInsets,
                p1: MutableList<WindowInsetsAnimation>
            ): WindowInsets {return p0}

            override fun onEnd(animation: WindowInsetsAnimation) {
                super.onEnd(animation)
                val keyboardShowing = requireActivity().window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime())
                tecladoAberto = keyboardShowing
                if (!keyboardShowing)
                    limparFoco()
                controleBottomSheet(!tecladoAberto)
            }
        })

        //bindings para os filtros
        binding.etDescricao.doOnTextChanged { text, start, before, count ->
            filterJob?.cancel()

            filterJob = CoroutineScope(Dispatchers.Main).launch {
                delay(500) //parando pra nao filtrar toda hora

                descricaoFiltro = text.toString().lowercase()
                filtrar(binding.root)
            }
        }

        binding.etObservacoes.doOnTextChanged { text, start, before, count ->
            filterJob?.cancel()

            filterJob = CoroutineScope(Dispatchers.Main).launch {
                delay(500)

                observacaoFiltro = text.toString().lowercase()
                filtrar(binding.root)
            }
        }

        binding.rbTransf.setOnClickListener {
            if (tipoFiltro == "Transf.") {
                binding.radioGroup.clearCheck()
                tipoFiltro = null
            }
            else
                tipoFiltro = "Transf."

            filtrar(binding.root)
        }

        binding.rbDespesa.setOnClickListener {
            if (tipoFiltro == "Despesa") {
                binding.radioGroup.clearCheck()
                tipoFiltro = null
            }
            else tipoFiltro = "Despesa"

            filtrar(binding.root)
        }

        binding.rbReceita.setOnClickListener {
            if (tipoFiltro == "Receita") {
                binding.radioGroup.clearCheck()
                tipoFiltro = null
            }
            else tipoFiltro = "Receita"

            filtrar(binding.root)
        }

        binding.btnCategoria.setOnClickListener { view ->
            //inicializando o adapter, filtrando as categorias pelo tipo
            /*val catAdapter = CategoriaAdapter(view.context, FirebaseDB.getCategoria().filter { c -> c.nome != "Pagamento de fatura" && if (binding.rbDespesa.isChecked) c.tipo == "Despesa" else if (binding.rbReceita.isChecked) c.tipo == "Receita" else if (binding.rbTransf.isChecked) c.tipo == "Transf." else true})
            binding.rvCategorias.adapter = catAdapter //colocando o adapter no recycler view
            binding.rvCategorias.layoutManager = LinearLayoutManager(view.context)
            binding.rvCategorias.itemAnimator = DefaultItemAnimator()
            //exibindo o fundo e o recycler view
            mostrarFundo(binding.rvCategorias)
            //pegando a acao de itemClick
            catAdapter.onItemClick = {
                categoriaFiltro = it.id //adicionando na variavel id o id da categoria clicada, mudando o button da categoria e sumindo com o fundo e o recycler view
                binding.btnCategoria.text = it.nome
                binding.btnCategoria.setTextColor(view.context.getColor(R.color.white))
                binding.btnCategoria.backgroundTintList = ColorStateList.valueOf(it.cor.toColorInt())
                filtrar(binding.root)
                sumirFundo()
            }*/
        }

        //quando clicar em uma data no calendário, adicionar essa data na variavel e sumir com os campos
        binding.cvCalendario.setOnDateChangeListener { view, year, month, dayOfMonth ->
            when (dataEditada){
                1 -> {
                    dataInicioFiltro = LocalDate.parse("$dayOfMonth/${month+1}/$year", DateTimeFormatter.ofPattern("d/M/yyyy"))
                    binding.etDataDe.setText(dataInicioFiltro!!.format(formatoData))
                    dataEditada = 0
                }
                2 -> {
                    dataFimFiltro = LocalDate.parse("$dayOfMonth/${month+1}/$year", DateTimeFormatter.ofPattern("d/M/yyyy"))
                    binding.etDataAte.setText(dataFimFiltro!!.format(formatoData))
                    dataEditada = 0
                }
                0 -> return@setOnDateChangeListener
            }
            filtrar(binding.root)
            sumirFundo()
            binding.cvCalendario.setDate(System.currentTimeMillis(), true, true)
        }

        binding.spConta.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                /*if (temLancamento != null){
                    contaFiltro = if (position == 0) 0 else{
                        FirebaseDB.getConta().first { c -> c.nome == binding.spConta.getItemAtPosition(position) }.id
                    }
                    filtrar(binding.root)
                }*/
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        binding.spCartao.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                /*if (temLancamento != null){
                    cartaoFiltro = if (position == 0) 0 else{
                        FirebaseDB.getCartao().first { c -> c.nome == binding.spCartao.getItemAtPosition(position) }.id
                    }
                    filtrar(binding.root)
                }*/
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        return binding.root
    }

    private fun filtrar(view: View){
        /*val semFiltro = descricaoFiltro.isNullOrEmpty() &&
                tipoFiltro.isNullOrEmpty() &&
                categoriaFiltro == 0 &&
                contaFiltro == 0 &&
                cartaoFiltro == 0 &&
                observacaoFiltro.isNullOrEmpty() &&
                (dataInicioFiltro == null || dataFimFiltro == null)

        if (FirebaseDB.getLancamento().size == 0 || semFiltro){ //se a lista estiver vazia, sem lancamento
            semLancamento()
        }
        else{
            val tempLancamento = FirebaseDB.getLancamento() //guardando a lista

            //filtrando a lista de acordo com os filtros selecionados
            val filtro = tempLancamento.filter { l ->
                val matchDescricao =  if (descricaoFiltro.isNullOrEmpty()) true else l.descricao.lowercase().contains(descricaoFiltro!!)
                val matchTipo = if (tipoFiltro.isNullOrEmpty()) true else l.tipo == tipoFiltro
                val matchCategoria = if (categoriaFiltro == 0) true else l.categoria_id == categoriaFiltro
                val matchConta = if (contaFiltro == 0) true else l.conta_id == contaFiltro
                val matchCartao = if (cartaoFiltro == 0) true else l.cartao_id == cartaoFiltro
                val matchObservacao = if (observacaoFiltro.isNullOrEmpty()) true else l.observacao.lowercase().contains(observacaoFiltro!!)
                val matchData = if (dataInicioFiltro == null || dataFimFiltro == null) true else l.data in dataInicioFiltro!!..dataFimFiltro!!

                matchDescricao && matchTipo && matchCategoria && matchConta && matchCartao && matchObservacao && matchData
            }
            if (filtro.isEmpty()){
                semLancamento()
            }
            else{
                for (lancamento in filtro){ //para cada item retornado
                    val tempCategoria = FirebaseDB.getCategoria().filter { c -> c.id == lancamento.categoria_id } //pegando o nome e a cor da categoria filtrado pelo id
                    lancamento.categoria_nome = tempCategoria[0].nome
                    lancamento.categoria_cor = tempCategoria[0].cor
                    val tempConta = FirebaseDB.getConta().filter { co -> co.id == lancamento.conta_id } //pegando o nome da conta filtrando pelo id
                    lancamento.conta_nome = tempConta[0].nome
                }
                //ordenando os lancamentos pra ficar igual no de pc
                val receitas = filtro.filter { l -> l.tipo == "Receita" }
                val transferencias = filtro.filter { l -> l.tipo == "Transf." }
                val despesas = filtro.filter { l -> l.tipo == "Despesa" }
                var lancamentosOrdenados = receitas + transferencias + despesas
                lancamentosOrdenados = lancamentosOrdenados.sortedBy { l -> l.data }

                val formatoMoeda = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

                binding.rvLancamentos.adapter = LancamentoAdapter(view.context, lancamentosOrdenados, false) //aplicando no adapter
                binding.rvLancamentos.layoutManager = LinearLayoutManager(view.context)
                binding.rvLancamentos.itemAnimator = DefaultItemAnimator()

                comLancamento()

                //somando e formatando os valores de despesa, receita e saldo
                val saldo = lancamentosOrdenados.filter { d -> d.tipo != "Transf." }.sumOf { l -> l.valor }
                val despesa = lancamentosOrdenados.filter { d -> d.tipo == "Despesa" }.sumOf { ld -> ld.valor }
                val receita = lancamentosOrdenados.filter { d -> d.tipo == "Receita" }.sumOf { ld -> ld.valor }

                binding.tvSaldoMesTop.text = formatoMoeda.format(saldo)
                binding.tvSaldoMesVal.text = formatoMoeda.format(saldo)
                binding.tvDespesasMesVal.text = formatoMoeda.format(despesa)
                binding.tvReceitasMesVal.text = formatoMoeda.format(receita)
                //definindo a cor de acordo com o saldo
                val corSaldo = if (saldo > 0) R.color.verdeDestaque else R.color.saldoNegativo
                binding.tvTotalMesTop.setTextColor(view.context.getColor(corSaldo))
                binding.tvSaldoMesTop.setTextColor(view.context.getColor(corSaldo))
                binding.tvSaldoMesVal.setTextColor(view.context.getColor(corSaldo))
                binding.tvSaldoMes.setTextColor(view.context.getColor(corSaldo))

                //indo ate o ultimo lancamento selecionado
                binding.rvLancamentos.scrollToPosition(lancamentoPosition)
            }
        }*/
    }

    private fun semLancamento(){
        if (temLancamento == null || temLancamento!!){
            temLancamento = false
            controleBottomSheet(false)
            ObjectAnimator.ofFloat(binding.rvLancamentos, View.ALPHA, 1f, 0f).apply {
                duration = 300
                start()
            }
            ObjectAnimator.ofFloat(binding.tvNotFindLancamento, View.ALPHA, 0f, 1f).apply {
                duration = 300
                start()
            }

            binding.rvLancamentos.visibility = View.GONE
            binding.tvNotFindLancamento.visibility = View.VISIBLE
        }
    }

    private fun comLancamento(){
        if (temLancamento == null || !temLancamento!!){
            temLancamento = true
            controleBottomSheet(true)
            ObjectAnimator.ofFloat(binding.rvLancamentos, View.ALPHA, 0f, 1f).apply {
                duration = 300
                start()
            }
            ObjectAnimator.ofFloat(binding.tvNotFindLancamento, View.ALPHA, 1f, 0f).apply {
                duration = 300
                start()
            }
            binding.rvLancamentos.visibility = View.VISIBLE
            binding.tvNotFindLancamento.visibility = View.GONE
        }
    }

    private fun controleBottomSheet(abrir: Boolean){
        if (tecladoAberto)
            return

        if (abrir && temLancamento != null && temLancamento!!){
            ObjectAnimator.ofFloat(binding.crlBottomSheet, View.ALPHA, 0f, 1f).apply {
                duration = 300
                start()
            }
            binding.crlBottomSheet.visibility = View.VISIBLE
        }
        else{
            ObjectAnimator.ofFloat(binding.crlBottomSheet, View.ALPHA, 1f, 0f).apply {
                duration = 300
                start()
            }
            binding.crlBottomSheet.visibility = View.INVISIBLE
        }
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

    private fun controleBottomSheet(state: Int){
        if (state == BottomSheetBehavior.STATE_EXPANDED){ //sumindo com os textos de cima e rodando o icone
            if (!bottomSheetAberto){
                ObjectAnimator.ofFloat(binding.tvTotalMesTop, View.ALPHA, 1f, 0f).apply{
                    duration = 300
                    start()
                }

                ObjectAnimator.ofFloat(binding.tvSaldoMesTop, View.ALPHA, 1f, 0f).apply{
                    duration = 300
                    start()
                }

                ObjectAnimator.ofFloat(binding.ivMostrarBottomSheet, View.ROTATION, 270f).apply {
                    duration = 300
                    start()
                }
            }
        }
        else{ //aparecendo com os textos de cima e rodando o icone pra posicao normal
            if (bottomSheetAberto){
                ObjectAnimator.ofFloat(binding.tvTotalMesTop, View.ALPHA, 0f, 1f).apply{
                    duration = 300
                    start()
                }
                ObjectAnimator.ofFloat(binding.tvSaldoMesTop, View.ALPHA, 0f, 1f).apply{
                    duration = 300
                    start()
                }

                ObjectAnimator.ofFloat(binding.ivMostrarBottomSheet, View.ROTATION, 90f).apply {
                    duration = 300
                    start()
                }
            }
        }
    }

    private fun limparFoco(){
        binding.etDescricao.clearFocus()
        binding.etObservacoes.clearFocus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        filterJob?.cancel()
    }
}