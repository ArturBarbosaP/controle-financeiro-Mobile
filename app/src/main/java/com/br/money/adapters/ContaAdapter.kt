package com.br.money.adapters

import android.content.Context
import android.icu.text.DecimalFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.br.money.R
import com.br.money.models.ContaModel
import java.util.Locale

class ContaAdapter(private val contexto: Context, private val lista: ArrayList<ContaModel>, private val mostrarSaldo: Boolean): RecyclerView.Adapter<ContaAdapter.ViewHolder>() {
    class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val tvNomeConta: TextView = view.findViewById(R.id.tvNomeConta)
        val tvSaldo: TextView = view.findViewById(R.id.tvSaldo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.minhas_contas_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda
        holder.tvNomeConta.text = lista[position].nome
        holder.tvSaldo.text = formato.format(lista[position].saldo)

        if (mostrarSaldo){
            holder.tvSaldo.text = holder.tvSaldo.text.toString().replace("\\d".toRegex(), "*")
        }

        holder.tvSaldo.setTextColor(contexto.getColor(if (lista[position].saldo >= 0) R.color.saldoPositivo else R.color.saldoNegativo))
    }
}