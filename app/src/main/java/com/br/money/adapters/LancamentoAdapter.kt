package com.br.money.adapters

import android.content.Context
import android.content.Intent
import android.icu.text.DecimalFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.br.money.EditLancamentoActivity
import com.br.money.R
import com.br.money.models.LancamentoModel
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.br.money.Money.Companion.lancamentoPosition
import com.br.money.Money.Companion.lancamentoData

class LancamentoAdapter(private val contexto: Context, private val lista: List<LancamentoModel>, private val fatura: Boolean): RecyclerView.Adapter<LancamentoAdapter.ViewHolder>() {
    class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val clLancamento: ConstraintLayout = view.findViewById(R.id.clLancamento)
        val tvDescricao: TextView = view.findViewById(R.id.tvDescricao)
        val tvValor: TextView = view.findViewById(R.id.tvValor)
        val tvCategoria: TextView = view.findViewById(R.id.tvCategoria)
        val tvConta: TextView = view.findViewById(R.id.tvConta)
        val tvData: TextView = view.findViewById(R.id.tvData)
        val ivCartao: ImageView = view.findViewById(R.id.ivCartao)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return if (fatura) ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.fatura_item_list, parent, false)) else ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.lancamentos_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        holder.tvDescricao.text = lista[position].descricao
        holder.tvValor.text = formato.format(lista[position].valor)
        holder.tvCategoria.text = lista[position].categoria_nome
        holder.tvConta.text = lista[position].conta_nome
        holder.tvData.text = lista[position].data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

        holder.tvCategoria.setTextColor(lista[position].categoria_cor.toColorInt())
        holder.tvValor.setTextColor(contexto.getColor(if (lista[position].valor >= 0) R.color.saldoPositivo else R.color.saldoNegativo))

        holder.ivCartao.visibility = View.GONE
        holder.ivCartao.visibility = if (lista[position].cartao_id == 0) View.GONE else View.VISIBLE

        if (itemCount >= 10 && position == itemCount - 1){ //se for o ultimo item de uma lista que o bottom sheet atrapalha, aumenta o bottom padding
            holder.clLancamento.setPadding(holder.clLancamento.paddingLeft, holder.clLancamento.paddingTop, holder.clLancamento.paddingRight, 120)
        }
        else{
            holder.clLancamento.setPadding(holder.clLancamento.paddingLeft, holder.clLancamento.paddingTop, holder.clLancamento.paddingRight, 16)
        }

        holder.itemView.setOnClickListener {
            val newIntent = Intent(contexto, EditLancamentoActivity::class.java)
            newIntent.putExtra("id", lista[position].id)
            lancamentoPosition = position
            lancamentoData = lista[position].data
            contexto.startActivity(newIntent)
        }
    }
}