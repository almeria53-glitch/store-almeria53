package com.almeria53.store.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Instalador {

    /** Versión (número interno) de la app si ya está instalada; si no, null. */
    fun versionInstalada(context: Context, paquete: String): Long? {
        return try {
            PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(paquete, 0))
        } catch (e: Exception) {
            null
        }
    }

    fun abrir(context: Context, paquete: String): Boolean {
        val intento = context.packageManager.getLaunchIntentForPackage(paquete) ?: return false
        intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intento)
        return true
    }

    /** True si el móvil ya deja a esta tienda instalar apps. */
    fun puedeInstalar(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 26) context.packageManager.canRequestPackageInstalls() else true
    }

    /** Lleva a la pantalla de Ajustes donde se permite instalar desde esta tienda. */
    fun pedirPermiso(context: Context) {
        val intento = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:" + context.packageName)
        )
        intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intento)
    }

    /** Descarga el APK a la carpeta temporal y avisa del avance (0 a 1). */
    fun descargar(context: Context, app: AppEntry, alAvanzar: (Float) -> Unit): File =
        descargarUrl(context, app.apk, app.paquete, alAvanzar)

    /** Descarga cualquier APK de una dirección, con el nombre de archivo dado. */
    fun descargarUrl(context: Context, url: String, nombre: String, alAvanzar: (Float) -> Unit): File {
        val carpeta = File(context.cacheDir, "apks")
        carpeta.mkdirs()
        val destino = File(carpeta, nombre + ".apk")
        val parcial = File(carpeta, nombre + ".part")

        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 30000
        try {
            c.connect()
            if (c.responseCode !in 200..299) throw IOException("Error " + c.responseCode)
            val total = c.contentLengthLong
            c.inputStream.use { entrada ->
                parcial.outputStream().use { salida ->
                    val buffer = ByteArray(32 * 1024)
                    var leidos = 0L
                    while (true) {
                        val n = entrada.read(buffer)
                        if (n < 0) break
                        salida.write(buffer, 0, n)
                        leidos += n
                        if (total > 0) alAvanzar(leidos.toFloat() / total.toFloat())
                    }
                }
            }
        } finally {
            c.disconnect()
        }
        if (destino.exists()) destino.delete()
        if (!parcial.renameTo(destino)) {
            parcial.copyTo(destino, overwrite = true)
            parcial.delete()
        }
        return destino
    }

    /** Instala el APK con PackageInstaller; las actualizaciones no piden confirmación (Android 12+). */
    fun instalar(context: Context, archivo: File) {
        val instalador = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sesionId = instalador.createSession(params)
        instalador.openSession(sesionId).use { sesion ->
            archivo.inputStream().use { entrada ->
                sesion.openWrite("app", 0, archivo.length()).use { salida ->
                    entrada.copyTo(salida)
                    sesion.fsync(salida)
                }
            }
            val intento = Intent(context, ResultadoInstalacionReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context, sesionId, intento,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            sesion.commit(pi.intentSender)
        }
    }
}
\n\nimport android.app.PendingIntent\nimport android.content.pm.PackageInstaller\n