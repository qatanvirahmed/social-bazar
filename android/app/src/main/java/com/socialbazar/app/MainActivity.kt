package com.socialbazar.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.facebook.CallbackManager
import com.socialbazar.app.ui.navigation.SocialBazarNavGraph
import com.socialbazar.app.ui.theme.SocialBazarTheme

/**
 * Extends AppCompatActivity (rather than ComponentActivity) so that
 * AppCompatDelegate.setApplicationLocales() works seamlessly across Android versions.
 */
class MainActivity : AppCompatActivity() {

    val facebookCallbackManager: CallbackManager by lazy { CallbackManager.Factory.create() }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SocialBazarTheme {
                SocialBazarNavGraph(facebookCallbackManager = facebookCallbackManager)
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        facebookCallbackManager.onActivityResult(requestCode, resultCode, data)
        super.onActivityResult(requestCode, resultCode, data)
    }
}
