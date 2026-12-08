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

class GerenciarCartoesAdapter(private val contexto: Context, private val lista: ArrayList<CartaoModel>):RecyclerView.Adapter<GerenciarCartoesAdapter.ViewHolder>() {

    var onItemClick : ((CartaoModel) -> Unit)? = null

    class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val tvNomeCartao: TextView = view.findViewById(R.id.tvNomeCartao)
        val tvContaCartao: TextView = view.findViewById(R.id.tvContaCartao)
        val tvLimite: TextView = view.findViewById(R.id.tvLimite)
        val tvLimiteDisp: TextView = view.findViewById(R.id.tvLimiteDisp)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.gerenciar_cartoes_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        holder.tvNomeCartao.text = lista[position].nome
        holder.tvContaCartao.text = lista[position].nome_conta
        holder.tvLimite.text = formato.format(lista[position].limite)
        holder.tvLimiteDisp.text = formato.format(lista[position].limite_disponivel)

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(lista[position])
        }
    }
}