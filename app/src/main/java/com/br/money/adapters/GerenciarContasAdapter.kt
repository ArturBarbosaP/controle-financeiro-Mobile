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

class GerenciarContasAdapter(private val contexto: Context, private val lista: ArrayList<ContaModel>):RecyclerView.Adapter<GerenciarContasAdapter.ViewHolder>() {

    var onItemClick : ((ContaModel) -> Unit)? = null

    class ViewHolder(view: View): RecyclerView.ViewHolder(view) {
        val tvNomeConta: TextView = view.findViewById(R.id.tvNomeConta)
        val tvSaldo: TextView = view.findViewById(R.id.tvSaldo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.gerenciar_conta_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        holder.tvNomeConta.text = lista[position].nome
        holder.tvSaldo.text = formato.format(lista[position].saldo)

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(lista[position])
        }
    }
}