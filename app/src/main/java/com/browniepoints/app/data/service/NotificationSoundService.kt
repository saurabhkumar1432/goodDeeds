package com.browniepoints.app.data.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.browniepoints.app.data.model.NotificationType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for handling notification sounds and haptic feedback
 * Provides romantic and delightful audio/haptic experiences for couple interactions
 */
@Singleton
class NotificationSoundService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "NotificationSoundService"
    }

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private var mediaPlayer: MediaPlayer? = null

    /**
     * Plays notification alert based on the alert settings
     */
    fun playNotificationAlert(alert: NotificationAlert) {
        Log.d(TAG, "Playing notification alert for type: ${alert.type}")

        if (alert.shouldVibrate) {
            vibrateForType(alert.type)
        }

        if (alert.shouldPlaySound) {
            playSoundForType(alert.type)
        }
    }

    /**
     * Plays appropriate vibration pattern for notification type
     */
    private fun vibrateForType(type: NotificationType) {
        try {
            val pattern = when (type) {
                NotificationType.POINTS_RECEIVED -> {
                    // Happy, celebratory pattern: short-short-long 💝
                    longArrayOf(0, 100, 50, 100, 50, 300)
                }
                NotificationType.POINTS_DEDUCTED -> {
                    // Gentle, understanding pattern: medium 💕
                    longArrayOf(0, 200)
                }
                NotificationType.CONNECTION_REQUEST -> {
                    // Exciting pattern: pulsing 💕💕
                    longArrayOf(0, 150, 100, 150, 100, 150)
                }
                NotificationType.CONNECTION_ACCEPTED -> {
                    // Celebratory pattern: quick bursts 🎉
                    longArrayOf(0, 50, 50, 50, 50, 50, 50, 200)
                }
                NotificationType.TIMEOUT_REQUESTED,
                NotificationType.TIMEOUT_PARTNER_REQUEST -> {
                    // Gentle reminder pattern: soft pulse 💭
                    longArrayOf(0, 300, 200, 300)
                }
                NotificationType.TIMEOUT_EXPIRED -> {
                    // Notification pattern: double tap ⏰
                    longArrayOf(0, 200, 100, 200)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitudes = when (type) {
                    NotificationType.POINTS_RECEIVED -> 
                        intArrayOf(0, 150, 0, 150, 0, 255) // Build up excitement
                    NotificationType.CONNECTION_ACCEPTED -> 
                        intArrayOf(0, 200, 0, 200, 0, 200, 0, 255) // Celebratory
                    else -> 
                        intArrayOf(0, *IntArray(pattern.size - 1) { 200 }) // Moderate
                }

                val effect = VibrationEffect.createWaveform(pattern, amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }

            Log.d(TAG, "Vibration played for type: $type")
        } catch (e: Exception) {
            Log.e(TAG, "Error playing vibration", e)
        }
    }

    /**
     * Plays appropriate sound for notification type
     * Uses system notification sound for pleasant, non-intrusive alerts
     */
    private fun playSoundForType(type: NotificationType) {
        try {
            // Release any existing media player
            releaseMediaPlayer()

            // Get appropriate notification sound
            val soundUri = when (type) {
                NotificationType.POINTS_RECEIVED,
                NotificationType.CONNECTION_ACCEPTED -> {
                    // Use pleasant notification sound for positive events
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                NotificationType.CONNECTION_REQUEST -> {
                    // Use notification sound for requests
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                else -> {
                    // Use softer notification sound for other types
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
            }

            // Create and configure media player
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build()
                )

                setDataSource(context, soundUri)
                
                // Set volume based on notification type
                val volume = when (type) {
                    NotificationType.POINTS_RECEIVED,
                    NotificationType.CONNECTION_ACCEPTED -> 0.8f // Slightly louder for celebrations
                    NotificationType.CONNECTION_REQUEST -> 0.7f // Moderate for requests
                    else -> 0.6f // Softer for other notifications
                }
                setVolume(volume, volume)

                // Auto-release when done
                setOnCompletionListener { player ->
                    player.release()
                    mediaPlayer = null
                }

                setOnErrorListener { player, _, _ ->
                    Log.e(TAG, "Error playing notification sound")
                    player.release()
                    mediaPlayer = null
                    false
                }

                prepare()
                start()
            }

            Log.d(TAG, "Sound played for type: $type")
        } catch (e: Exception) {
            Log.e(TAG, "Error playing notification sound", e)
            releaseMediaPlayer()
        }
    }

    /**
     * Releases the media player resources
     */
    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing media player", e)
        }
    }

    /**
     * Cancels any ongoing vibration
     */
    fun cancelVibration() {
        try {
            vibrator.cancel()
        } catch (e: Exception) {
            Log.e(TAG, "Error canceling vibration", e)
        }
    }

    /**
     * Stops any playing sound and releases resources
     */
    fun cleanup() {
        releaseMediaPlayer()
        cancelVibration()
    }
}
