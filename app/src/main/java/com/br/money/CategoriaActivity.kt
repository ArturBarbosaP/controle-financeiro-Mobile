package com.br.money

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.br.money.adapters.GerenciarCategoriasAdapter
import com.br.money.database.ConexaoAPI
import com.br.money.databinding.ActivityCategoriaBinding
import com.br.money.models.CategoriaModel
import com.google.android.material.snackbar.Snackbar
import com.skydoves.colorpickerview.flag.BubbleFlag
import com.skydoves.colorpickerview.flag.FlagMode
import com.skydoves.colorpickerview.listeners.ColorListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.core.graphics.toColorInt
import kotlinx.coroutines.awaitAll

class CategoriaActivity : AppCompatActivity() {
    //binding pros campos
    private lateinit var binding: ActivityCategoriaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCategoriaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //variáveis
        var recyclerViewY = 0
        val keyboard: InputMethodManager = getSystemService(InputMethodManager::class.java) //controle do teclado
        var categoriaId = 0
        var categoriaCor = ""

        val bubbleFlag = BubbleFlag(this)
        bubbleFlag.flagMode = FlagMode.ALWAYS
        binding.colorPicker.flagView = bubbleFlag
        binding.colorPicker.attachBrightnessSlider(binding.brightnessSlideBar)

        binding.vwFundo.visibility = View.GONE
        binding.vwColorPicker.visibility = View.GONE
        binding.vwCorSelecionada.visibility = View.GONE
        binding.etCorSelecionada.visibility = View.GONE
        binding.colorPicker.visibility = View.INVISIBLE
        binding.brightnessSlideBar.visibility = View.INVISIBLE

        lifecycleScope.launch(Dispatchers.Main) {
            try {
                val categoriasDeferred = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.getCategorias() } }
                val categorias = categoriasDeferred.await()!!

                val categoriaAdapter = GerenciarCategoriasAdapter(binding.root.context, categorias)
                binding.rvMinhasCategorias.adapter = categoriaAdapter
                binding.rvMinhasCategorias.layoutManager = LinearLayoutManager(binding.root.context)
                binding.rvMinhasCategorias.itemAnimator = DefaultItemAnimator()

                categoriaAdapter.onItemClick = {
                    val point = IntArray(2)
                    binding.rvMinhasCategorias.getLocationOnScreen(point)
                    recyclerViewY = point[1]

                    categoriaId = it.id
                    categoriaCor = it.cor

                    binding.etIdCategoria.setText(categoriaId.toString())
                    binding.etNome.setText(it.nome)
                    binding.etTipo.setText(it.tipo)
                    binding.btnCor.backgroundTintList = ColorStateList.valueOf(stringToCor(it.cor))
                    binding.colorPicker.setInitialColor(stringToCor(it.cor))

                    ObjectAnimator.ofFloat(binding.rvMinhasCategorias, View.Y, display.height.toFloat() + 100f).apply {
                        duration = 400
                        start()
                    }

                    ObjectAnimator.ofFloat(binding.tvDescricaoCategoria, View.ALPHA, 1f, 0f).apply{
                        duration = 300
                        start()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(binding.root.context, e.message, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnVoltar.setOnClickListener {
            limpar(it)
            ObjectAnimator.ofFloat(binding.rvMinhasCategorias, View.Y, recyclerViewY.toFloat()).apply {
                duration = 400
                start()
            }

            ObjectAnimator.ofFloat(binding.tvDescricaoCategoria, View.ALPHA, 0f, 1f).apply{
                duration = 300
                start()
            }
        }

        binding.btnCor.setOnClickListener {
            mostrarFundo()
        }

        binding.colorPicker.setColorListener(object : ColorListener {
            override fun onColorSelected(color: Int, fromUser: Boolean) {
                categoriaCor = corToString(color)
                binding.btnCor.backgroundTintList = ColorStateList.valueOf(color)
                binding.vwCorSelecionada.backgroundTintList = ColorStateList.valueOf(color)
                binding.etCorSelecionada.setText(categoriaCor)
            }
        })

        binding.btnAlterar.setOnClickListener {
            binding.btnAlterar.isEnabled = false
            try {
                val categoriaUpdate = CategoriaModel().apply {
                    id = categoriaId
                    cor = categoriaCor
                    nome = binding.etNome.text.toString()
                    tipo = binding.etTipo.text.toString()
                }

                lifecycleScope.launch(Dispatchers.Main){
                    val resp = async(Dispatchers.IO) { ConexaoAPI.executar(binding.root.context) { api -> api.updateCategoria(categoriaId, categoriaUpdate) } }
                    awaitAll(resp)

                    Snackbar.make(binding.root, "Categoria alterada com sucesso!", Snackbar.LENGTH_SHORT)
                        .setBackgroundTint(this@CategoriaActivity.getColor(R.color.verdeDestaque))
                        .setTextColor(this@CategoriaActivity.getColor(R.color.cinzaFundo))
                        .show()
                    delay(1500)
                    limpar(binding.root)
                    finish()
                }
            }
            catch (ex: Exception){
                exibirErro(binding.root, "Erro ao alterar categoria: ${ex.message}", Snackbar.LENGTH_LONG)
                binding.btnAlterar.isEnabled = true
            }
        }

        binding.main.setOnClickListener {
            limparFoco()
            keyboard.hideSoftInputFromWindow(binding.root.windowToken, 0)
        }

        binding.root.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(
            DISPATCH_MODE_STOP
        ){
            override fun onProgress(
                p0: WindowInsets,
                p1: MutableList<WindowInsetsAnimation>
            ): WindowInsets {return p0}

            override fun onEnd(animation: WindowInsetsAnimation) {
                super.onEnd(animation)
                val keyboardShowing = window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime())
                if (!keyboardShowing)
                    limparFoco()
            }
        })

        binding.vwFundo.setOnClickListener {
            binding.etCorSelecionada.clearFocus()
            sumirFundo()
        }
    }

    private fun sumirFundo(){
        for (v in listOf(binding.vwFundo, binding.vwColorPicker, binding.vwCorSelecionada, binding.etCorSelecionada, binding.colorPicker, binding.brightnessSlideBar)){
            v.animate()
                .alpha(0f)
                .setDuration(100L)
                .setListener(object : AnimatorListenerAdapter(){
                    override fun onAnimationEnd(animation: Animator) {
                        v.visibility = if (v == binding.colorPicker || v == binding.brightnessSlideBar) View.INVISIBLE else View.GONE
                    }
                })
        }
    }

    private fun mostrarFundo(){
        for (v in listOf(binding.vwFundo, binding.vwColorPicker, binding.vwCorSelecionada, binding.etCorSelecionada, binding.brightnessSlideBar, binding.colorPicker)){
            v.apply {
                alpha = 0f
                visibility = View.VISIBLE
                animate()
                    .alpha(1f)
                    .setDuration(100L)
                    .setListener(null)
            }
        }
    }

    private fun limpar(view: View){
        binding.etIdCategoria.text.clear()
        binding.etNome.text.clear()
        binding.etTipo.text.clear()
        binding.btnCor.backgroundTintList = ColorStateList.valueOf(view.context.getColor(R.color.verdeBtns))
    }

    private fun limparFoco(){
        binding.etIdCategoria.clearFocus()
        binding.etTipo.clearFocus()
        binding.etNome.clearFocus()
        binding.etCorSelecionada.clearFocus()
    }

    private fun corToString(cor: Int) : String{
        return String.format("#%06X", (0xFFFFFF and cor))
    }

    private fun stringToCor(cor: String) : Int{
        return cor.toColorInt()
    }

    private fun exibirErro(view: View, msg: String, duration: Int){ //exibindo erro na tela
        Snackbar.make(view, msg, duration)
            .setBackgroundTint(view.context.getColor(R.color.corErro))
            .setTextColor(Color.WHITE)
            .show()
    }
}