package cat.institut.dam.contactes

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notificacions — el canal i la notificació de «contactes carregats».
 *
 * El permís es demana des de MainActivity; aquí només es comprova abans de
 * publicar, perquè una notificació sense permís no s'ha de mostrar i tampoc
 * no ha de fer caure l'aplicació.
 */
object Notificacions {

    private const val CANAL = "contactes_carregats"
    private const val ID_NOTIFICACIO = 1

    /** Crea el canal de notificacions (necessari a partir d'Android 8). */
    fun creaCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL,
                context.getString(R.string.canal_notificacions),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(canal)
        }
    }

    /** Mostra la notificació amb el nombre de contactes carregats. */
    fun mostra(context: Context, quantitat: Int) {
        val permis = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!permis) return

        creaCanal(context)

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val notificacio = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacio)
            .setContentTitle(context.getString(R.string.notificacio_titol))
            .setContentText(context.getString(R.string.notificacio_text, quantitat))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(ID_NOTIFICACIO, notificacio)
    }
}
