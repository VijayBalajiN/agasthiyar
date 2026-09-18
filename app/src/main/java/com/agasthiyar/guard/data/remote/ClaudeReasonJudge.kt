package com.agasthiyar.guard.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReasonVerdict(val valid: Boolean, val feedback: String)

private const val MODEL = "claude-haiku-4-5-20251001"

private val LAZY_PHRASES = listOf(
    "idk", "no reason", "just because", "test test", "asdf", "lol", "nothing really", "dont know",
)

/**
 * Section 2 step 4's one deliberate exception to the privacy rule: this one line of
 * text (and only this) leaves the device, sent straight to Anthropic's API using the
 * user's own key — never through any server of ours. Falls back to a local heuristic
 * if there's no key configured or the call fails, so the gate never simply falls open.
 */
object ClaudeReasonJudge {
    suspend fun judge(reason: String, appName: String, apiKey: String?): ReasonVerdict {
        if (apiKey == null) return heuristicCheck(reason)
        return try {
            withContext(Dispatchers.IO) { callClaude(apiKey, reason, appName) }
        } catch (e: Exception) {
            heuristicCheck(reason)
        }
    }

    private fun callClaude(apiKey: String, reason: String, appName: String): ReasonVerdict {
        val prompt = "You are a strict but fair gatekeeper inside a personal focus app. The user is trying to " +
            "override a block on \"$appName\" and must give a real, specific reason. Reject anything vague, " +
            "generic, a joke, keyboard-mashed, or just padded to hit a character count (e.g. \"I really need to " +
            "check this right now because it's important\" is vague and should be rejected). Accept anything " +
            "that reads like a genuine, concrete reason a real person would type in a hurry, even if brief.\n\n" +
            "Reason submitted: \"$reason\"\n\n" +
            "Respond with ONLY raw JSON, no markdown fences, no preamble, in exactly this shape:\n" +
            "{\"valid\": true or false, \"feedback\": \"one short sentence, said directly to the user, max 15 words\"}"

        val body = JSONObject().apply {
            put("model", MODEL)
            put("max_tokens", 200)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    },
                ),
            )
        }

        val connection = (URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-api-key", apiKey)
            setRequestProperty("anthropic-version", "2023-06-01")
            connectTimeout = 15_000
            readTimeout = 15_000
        }

        try {
            connection.outputStream.bufferedWriter().use { it.write(body.toString()) }

            if (connection.responseCode !in 200..299) {
                throw IOException("Claude API returned ${connection.responseCode}")
            }

            val responseText = connection.inputStream.bufferedReader().use { it.readText() }
            val content = JSONObject(responseText).getJSONArray("content")
            val textBlock = (0 until content.length())
                .map { content.getJSONObject(it) }
                .first { it.getString("type") == "text" }
                .getString("text")

            val cleaned = textBlock.replace("```json", "").replace("```", "").trim()
            val parsed = JSONObject(cleaned)
            return ReasonVerdict(parsed.getBoolean("valid"), parsed.optString("feedback", ""))
        } finally {
            connection.disconnect()
        }
    }
}

fun heuristicCheck(reason: String): ReasonVerdict {
    val trimmed = reason.trim()
    val lower = trimmed.lowercase()
    val uniqueWords = lower.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
    return when {
        uniqueWords.size < 4 -> ReasonVerdict(false, "That's too repetitive to count as a real reason.")
        LAZY_PHRASES.any { lower.contains(it) } -> ReasonVerdict(false, "That reads like a placeholder, not a real reason.")
        else -> ReasonVerdict(true, "")
    }
}
