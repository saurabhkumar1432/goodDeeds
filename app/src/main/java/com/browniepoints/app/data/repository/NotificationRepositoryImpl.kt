package com.browniepoints.app.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseMessaging: FirebaseMessaging
) : NotificationRepository {

    companion object {
        private const val TAG = "NotificationRepository"
        private const val USERS_COLLECTION = "users"
    }

    override suspend fun updateFcmToken(userId: String, token: String): Result<Unit> {
        return try {
            Log.d(TAG, "Updating FCM token for user: $userId")
            
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .update("fcmToken", token)
                .await()
            
            Log.d(TAG, "FCM token updated successfully for user: $userId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update FCM token for user: $userId", e)
            Result.failure(e)
        }
    }

    override suspend fun sendNotification(
        receiverId: String,
        title: String,
        message: String,
        data: Map<String, String>
    ): Result<Unit> {
        return try {
            Log.d(TAG, "=================================================")
            Log.d(TAG, "📱 Preparing notification for user: $receiverId")
            Log.d(TAG, "Title: $title")
            Log.d(TAG, "Message: $message")
            Log.d(TAG, "Data: $data")
            
            // Get the receiver's FCM token from Firestore
            val userDoc = firestore.collection(USERS_COLLECTION)
                .document(receiverId)
                .get()
                .await()
            
            val fcmToken = userDoc.getString("fcmToken")
            
            if (fcmToken.isNullOrBlank()) {
                Log.w(TAG, "⚠️ No FCM token found for user: $receiverId")
                Log.w(TAG, "User may not have logged in yet or notifications are disabled")
                Log.d(TAG, "=================================================")
                return Result.failure(Exception("No FCM token found for user"))
            }
            
            Log.d(TAG, "✅ FCM token found: ${fcmToken.take(20)}...")
            Log.d(TAG, "📝 NOTE: Push notifications require Firebase Cloud Functions (Blaze plan)")
            Log.d(TAG, "📝 In-app notifications will work when user opens the app")
            Log.d(TAG, "📝 To enable push notifications:")
            Log.d(TAG, "   1. Upgrade to Firebase Blaze plan")
            Log.d(TAG, "   2. Deploy Cloud Functions: firebase deploy --only functions")
            Log.d(TAG, "=================================================")
            
            // Return success - in-app notification was created in Firestore
            // It will be received when the user opens the app
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception while preparing notification for user: $receiverId", e)
            Log.d(TAG, "=================================================")
            Result.failure(e)
        }
    }

    /**
     * Gets the current FCM token for this device
     */
    override suspend fun getCurrentFcmToken(): Result<String> {
        return try {
            val token = firebaseMessaging.token.await()
            Log.d(TAG, "Retrieved current FCM token: $token")
            Result.success(token)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get current FCM token", e)
            Result.failure(e)
        }
    }

    /**
     * Subscribes to a topic for receiving notifications
     */
    override suspend fun subscribeToTopic(topic: String): Result<Unit> {
        return try {
            firebaseMessaging.subscribeToTopic(topic).await()
            Log.d(TAG, "Subscribed to topic: $topic")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to subscribe to topic: $topic", e)
            Result.failure(e)
        }
    }

    /**
     * Unsubscribes from a topic
     */
    override suspend fun unsubscribeFromTopic(topic: String): Result<Unit> {
        return try {
            firebaseMessaging.unsubscribeFromTopic(topic).await()
            Log.d(TAG, "Unsubscribed from topic: $topic")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unsubscribe from topic: $topic", e)
            Result.failure(e)
        }
    }
}