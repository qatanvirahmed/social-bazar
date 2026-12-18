package com.socialbazar.app.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import com.socialbazar.app.BuildConfig

/**
 * Central Firebase configuration strictly preserving live defaults:
 * - USE_FIREBASE_EMULATOR = false (default)
 * - REGION = "asia-southeast1" (Singapore)
 * - 50 MB PersistentCacheSettings for snappy offline-first reads
 */
object FirebaseConfig {
    const val REGION: String = "asia-southeast1"
    const val USE_FIREBASE_EMULATOR: Boolean = BuildConfig.USE_FIREBASE_EMULATOR
    private const val FIRESTORE_CACHE_BYTES: Long = 50L * 1024L * 1024L

    private var initialized = false

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    val functions: FirebaseFunctions by lazy { FirebaseFunctions.getInstance(REGION) }
    val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }

    @Synchronized
    fun ensureInitialized() {
        if (initialized) return
        val cacheSettings = PersistentCacheSettings.newBuilder()
            .setSizeBytes(FIRESTORE_CACHE_BYTES)
            .build()
        val settings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(cacheSettings)
            .build()
        firestore.firestoreSettings = settings

        if (USE_FIREBASE_EMULATOR) {
            auth.useEmulator("10.0.2.2", 9099)
            firestore.useEmulator("10.0.2.2", 8080)
            functions.useEmulator("10.0.2.2", 5001)
            storage.useEmulator("10.0.2.2", 9199)
        }
        initialized = true
    }
}
