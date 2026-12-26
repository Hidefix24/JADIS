package com.memoperso.app

import java.time.LocalDate

fun main() {
    check(numeroApk("Jadis-10.apk") == 10)
    check(numeroApk("Jadis-3.apk") == 3)
    check(numeroApk("Jadis-0.apk") == null)
    check(numeroApk("Jadis-99999999999.apk") == null)
    check(numeroApk("../Jadis-4.apk") == null)
    val jour = LocalDate.of(2026, 12, 15)
    check(jour.cleJour() == "12-15")
    check(anneeRelative(2001, "12-15", jour) == "2001 · Il y a 25 ans")
    check(anneeRelative(2025, "12-15", jour) == "2025 · Il y a 1 an")
    check(anneeRelative(2026, "12-15", jour) == "2026")
    check(anneeRelative(2024, "02-29", LocalDate.of(2025, 2, 28)) == "2024 · Il y a 1 an")
    check(anneeRelative(2001, "12-16", jour) == "2001 · Il y a 24 ans")
    check(anneeRelative(-44, "03-15", jour) == "44 av. J.-C. · Il y a 2069 ans")

    val longue = Anecdote("a", "12-15", 2016, "Titre", "Résumé", "Récit", null, null, null, null)
    val courte = longue.copy(id = "b", suite = null)
    val seule = courte.copy(id = "c", dateKey = "12-16", text = "")
    check(longue.apercu == "Résumé" && longue.details == "Récit")
    check(courte.apercu == null && courte.details == "Résumé")
    check(seule.apercu == null && seule.details.isEmpty())
    val fiches = listOf(longue, courte, seule)
    check(ContentRepository.forDate(fiches, jour) == listOf(longue, courte))
    check(ContentRepository.forDate(fiches, jour.plusDays(1)) == listOf(seule))
    val catalogue = List(7320) { i ->
        longue.copy(id = i.toString(), dateKey = LocalDate.ofYearDay(2000, i / 20 + 1).cleJour())
    }
    for (date in listOf(LocalDate.of(2024, 2, 29), LocalDate.of(2025, 3, 1), jour)) {
        check(ContentRepository.forDate(catalogue, date) == catalogue.filter { it.dateKey == date.cleJour() })
    }
    val quiz = quizDeLaSemaine(
        List(4) { longue.copy(id = it.toString(), year = 1900 + it) },
        mapOf("0" to jour.minusDays(6), "1" to jour.minusDays(7), "2" to jour.plusDays(1)), jour
    ).single()
    check(quiz.choix.distinct().size == 4 && quiz.choix[quiz.bonne] == 1900)
}
