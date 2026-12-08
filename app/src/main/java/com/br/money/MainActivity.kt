package com.br.money

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var fragmentAberto: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        enableEdgeToEdge()

        fragmentAberto = "Home" //inicializando com o fragmento home

        bottomNavigationView = findViewById(R.id.bottom_navigation)
        val btnAdd = findViewById<FloatingActionButton>(R.id.btnAdd)

        btnAdd.setOnClickListener { //adicionar lancamento
            val intent = Intent(this, AddLancamentosActivity::class.java)
            startActivity(intent)
        }

        bottomNavigationView.setOnItemSelectedListener { //quando selecionar algum campo da navegação, mudar a tela e a string de controle de qual tela esta exibindo
            menuItem ->
            when(menuItem.itemId){
                R.id.bottom_home ->{
                    replaceFragment(HomeFragment())
                    fragmentAberto = "Home"
                    true
                }
                R.id.bottom_lancamentos ->{
                    replaceFragment(LancamentosFragment())
                    fragmentAberto = "Lancamentos"
                    true
                }
                R.id.bottom_grafico ->{
                    replaceFragment(GraficoFragment())
                    fragmentAberto = "Grafico"
                    true
                }
                R.id.bottom_pesquisar ->{
                    replaceFragment(PesquisarFragment())
                    fragmentAberto = "Pesquisar"
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() { //quando a tela voltar a ser exibida, atualizar com o fragmento que estava sendo exibido antes
        super.onResume()
        when (fragmentAberto){
            "Home" -> replaceFragment(HomeFragment())
            "Lancamentos" -> replaceFragment(LancamentosFragment())
            "Grafico" -> replaceFragment(GraficoFragment())
            "Pesquisar" -> replaceFragment(PesquisarFragment())
        }
    }

    private fun replaceFragment(fragment: Fragment){ //mudando o fragmento na tela
        val transicao = supportFragmentManager.beginTransaction()
        when (fragment){
            is HomeFragment -> {
                if (fragmentAberto != "Home"){
                    transicao.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
                }
            }
            is PesquisarFragment -> {
                if (fragmentAberto != "Pesquisar"){
                    transicao.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                }
            }
            is LancamentosFragment -> {
                if (fragmentAberto != "Lancamentos"){
                    when (fragmentAberto){
                        "Home" -> transicao.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                        else -> transicao.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
                    }
                }
            }
            is GraficoFragment -> {
                if (fragmentAberto != "Grafico"){
                    when (fragmentAberto){
                        "Home" -> transicao.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                        "Lancamentos" -> transicao.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                        "Pesquisar" -> transicao.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
                    }
                }
            }
        }
        transicao.replace(R.id.frame_container, fragment)
        transicao.commit()
    }
}