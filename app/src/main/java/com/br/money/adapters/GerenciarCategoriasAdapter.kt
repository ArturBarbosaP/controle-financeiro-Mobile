package com.br.money.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.br.money.R
import com.br.money.models.CategoriaModel

class GerenciarCategoriasAdapter(private val contexto: Context, private val lista: ArrayList<CategoriaModel>):RecyclerView.Adapter<GerenciarCategoriasAdapter.ViewHolder>() {

    var onItemClick : ((CategoriaModel) -> Unit)? = null

    class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val tvNomeCategoria: TextView = view.findViewById(R.id.tvNomeCategoria)
        val tvTipoCategoria: TextView = view.findViewById(R.id.tvTipoCategoria)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(contexto).inflate(R.layout.gerenciar_categoria_item_list, parent, false))
    }

    override fun getItemCount(): Int {
        return lista.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.tvNomeCategoria.text = lista[position].nome
        holder.tvTipoCategoria.text = lista[position].tipo

        holder.tvNomeCategoria.setTextColor(lista[position].cor.toColorInt())
        holder.tvTipoCategoria.setTextColor(contexto.getColor(if (lista[position].tipo == "Despesa") R.color.saldoNegativo else if (lista[position].tipo == "Receita") R.color.saldoPositivo else R.color.cinzaCatSistema))

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(lista[position])
        }
    }
}