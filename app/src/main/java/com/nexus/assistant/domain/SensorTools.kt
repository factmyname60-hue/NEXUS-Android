package com.nexus.assistant.domain

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.log10
import kotlin.math.sqrt

object SensorTools {

    fun hasSensor(context: Context, type: Int): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sm.getDefaultSensor(type) != null
    }

    private fun readSensor(context: Context, type: Int, samples: Int, waitMs: Long): FloatArray? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(type) ?: return null
        val thread = HandlerThread("nexus-sensor")
        thread.start()
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<FloatArray>(1)
        val count = AtomicInteger(0)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                holder[0] = event.values.clone()
                if (count.incrementAndGet() >= samples) latch.countDown()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME, Handler(thread.looper))
        try {
            latch.await(waitMs, TimeUnit.MILLISECONDS)
        } finally {
            sm.unregisterListener(listener)
            thread.quitSafely()
        }
        return holder[0]
    }

    fun azimuth(context: Context): Float? {
        val v = readSensor(context, Sensor.TYPE_ROTATION_VECTOR, 8, 1000) ?: return null
        val rotation = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(rotation, v)
        SensorManager.getOrientation(rotation, orientation)
        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
        return (deg + 360f) % 360f
    }

    fun stepCounter(context: Context): Long {
        val v = readSensor(context, Sensor.TYPE_STEP_COUNTER, 1, 1500) ?: return -1L
        return v[0].toLong()
    }

    fun noiseDbfs(context: Context): Double? {
        val rate = 16000
        val min = AudioRecord.getMinBufferSize(
            rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (min <= 0) return null
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(min, 16000)
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return null
        }
        val buf = ShortArray(8000)
        var total = 0
        try {
            rec.startRecording()
            val end = System.currentTimeMillis() + 1500
            while (total < buf.size && System.currentTimeMillis() < end) {
                val n = rec.read(buf, total, buf.size - total)
                if (n <= 0) break
                total += n
            }
            rec.stop()
        } catch (e: Exception) {
            total = 0
        } finally {
            rec.release()
        }
        if (total < 2000) return null
        var sum = 0.0
        for (i in 0 until total) {
            val s = buf[i].toDouble()
            sum += s * s
        }
        val rms = sqrt(sum / total)
        if (rms < 1.0) return -90.0
        return 20.0 * log10(rms / 32768.0)
    }
}
