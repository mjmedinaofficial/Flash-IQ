package com.example.prelimproject.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.prelimproject.MainActivity
import com.example.prelimproject.R
import com.example.prelimproject.ui.theme.ThemeSettings
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Small snapshot of the student's study state, written by the app and read by the
 * widget and the reminder notification (which run without Firestore access).
 */
object StudyCache {
    private const val PREFS = "flashiq_cache"

    data class CachedCard(val deck: String, val question: String, val answer: String)

    fun write(context: Context, dueCount: Int, cards: List<CachedCard>, dueSoonDeck: String?) {
        val json = JSONArray(cards.take(40).map {
            JSONObject().put("d", it.deck).put("q", it.question).put("a", it.answer)
        })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("due", dueCount)
            .putString("cards", json.toString())
            .putString("dueSoon", dueSoonDeck ?: "")
            .apply()
        FlashcardWidget.refreshAll(context)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        FlashcardWidget.refreshAll(context)
    }

    fun dueCount(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("due", 0)
    fun dueSoonDeck(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("dueSoon", "").orEmpty()

    fun cards(context: Context): List<CachedCard> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("cards", "[]")
        val array = JSONArray(raw)
        (0 until array.length()).map {
            val o = array.getJSONObject(it)
            CachedCard(o.optString("d"), o.optString("q"), o.optString("a"))
        }
    }.getOrDefault(emptyList())
}

// ---------------------------------------------------------------------------
// Home-screen widget: a card to review
// ---------------------------------------------------------------------------

class FlashcardWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val cards = StudyCache.cards(context)
        val due = StudyCache.dueCount(context)
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            val card = cards.randomOrNull()
            if (card == null) {
                views.setTextViewText(R.id.widget_deck, "FLASH IQ")
                views.setTextViewText(R.id.widget_question, "No cards yet")
                views.setTextViewText(R.id.widget_answer, "Open the app to see your decks.")
            } else {
                views.setTextViewText(R.id.widget_deck, card.deck.uppercase())
                views.setTextViewText(R.id.widget_question, card.question)
                views.setTextViewText(R.id.widget_answer, card.answer)
            }
            views.setTextViewText(R.id.widget_footer, if (due > 0) "$due due today · Tap to study" else "Tap to study")
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, FlashcardWidget::class.java))
            if (ids.isNotEmpty()) FlashcardWidget().onUpdate(context, manager, ids)
        }
    }
}

// ---------------------------------------------------------------------------
// Daily study reminder
// ---------------------------------------------------------------------------

object Reminders {
    private const val CHANNEL = "study_reminders"

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 42,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(context: Context, hour: Int) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.timeInMillis, AlarmManager.INTERVAL_DAY, pendingIntent(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context) {
        if (!hasPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val due = StudyCache.dueCount(context)
        val dueSoon = StudyCache.dueSoonDeck(context)
        val text = when {
            dueSoon.isNotBlank() -> "“$dueSoon” is due soon. A few minutes now keeps you on track."
            due > 0 -> "You have $due card${if (due == 1) "" else "s"} ready to review."
            else -> "Keep your streak going with a quick review."
        }
        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_cards)
            .setContentTitle("Time to study")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(7, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(ThemeSettings.PREFS, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(ThemeSettings.REMINDER_KEY, false)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (enabled) Reminders.schedule(context, prefs.getInt(ThemeSettings.REMINDER_HOUR_KEY, 19))
            return
        }
        if (enabled) Reminders.show(context)
    }
}

// ---------------------------------------------------------------------------
// Connectivity
// ---------------------------------------------------------------------------

/** True while the device has a validated internet connection. */
@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(ConnectivityManager::class.java) }
    var online by remember {
        mutableStateOf(
            manager?.getNetworkCapabilities(manager.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: true
        )
    }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true }
            override fun onLost(network: Network) {
                online = manager?.activeNetwork != null && manager.activeNetwork != network
            }
        }
        runCatching { manager?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { manager?.unregisterNetworkCallback(callback) } }
    }
    return online
}
