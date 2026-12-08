package com.br.money

import android.graphics.Color
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt
import androidx.lifecycle.lifecycleScope
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.FragmentGraficoBinding
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LegendEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class GraficoFragment : Fragment() {
    //binding pros campos
    private lateinit var binding: FragmentGraficoBinding

    //variáveis
    private lateinit var hoje: LocalDate
    private lateinit var legend: Legend

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentGraficoBinding.inflate(inflater, container, false)

        //formato de data e moeda brasileira
        val formatoData = Locale("pt", "BR")

        //pegando a data de hoje e colocando os meses na tela, com o primeiro char em uppercase
        hoje = LocalDate.now()

        binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
        binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
        binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }

        //Configuração do gráfico
        binding.pieChart.holeRadius = 45f
        binding.pieChart.transparentCircleRadius = 0f
        binding.pieChart.isDrawHoleEnabled = true
        binding.pieChart.setHoleColor(binding.root.context.getColor(R.color.cinzaDestaque))
        binding.pieChart.description.isEnabled = false
        binding.pieChart.setDrawEntryLabels(false)
        binding.pieChart.setExtraOffsets(5f,10f,5f,30f)
        binding.pieChart.animateY(500, Easing.EaseInOutQuad) //animação do gráfico

        // Configuração da legenda (de baixo do gráfico)
        legend = binding.pieChart.legend
        legend.isEnabled = true
        legend.orientation = Legend.LegendOrientation.HORIZONTAL
        legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
        legend.textSize = 13f
        legend.formSize = 16f
        legend.form = Legend.LegendForm.CIRCLE
        legend.textColor = Color.WHITE
        legend.xEntrySpace = 10f
        legend.yEntrySpace = 2f
        legend.isWordWrapEnabled = true
        legend.typeface = ResourcesCompat.getFont(binding.root.context, R.font.poppins)

        carregarLancamentos()

        binding.ivDireita.setOnClickListener { //quando clicar, adicionar 1 mes nos meses da tela e mudar os lancamentos
            hoje = hoje.plusMonths(1)

            binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            carregarLancamentos()
        }

        binding.ivEsquerda.setOnClickListener { //quando clicar, remover 1 mes nos meses da tela e mudar os lancamentos
            hoje = hoje.plusMonths(-1)

            binding.tvMesAtual.text = hoje.month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesAnt.text = hoje.plusMonths(-1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            binding.tvMesProx.text = hoje.plusMonths(1).month.getDisplayName(TextStyle.FULL, formatoData).replaceFirstChar { it.uppercase() }
            carregarLancamentos()
        }

        return binding.root
    }

    private fun carregarLancamentos(){
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main){
            try {
                val lancamentosDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getLancamentosGraficoMensal(hoje) } }
                val lancamentos = lancamentosDeferred.await()!!

                if (lancamentos.isEmpty()){
                    semLancamento()
                }
                else{
                    comLancamento()

                    // Entradas do gráfico
                    val entries = ArrayList<PieEntry>()
                    val colors = ArrayList<Int>()

                    lancamentos.forEach { l ->
                        entries.add(PieEntry(l.valor_total.toFloat(), l.categoria_nome))
                        colors.add(l.categoria_cor.toColorInt())
                    }

                    //Configuração dos dados do gráfico
                    val dataSet = PieDataSet(entries, "Despesas por Categoria")
                    dataSet.setDrawIcons(false)
                    dataSet.sliceSpace = 5f //tamanho de cada pedaço
                    dataSet.colors = colors

                    val data = PieData(dataSet)
                    data.setValueFormatter(DecimalValueFormatter())
                    data.setValueTextSize(15f)
                    data.setValueTextColor(Color.WHITE)
                    data.setValueTypeface(ResourcesCompat.getFont(binding.root.context, R.font.poppins))

                    // Calcular e formatar as legendas com porcentagens
                    val totalSum = entries.sumOf { it.value.toDouble() }
                    val legendEntries = mutableListOf<LegendEntry>()
                    for (i in entries.indices) {
                        val entry = entries[i]
                        val percentage = (entry.value / totalSum) * 100
                        val label = "${entry.label} - ${String.format("%.2f", percentage)}%"
                        val legendEntry = LegendEntry()
                        legendEntry.formColor = colors[i % colors.size] // Garante que a cor corresponda
                        legendEntry.label = label
                        legendEntries.add(legendEntry)
                    }

                    legend.setCustom(legendEntries)

                    binding.pieChart.clear()
                    binding.pieChart.data = data
                    binding.pieChart.invalidate()
                }
            } catch (e: Exception){
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun semLancamento(){
        binding.pieChart.visibility = View.GONE
        binding.tvSemLancamento.visibility = View.VISIBLE
        binding.tvSemLancamentoDesc.visibility = View.VISIBLE
        binding.ivSemLancamento.visibility = View.VISIBLE
        binding.vwSemLancamento.visibility = View.VISIBLE
    }

    private fun comLancamento(){
        binding.pieChart.visibility = View.VISIBLE
        binding.tvSemLancamento.visibility = View.GONE
        binding.tvSemLancamentoDesc.visibility = View.GONE
        binding.ivSemLancamento.visibility = View.GONE
        binding.vwSemLancamento.visibility = View.GONE
    }

    private class DecimalValueFormatter: ValueFormatter(){
        private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

        override fun getFormattedValue(value: Float): String {
            return currencyFormat.format(value)
        }
    }
}