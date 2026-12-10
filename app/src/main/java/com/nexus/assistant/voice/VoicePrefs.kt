package com.nexus.assistant.voice

import android.content.Context

object VoicePrefs {
    private fun p(c: Context) =
        c.applicationContext.getSharedPreferences("nexus_voice", Context.MODE_PRIVATE)

    fun voiceName(c: Context): String = p(c).getString("voice", "") ?: ""
    fun pitch(c: Context): Float = p(c).getFloat("pitch", 1.0f)

    fun setVoice(c: Context, name: String) {
        p(c).edit().putString("voice", name).apply()
    }

    fun setPitch(c: Context, pitch: Float) {
        p(c).edit().putFloat("pitch", pitch).apply()
    }
}
