package com.memoperso.app

import java.time.LocalDate
import java.time.MonthDay

fun LocalDate.cleJour(): String = MonthDay.from(this).toString().removePrefix("--")

fun anneeRelative(annee: Int?, jour: String, aujourdhui: LocalDate): String {
    if (annee == null) return "•"
    // Dans le calendrier historique, l'an 1 suit directement l'an 1 av. J.-C.
    val libelle = if (annee < 0) "${-annee} av. J.-C." else annee.toString()
    val anneeIso = if (annee < 0) annee + 1 else annee
    val anniversaire = MonthDay.parse("--$jour").atYear(aujourdhui.year)
    val age = aujourdhui.year - anneeIso - if (anniversaire > aujourdhui) 1 else 0
    return when {
        age < 1 -> libelle
        age == 1 -> "$libelle · Il y a 1 an"
        else -> "$libelle · Il y a $age ans"
    }
}
