package com.taskapp.alarms

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

class AlarmSoundManager(private val context: Context) {
    
    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var stopSoundRunnable: Runnable? = null
    
    companion object {
        private const val TAG = "AlarmSoundManager"
        private const val ALARM_DURATION_MS = 30000L // 30 seconds
    }
    
    fun playAlarmSound() {
        Log.d(TAG, "Starting alarm sound...")
        
        try {
            stopAlarmSound() // Stop any existing sound
            
            val alarmUri = getAlarmSoundUri()
            Log.d(TAG, "Using alarm URI: $alarmUri")
            
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, alarmUri)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setAudioStreamType(AudioManager.STREAM_ALARM)
                }
                
                isLooping = true
                
                setOnPreparedListener { mp ->
                    Log.d(TAG, "MediaPlayer prepared, starting playback")
                    mp.start()
                    
                    // Auto-stop after 30 seconds
                    stopSoundRunnable = Runnable {
                        Log.d(TAG, "Auto-stopping alarm sound after timeout")
                        stopAlarmSound()
                    }
                    handler.postDelayed(stopSoundRunnable!!, ALARM_DURATION_MS)
                }
                
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    tryFallbackSound()
                    true
                }
                
                prepareAsync()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up MediaPlayer", e)
            tryFallbackSound()
        }
    }
    
    private fun tryFallbackSound() {
        Log.d(TAG, "Trying fallback sound method...")
        try {
            val ringtone = RingtoneManager.getRingtone(context, getAlarmSoundUri())
            ringtone?.play()
            Log.d(TAG, "Fallback ringtone started")
            
            // Stop ringtone after 10 seconds
            handler.postDelayed({
                ringtone?.stop()
                Log.d(TAG, "Fallback ringtone stopped")
            }, 10000)
            
        } catch (e: Exception) {
            Log.e(TAG, "Fallback sound also failed", e)
        }
    }
    
    private fun getAlarmSoundUri(): Uri {
        // Try multiple alarm sound sources
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (alarmUri != null) {
            Log.d(TAG, "Using default alarm URI")
            return alarmUri
        }
        
        val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (notificationUri != null) {
            Log.d(TAG, "Using notification URI as fallback")
            return notificationUri
        }
        
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        Log.d(TAG, "Using ringtone URI as final fallback")
        return ringtoneUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)!!
    }
    
    fun stopAlarmSound() {
        Log.d(TAG, "Stopping alarm sound...")
        
        stopSoundRunnable?.let { handler.removeCallbacks(it) }
        stopSoundRunnable = null
        
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
                Log.d(TAG, "MediaPlayer stopped and released")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping MediaPlayer", e)
            }
        }
        mediaPlayer = null
    }
    
    fun checkAudioSettings(): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        val alarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val maxAlarmVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val notificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        val maxNotificationVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)
        
        val ringerMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_NORMAL -> "Normal"
            else -> "Unknown"
        }
        
        val info = """
            Audio Settings:
            - Ringer Mode: $ringerMode
            - Alarm Volume: $alarmVolume/$maxAlarmVolume (${(alarmVolume * 100 / maxAlarmVolume)}%)
            - Notification Volume: $notificationVolume/$maxNotificationVolume (${(notificationVolume * 100 / maxNotificationVolume)}%)
        """.trimIndent()
        
        Log.d(TAG, info)
        return info
    }
}