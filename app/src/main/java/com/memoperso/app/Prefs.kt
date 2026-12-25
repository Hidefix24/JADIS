package com.memoperso.app

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("memo_perso", Context.MODE_PRIVATE)

    fun favorites(): Set<String> = sp.getStringSet("favoris", emptySet())?.toSet() ?: emptySet()

    fun isFavorite(id: String): Boolean = id in favorites()

    /** Renvoie true si l'histoire vient d'être ajoutée aux favoris. */
    fun toggleFavorite(id: String): Boolean {
        val set = favorites().toMutableSet()
        val ajoute = if (id in set) {
            set.remove(id)
            false
        } else {
            set.add(id)
            true
        }
        sp.edit().putStringSet("favoris", set).apply()
        return ajoute
    }

    fun streak(): Int = sp.getInt("serie", 0)

    /** Note qu'une histoire a été lue aujourd'hui (pour le quiz de la semaine). */
    fun markSeen(id: String, jour: LocalDate) {
        val vus = JSONObject(sp.getString("vus", "{}"))
        vus.put(id, jour.toString())
        sp.edit().putString("vus", vus.toString()).apply()
    }

    /** id de l'histoire -> dernier jour où elle a été vue. */
    fun seen(): Map<String, LocalDate> {
        val vus = JSONObject(sp.getString("vus", "{}"))
        return vus.keys().asSequence().associateWith { LocalDate.parse(vus.getString(it)) }
    }

    /** Met à jour la flamme pour aujourd'hui et renvoie la série courante. */
    fun touchStreak(today: LocalDate): Int {
        val dernier = sp.getString("dernier_jour", null)?.let(LocalDate::parse)
        val serie = if (Jadis.disponible) {
            Jadis.streak(dernier?.let { (today.toEpochDay() - it.toEpochDay()).toInt() } ?: -1, streak())
        } else when {
            dernier == today -> streak()
            dernier == today.minusDays(1) -> streak() + 1
            else -> 1
        }
        sp.edit().putString("dernier_jour", today.toString()).putInt("serie", serie).apply()
        return serie
    }
}
