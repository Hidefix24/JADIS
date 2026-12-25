package com.memoperso.app

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

data class Anecdote(
    val id: String,
    val dateKey: String,
    val year: Int?,
    val title: String,
    val text: String,
    val suite: String?,
    val domain: String?,
    val image: String?,
    val page: String?,
    val url: String?,
) {
    val apercu: String? get() = text.takeIf { suite != null && it.isNotBlank() }
    val details: String get() = suite ?: text
}

object ContentRepository {

    private fun JSONObject.facultatif(cle: String): String? =
        if (isNull(cle)) null else optString(cle).ifBlank { null }

    fun load(context: Context): List<Anecdote> {
        val json = context.assets.open("anecdotes.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(json).getJSONArray("anecdotes")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Anecdote(
                id = o.getString("id"),
                dateKey = o.getString("dateKey"),
                year = if (o.isNull("year")) null else o.getInt("year"),
                title = o.getString("title"),
                text = o.facultatif("text").orEmpty(),
                suite = o.facultatif("suite"),
                domain = o.facultatif("domain"),
                image = o.facultatif("image"),
                page = o.facultatif("page"),
                url = o.facultatif("url"),
            )
        }
    }

    fun forDate(all: List<Anecdote>, date: LocalDate): List<Anecdote> {
        val key = date.cleJour()
        return all.filter { it.dateKey == key }
    }
}
