package com.orcaconfort.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.orcaconfort.app.ui.navigation.OrcaConfortNavHost
import com.orcaconfort.app.ui.theme.BackgroundGray
import com.orcaconfort.app.ui.theme.OrcaConfortTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OrcaConfortTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = BackgroundGray
                ) { innerPadding ->
                    OrcaConfortNavHost(
                        modifier = Modifier
                            .padding(innerPadding)
                            // Consome os insets já aplicados pelo Scaffold (ex.: barra de navegação).
                            // Sem isso, o imePadding das telas soma o inset do teclado ao da barra,
                            // deixando um vão entre os botões e o teclado.
                            .consumeWindowInsets(innerPadding)
                    )
                }
            }
        }
    }
}
