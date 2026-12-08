package com.br.money

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Intent
import android.icu.text.DecimalFormat
import android.icu.text.NumberFormat
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.adapters.CartaoAdapter
import com.br.money.adapters.ContaAdapter
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.FragmentHomeBinding
import com.br.money.models.CartaoModel
import com.br.money.models.ContaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Locale
import com.br.money.Money.Companion.usuario_nome
import com.br.money.database.TokenStorage

class HomeFragment : Fragment() {
    //binding pros campos
    private lateinit var binding: FragmentHomeBinding

    //variáveis
    private var saldoTotal: Double = 0.00
    private lateinit var formato: NumberFormat

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentHomeBinding.inflate(inflater, container, false)

        //animando os campos de valores
        val animacaoViews: ArrayList<View> = ArrayList()
        animacaoViews.add(binding.tvSaldoGeral)
        animacaoViews.add(binding.rvConta)
        animacaoViews.add(binding.rvCartao)
        fazerAnimacaoValores(animacaoViews)

        //sumindo com os campos de: sem conta e sem cartão
        binding.tvMinhasContasSemConta.visibility = View.GONE
        binding.ivSemConta.visibility = View.GONE
        binding.tvNenhumaConta.visibility = View.GONE
        binding.tvNenhumCartao.visibility = View.GONE
        binding.ivSemCartao.visibility = View.GONE

        binding.tvNomeUsuario.text = usuario_nome

        var mostarSaldo = true //controle de mostrar ou não o saldo na tela
        formato = DecimalFormat.getCurrencyInstance(Locale("pt", "BR")) //formato da moeda

        //lista de conta
        var contas: ArrayList<ContaModel> = ArrayList()
        var cartoes: ArrayList<CartaoModel> = ArrayList()

        binding.tvHorario.text = if (LocalDateTime.now().hour in 18..23){ //alterando o texto da hora na tela
            "Boa noite,"
        }
        else if (LocalDateTime.now().hour >= 12){
            "Boa tarde,"
        }
        else if (LocalDateTime.now().hour >= 6){
            "Bom dia,"
        }
        else{
            "Boa madrugada,"
        }

        //carregando os dados da api
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main) {

            binding.progressBar.visibility = View.VISIBLE //carregamento na tela
            binding.vwCarregando.visibility = View.VISIBLE

            //carregando dados da conta e cartão
            try {
                val contasDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getContas() } }
                val cartoesDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCartoes() } }

                contas = contasDeferred.await()!!
                cartoes = cartoesDeferred.await()!!

                crossFadeAnimation(arrayListOf(binding.progressBar, binding.vwCarregando), animacaoViews) //sumindo com o carregamento na tela

                if (contas.isEmpty()){ //se a lista tiver vazia, não tem conta
                    semConta()
                }
                else{
                    for (c in contas){ //somando o saldo das contas
                        saldoTotal += c.saldo
                    }
                    binding.tvSaldoGeral.text = formato.format(saldoTotal) //atualizando o texto do saldo geral
                    //colocando a lista de contas no adapter
                    binding.rvConta.adapter = ContaAdapter(binding.root.context, contas, false)
                    binding.rvConta.layoutManager = LinearLayoutManager(binding.root.context)
                    binding.rvConta.itemAnimator = DefaultItemAnimator()
                    binding.rvConta.isNestedScrollingEnabled = contas.count() > 3
                }

                if (cartoes.isEmpty()){ //se a lista tiver vazia, não tem cartão
                    semCartao()
                }
                else{
                    //passando a lista temp pro adapter
                    binding.rvCartao.adapter = CartaoAdapter(binding.root.context, cartoes, false)
                    binding.rvCartao.layoutManager = LinearLayoutManager(binding.root.context)
                    binding.rvCartao.itemAnimator = DefaultItemAnimator()
                    binding.rvCartao.isNestedScrollingEnabled = cartoes.count() > 2
                }
            } catch (e: Exception){
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }

        binding.ivMostrarSaldo.setOnClickListener { //acao de esconder o saldo na tela
            binding.ivMostrarSaldo.setImageResource(if (mostarSaldo) R.drawable.icon_olho else R.drawable.icon_olho_fechado)

            binding.rvConta.adapter = ContaAdapter(binding.root.context, contas, mostarSaldo)
            binding.rvConta.layoutManager = LinearLayoutManager(binding.root.context)
            binding.rvConta.itemAnimator = DefaultItemAnimator()

            binding.rvCartao.adapter = CartaoAdapter(binding.root.context, cartoes, mostarSaldo)
            binding.rvCartao.layoutManager = LinearLayoutManager(binding.root.context)
            binding.rvCartao.itemAnimator = DefaultItemAnimator()

            binding.tvSaldoGeral.text = if (mostarSaldo){
                binding.tvSaldoGeral.text.toString().replace("\\d".toRegex(), "*")
            }
            else{
                formato.format(saldoTotal)
            }

            mostarSaldo = !mostarSaldo
        }

        binding.btnGerenciarContas.setOnClickListener {
            startActivity(Intent(binding.root.context, ContaActivity::class.java))
        }

        binding.btnGerenciarCartoes.setOnClickListener {
            startActivity(Intent(binding.root.context, CartaoActivity::class.java))
        }

        binding.btnGerenciarCategorias.setOnClickListener {
            startActivity(Intent(binding.root.context, CategoriaActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main) {
                try {
                    ConexaoAPI.executar(binding.root.context) { api -> api.logout() }
                    TokenStorage.limpar(binding.root.context)
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                } catch (e: Exception){
                    Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        return binding.root
    }

    private fun semConta(){ //escondendo todas as views e mostrando as que informam que não tem conta
        for (i in 0..binding.clSaldoGeralHome.childCount){
            val v = binding.clSaldoGeralHome.getChildAt(i)
            if (v != null){
                v.visibility = View.GONE
            }
        }

        binding.tvMinhasContasSemConta.visibility = View.VISIBLE
        binding.ivSemConta.visibility = View.VISIBLE
        binding.tvNenhumaConta.visibility = View.VISIBLE
    }

    private fun semCartao(){ //escondendo todas as views e mostrando as que informam que não tem cartão
        for (i in 0..binding.clCartoesHome.childCount){
            val v = binding.clCartoesHome.getChildAt(i)
            if (v != null){
                v.visibility = View.GONE
            }
        }

        binding.tvNenhumCartao.visibility = View.VISIBLE
        binding.ivSemCartao.visibility = View.VISIBLE
        binding.tvMeusCartoes.visibility = View.VISIBLE
    }

    private fun fazerAnimacaoValores(views: ArrayList<View>){
        for (v in views){
            v.apply {
                alpha = 0f
                visibility = View.VISIBLE
                animate()
                    .alpha(1f)
                    .setDuration(300L)
                    .setListener(null)
            }
        }
    }

    private fun crossFadeAnimation(viewsLoading: ArrayList<View>, viewsValores: ArrayList<View>){
        fazerAnimacaoValores(viewsValores)
        for (v in viewsLoading){
            v.animate()
                .alpha(0f)
                .setDuration(300L)
                .setListener(object : AnimatorListenerAdapter(){
                    override fun onAnimationEnd(animation: Animator) {
                        v.visibility = View.GONE
                    }
                })
        }
    }
}