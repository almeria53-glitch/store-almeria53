package com.almeria53.store

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Cuando llega el aviso push, comprueba las actualizaciones al momento. */
class FcmService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        try {
            val js = getSystemService(JOB_SCHEDULER_SERVICE) as JobScheduler
            val info = JobInfo.Builder(5304, ComponentName(this, Vigilante::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setOverrideDeadline(0)
                .build()
            js.schedule(info)
        } catch (e: Exception) {
        }
    }
}
