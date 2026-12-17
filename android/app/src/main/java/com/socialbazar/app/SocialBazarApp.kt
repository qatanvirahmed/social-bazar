package com.socialbazar.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.socialbazar.app.data.repository.FirebaseConfig

class SocialBazarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Configure Firebase Emulators (debug) and 50 MB Firestore offline persistence cache
        FirebaseConfig.initialize()
        // Initialize AdMob SDK
        MobileAds.initialize(this)
    }
}
