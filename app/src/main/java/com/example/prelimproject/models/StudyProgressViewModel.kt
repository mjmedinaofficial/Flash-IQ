package com.example.prelimproject.models

import android.app.Application
import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.TimeZone

/** Leitner box and next review day for one card. */
data class SrsEntry(val box: Int, val dueDay: Long)

/** Everything a student's study history needs. Serialized as one JSON blob. */
data class UserProgress(
    val known: Set<String> = emptySet(),
    val starred: Set<String> = emptySet(),
    val pinnedDecks: Set<String> = emptySet(),
    val days: Set<Long> = emptySet(),
    val lastDeck: String = "",
    val srs: Map<String, SrsEntry> = emptyMap(),
    val dailyGoal: Int = 20,
    val todayDay: Long = 0L,
    val todayCount: Int = 0,
    val updatedAt: Long = 0L
) {
    fun answeredToday(): Int = if (todayDay == today()) todayCount else 0
    fun isDue(cardId: String): Boolean = (srs[cardId]?.dueDay ?: Long.MIN_VALUE) <= today()

    fun toJson(): String = JSONObject().apply {
        put("known", JSONArray(known.toList()))
        put("starred", JSONArray(starred.toList()))
        put("pinned", JSONArray(pinnedDecks.toList()))
        put("days", JSONArray(days.toList()))
        put("lastDeck", lastDeck)
        put("srs", JSONObject().apply { srs.forEach { (id, e) -> put(id, JSONArray(listOf(e.box, e.dueDay))) } })
        put("goal", dailyGoal)
        put("todayDay", todayDay)
        put("todayCount", todayCount)
        put("updatedAt", updatedAt)
    }.toString()

    companion object {
        fun fromJson(raw: String?): UserProgress {
            if (raw.isNullOrBlank()) return UserProgress()
            return runCatching {
                val o = JSONObject(raw)
                fun strings(key: String) = o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
                val srsObj = o.optJSONObject("srs")
                val srs = buildMap {
                    srsObj?.keys()?.forEach { id ->
                        val a = srsObj.getJSONArray(id)
                        put(id, SrsEntry(a.getInt(0), a.getLong(1)))
                    }
                }
                UserProgress(
                    known = strings("known"),
                    starred = strings("starred"),
                    pinnedDecks = strings("pinned"),
                    days = o.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.getLong(it) }.toSet() } ?: emptySet(),
                    lastDeck = o.optString("lastDeck"),
                    srs = srs,
                    dailyGoal = o.optInt("goal", 20),
                    todayDay = o.optLong("todayDay"),
                    todayCount = o.optInt("todayCount"),
                    updatedAt = o.optLong("updatedAt")
                )
            }.getOrDefault(UserProgress())
        }
    }
}

/** Days since 1970 in the device's time zone (java.time needs API 26; minSdk is 24). */
fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

/** Review gaps in days for Leitner boxes 1–5. */
private val BoxIntervals = intArrayOf(0, 1, 3, 7, 14, 30)

/**
 * Per-student study progress with spaced repetition. Saved locally for instant reads and
 * mirrored to Firestore (`progress/{userId}`) so it follows the student between devices.
 */
class StudyProgressViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("flashiq_progress", Context.MODE_PRIVATE)
    private val states = HashMap<String, MutableState<UserProgress>>()

    private val firestore: FirebaseFirestore? =
        if (FirebaseApp.getApps(app).isNotEmpty()) FirebaseFirestore.getInstance() else null

    private fun state(uid: String): MutableState<UserProgress> = states.getOrPut(uid) {
        val local = UserProgress.fromJson(prefs.getString("progress_$uid", null))
        mutableStateOf(local).also { sync(uid, it) }
    }

    /** Pulls the cloud copy once; the newer of local and cloud wins. */
    private fun sync(uid: String, holder: MutableState<UserProgress>) {
        if (uid.isBlank()) return
        val db = firestore ?: return
        viewModelScope.launch {
            runCatching {
                val doc = db.collection("progress").document(uid).get().await()
                val remote = UserProgress.fromJson(doc.getString("json"))
                if (remote.updatedAt > holder.value.updatedAt) {
                    holder.value = remote
                    prefs.edit().putString("progress_$uid", remote.toJson()).apply()
                } else if (holder.value.updatedAt > 0) {
                    push(uid, holder.value)
                }
            }
        }
    }

    private fun push(uid: String, value: UserProgress) {
        val db = firestore ?: return
        db.collection("progress").document(uid)
            .set(mapOf("json" to value.toJson(), "updatedAt" to value.updatedAt))
    }

    private fun update(uid: String, change: (UserProgress) -> UserProgress) {
        if (uid.isBlank()) return
        val holder = state(uid)
        val next = change(holder.value).copy(updatedAt = System.currentTimeMillis())
        holder.value = next
        prefs.edit().putString("progress_$uid", next.toJson()).apply()
        push(uid, next)
    }

    fun progress(uid: String): UserProgress = state(uid).value

    /** Records one answer: moves the card between Leitner boxes and counts toward goal and streak. */
    fun answer(uid: String, cardId: String, deckId: String, known: Boolean) = update(uid) { p ->
        val day = today()
        val box = if (known) ((p.srs[cardId]?.box ?: 0) + 1).coerceAtMost(5) else 0
        val due = day + if (known) BoxIntervals[box] else 0
        p.copy(
            known = if (known) p.known + cardId else p.known - cardId,
            srs = p.srs + (cardId to SrsEntry(box, due)),
            days = p.days + day,
            lastDeck = deckId,
            todayDay = day,
            todayCount = (if (p.todayDay == day) p.todayCount else 0) + 1
        )
    }

    fun resetDeck(uid: String, cardIds: Collection<String>) = update(uid) { p ->
        val ids = cardIds.toSet()
        p.copy(known = p.known - ids, srs = p.srs - ids)
    }

    fun toggleStar(uid: String, cardId: String) = update(uid) { p ->
        p.copy(starred = if (cardId in p.starred) p.starred - cardId else p.starred + cardId)
    }

    fun togglePin(uid: String, deckId: String) = update(uid) { p ->
        p.copy(pinnedDecks = if (deckId in p.pinnedDecks) p.pinnedDecks - deckId else p.pinnedDecks + deckId)
    }

    fun setGoal(uid: String, goal: Int) = update(uid) { it.copy(dailyGoal = goal) }

    /** Consecutive study days ending today (or yesterday, so the streak survives until tonight). */
    fun streak(uid: String): Int {
        val days = progress(uid).days
        var day = today()
        if (day !in days) day -= 1
        var count = 0
        while (day in days) {
            count++
            day--
        }
        return count
    }
}
