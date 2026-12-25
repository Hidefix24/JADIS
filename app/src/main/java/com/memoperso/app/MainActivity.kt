package com.memoperso.app

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.time.LocalDate

class Ouverture(val date: LocalDate, val id: String)

fun ouvrirHistoire(context: Context, date: LocalDate, id: String?): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (id != null) data = Uri.parse("memoperso://histoire/$date/${Uri.encode(id)}")
    }
    return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
}

private fun Intent.ouverture(): Ouverture? {
    val lien = data ?: return null
    if (lien.scheme != "memoperso" || lien.host != "histoire") return null
    val segments = lien.pathSegments
    if (segments.size != 2) return null
    val date = runCatching { LocalDate.parse(segments[0]) }.getOrNull() ?: return null
    return Ouverture(date, segments[1])
}

class MainActivity : ComponentActivity() {

    private var jour by mutableStateOf(LocalDate.now())
    private var ouverture by mutableStateOf<Ouverture?>(null)
    private val horloge = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            jour = LocalDate.now()
        }
    }

    private val demandeNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ouverture = intent.ouverture()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            demandeNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Rappel.planifier(this)
        setContent {
            MemoTheme {
                MemoApp(jour, ouverture)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        jour = LocalDate.now()
        ouverture = intent.ouverture()
    }

    override fun onStart() {
        super.onStart()
        val filtre = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, horloge, filtre, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onResume() {
        super.onResume()
        jour = LocalDate.now()
    }

    override fun onStop() {
        unregisterReceiver(horloge)
        super.onStop()
    }
}
