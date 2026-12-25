package com.memoperso.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDateTime

class MemoCompactProvider : MemoWidgetProvider()

open class MemoWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.memoperso.app.FEUILLETER") {
            super.onReceive(context, intent)
            return
        }
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val manager = AppWidgetManager.getInstance(context)
        if (manager.getAppWidgetInfo(id)?.provider?.className != javaClass.name) return
        afficher(context, manager, intArrayOf(id), intent.data)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        afficher(context, manager, ids, null)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }

    private fun afficher(context: Context, manager: AppWidgetManager, ids: IntArray, cible: Uri?) {
        val maintenant = LocalDateTime.now()
        val date = maintenant.toLocalDate()
        val histoires = ContentRepository.forDate(ContentRepository.load(context), date)
        // La rotation automatique privilégie les récits. Les flèches donnent accès à toute la journée.
        val minutes = maintenant.hour * 60 + maintenant.minute
        val detaillees = histoires.indices.filter { histoires[it].details.isNotBlank() }
        val index = if (cible?.host == date.toString()) cible.lastPathSegment?.toIntOrNull() else null
        val position = if (Jadis.disponible) {
            val choix = Jadis.widget(index ?: -1, histoires.size, minutes, detaillees.size)
            if (choix < 0) detaillees[-1 - choix] else choix
        } else index?.takeIf { it in histoires.indices }
            ?: if (detaillees.isEmpty()) 0 else detaillees[minutes / 30 % detaillees.size]
        val a = histoires.getOrNull(position)
        val compteur = if (a == null) "" else "${position + 1} sur ${histoires.size}"
        val ouverture = ouvrirHistoire(context, date, a?.id)

        for (id in ids) {
            val compact = this is MemoCompactProvider || manager.getAppWidgetOptions(id)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY) == android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
            val layout = if (compact) R.layout.widget_compact else R.layout.widget_memo
            val vues = RemoteViews(context.packageName, layout)
            vues.setTextViewText(R.id.widget_titre, a?.title ?: "Pas d’histoire pour aujourd’hui")
            vues.setOnClickPendingIntent(R.id.widget_racine, ouverture)
            val annee = anneeRelative(a?.year, date.cleJour(), date)
            if (!compact) {
                vues.setTextViewText(R.id.widget_annee, if (a == null) "JADIS" else annee)
                vues.setTextViewText(R.id.widget_texte, a?.text.orEmpty())
            }
            vues.setTextViewText(R.id.position_histoire, if (compact && a != null) "${annee.substringBefore(" · ")}  ·  $compteur" else compteur)
            fun fleche(bouton: Int, pas: Int) {
                if (histoires.size < 2) {
                    vues.setViewVisibility(bouton, View.GONE)
                    return
                }
                val prochaine = if (Jadis.disponible) Jadis.turn(position, pas, histoires.size)
                    else Math.floorMod(position + pas, histoires.size)
                val intent = Intent(context, javaClass).apply {
                    action = "com.memoperso.app.FEUILLETER"
                    data = Uri.parse("memoperso://$date/$prochaine")
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                vues.setOnClickPendingIntent(bouton, PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_IMMUTABLE))
            }
            fleche(R.id.precedent, -1)
            fleche(R.id.suivant, 1)
            manager.updateAppWidget(id, vues)
        }
    }
}
