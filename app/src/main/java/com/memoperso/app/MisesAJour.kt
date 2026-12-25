package com.memoperso.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

private const val repo = "Hidefix24/JADIS"

private object UpdateBlood {
    external fun appendDigit(value: Int, digit: Int): Int
    external fun shouldCheck(manual: Int, checkedToday: Int, busy: Int): Int
    external fun isNewer(code: Int, installed: Int): Int
}

internal fun numeroApk(nom: String): Int? {
    if (!nom.startsWith("Jadis-") || !nom.endsWith(".apk") || nom.length !in 11..20) return null
    val chiffres = nom.substring(6, nom.length - 4)
    if (!Jadis.disponible) return chiffres.takeIf { it.matches(Regex("[1-9][0-9]*")) }?.toIntOrNull()
    var code = 0
    for (c in chiffres) {
        code = UpdateBlood.appendDigit(code, c - '0')
        if (code < 0) return null
    }
    return code
}

private data class Version(val code: Int, val url: String, val taille: Long)

private fun derniereVersion(): Version? {
    val connexion = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
    return try {
        connexion.connectTimeout = 6000
        connexion.readTimeout = 8000
        connexion.setRequestProperty("User-Agent", "Jadis/${BuildConfig.VERSION_NAME}")
        val json = connexion.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        val tag = json.getString("tag_name")
        if (!tag.matches(Regex("""v[0-9]+(\.[0-9]+)+"""))) return null
        val fichiers = json.getJSONArray("assets")
        for (i in 0 until fichiers.length()) {
            val fichier = fichiers.getJSONObject(i)
            val nom = fichier.getString("name")
            val code = numeroApk(nom) ?: continue
            if (fichier.getString("state") == "uploaded")
                return Version(code, "https://github.com/$repo/releases/download/$tag/$nom", fichier.getLong("size"))
        }
        null
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    } finally {
        connexion.disconnect()
    }
}

@Composable
fun misesAJour(jour: LocalDate): () -> Unit {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("maj", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var disponible by remember { mutableStateOf<Version?>(null) }
    var enCours by remember { mutableStateOf(false) }
    fun message(texte: String) = Toast.makeText(context, texte, Toast.LENGTH_SHORT).show()

    fun verifier(manuel: Boolean) {
        if (manuel) message("Vérification sur GitHub…")
        val dejaVerifie = prefs.getString("jour", null) == jour.toString()
        val autorise = if (Jadis.disponible) {
            UpdateBlood.shouldCheck(if (manuel) 1 else 0, if (dejaVerifie) 1 else 0, if (enCours) 1 else 0) == 1
        } else !enCours && (manuel || !dejaVerifie)
        if (!autorise) return
        enCours = true
        scope.launch {
            val version = withContext(Dispatchers.IO) { derniereVersion() }
            enCours = false
            if (version == null) {
                if (manuel) message("GitHub indisponible. Réessaie plus tard.")
                return@launch
            }
            prefs.edit().putString("jour", jour.toString()).apply()
            val nouvelle = if (Jadis.disponible) UpdateBlood.isNewer(version.code, BuildConfig.VERSION_CODE) == 1
                else version.code > BuildConfig.VERSION_CODE
            if (nouvelle) disponible = version
            else if (manuel) message("Jadis est à jour.")
        }
    }

    LaunchedEffect(jour) { verifier(false) }
    disponible?.let { version ->
        AlertDialog(
            onDismissRequest = { disponible = null },
            title = { Text("Mise à jour de Jadis") },
            text = { Text("Télécharge la nouvelle version depuis GitHub (${(version.taille + 999999) / 1000000} Mo). Ouvre ensuite le fichier et choisis « Mettre à jour ».") },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(version.url)))
                        disponible = null
                    } catch (_: ActivityNotFoundException) {
                        message("Aucun navigateur disponible.")
                    }
                }) { Text("Télécharger") }
            },
            dismissButton = { TextButton(onClick = { disponible = null }) { Text("Plus tard") } },
        )
    }
    return { verifier(true) }
}
