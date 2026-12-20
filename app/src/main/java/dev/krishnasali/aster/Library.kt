package dev.krishnasali.aster

import java.text.Normalizer
import java.util.Locale

enum class Space(val title: String) { DAILY("Everyday"), FOCUS("Focus") }

private val accents = Regex("\\p{Mn}+")
private val words = Regex("[^\\p{L}\\p{N}]+")
private fun fold(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace(accents, "").lowercase(Locale.ROOT).replace(words, " ").trim()

data class Entry(val id: String, val name: String) {
    val key = fold(name)
    val initials = key.split(" ").joinToString("") { it.take(1) }
    val pkg = id.substringBefore('/')
}

fun search(entries: List<Entry>, query: String): List<Entry> {
    val q = fold(query)
    if (q.isBlank()) return entries
    return entries.mapNotNull { app ->
        val score = when {
            app.key == q -> 0
            app.key.startsWith(q) -> 1
            app.key.contains(" $q") -> 2
            app.initials.startsWith(q) -> 3
            app.key.contains(q) -> 4
            app.pkg.lowercase(Locale.ROOT).contains(q) -> 5
            else -> return@mapNotNull null
        }
        score to app
    }.sortedBy { it.first }.map { it.second }
}

const val CAPACITY = 4
fun dock(ids: List<String>, entries: List<Entry>): List<Entry> {
    val index = entries.associateBy { it.id }
    return ids.distinct().mapNotNull(index::get).take(CAPACITY)
}

fun suggestions(entries: List<Entry>, space: Space): List<String> {
    val roles = when (space) {
        Space.DAILY -> listOf("dialer|phone", "messaging|messages", "chrome|browser", "camera")
        Space.FOCUS -> listOf("clock", "calendar", "notes|keep", "calculator")
    }
    val first = roles.mapNotNull { role ->
        entries.firstOrNull { Regex(role).containsMatchIn(it.key + " " + it.pkg.lowercase()) }
    }
    return (first + entries).map { it.id }.distinct().take(CAPACITY)
}

fun movePin(ids: List<String>, id: String, by: Int): List<String> {
    val i = ids.indexOf(id)
    if (i < 0 || i + by !in ids.indices) return ids
    return ids.toMutableList().apply { add(i + by, removeAt(i)) }
}

const val SESSION_MS = 25L * 60 * 1000
fun remaining(end: Long, now: Long) = (end - now).coerceIn(0, SESSION_MS)
