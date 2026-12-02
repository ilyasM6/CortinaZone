package com.cortinazone.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cortinazone.app.ui.i18n.I18n
import com.cortinazone.app.ui.nav.CortinaNavHost
import com.cortinazone.app.ui.splash.SplashScreen
import com.cortinazone.app.ui.theme.CortinaTheme
import com.cortinazone.app.ui.update.UpdateDialog

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.load(this)
        enableEdgeToEdge()
        setContent {
            val lang = I18n.lang.value
            CompositionLocalProvider(
                LocalLayoutDirection provides if (lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                CortinaTheme {
                    val sizeClass = calculateWindowSizeClass(this)
                    val updates = (application as CortinaApp).container.updates
                    val updateState by updates.state.collectAsStateWithLifecycle()
                    val context = LocalContext.current
                    var showSplash by rememberSaveable { mutableStateOf(true) }

                    // Messages ponctuels (vérification manuelle, autorisation d'installation…).
                    LaunchedEffect(Unit) {
                        updates.events.collect { message ->
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }

                    // Vérification automatique dès la fin de l'écran de démarrage.
                    LaunchedEffect(showSplash) {
                        if (!showSplash) updates.check()
                    }

                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        CortinaNavHost(widthClass = sizeClass.widthSizeClass)
                    }

                    UpdateDialog(
                        state = updateState,
                        currentVersion = updates.currentVersionName,
                        onInstall = updates::download,
                        onInstallNow = updates::installReady,
                        onLater = updates::dismiss,
                        onIgnore = updates::ignoreCurrent,
                        onRetry = updates::download,
                    )
                }
            }
        }
    }
}
