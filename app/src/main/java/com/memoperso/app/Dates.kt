package com.memoperso.app

import java.time.LocalDate
import java.time.MonthDay

fun LocalDate.cleJour(): String = MonthDay.from(this).toString().removePrefix("--")

fun anneeRelative(annee: Int?, jour: String, aujourdhui: LocalDate): String {
    if (annee == null) return "•"
    // Dans le calendrier historique, l'an 1 suit directement l'an 1 av. J.-C.
    val libelle = if (annee < 0) "${-annee} av. J.-C." else annee.toString()
    val anniversaire = MonthDay.parse("--$jour").atYear(aujourdhui.year)
    val avant = if (anniversaire > aujourdhui) 1 else 0
    val age = if (Jadis.disponible) Jadis.age(annee, aujourdhui.year, avant)
        else aujourdhui.year - annee - avant - if (annee < 0) 1 else 0
    return when {
        age < 1 -> libelle
        age == 1 -> "$libelle · Il y a 1 an"
        else -> "$libelle · Il y a $age ans"
    }
}
