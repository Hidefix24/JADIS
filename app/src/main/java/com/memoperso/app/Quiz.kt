package com.memoperso.app

import java.time.LocalDate
import kotlin.random.Random

data class QuizQuestion(
    val anecdote: Anecdote,
    val choix: List<Int>,
    val bonne: Int, // index de la bonne année dans choix
)

/** Questions construites avec les histoires lues ces 7 derniers jours. */
fun quizDeLaSemaine(
    toutes: List<Anecdote>,
    vus: Map<String, LocalDate>,
    aujourdHui: LocalDate,
    hasard: Random = Random.Default,
): List<QuizQuestion> {
    val recentes = toutes
        .filter { a ->
            val date = vus[a.id] ?: return@filter false
            if (a.year == null) return@filter false
            aujourdHui.toEpochDay() - date.toEpochDay() in 0L..6L
        }
        .shuffled(hasard)
        .take(5)
    val annees = toutes.mapNotNull { it.year }.distinct()
    if (annees.size < 4) return emptyList()
    return recentes.mapNotNull { a ->
        val bonneAnnee = a.year ?: return@mapNotNull null
        val autres = annees.filter { it != bonneAnnee }.shuffled(hasard).take(3)
        val choix = (autres + bonneAnnee).shuffled(hasard)
        QuizQuestion(a, choix, choix.indexOf(bonneAnnee))
    }
}
