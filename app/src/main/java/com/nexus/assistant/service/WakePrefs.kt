package com.nexus.assistant.service

import android.content.Context

object WakePrefs {
    private fun p(c: Context) =
        c.applicationContext.getSharedPreferences("nexus_wake", Context.MODE_PRIVATE)

    fun offListen(c: Context): Boolean = p(c).getBoolean("off_listen", false)
    fun chargeOnly(c: Context): Boolean = p(c).getBoolean("charge_only", true)
    fun useVosk(c: Context): Boolean = p(c).getBoolean("use_vosk", true)

    fun setOffListen(c: Context, v: Boolean) {
        p(c).edit().putBoolean("off_listen", v).apply()
    }

    fun setChargeOnly(c: Context, v: Boolean) {
        p(c).edit().putBoolean("charge_only", v).apply()
    }

    fun setUseVosk(c: Context, v: Boolean) {
        p(c).edit().putBoolean("use_vosk", v).apply()
    }
}
