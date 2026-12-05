package com.smartnotes.ai.data.remote

import com.smartnotes.ai.data.local.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BixbyAskResult(
    val answer: String,
    val referencedNoteIds: List<String>,
    val isOfflineFallback: Boolean = false
)

/**
 * Communicates strictly with your secured server-side Gemini backend proxy
 * (`/api/bixby/ask`, `/api/bixby/note-action`, `/api/bixby/ocr`).
 * Never stores or transmits a Gemini API key inside the Android APK.
 */
class BixbyBackendClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun askNotes(
        baseUrl: String,
        question: String,
        notes: List<NoteEntity>
    ): BixbyAskResult = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (cleanUrl.isBlank()) {
            return@withContext offlineLocalAnswer(question, notes)
        }

        runCatching {
            val notesArray = JSONArray()
            notes.take(25).forEach { n ->
                notesArray.put(
                    JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("content", n.content.take(2000))
                    }
                )
            }
            val payload = JSONObject().apply {
                put("question", question)
                put("notes", notesArray)
            }
            val request = Request.Builder()
                .url("$cleanUrl/api/bixby/ask")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext offlineLocalAnswer(question, notes)
                }
                val body = JSONObject(resp.body?.string().orEmpty())
                val refs = mutableListOf<String>()
                val refArr = body.optJSONArray("referencedNoteIds")
                if (refArr != null) {
                    for (i in 0 until refArr.length()) refs.add(refArr.optString(i))
                }
                BixbyAskResult(
                    answer = body.optString("answer", "No response returned."),
                    referencedNoteIds = refs,
                    isOfflineFallback = false
                )
            }
        }.getOrElse {
            offlineLocalAnswer(question, notes)
        }
    }

    suspend fun runNoteAction(
        baseUrl: String,
        action: String,
        title: String,
        content: String
    ): String = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (cleanUrl.isBlank()) {
            return@withContext localNoteTransform(action, title, content)
        }

        runCatching {
            val payload = JSONObject().apply {
                put("action", action)
                put("title", title)
                put("content", content)
            }
            val request = Request.Builder()
                .url("$cleanUrl/api/bixby/note-action")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext localNoteTransform(action, title, content)
                val body = JSONObject(resp.body?.string().orEmpty())
                body.optString("result").ifBlank { localNoteTransform(action, title, content) }
            }
        }.getOrElse {
            localNoteTransform(action, title, content)
        }
    }

    private fun offlineLocalAnswer(question: String, notes: List<NoteEntity>): BixbyAskResult {
        val terms = question.lowercase().split(Regex("\\W+")).filter { it.length >= 3 }
        val matches = notes.filter { n ->
            val haystack = "${n.title} ${n.content} ${n.tagsCsv}".lowercase()
            terms.any { haystack.contains(it) }
        }.ifEmpty { notes.take(3) }

        val summary = buildString {
            append("On-device match across ${matches.size} saved note(s):\n")
            matches.take(4).forEach { n ->
                val snippet = n.content.replace("\n", " ").take(110)
                append("• ${n.title}: $snippet\n")
            }
            append("\nConnect your secured Gemini proxy URL in Settings for full generative answers.")
        }
        return BixbyAskResult(
            answer = summary,
            referencedNoteIds = matches.map { it.id },
            isOfflineFallback = true
        )
    }

    private fun localNoteTransform(action: String, title: String, content: String): String {
        val lines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
        return when (action) {
            "summarize" -> "Summary of $title:\n" + lines.take(3).joinToString("\n") { "• $it" }
            "extract_points" -> "Key Points:\n" + lines.take(5).mapIndexed { i, l -> "${i + 1}. $l" }.joinToString("\n")
            else -> content
        }
    }
}
