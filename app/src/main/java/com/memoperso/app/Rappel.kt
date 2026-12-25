package com.memoperso.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZonedDateTime

/** Rappel quotidien : une notification avec la première histoire du jour. */
object Rappel {

    const val CANAL = "rappel_du_jour"
    const val ACTION = "com.memoperso.app.RAPPEL"
    const val DESACTIVE = -1
    const val HEURE_DEFAUT = 8

    private fun prefs(context: Context) =
        context.getSharedPreferences("memo_perso", Context.MODE_PRIVATE)

    /** Heure choisie (0-23), ou DESACTIVE. */
    fun heure(context: Context): Int = prefs(context).getInt("heure_rappel", HEURE_DEFAUT)

    fun reglerHeure(context: Context, heure: Int) {
        prefs(context).edit().putInt("heure_rappel", heure).apply()
        planifier(context)
    }

    fun planifier(context: Context) {
        val heure = heure(context)
        annuler(context)
        val maintenant = ZonedDateTime.now()
        val jours = if (Jadis.disponible) Jadis.reminder(heure, maintenant.hour) else when {
            heure == DESACTIVE -> -1
            heure <= maintenant.hour -> 1
            else -> 0
        }
        if (jours < 0) return
        val prochain = maintenant.plusDays(jours.toLong()).withHour(heure).withMinute(0).withSecond(0).withNano(0)
        val alarme = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarme.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            prochain.toInstant().toEpochMilli(),
            intention(context),
        )
    }

    fun annuler(context: Context) {
        val alarme = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarme.cancel(intention(context))
    }

    private fun intention(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, RappelReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun afficher(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val gestionnaire = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        gestionnaire.createNotificationChannel(
            NotificationChannel(CANAL, "Rappel du matin", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val date = LocalDate.now()
        val anecdote = ContentRepository.forDate(ContentRepository.load(context), date).firstOrNull()
            ?: return
        val notification = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(anecdote.title)
            .setContentText(anecdote.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(anecdote.text))
            .setContentIntent(ouvrirHistoire(context, date, anecdote.id))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, notification)
    }
}

class RappelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Rappel.afficher(context)
        Rappel.planifier(context) // replanifie pour le lendemain
    }
}

class RappelBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Rappel.planifier(context)
    }
}
