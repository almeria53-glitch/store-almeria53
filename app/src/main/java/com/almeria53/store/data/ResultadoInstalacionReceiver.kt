package com.almeria53.store.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

class ResultadoInstalacionReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val estado = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        if (estado == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmar = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            if (confirmar != null) {
                confirmar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(confirmar)
            }
        }
    }
}
