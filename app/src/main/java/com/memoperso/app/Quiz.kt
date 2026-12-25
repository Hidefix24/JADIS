package com.memoperso.app

import java.time.LocalDate
import kotlin.random.Random

data class QuizQuestion(
    val anecdote: Anecdote,
    val choix: List<Int>,
    val bonne: Int, // index de la bonne année dans choix
)

private object QuizBlood {
    external fun eligible(days: Int): Int
    external fun choice(slot: Int, answer: Int, year: Int, a: Int, b: Int, c: Int): Int
}

/** Questions construites avec les histoires lues ces 7 derniers jours. */
fun quizDeLaSemaine(
    toutes: List<Anecdote>,
    vus: Map<String, LocalDate>,
    aujourdHui: LocalDate,
    hasard: Random = Random.Default,
): List<QuizQuestion> {
    val blood = Jadis.disponible
    val recentes = toutes
        .filter { a ->
            val date = vus[a.id] ?: return@filter false
            if (a.year == null) return@filter false
            val jours = (aujourdHui.toEpochDay() - date.toEpochDay()).coerceIn(-1L, 7L).toInt()
            if (blood) QuizBlood.eligible(jours) == 1 else jours in 0..6
        }
        .shuffled(hasard)
        .take(5)
    val annees = toutes.mapNotNull { it.year }.distinct()
    if (annees.size < 4) return emptyList()
    return recentes.mapNotNull { a ->
        val bonneAnnee = a.year ?: return@mapNotNull null
        val choix = if (blood) {
            val index = annees.indexOf(bonneAnnee)
            val position = hasard.nextInt(4)
            val x = hasard.nextInt(annees.size - 1)
            val y = hasard.nextInt(annees.size - 2)
            val z = hasard.nextInt(annees.size - 3)
            List(4) { annees[QuizBlood.choice(it, position, index, x, y, z)] }
        } else {
            val autres = annees.filter { it != bonneAnnee }.shuffled(hasard).take(3)
            (autres + bonneAnnee).shuffled(hasard)
        }
        QuizQuestion(a, choix, choix.indexOf(bonneAnnee))
    }
}
