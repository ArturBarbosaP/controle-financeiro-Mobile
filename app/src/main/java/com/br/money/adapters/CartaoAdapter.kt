package com.br.money.adapters

import android.content.Context
import android.icu.text.DecimalFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.br.money.R
import com.br.money.models.CartaoModel
import java.util.Locale

class CartaoAdapter(private val contexto: Context, private val lista: ArrayList<CartaoModel>, private val mostrarSaldo: Boolean): RecyclerView.Adapter<CartaoAdapter.ViewHolder>() {
    class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val tvNomeCartao: TextView = view.findViewById(R.id.tvNomeCartao)
        val tvDisponivel: TextView = view.findViewById(R.id.tvDisponivel)
        val tvAtual: TextView = view.findViewById(R.id.tvAtual)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.meus_cartoes_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda
        holder.tvNomeCartao.text = lista[position].nome
        holder.tvDisponivel.text = formato.format(lista[position].limite_disponivel)
        holder.tvAtual.text = formato.format(lista[position].fatura_atual)

        if (mostrarSaldo){
            holder.tvDisponivel.text = holder.tvDisponivel.text.toString().replace("\\d".toRegex(), "*")
            holder.tvAtual.text = holder.tvAtual.text.toString().replace("\\d".toRegex(), "*")
        }

        holder.tvDisponivel.setTextColor(contexto.getColor(if (lista[position].limite_disponivel >= 0) R.color.saldoPositivo else R.color.saldoNegativo))
        holder.tvAtual.setTextColor(contexto.getColor(if (lista[position].fatura_atual >= 0) R.color.saldoPositivo else R.color.saldoNegativo))
    }
}