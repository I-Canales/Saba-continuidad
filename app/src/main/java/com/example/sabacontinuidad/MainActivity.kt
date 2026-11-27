package com.example.sabacontinuidad

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.sabacontinuidad.data.local.AppDatabase
import com.example.sabacontinuidad.data.local.PreferenciaTemaEntity
import com.example.sabacontinuidad.ui.configuraciones.ModoTema
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import com.example.sabacontinuidad.data.SupabaseClientProvider
import com.example.sabacontinuidad.navigation.AppNavigation
import com.example.sabacontinuidad.ui.configuraciones.PreferenciaTema
import com.example.sabacontinuidad.ui.configuraciones.usaTemaOscuro
import com.example.sabacontinuidad.ui.theme.SabaContinuidadTheme
import com.example.sabacontinuidad.viewmodel.AuthViewModel
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manejarDeeplink(intent)

        setContent {
            val dao = remember { AppDatabase.obtener(applicationContext).preferenciaTemaDao() }
            val modos = remember(dao) {
                dao.observarModo()
                    .onStart {
                        val anterior = PreferenciaTema(applicationContext).leer()
                        dao.inicializar(PreferenciaTemaEntity(modo = anterior.name))
                    }
                    .map { valor ->
                        ModoTema.entries.firstOrNull { it.name == valor } ?: ModoTema.SISTEMA
                    }
            }
            val guardado by modos.collectAsState(initial = null)
            val modo = guardado ?: return@setContent

            SabaContinuidadTheme(darkTheme = modo.usaTemaOscuro()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        authVm = authViewModel,
                        modo = modo,
                        alElegirModo = { nuevo ->
                            lifecycleScope.launch {
                                dao.guardar(PreferenciaTemaEntity(modo = nuevo.name))
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        manejarDeeplink(intent)
    }

    private fun manejarDeeplink(intent: Intent) {
        val uri = intent.data ?: return

        if (uri.scheme != "saba" || uri.host != "login") return

        SupabaseClientProvider.client.handleDeeplinks(
            intent = intent,
            onError = { error ->
                authViewModel.reportarErrorLogin(error.message)
            }
        )
    }
}