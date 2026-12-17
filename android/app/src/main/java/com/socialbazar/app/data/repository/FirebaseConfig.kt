package com.socialbazar.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import com.socialbazar.app.BuildConfig

/**
 * Configures Firebase SDKs with:
 * 1. 50 MB Firestore offline persistence cache (cost optimization).
 * 2. Automatic Emulator Suite routing (`10.0.2.2`) in debug builds.
 */
object FirebaseConfig {
    private const val FIRESTORE_CACHE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB

    @Volatile
    private var initialized = false

    fun initialize() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return

            val firestore = FirebaseFirestore.getInstance()
            val cacheSettings = PersistentCacheSettings.newBuilder()
                .setSizeBytes(FIRESTORE_CACHE_SIZE_BYTES)
                .build()
            firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(cacheSettings)
                .build()

            if (BuildConfig.USE_FIREBASE_EMULATOR) {
                val host = BuildConfig.EMULATOR_HOST
                FirebaseAuth.getInstance().useEmulator(host, BuildConfig.AUTH_EMULATOR_PORT)
                firestore.useEmulator(host, BuildConfig.FIRESTORE_EMULATOR_PORT)
                FirebaseStorage.getInstance().useEmulator(host, BuildConfig.STORAGE_EMULATOR_PORT)
                FirebaseFunctions.getInstance("asia-southeast1")
                    .useEmulator(host, BuildConfig.FUNCTIONS_EMULATOR_PORT)
            }

            initialized = true
        }
    }
}
