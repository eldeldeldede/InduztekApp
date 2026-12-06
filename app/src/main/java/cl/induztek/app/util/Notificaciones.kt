package cl.induztek.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.induztek.app.MainActivity
import cl.induztek.app.R

// =====================================================================
//  Notificaciones.kt — avisa al técnico cuando se sincronizan los cambios hechos sin conexión
//  ---------------------------------------------------------------------
//  Recurso nativo: notificaciones del sistema.
//  - Desde Android 8 toda notificación pertenece a un CANAL ("Sincronización"), que el usuario
//    puede apagar desde los Ajustes del teléfono.
//  - Desde Android 13 se necesita el permiso POST_NOTIFICATIONS, que se pide en tiempo de
//    ejecución (ver AppNavegacion). Si el usuario lo rechaza, la app sincroniza igual, sin avisar.
// =====================================================================
object Notificaciones {

    private const val CANAL_SINCRONIZACION = "sincronizacion"
    private const val ID_SINCRONIZACION = 1

    // Se llama una vez al abrir la app. Crear un canal que ya existe no hace nada.
    fun crearCanal(contexto: Context) {
        val canal = NotificationChannel(
            CANAL_SINCRONIZACION,
            contexto.getString(R.string.canal_sincronizacion),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        canal.description = contexto.getString(R.string.canal_sincronizacion_descripcion)
        canal.enableVibration(false)
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    // En Android 12 o anterior el permiso no existe: las notificaciones vienen permitidas.
    fun tienePermiso(contexto: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // El permiso se revisa con areNotificationsEnabled(), que también es falso si el usuario apagó
    // las notificaciones de la app en los Ajustes. Por eso se suprime el aviso de Android Studio.
    @SuppressLint("MissingPermission")
    fun sincronizacionTerminada(contexto: Context, enviados: Int, conError: Int) {
        if (enviados == 0 && conError == 0) return
        val administrador = NotificationManagerCompat.from(contexto)
        if (!administrador.areNotificationsEnabled()) return

        val titulo = if (conError == 0) contexto.getString(R.string.notif_sincronizado_titulo)
        else contexto.getString(R.string.notif_sincronizado_con_error_titulo)
        val texto = if (conError == 0) contexto.getString(R.string.notif_sincronizado_texto, enviados)
        else contexto.getString(R.string.notif_sincronizado_con_error_texto, enviados, conError)

        // Al tocar la notificación se abre la app (o se trae al frente si ya estaba abierta).
        val abrirApp = PendingIntent.getActivity(
            contexto, 0,
            Intent(contexto, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(contexto, CANAL_SINCRONIZACION)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()
        administrador.notify(ID_SINCRONIZACION, notificacion)
    }
}
