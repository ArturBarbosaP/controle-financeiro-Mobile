package com.br.money

import android.animation.ObjectAnimator
import android.icu.text.DecimalFormat
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.adapters.LancamentoAdapter
import com.br.money.databinding.FragmentLancamentosBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import com.br.money.Money.Companion.lancamentoPosition
import com.br.money.Money.Companion.lancamentoData
import com.br.money.database.ConexaoAPI
import com.br.money.models.LancamentoModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class LancamentosFragment : Fragment() {
    //binding pros campos
    private lateinit var binding: FragmentLancamentosBinding

    //variáveis
    private lateinit var hoje: LocalDate
    private var bottomSheetAberto: Boolean = false
    private var lancamentos: ArrayList<LancamentoModel> = ArrayList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentLancamentosBinding.inflate(inflater, container, false)

        //sumindo com os campos de: sem lançamento
        binding.tvSemLancamento.visibility = View.GONE
        binding.tvSemLancamentoDesc.visibility = View.GONE
        binding.ivSemLancamento.visibility = View.GONE
        binding.vwSemLancamento.visibility = View.GONE

        //sumindo com o campo de saldo anual
        binding.tvSwitchSaldo.alpha = 0f
        binding.switchSaldo.alpha = 0f

        animacaoBottomSheet()

        //pegando a view que o bottom sheet ta
        val behavior = BottomSheetBehavior.from(binding.bottomSheet)

        //quando o bottom sheet mudar de posição, alterar o ícone e o texto do total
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

        //formato de data e moeda brasileira
        val formatoData = Locale("pt", "BR")

        //pegando a data de hoje e colocando os meses na tela, com o primeiro char em uppercase
        hoje = if (lancamentoData.monthValue == LocalDate.now().monthValue) LocalDate.now() else lancamentoData

        binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
        binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
        binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }

        //carregando os lancamentos na tela
        carregarLancamentos(binding.root)

        binding.ivDireita.setOnClickListener { //quando clicar, adicionar 1 mes nos meses da tela e mudar os lancamentos
            hoje = hoje.plusMonths(1)

            binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            lancamentoPosition = 0
            lancamentoData = LocalDate.now()
            carregarLancamentos(binding.root)
        }

        binding.ivEsquerda.setOnClickListener { //quando clicar, remover 1 mes nos meses da tela e mudar os lancamentos
            hoje = hoje.plusMonths(-1)

            binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            lancamentoPosition = 0
            lancamentoData = LocalDate.now()
            carregarLancamentos(binding.root)
        }

        binding.switchSaldo.setOnCheckedChangeListener { _, b ->
            if(b){
                binding.tvSwitchSaldo.text = "Anual"
            }
            else{
                binding.tvSwitchSaldo.text = "Mensal"
            }
            calcularMetricas(b, binding.root)
        }

        binding.ivMostrarBottomSheet.setOnClickListener { //inverter o estado do bottom sheet
            behavior.state = if (behavior.state == BottomSheetBehavior.STATE_COLLAPSED) BottomSheetBehavior.STATE_EXPANDED else BottomSheetBehavior.STATE_COLLAPSED
        }

        return binding.root
    }

    private fun carregarLancamentos(view: View){
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main) {
            try {
                val lancamentosDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getLancamentos(hoje) } }
                lancamentos = lancamentosDeferred.await()!!

                if (lancamentos.isEmpty()){ //se a lista estiver vazia, sem lancamento
                    semLancamento()
                }
                else{
                    comLancamento()

                    binding.rvLancamentos.adapter = LancamentoAdapter(view.context, lancamentos, false) //aplicando no adapter
                    binding.rvLancamentos.layoutManager = LinearLayoutManager(view.context)
                    binding.rvLancamentos.itemAnimator = DefaultItemAnimator()

                    calcularMetricas(binding.switchSaldo.isChecked, view)

                    //indo ate o ultimo lancamento selecionado
                    binding.rvLancamentos.scrollToPosition(lancamentoPosition)
                }
            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun calcularMetricas(anual: Boolean, view: View){
        val formatoMoeda = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        val despesa = lancamentos.filter { d -> d.tipo == "Despesa" && d.cartao_id == 0 }.sumOf { ld -> ld.valor }
        val receita = lancamentos.filter { d -> d.tipo == "Receita" && d.cartao_id == 0 }.sumOf { ld -> ld.valor }

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main) {
            try {
                //somando e formatando os valores de despesa, receita e saldo
                val saldo = if(anual){
                    val saldoDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getSaldoAnual(hoje) } }
                    saldoDeferred.await()!!
                }
                else
                    lancamentos.filter { d -> d.tipo != "Transf." && d.cartao_id == 0 }.sumOf { l -> l.valor }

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
            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun semLancamento(){
        binding.rvLancamentos.visibility = View.GONE
        binding.tvSemLancamento.visibility = View.VISIBLE
        binding.tvSemLancamentoDesc.visibility = View.VISIBLE
        binding.ivSemLancamento.visibility = View.VISIBLE
        binding.vwSemLancamento.visibility = View.VISIBLE
        binding.crlBottomSheet.visibility = View.INVISIBLE
    }

    private fun comLancamento(){
        binding.rvLancamentos.visibility = View.VISIBLE
        binding.tvSemLancamento.visibility = View.GONE
        binding.tvSemLancamentoDesc.visibility = View.GONE
        binding.ivSemLancamento.visibility = View.GONE
        binding.vwSemLancamento.visibility = View.GONE
        binding.crlBottomSheet.visibility = View.VISIBLE
    }

    private fun animacaoBottomSheet(){
        ObjectAnimator.ofFloat(binding.crlBottomSheet, View.ALPHA, 0f, 1f).apply {
            duration = 500
            start()
        }
    }

    private fun controleBottomSheet(state: Int){
        if (state == BottomSheetBehavior.STATE_EXPANDED){ //sumindo com os textos de cima e rodando o ícone
            if (!bottomSheetAberto){
                ObjectAnimator.ofFloat(binding.tvSwitchSaldo, View.ALPHA, 0f, 1f).apply{
                    duration = 300
                    start()
                }

                ObjectAnimator.ofFloat(binding.switchSaldo, View.ALPHA, 0f, 1f).apply{
                    duration = 300
                    start()
                }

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
        else{ //aparecendo com os textos de cima e rodando o ícone pra posição normal
            if (bottomSheetAberto){
                ObjectAnimator.ofFloat(binding.tvSwitchSaldo, View.ALPHA, 1f, 0f).apply{
                    duration = 300
                    start()
                }

                ObjectAnimator.ofFloat(binding.switchSaldo, View.ALPHA, 1f, 0f).apply{
                    duration = 300
                    start()
                }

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
}