package com.browniepoints.app

import android.app.Application
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class BrowniePointsApplication : Application() {
    
    companion object {
        private const val TAG = "BrowniePointsApp"
    }
    
    override fun onCreate() {
        super.onCreate()
        
        Log.d(TAG, "Application starting...")
        
        // Configure Firestore for optimal offline persistence
        configureFirestore()
        
        // Log FCM token for testing
        logFcmToken()
    }
    
    private fun configureFirestore() {
        val firestore = FirebaseFirestore.getInstance()
        
        // Enhanced Firestore settings for better offline experience
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
            .build()
        
        firestore.firestoreSettings = settings
        Log.d(TAG, "Firestore configured successfully")
    }
    
    private fun logFcmToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                Log.d(TAG, "═══════════════════════════════════════")
                Log.d(TAG, "FCM Token for testing:")
                Log.d(TAG, token)
                Log.d(TAG, "═══════════════════════════════════════")
            } else {
                Log.e(TAG, "Failed to get FCM token", task.exception)
            }
        }
    }
}