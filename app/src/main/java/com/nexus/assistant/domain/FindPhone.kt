package com.nexus.assistant.domain

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper

object FindPhone {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var active = false
    private var torchOn = false
    private var savedVolume = -1
    private var appContext: Context? = null

    private val blink = object : Runnable {
        override fun run() {
            if (!active) return
            torchOn = !torchOn
            setTorch(torchOn)
            handler.postDelayed(this, 450)
        }
    }

    private val autoStop = Runnable { stop() }

    fun isActive(): Boolean = active

    private fun flashId(ctx: Context): String? {
        return try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun setTorch(on: Boolean) {
        val ctx = appContext ?: return
        val id = flashId(ctx) ?: return
        try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.setTorchMode(id, on)
        } catch (e: Exception) {
        }
    }

    private fun restoreVolume() {
        val ctx = appContext ?: return
        if (savedVolume < 0) return
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0)
        } catch (e: Exception) {
        }
        savedVolume = -1
    }

    fun start(context: Context): Boolean {
        if (active) return true
        val app = context.applicationContext
        appContext = app
        val am = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
        try {
            am.setStreamVolume(
                AudioManager.STREAM_ALARM,
                am.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )
        } catch (e: Exception) {
        }
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(app, uri)
            mp.isLooping = true
            mp.prepare()
            mp.start()
        } catch (e: Exception) {
            try {
                mp.release()
            } catch (x: Exception) {
            }
            restoreVolume()
            return false
        }
        player = mp
        active = true
        handler.post(blink)
        handler.postDelayed(autoStop, 60_000)
        return true
    }

    fun stop() {
        handler.removeCallbacks(blink)
        handler.removeCallbacks(autoStop)
        val p = player
        player = null
        if (p != null) {
            try {
                p.stop()
            } catch (e: Exception) {
            }
            try {
                p.release()
            } catch (e: Exception) {
            }
        }
        if (active) {
            setTorch(false)
            restoreVolume()
        }
        active = false
        torchOn = false
    }
}
