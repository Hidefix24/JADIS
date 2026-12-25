package com.memoperso.app

import java.time.LocalDate
import kotlin.random.Random

data class QuizQuestion(
    val anecdote: Anecdote,
    val choix: List<Int>,
    val bonne: Int, // index de la bonne année dans choix
)

/** Quiz du dimanche : questions construites avec les histoires lues ces 7 derniers jours. */
fun quizDeLaSemaine(
    toutes: List<Anecdote>,
    vus: Map<String, LocalDate>,
    aujourdHui: LocalDate,
    hasard: Random = Random.Default,
): List<QuizQuestion> {
    val debut = aujourdHui.minusDays(6)
    val recentes = toutes
        .filter { a -> a.year != null && (vus[a.id]?.let { it >= debut } == true) }
        .shuffled(hasard)
        .take(5)
    val annees = toutes.mapNotNull { it.year }.distinct()
    return recentes.mapNotNull { a ->
        val bonneAnnee = a.year ?: return@mapNotNull null
        val autres = annees.filter { it != bonneAnnee }.shuffled(hasard).take(3)
        if (autres.size < 3) return@mapNotNull null
        val choix = (autres + bonneAnnee).shuffled(hasard)
        QuizQuestion(a, choix, choix.indexOf(bonneAnnee))
    }
}
