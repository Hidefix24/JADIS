package com.memoperso.app

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.LineBreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatDate = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)
private val formatJour = DateTimeFormatter.ofPattern("EEEE", Locale.FRENCH)
private val formatMois = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)

private val Vert = Color(0xFF7FBF8A)
private val Rouge = Color(0xFFE08A80)
private val FondVert = Color(0xFF2E5B3A)
private val FondRouge = Color(0xFF5B2E2E)

private object NavigationBlood {
    external fun openDay(year: Int, day: Int, currentYear: Int, today: Int): Int
    external fun firstPage(index: Int, count: Int): Int
    external fun monthLength(year: Int, month: Int): Int
}

private sealed interface Ecran {
    data object Aujourdhui : Ecran
    data object Favoris : Ecran
    data object Calendrier : Ecran
    data class Jour(val date: LocalDate) : Ecran
    data object Quiz : Ecran
}

private fun majuscule(texte: String): String =
    texte.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRENCH) else it.toString() }

@Composable
fun MemoApp(today: LocalDate, ouverture: Ouverture?) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val verifier = misesAJour(today)
    val anecdotes = remember { ContentRepository.load(context) }
    val todays = remember(today) { ContentRepository.forDate(anecdotes, today) }
    val serie = remember(today) { prefs.touchStreak(today) }
    val cible = remember(ouverture) {
        ouverture?.takeIf { lien ->
            val jour = lien.date.cleJour()
            anecdotes.any { it.id == lien.id && it.dateKey == jour }
        }
    }
    var ecran by remember(ouverture) {
        val date = cible?.date ?: today
        val autreJour = if (Jadis.disponible) {
            NavigationBlood.openDay(date.year, date.dayOfYear, today.year, today.dayOfYear) != 0
        } else date != today
        mutableStateOf<Ecran>(if (autreJour) Ecran.Jour(date) else Ecran.Aujourdhui)
    }
    val principal = ecran is Ecran.Aujourdhui || ecran is Ecran.Favoris || ecran is Ecran.Calendrier

    BackHandler(enabled = !principal) { ecran = Ecran.Calendrier }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1410), EncreProfonde)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = Parchemin,
            bottomBar = {
                if (principal) {
                    NavigationBar(containerColor = Encre.copy(alpha = 0.92f)) {
                        NavigationBarItem(
                            selected = ecran is Ecran.Aujourdhui,
                            onClick = { ecran = Ecran.Aujourdhui },
                            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                            label = { Text("Aujourd'hui") },
                        )
                        NavigationBarItem(
                            selected = ecran is Ecran.Favoris,
                            onClick = { ecran = Ecran.Favoris },
                            icon = { Icon(Icons.Filled.FavoriteBorder, contentDescription = null) },
                            label = { Text("Favoris") },
                        )
                        NavigationBarItem(
                            selected = ecran is Ecran.Calendrier,
                            onClick = { ecran = Ecran.Calendrier },
                            icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                            label = { Text("Calendrier") },
                        )
                    }
                }
            }
        ) { padding ->
            val mod = Modifier.padding(padding)
            Crossfade(ecran, animationSpec = tween(180), label = "Rubrique") { e ->
                when (e) {
                    Ecran.Aujourdhui -> key(today, ouverture) {
                        TodayScreen(todays, today, serie, prefs, mod, cible?.takeIf { it.date == today }?.id)
                    }
                    Ecran.Favoris -> FavoritesScreen(prefs, anecdotes, today, mod)
                    Ecran.Calendrier -> CalendarScreen(
                        anecdotes, prefs, today, mod,
                        onJour = { ecran = Ecran.Jour(it) },
                        onQuiz = { ecran = Ecran.Quiz },
                        verifier = verifier,
                    )
                    is Ecran.Jour -> key(ouverture, e.date) {
                        DayScreen(e.date, anecdotes, prefs, today, mod, cible?.takeIf { it.date == e.date }?.id) {
                            ecran = Ecran.Calendrier
                        }
                    }
                    Ecran.Quiz -> QuizScreen(anecdotes, prefs, today, mod) { ecran = Ecran.Calendrier }
                }
            }
        }
    }
}

// ---------- Éléments communs ----------

@Composable
private fun EmptyState(titre: String, detail: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text(titre, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(detail, color = Sable, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ImageAnecdote(nom: String, modifier: Modifier = Modifier, vignette: Boolean = false) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, nom) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open("images/$nom").use { BitmapFactory.decodeStream(it) }
            } catch (_: java.io.IOException) { null }
        }
    }
    val opacite = animateFloatAsState(if (bitmap == null) 0f else 1f, tween(180), label = "Illustration")
    bitmap?.let {
        val portrait = !vignette && it.height > it.width
        Box(modifier.graphicsLayer { alpha = opacite.value }) {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = if (portrait) BiasAlignment(0f, -0.5f) else Alignment.Center,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(if (portrait) 0.62f else 1f),
            )
            if (portrait) {
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                    0.38f to MaterialTheme.colorScheme.surfaceVariant, 0.62f to Color.Transparent,
                )))
            }
        }
    }
}

@Composable
private fun Cadran(modifier: Modifier) {
    Canvas(modifier) {
        val pivot = Offset(size.width * 0.83f, size.height * 0.56f)
        val rayon = size.height * 0.62f
        val or = Ambre.copy(alpha = 0.34f)
        for (r in listOf(0.82f, 1f, 1.08f)) drawCircle(or, rayon * r, pivot, style = Stroke(1.dp.toPx()))
        repeat(60) { i ->
            rotate(i * 6f, pivot) {
                val long = if (i % 5 == 0) 0.84f else 0.94f
                drawLine(or, pivot - Offset(0f, rayon * long), pivot - Offset(0f, rayon), 1.dp.toPx())
            }
        }
        drawLine(or, pivot - Offset(rayon * 0.42f, rayon * 0.24f), pivot, 3.dp.toPx(), StrokeCap.Round)
        drawLine(or, pivot, pivot + Offset(rayon * 0.56f, -rayon * 0.50f), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(Ambre, 3.dp.toPx(), pivot)
    }
}

// ---------- Aujourd'hui ----------

@Composable
private fun TodayScreen(
    items: List<Anecdote>,
    date: LocalDate,
    serie: Int,
    prefs: Prefs,
    modifier: Modifier,
    histoire: String?,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(majuscule(date.format(formatDate)), style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Histoires du jour",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sable,
                )
            }
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(50)) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Star, "Série de lecture", tint = Ambre, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("$serie j", fontWeight = FontWeight.Bold, color = Parchemin)
                }
            }
        }
        if (items.isEmpty()) {
            EmptyState("Aucune histoire pour aujourd'hui", "Le contenu de ce mois n'est pas encore généré.")
        } else {
            StoriesPager(items, prefs, date, histoire)
        }
    }
}

@Composable
private fun StoriesPager(
    items: List<Anecdote>,
    prefs: Prefs,
    today: LocalDate,
    histoire: String?,
) {
    val premiere = remember(items, histoire) {
        val index = items.indexOfFirst { it.id == histoire }
        if (Jadis.disponible) NavigationBlood.firstPage(index, items.size) else index.coerceAtLeast(0)
    }
    val pager = rememberPagerState(initialPage = premiere, pageCount = { items.size })
    LaunchedEffect(pager.currentPage) {
        items.getOrNull(pager.currentPage)?.let { prefs.markSeen(it.id, today) }
    }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            AnecdoteCard(items[page], prefs, today) {
                if (ValueAnimator.areAnimatorsEnabled()) pager.getOffsetDistanceInPages(page) else 0f
            }
        }
        Frise(pager)
    }
}

@Composable
private fun Frise(pager: PagerState) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.weight(1f).height(18.dp)) {
            val position = pager.currentPage + pager.currentPageOffsetFraction
            val pas = size.width / (pager.pageCount - 1).coerceAtLeast(1)
            repeat(pager.pageCount) { i ->
                val proximite = (1f - abs(i - position)).coerceAtLeast(0f)
                val hauteur = (if (i % 5 == 0) 5.dp else 3.dp).toPx() + 3.dp.toPx() * proximite
                drawLine(
                    if (i <= position || proximite > 0f) Ambre else Sable.copy(alpha = 0.4f),
                    Offset(i * pas, center.y - hauteur), Offset(i * pas, center.y + hauteur),
                    (1.5f + 2f * proximite).dp.toPx(), StrokeCap.Round,
                )
            }
        }
        AnimatedContent(pager.currentPage, transitionSpec = {
            val sens = if (targetState > initialState) 1 else -1
            (slideInVertically(tween(160)) { it * sens } + fadeIn(tween(140))) togetherWith fadeOut(tween(90))
        }, label = "Numéro") { page ->
            Text("${page + 1} sur ${pager.pageCount}", style = MaterialTheme.typography.labelMedium, color = Ambre)
        }
    }
}

@Composable
private fun AnecdoteCard(anecdote: Anecdote, prefs: Prefs, today: LocalDate, distance: () -> Float) {
    val annee = anneeRelative(anecdote.year, anecdote.dateKey, today)
    var favori by remember(anecdote.id) { mutableStateOf(prefs.isFavorite(anecdote.id)) }
    var ouverte by remember(anecdote.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (ouverte) 180f else 0f, label = "fleche")

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (anecdote.image == null) Cadran(Modifier.matchParentSize())
            anecdote.image?.let { nom ->
                ImageAnecdote(nom, Modifier.matchParentSize().graphicsLayer {
                    val zoom = 1f + 0.16f * abs(distance())
                    scaleX = zoom
                    scaleY = zoom
                    translationX = -distance() * size.width * 0.07f
                })
            }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Transparent, 0.38f to Color.Transparent, 0.8f to Encre.copy(alpha = 0.80f), 1f to EncreProfonde,
            )))
            Column(Modifier.fillMaxWidth().heightIn(min = if (anecdote.image == null) 148.dp else 230.dp).padding(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(end = 8.dp)) {
                        anecdote.domain?.let {
                            Text(it, color = Parchemin, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.background(Encre.copy(alpha = 0.84f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                    IconButton(onClick = { favori = prefs.toggleFavorite(anecdote.id) },
                        modifier = Modifier.background(Encre.copy(alpha = 0.82f), CircleShape)) {
                        AnimatedContent(favori, transitionSpec = {
                            (scaleIn(tween(180), 0.6f) + fadeIn(tween(120))) togetherWith
                                (scaleOut(tween(100), 0.7f) + fadeOut(tween(90)))
                        }, label = "Cœur") { actif ->
                            Icon(if (actif) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (actif) "Retirer des favoris" else "Ajouter aux favoris",
                                tint = if (actif) Braise else Parchemin)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                FlowRow(Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(annee.substringBefore(" · "), color = Parchemin, style = MaterialTheme.typography.displaySmall,
                        fontSize = 42.sp, lineHeight = 48.sp)
                    if (" · " in annee) Text(annee.substringAfter(" · "), color = Ambre, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(anecdote.title, style = MaterialTheme.typography.headlineMedium.copy(lineBreak = LineBreak.Heading))
        anecdote.apercu?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodyLarge, color = Parchemin)
        }
        if (anecdote.details.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(onClick = { ouverte = !ouverte }) {
                Text(if (ouverte) "Refermer" else "Plus d’informations")
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).rotate(rotation),
                )
            }
            AnimatedVisibility(ouverte, enter = fadeIn(tween(210)) + slideInVertically(tween(210)) { it / 12 },
                exit = fadeOut(tween(110))) {
                val suite = remember { BringIntoViewRequester() }
                LaunchedEffect(suite) { suite.bringIntoView() }
                Text(
                    anecdote.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Sable,
                    modifier = Modifier.bringIntoViewRequester(suite).padding(top = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

// ---------- Favoris ----------

@Composable
private fun FavoritesScreen(prefs: Prefs, all: List<Anecdote>, today: LocalDate, modifier: Modifier = Modifier) {
    val favoris = prefs.favorites()
    val items = all.filter { it.id in favoris }
    Column(modifier.fillMaxSize()) {
        Text(
            "Favoris",
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 12.dp),
        )
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.FavoriteBorder, null, tint = Sable.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Aucun favori pour l'instant", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Touche le cœur sur une histoire.", color = Sable, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.id }) { a -> FavoriCarte(a, today) }
            }
        }
    }
}

@Composable
private fun FavoriCarte(a: Anecdote, today: LocalDate) {
    var ouvert by remember(a.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (ouvert) 180f else 0f, label = "favori")
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().clickable(enabled = a.details.isNotBlank()) { ouvert = !ouvert },
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(anneeRelative(a.year, a.dateKey, today), color = Ambre, style = MaterialTheme.typography.labelMedium)
                a.domain?.let { Text("· $it", color = Sable, style = MaterialTheme.typography.labelSmall) }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                a.image?.let { ImageAnecdote(it, Modifier.size(72.dp).clip(MaterialTheme.shapes.small), vignette = true) }
                Text(a.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            a.apercu?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Sable)
            }
            if (a.details.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (ouvert) "Refermer" else "Plus d’informations",
                        color = Ambre,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Ambre,
                        modifier = Modifier.size(16.dp).rotate(rotation),
                    )
                }
            }
            AnimatedVisibility(ouvert) {
                Text(
                    a.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Sable,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

// ---------- Calendrier ----------

@Composable
private fun CalendarScreen(
    all: List<Anecdote>,
    prefs: Prefs,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onJour: (LocalDate) -> Unit,
    onQuiz: () -> Unit,
    verifier: () -> Unit,
) {
    val vus = prefs.seen()
    val parJour = remember(all) { all.groupBy { it.dateKey } }
    var decalage by remember { mutableIntStateOf(0) }
    val moisAffiche = today.withDayOfMonth(1).plusMonths(decalage.toLong())
    val jours = remember(moisAffiche) {
        val duree = if (Jadis.disponible) {
            NavigationBlood.monthLength(moisAffiche.year, moisAffiche.monthValue)
        } else moisAffiche.lengthOfMonth()
        (1..duree).map { moisAffiche.withDayOfMonth(it) }
    }
    val quizPret = remember(vus, today) { quizDeLaSemaine(all, vus, today).isNotEmpty() }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { decalage-- }) {
                Icon(Icons.Filled.KeyboardArrowLeft, "Mois précédent", tint = Sable)
            }
            Crossfade(moisAffiche, Modifier.weight(1f), tween(170), label = "Mois") { mois ->
                Text(majuscule(mois.format(formatMois)), style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = { decalage++ }) {
                Icon(Icons.Filled.KeyboardArrowRight, "Mois suivant", tint = Sable)
            }
        }
        if (quizPret) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Ambre.copy(alpha = 0.15f), shape = CircleShape, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Star, null, tint = Ambre, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Quiz de la semaine", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Ce que tu as découvert ces 7 derniers jours",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Sable,
                        )
                    }
                    TextButton(onClick = onQuiz) { Text("Jouer") }
                }
            }
        }
        RappelReglage()
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                TextButton(onClick = verifier) {
                    Text("Jadis ${BuildConfig.VERSION_NAME} · Vérifier les mises à jour")
                }
            }
            items(jours, key = { it.toString() }) { jour ->
                val key = jour.cleJour()
                val items = parJour[key].orEmpty()
                val dejaVu = items.any { vus[it.id] != null }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = items.isNotEmpty()) { onJour(jour) }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (jour == today) Ambre else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${jour.dayOfMonth}",
                                fontWeight = FontWeight.Bold,
                                color = if (jour == today) Encre else Parchemin,
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            majuscule(jour.format(formatJour)),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (items.isNotEmpty()) Parchemin else Sable.copy(alpha = 0.5f),
                        )
                        Text(
                            if (items.isEmpty()) "Pas d'histoires" else "${items.size} histoires",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Sable,
                        )
                    }
                    if (dejaVu) {
                        Icon(Icons.Filled.Check, "Déjà lu", tint = Ambre, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RappelReglage() {
    val context = LocalContext.current
    var heure by remember { mutableIntStateOf(Rappel.heure(context)) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Notifications, null, tint = Ambre, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Rappel du matin", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Rappel.DESACTIVE, 7, 8, 9, 12).forEach { h ->
                    val choisi = h == heure
                    val couleur by animateColorAsState(
                        if (choisi) Ambre else MaterialTheme.colorScheme.surfaceVariant, tween(150), label = "Heure"
                    )
                    Surface(
                        color = couleur,
                        shape = RoundedCornerShape(50),
                        onClick = {
                            heure = h
                            Rappel.reglerHeure(context, h)
                        },
                    ) {
                        Text(
                            if (h == Rappel.DESACTIVE) "Off" else "${h}h",
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            color = if (choisi) MaterialTheme.colorScheme.onPrimary else Sable,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayScreen(
    date: LocalDate,
    all: List<Anecdote>,
    prefs: Prefs,
    today: LocalDate,
    modifier: Modifier,
    histoire: String?,
    onRetour: () -> Unit,
) {
    val items = remember(date) { ContentRepository.forDate(all, date) }
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onRetour) { Icon(Icons.Filled.ArrowBack, "Retour") }
            Text(majuscule(date.format(formatDate)), style = MaterialTheme.typography.titleLarge)
        }
        StoriesPager(items, prefs, today, histoire)
    }
}

// ---------- Quiz ----------

@Composable
private fun QuizScreen(
    all: List<Anecdote>,
    prefs: Prefs,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onRetour: () -> Unit,
) {
    val questions = remember { quizDeLaSemaine(all, prefs.seen(), today) }
    var index by remember { mutableIntStateOf(0) }
    var choix by remember { mutableStateOf<Int?>(null) }
    var bonnes by remember { mutableIntStateOf(0) }

    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRetour) { Icon(Icons.Filled.ArrowBack, "Retour") }
            Text("Quiz de la semaine", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))
        when {
            questions.isEmpty() -> EmptyState(
                "Rien à réviser pour l'instant",
                "Lis quelques histoires cette semaine et le quiz arrivera ici.",
            )
            index >= questions.size -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(questions.size) { i ->
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i < bonnes) Ambre else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "$bonnes bonne(s) réponse(s) sur ${questions.size}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = {
                        index = 0
                        choix = null
                        bonnes = 0
                    }) { Text("Rejouer") }
                }
            }
            else -> {
                val q = questions[index]
                Text(
                    "Question ${index + 1} / ${questions.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sable,
                )
                Spacer(Modifier.height(10.dp))
                Text(q.anecdote.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("En quelle année ?", color = Sable, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(18.dp))
                q.choix.forEachIndexed { i, annee ->
                    val repondu = choix != null
                    val fond by animateColorAsState(
                        when {
                            !repondu -> MaterialTheme.colorScheme.surface
                            i == q.bonne -> FondVert
                            i == choix -> FondRouge
                            else -> MaterialTheme.colorScheme.surface
                        },
                        label = "reponse",
                    )
                    Surface(
                        color = fond,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        onClick = {
                            if (choix == null) {
                                choix = i
                                if (i == q.bonne) bonnes++
                            }
                        },
                    ) {
                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                annee.toString(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            if (repondu && i == q.bonne) {
                                Icon(Icons.Filled.Check, null, tint = Vert, modifier = Modifier.size(20.dp))
                            }
                            if (repondu && i == choix && i != q.bonne) {
                                Icon(Icons.Filled.Close, null, tint = Rouge, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                AnimatedVisibility(choix != null, enter = fadeIn() + slideInVertically { it / 6 }, exit = androidx.compose.animation.ExitTransition.None) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (choix == q.bonne) "Bonne réponse !" else "C'était ${q.choix[q.bonne]}.",
                            color = if (choix == q.bonne) Vert else Rouge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (q.anecdote.text.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(q.anecdote.text, color = Sable)
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                index++
                                choix = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (index + 1 < questions.size) "Question suivante" else "Voir mon score")
                        }
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}
