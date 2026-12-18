package com.socialbazar.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.navigation.SocialBazarNavHost
import com.socialbazar.app.ui.theme.BrandTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = BazarRepository()
        setContent {
            BrandTheme {
                SocialBazarNavHost(repository = repository)
            }
        }
    }
}
