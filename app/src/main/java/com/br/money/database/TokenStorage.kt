package com.br.money.database

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "money_prefs")

object  TokenStorage {
    private val KEY_TOKEN = stringPreferencesKey("token")

    suspend fun salvar(context: Context, token: String){
        context.dataStore.edit {
            it[KEY_TOKEN] = token
        }
    }

    suspend fun obter(context: Context): String? {
        return context.dataStore.data
            .map { prefs -> prefs[KEY_TOKEN] }
            .first()
    }

    suspend fun limpar(context: Context) {
        context.dataStore.edit {
            it.remove(KEY_TOKEN)
        }
    }
}