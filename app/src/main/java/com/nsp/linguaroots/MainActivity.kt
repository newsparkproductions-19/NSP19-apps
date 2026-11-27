package com.nsp.linguaroots

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import com.nsp.linguaroots.ui.theme.LocalAppBrush
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nsp.linguaroots.ui.LinguaRootsApp
import com.nsp.linguaroots.ui.theme.LinguaTheme

class MainActivity : ComponentActivity() {
    /** Applies the app language chosen in Settings before anything is drawn. */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.nsp.linguaroots.data.UiLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            val config by vm.config.collectAsStateWithLifecycle()
            val user by vm.user.collectAsStateWithLifecycle()
            LinguaTheme(config, user.themeMode, user.colors) {
                // The background may be a gradient, so it is painted here and everything above is transparent.
                Box(Modifier.fillMaxSize().background(LocalAppBrush.current)) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
                        LinguaRootsApp(vm)
                    }
                }
            }
        }
    }
}
