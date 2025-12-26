package com.browniepoints.app.domain.usecase

import android.util.Log
import com.browniepoints.app.data.model.Notification
import com.browniepoints.app.data.model.NotificationType
import com.browniepoints.app.data.model.Transaction
import com.browniepoints.app.data.model.TransactionType
import com.browniepoints.app.data.model.User
import com.browniepoints.app.data.repository.InAppNotificationRepository
import com.browniepoints.app.data.repository.NotificationRepository
import com.browniepoints.app.data.repository.UserRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class InAppNotificationUseCase @Inject constructor(
    private val inAppNotificationRepository: InAppNotificationRepository,
    private val notificationRepository: NotificationRepository,
    private val userRepository: UserRepository
) {
    
    companion object {
        private const val TAG = "InAppNotificationUseCase"
    }

    /**
     * Creates a notification for received points (both in-app and push notification)
     */
    suspend fun createPointsReceivedNotification(
        transaction: Transaction,
        senderUser: User
    ): Result<Unit> {
        return try {
            Log.d(TAG, "Creating points received notification for transaction: ${transaction.id}")
            
            val absolutePoints = kotlin.math.abs(transaction.points)
            val notificationType = when (transaction.type) {
                TransactionType.GIVE -> NotificationType.POINTS_RECEIVED
                TransactionType.DEDUCT -> NotificationType.POINTS_DEDUCTED
            }
            
            val title = when (transaction.type) {
                TransactionType.GIVE -> "💝 Brownie Points Received!"
                TransactionType.DEDUCT -> "Brownie Points Deducted"
            }
            
            val message = when (transaction.type) {
                TransactionType.GIVE -> {
                    if (!transaction.message.isNullOrBlank()) {
                        "${senderUser.displayName} gave you $absolutePoints brownie point${if (absolutePoints > 1) "s" else ""}: \"${transaction.message}\""
                    } else {
                        "${senderUser.displayName} gave you $absolutePoints brownie point${if (absolutePoints > 1) "s" else ""}!"
                    }
                }
                TransactionType.DEDUCT -> {
                    if (!transaction.message.isNullOrBlank()) {
                        "${senderUser.displayName} deducted $absolutePoints brownie point${if (absolutePoints > 1) "s" else ""}. Reason: \"${transaction.message}\""
                    } else {
                        "${senderUser.displayName} deducted $absolutePoints brownie point${if (absolutePoints > 1) "s" else ""}."
                    }
                }
            }
            
            // Create in-app notification
            val notification = Notification(
                receiverId = transaction.receiverId,
                senderId = transaction.senderId,
                senderName = senderUser.displayName,
                senderPhotoUrl = senderUser.photoUrl,
                type = notificationType,
                title = title,
                message = message,
                points = transaction.points,
                transactionMessage = transaction.message,
                createdAt = transaction.timestamp
            )
            
            val inAppResult = inAppNotificationRepository.createNotification(notification)
            if (inAppResult.isFailure) {
                Log.e(TAG, "Failed to create in-app notification", inAppResult.exceptionOrNull())
                return inAppResult
            }
            
            // Send push notification
            Log.d(TAG, "Sending push notification to ${transaction.receiverId}")
            val pushData = mapOf(
                "type" to when (transaction.type) {
                    TransactionType.GIVE -> "points_received"
                    TransactionType.DEDUCT -> "points_deducted"
                },
                "transactionId" to transaction.id,
                "senderId" to transaction.senderId,
                "senderName" to senderUser.displayName,
                "points" to transaction.points.toString(),
                "message" to (transaction.message ?: "")
            )
            
            val pushResult = notificationRepository.sendNotification(
                receiverId = transaction.receiverId,
                title = title,
                message = message,
                data = pushData
            )
            
            if (pushResult.isFailure) {
                Log.w(TAG, "Failed to send push notification, but in-app notification was successful", pushResult.exceptionOrNull())
                // Don't fail the entire operation if push notification fails
            } else {
                Log.d(TAG, "Push notification sent successfully")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create points received notification", e)
            Result.failure(e)
        }
    }

    /**
     * Creates a notification for connection request (both in-app and push)
     */
    suspend fun createConnectionRequestNotification(
        receiverId: String,
        senderUser: User
    ): Result<Unit> {
        return try {
            Log.d(TAG, "Creating connection request notification")
            
            val title = "💕 Connection Request"
            val message = "${senderUser.displayName} wants to connect with you!"
            
            // Create in-app notification
            val notification = Notification(
                receiverId = receiverId,
                senderId = senderUser.uid,
                senderName = senderUser.displayName,
                senderPhotoUrl = senderUser.photoUrl,
                type = NotificationType.CONNECTION_REQUEST,
                title = title,
                message = message,
                createdAt = Timestamp.now()
            )
            
            val inAppResult = inAppNotificationRepository.createNotification(notification)
            if (inAppResult.isFailure) {
                Log.e(TAG, "Failed to create in-app connection request notification", inAppResult.exceptionOrNull())
                return inAppResult
            }
            
            // Send push notification
            Log.d(TAG, "Sending connection request push notification to $receiverId")
            val pushData = mapOf(
                "type" to "connection_request",
                "senderId" to senderUser.uid,
                "senderName" to senderUser.displayName
            )
            
            val pushResult = notificationRepository.sendNotification(
                receiverId = receiverId,
                title = title,
                message = message,
                data = pushData
            )
            
            if (pushResult.isFailure) {
                Log.w(TAG, "Failed to send connection request push notification", pushResult.exceptionOrNull())
            } else {
                Log.d(TAG, "Connection request push notification sent successfully")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create connection request notification", e)
            Result.failure(e)
        }
    }

    /**
     * Creates a notification for connection accepted (both in-app and push)
     */
    suspend fun createConnectionAcceptedNotification(
        receiverId: String,
        senderUser: User
    ): Result<Unit> {
        return try {
            Log.d(TAG, "Creating connection accepted notification")
            
            val title = "🎉 Connection Accepted!"
            val message = "${senderUser.displayName} accepted your connection request. You can now exchange brownie points! 💝"
            
            // Create in-app notification
            val notification = Notification(
                receiverId = receiverId,
                senderId = senderUser.uid,
                senderName = senderUser.displayName,
                senderPhotoUrl = senderUser.photoUrl,
                type = NotificationType.CONNECTION_ACCEPTED,
                title = title,
                message = message,
                createdAt = Timestamp.now()
            )
            
            val inAppResult = inAppNotificationRepository.createNotification(notification)
            if (inAppResult.isFailure) {
                Log.e(TAG, "Failed to create in-app connection accepted notification", inAppResult.exceptionOrNull())
                return inAppResult
            }
            
            // Send push notification
            Log.d(TAG, "Sending connection accepted push notification to $receiverId")
            val pushData = mapOf(
                "type" to "connection_accepted",
                "senderId" to senderUser.uid,
                "senderName" to senderUser.displayName
            )
            
            val pushResult = notificationRepository.sendNotification(
                receiverId = receiverId,
                title = title,
                message = message,
                data = pushData
            )
            
            if (pushResult.isFailure) {
                Log.w(TAG, "Failed to send connection accepted push notification", pushResult.exceptionOrNull())
            } else {
                Log.d(TAG, "Connection accepted push notification sent successfully")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create connection accepted notification", e)
            Result.failure(e)
        }
    }

    /**
     * Creates a general notification (for use by other services)
     */
    suspend fun createNotification(notification: Notification): Result<Unit> {
        return inAppNotificationRepository.createNotification(notification)
    }
    
    /**
     * Gets real-time notifications for a user
     */
    fun getNotificationsForUser(userId: String): Flow<List<Notification>> {
        return inAppNotificationRepository.getNotificationsForUser(userId)
    }

    /**
     * Gets unread notifications count for a user
     */
    fun getUnreadNotificationsCount(userId: String): Flow<Int> {
        return inAppNotificationRepository.getUnreadNotificationsCount(userId)
    }

    /**
     * Marks a notification as read
     */
    suspend fun markNotificationAsRead(notificationId: String): Result<Unit> {
        return inAppNotificationRepository.markNotificationAsRead(notificationId)
    }

    /**
     * Marks all notifications as read for a user
     */
    suspend fun markAllNotificationsAsRead(userId: String): Result<Unit> {
        return inAppNotificationRepository.markAllNotificationsAsRead(userId)
    }

    /**
     * Deletes a notification
     */
    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        return inAppNotificationRepository.deleteNotification(notificationId)
    }
}