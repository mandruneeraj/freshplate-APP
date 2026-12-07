package com.example.freshplate

import android.app.Activity
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Base64
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text   // the plain Text: language names must NOT be translated
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import coil.compose.rememberAsyncImagePainter
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedDeque
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// =====================================================================
// ApiKeys.kt
// =====================================================================

/**
 * Paste your API keys here (between the quotes). This ApiKeys block is the only place you edit for keys.
 * Don't upload this file to GitHub or share it publicly.
 */
object ApiKeys {
    // USDA FoodData Central key (free): https://fdc.nal.usda.gov/api-key-signup
    // "DEMO_KEY" is shared by everyone and hits its limit quickly.
    const val USDA = "DEMO_KEY"

    // Gemini API key (free tier): https://aistudio.google.com/apikey
    // Leave empty ("") to use the weaker on-device photo recognition instead.
    // With a key, photos are identified by Gemini and the nutrition is estimated from the picture.
    const val GEMINI = ""

    // Model used for photo recognition. If you get "model not found", change this
    // to a current Gemini Flash model name from https://ai.google.dev/gemini-api/docs/models
    const val GEMINI_MODEL = "gemini-flash-latest"
}

// =====================================================================
// AiKeys.kt
// =====================================================================

/**
 * Free AI services (free tiers with no card and no expiring trial credit).
 * Model names are NOT fixed here: they are looked up live from each provider (see AiConfig.candidates),
 * so a provider renaming or retiring a model can no longer break the app. defaultModel is only a last resort.
 */
enum class AiProvider(
    val label: String, val defaultModel: String, val url: String, val keyPage: String,
    val vision: Boolean = true, val modelsUrl: String = ""
) {
    GEMINI("Google Gemini (free)", GeminiConfig.MODEL, "", "https://aistudio.google.com/apikey"),
    GROQ("Groq (free)", "openai/gpt-oss-120b", "https://api.groq.com/openai/v1/chat/completions", "https://console.groq.com/keys", true, "https://api.groq.com/openai/v1/models"),
    MISTRAL("Mistral (free)", "mistral-small-latest", "https://api.mistral.ai/v1/chat/completions", "https://console.mistral.ai/api-keys", true, "https://api.mistral.ai/v1/models"),
    OPENROUTER("OpenRouter (free models)", "google/gemma-3-27b-it:free", "https://openrouter.ai/api/v1/chat/completions", "https://openrouter.ai/keys", true, "https://openrouter.ai/api/v1/models")
}

/**
 * Up to 5 AI keys. The app tries your "first choice", and if that one fails (quota, overload, bad key, offline)
 * it automatically tries the next provider that has a key. Keys are stored only on this phone.
 */
object AiConfig {
    const val VERSION = "ai-v6"

    private val keys = mutableMapOf<AiProvider, String>()
    private val models = mutableMapOf<AiProvider, String>()
    private val on = mutableMapOf<AiProvider, Boolean>()
    var version by mutableIntStateOf(0)      // bumps on every change so the screen refreshes
        private set
    var preferred by mutableStateOf(AiProvider.GEMINI)
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    private var appCtx: Context? = null
    /** Technical details of the last failure (shown only by the Test buttons; users see a plain sentence). */
    @Volatile var lastDetails: String = ""
    private val coolUntil = java.util.concurrent.ConcurrentHashMap<AiProvider, Long>()
    private val modelCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private fun cool(p: AiProvider, ms: Long) { coolUntil[p] = System.currentTimeMillis() + ms }
    private fun resting(p: AiProvider) = (coolUntil[p] ?: 0L) > System.currentTimeMillis()
    private fun forget(p: AiProvider) { coolUntil.remove(p); modelCache.keys.filter { it.startsWith(p.name) }.forEach { modelCache.remove(it) } }

    /** True when the phone has an internet connection (so we never wait 14 s for nothing). */
    fun online(): Boolean {
        val cm = appCtx?.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return true
        val n = cm.activeNetwork ?: return false
        val c = cm.getNetworkCapabilities(n) ?: return false
        return c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun load(c: Context) {
        appCtx = c.applicationContext
        val p = prefs(c)
        AiProvider.values().filter { it != AiProvider.GEMINI }.forEach {
            keys[it] = p.getString("ai_key_${it.name}", "")?.trim() ?: ""
        }
        AiProvider.values().forEach { models[it] = p.getString("ai_model_${it.name}", "")?.trim() ?: "" }
        AiProvider.values().forEach { on[it] = p.getBoolean("ai_on_${it.name}", true) }
        preferred = AiProvider.values().firstOrNull { it.name == p.getString("ai_preferred", null) } ?: AiProvider.GEMINI
        version++
    }

    fun key(p: AiProvider): String = if (p == AiProvider.GEMINI) GeminiConfig.key else keys[p] ?: ""
    fun model(p: AiProvider): String = models[p]?.ifBlank { null } ?: p.defaultModel
    fun hasKey(p: AiProvider) = key(p).isNotBlank()
    fun enabled(p: AiProvider) = on[p] ?: true
    /** A provider is used only when it has a key AND its switch is on. */
    fun active(p: AiProvider) = hasKey(p) && enabled(p)
    val anyActive: Boolean get() = AiProvider.values().any { active(it) }

    fun setEnabled(c: Context, p: AiProvider, value: Boolean) {
        on[p] = value
        forget(p)
        prefs(c).edit().putBoolean("ai_on_${p.name}", value).apply()
        version++
    }

    fun save(c: Context, p: AiProvider, newKey: String, newModel: String) {
        forget(p)
        val k = newKey.trim()
        if (p == AiProvider.GEMINI) { if (k.isNotEmpty()) GeminiConfig.save(c, k) }
        else if (k.isNotEmpty()) { keys[p] = k; prefs(c).edit().putString("ai_key_${p.name}", k).apply() }
        val m = newModel.trim()
        models[p] = m
        prefs(c).edit().putString("ai_model_${p.name}", m).apply()
        version++
    }

    fun remove(c: Context, p: AiProvider) {
        forget(p)
        if (p == AiProvider.GEMINI) GeminiConfig.save(c, "") else { keys[p] = ""; prefs(c).edit().remove("ai_key_${p.name}").apply() }
        version++
    }

    fun prefer(c: Context, p: AiProvider) {
        preferred = p
        prefs(c).edit().putString("ai_preferred", p.name).apply()
        version++
    }

    /** Providers that have a key, first choice first. */
    private fun order(): List<AiProvider> =
        AiProvider.values().filter { active(it) && !resting(it) }.sortedBy { if (it == preferred) 0 else 1 }

    /** Which provider answered last (shown by the "Test AI" button). */
    @Volatile var lastUsed: String = ""

    /**
     * Fast and robust: starts your first-choice provider at once; if it has not answered after 4 seconds, or it
     * fails, the next provider starts in parallel. The first good answer wins. Never waits longer than [deadlineMs].
     * [parts] uses the Gemini format ("text" parts and an "inline_data" image part).
     * The [gemini] argument is kept only so older code still compiles; Gemini is called directly in here now.
     */
    @Suppress("UNUSED_PARAMETER")
    fun call(parts: JSONArray, gemini: ((JSONArray) -> JSONObject)? = null, deadlineMs: Long = 14_000, only: AiProvider? = null): JSONObject {
        lastDetails = ""
        if (!online()) throw IllegalStateException("No internet connection right now.")
        val hasImg = (0 until parts.length()).any { parts.getJSONObject(it).has("inline_data") }
        val list = if (only != null) listOf(only).filter { hasKey(it) } else order().filter { !hasImg || it.vision }
        if (list.isEmpty()) throw IllegalStateException(
            when {
                only != null -> "No key saved for ${only.label}."
                AiProvider.values().any { active(it) && resting(it) } -> "The free AI limit is used up for a moment."
                hasImg -> "No photo-capable AI is switched on. Add or switch on Gemini in Profile > Advanced."
                else -> "No AI key is switched on. Add one in Profile > Advanced."
            }
        )
        val pool = java.util.concurrent.Executors.newFixedThreadPool(list.size)
        val cs = java.util.concurrent.ExecutorCompletionService<Pair<AiProvider, JSONObject>>(pool)
        val errors = mutableListOf<String>()
        var started = 0
        var pending = 0
        fun startNext() {
            val p = list[started++]
            pending++
            cs.submit {
                try {
                    p to (if (p == AiProvider.GEMINI) geminiDirect(parts) else openAiStyle(p, parts))
                } catch (e: Exception) {
                    val m = e.message ?: e.javaClass.simpleName
                    // A provider that said "too many requests" or "bad key" rests for a while, so the next try skips it at once.
                    if (only == null) {
                        if (m.contains("HTTP 429")) cool(p, 90_000)
                        else if (m.contains("HTTP 401") || m.contains("HTTP 403")) cool(p, 600_000)
                    }
                    throw IllegalStateException("${p.label}: ${m.take(200)}")
                }
            }
        }
        val end = System.currentTimeMillis() + deadlineMs
        try {
            startNext()
            while (pending > 0 && System.currentTimeMillis() < end) {
                val left = end - System.currentTimeMillis()
                val wait = if (started < list.size) minOf(4_000L, left) else left
                val f = cs.poll(wait, java.util.concurrent.TimeUnit.MILLISECONDS)
                if (f == null) {
                    if (started < list.size) startNext()
                    continue
                }
                pending--
                try {
                    val (p, json) = f.get()
                    lastUsed = p.label
                    return json
                } catch (e: java.util.concurrent.ExecutionException) {
                    errors.add(e.cause?.message ?: "failed")
                    if (started < list.size) startNext()
                }
            }
        } finally {
            pool.shutdownNow()
        }
        lastDetails = errors.joinToString("\n")
        throw IllegalStateException(plain(errors))
    }

    /** One plain sentence for the user. The technical text stays in [lastDetails]. */
    private fun plain(errors: List<String>): String {
        val all = errors.joinToString(" ")
        return when {
            all.isBlank() -> "The connection is too slow right now."
            all.contains("HTTP 429") || all.contains("quota", true) || all.contains("RESOURCE_EXHAUSTED") -> "The free AI limit is used up for a moment."
            all.contains("HTTP 401") || all.contains("HTTP 403") || all.contains("not valid", true) || all.contains("key not accepted") ->
                "An AI key was not accepted. Check it in Profile > Advanced."
            all.contains("not reachable") -> "The connection is too weak right now."
            else -> "The AI is busy right now."
        }
    }

    private fun post(url: String, headers: Map<String, String>, body: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 5_000
            conn.readTimeout = 13_000
            conn.setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = try { JSONObject(resp).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                val hint = when (code) {
                    401, 403 -> " (key not accepted)"
                    429 -> " (quota or credits used up - an API key needs its own credit; a ChatGPT Plus subscription does not include one)"
                    503, 500, 502, 504 -> " (server busy)"
                    else -> ""
                }
                throw IllegalStateException("HTTP $code$hint ${msg ?: resp.take(100)}")
            }
            return resp
        } catch (e: IOException) {
            throw IllegalStateException("not reachable - ${e.javaClass.simpleName}")
        } finally {
            conn.disconnect()
        }
    }

    @Volatile private var discovered: List<String> = emptyList()

    /** Asks Google which Gemini models this key can use right now (names change often), newest Flash first. */
    private fun discoverGemini(): List<String> {
        if (discovered.isNotEmpty()) return discovered
        return try {
            val conn = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200").openConnection() as HttpURLConnection
            conn.connectTimeout = 5_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("x-goog-api-key", key(AiProvider.GEMINI))
            val text = try {
                if (conn.responseCode !in 200..299) "" else conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val arr = JSONObject(text).optJSONArray("models") ?: return emptyList()
            val rx = Regex("^gemini-(\\d+(?:\\.\\d+)?)-flash(-lite)?$")
            val found = (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val name = o.optString("name").removePrefix("models/")
                val methods = o.optJSONArray("supportedGenerationMethods")?.toString() ?: ""
                val m = rx.find(name)
                if (m == null || !methods.contains("generateContent")) null
                else Triple(name, m.groupValues[1].toDouble(), m.groupValues[2].isNotEmpty())
            }.sortedWith(compareByDescending<Triple<String, Double, Boolean>> { it.second }.thenBy { it.third }).map { it.first }
            if (found.isNotEmpty()) discovered = found
            found
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun geminiDirect(parts: JSONArray): JSONObject {
        fun body(noThinking: Boolean): String {
            val cfg = JSONObject().put("responseMimeType", "application/json").put("temperature", 0.2)
            if (noThinking) cfg.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            return JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                .put("generationConfig", cfg).toString()
        }
        val headers = mapOf("x-goog-api-key" to key(AiProvider.GEMINI))
        val tried = mutableListOf<String>()
        val problems = mutableListOf<String>()

        fun attempt(m: String): JSONObject? {
            tried.add(m)
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$m:generateContent"
            try {
                val resp = try {
                    post(url, headers, body(true))
                } catch (e: IllegalStateException) {
                    if (e.message?.startsWith("HTTP 400") == true) post(url, headers, body(false)) else throw e
                }
                val p2 = JSONObject(resp).optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                    ?: throw IllegalStateException("empty answer")
                val sb = StringBuilder()
                for (i in 0 until p2.length()) sb.append(p2.getJSONObject(i).optString("text"))
                return parseJson(sb.toString())
            } catch (e: IllegalStateException) {
                val msg = e.message ?: ""
                problems.add("$m: ${msg.take(110)}")
                // A key that is wrong will fail on every model, so stop. Everything else: try another model.
                if (msg.startsWith("HTTP 401") || msg.startsWith("HTTP 403") || (msg.startsWith("HTTP 400") && msg.contains("API key not valid"))) throw e
                return null
            }
        }

        // 1) the model you chose (or the default), 2) whatever Google says is available now, 3) generic aliases.
        attempt(model(AiProvider.GEMINI))?.let { return it }
        for (m in discoverGemini().filter { it !in tried }.take(2)) attempt(m)?.let { return it }
        for (m in listOf("gemini-flash-latest", "gemini-flash-lite-latest").filter { it !in tried }) attempt(m)?.let { return it }
        throw IllegalStateException(problems.joinToString("; ").take(400))
    }

    /** Which models to try, best first. Asked live from the provider, so renamed or retired models never matter. */
    private fun candidates(p: AiProvider, image: Boolean): List<String> {
        val ck = p.name + image
        modelCache[ck]?.let { return it }
        val fallback = listOf(model(p)).filter { it.isNotBlank() }
        if (p.modelsUrl.isBlank()) return fallback
        val found: List<String> = try {
            val conn = URL(p.modelsUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 5_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("Authorization", "Bearer ${key(p)}")
            val text = try {
                if (conn.responseCode !in 200..299) "" else conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val arr = JSONObject(text).optJSONArray("data") ?: JSONArray()
            rank(p, (0 until arr.length()).map { arr.getJSONObject(it) }, image)
        } catch (e: Exception) {
            emptyList()
        }
        val result = (found + fallback).distinct()
        if (found.isNotEmpty()) modelCache[ck] = result
        return result
    }

    private fun rank(p: AiProvider, items: List<JSONObject>, image: Boolean): List<String> {
        val skip = Regex("(?i)guard|whisper|tts|orpheus|embed|moderation|ocr|safeguard|transcri|audio|compound|rerank|image-gen|dall")
        val ids = when (p) {
            AiProvider.MISTRAL -> items.filter { o ->
                val c = o.optJSONObject("capabilities")
                (c == null || c.optBoolean("completion_chat", true)) && (!image || c?.optBoolean("vision", false) == true)
            }.map { it.optString("id") }
            AiProvider.OPENROUTER -> items.filter { o ->
                val pr = o.optJSONObject("pricing")
                val free = o.optString("id").endsWith(":free") || (pr != null && pr.optString("prompt") == "0" && pr.optString("completion") == "0")
                val mods = o.optJSONObject("architecture")?.optJSONArray("input_modalities")?.toString() ?: ""
                free && (!image || mods.contains("image"))
            }.map { it.optString("id") }
            else -> items.map { it.optString("id") }
        }.filter { it.isNotBlank() && !skip.containsMatchIn(it) }
        val prefer = when (p) {
            AiProvider.GROQ -> if (image) Regex("(?i)vision|scout|maverick|vl|llama-4") else Regex("(?i)gpt-oss-120b|gpt-oss-20b")
            AiProvider.MISTRAL -> Regex("(?i)small|medium")
            AiProvider.OPENROUTER -> Regex("(?i)gemma|gemini|llama|qwen|mistral")
            else -> Regex(".")
        }
        return ids.sortedBy { if (prefer.containsMatchIn(it)) 0 else 1 }
    }

    private fun openAiStyle(p: AiProvider, parts: JSONArray): JSONObject {
        var text = ""
        var image: String? = null
        for (i in 0 until parts.length()) {
            val o = parts.getJSONObject(i)
            if (o.has("text")) text += o.getString("text") + "\n"
            val d = o.optJSONObject("inline_data")
            if (d != null) image = d.getString("data")
        }
        val content = JSONArray().put(JSONObject().put("type", "text").put("text", text.trim()))
        if (image != null) {
            content.put(
                JSONObject().put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$image").put("detail", "low"))
            )
        }
        var last: IllegalStateException? = null
        for (m in candidates(p, image != null).take(3)) {
            try {
                val body = JSONObject()
                    .put("model", m)
                    .put("temperature", 0.2)
                    .put("max_tokens", 1500)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
                if (m.contains("gpt-oss")) body.put("reasoning_effort", "low")
                val resp = post(p.url, mapOf("Authorization" to "Bearer ${key(p)}"), body.toString())
                val answer = JSONObject(resp).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
                return parseJson(answer)
            } catch (e: IllegalStateException) {
                val msg = e.message ?: ""
                // Key problems, limits and no-network will not change with another model: stop here.
                if (msg.startsWith("HTTP 401") || msg.startsWith("HTTP 403") || msg.startsWith("HTTP 429") || msg.startsWith("not reachable")) throw e
                modelCache.remove(p.name + (image != null))   // the model list may have changed: ask again next time
                last = e
            }
        }
        throw last ?: IllegalStateException("no model available")
    }

    private fun parseJson(text: String): JSONObject {
        var t = text.trim()
        if (t.startsWith("```")) t = t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val s = t.indexOf('{')
        val e = t.lastIndexOf('}')
        if (s < 0 || e <= s) throw IllegalStateException("answer was not in the expected format")
        return JSONObject(t.substring(s, e + 1))
    }
}

/** The "AI keys" block shown under Account > Advanced. */
@Composable
fun AiKeysSection() {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    @Suppress("UNUSED_VARIABLE") val v = AiConfig.version   // re-draw when keys change

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Free AI keys. Add as many as you like and switch each one on or off. The app uses your first choice and automatically moves to the next one that is on if it fails or hits its free limit, so together they give you far more free use. (Free plans always have some limits.)",
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
        )
        val withKeys = AiProvider.values().filter { AiConfig.active(it) }
        if (withKeys.size > 1) {
            Text("Try first:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                withKeys.forEach { p ->
                    FilterChip(selected = AiConfig.preferred == p, onClick = { AiConfig.prefer(context, p) }, label = { Text(p.label) })
                }
            }
        }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        var testing by remember { mutableStateOf(false) }
        var testResult by remember { mutableStateOf("") }
        Button(
            onClick = {
                testing = true; testResult = ""
                scope.launch {
                    val t0 = System.currentTimeMillis()
                    testResult = withContext(Dispatchers.IO) {
                        try {
                            AiConfig.call(JSONArray().put(JSONObject().put("text", "Reply with only this JSON: {\"ok\": true}")), deadlineMs = 15_000)
                            "Working: ${AiConfig.lastUsed} answered in ${(System.currentTimeMillis() - t0) / 100 / 10.0} s"
                        } catch (e: Exception) {
                            "Not working: ${e.message}" + AiConfig.lastDetails.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty()
                        }
                    }
                    testing = false
                }
            },
            enabled = withKeys.isNotEmpty() && !testing, shape = RoundedCornerShape(14.dp)
        ) { Text(if (testing) "Testing…" else "Test my AI keys") }
        if (testResult.isNotEmpty()) Text(testResult, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
        AiProvider.values().forEach { p ->
            var key by remember(p) { mutableStateOf("") }
            var res by remember(p) { mutableStateOf("") }
            var checking by remember(p) { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            p.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (AiConfig.active(p)) scheme.primary else scheme.onSurface
                        )
                        Text(
                            when {
                                !AiConfig.hasKey(p) -> "No key yet"
                                AiConfig.enabled(p) -> "Key saved - ON"
                                else -> "Key saved - OFF"
                            },
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = AiConfig.enabled(p),
                        onCheckedChange = { AiConfig.setEnabled(context, p, it) }
                    )
                }
                OutlinedTextField(
                    value = key,
                    // Saved automatically as soon as you paste or type it - no Save button needed.
                    onValueChange = { key = it; if (it.isNotBlank()) AiConfig.save(context, p, it, "") },
                    placeholder = { Text(if (AiConfig.hasKey(p)) "Key saved - paste a new one to replace" else "Paste ${p.label} API key") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (AiConfig.hasKey(p)) TextButton(onClick = { AiConfig.remove(context, p); key = ""; res = "" }) { Text("Remove") }
                    if (AiConfig.hasKey(p)) TextButton(
                        enabled = !checking,
                        onClick = {
                            checking = true; res = ""
                            scope.launch {
                                val t0 = System.currentTimeMillis()
                                res = withContext(Dispatchers.IO) {
                                    try {
                                        AiConfig.call(JSONArray().put(JSONObject().put("text", "Reply with only this JSON: {\"ok\": true}")), deadlineMs = 20_000, only = p)
                                        "Working (${(System.currentTimeMillis() - t0) / 100 / 10.0} s)"
                                    } catch (e: Exception) {
                                        "Not working: ${e.message}" + AiConfig.lastDetails.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty()
                                    }
                                }
                                checking = false
                            }
                        }
                    ) { Text(if (checking) "Testing…" else "Test") }
                    TextButton(onClick = { try { uri.openUri(p.keyPage) } catch (_: Exception) {} }) { Text("Get a key") }
                }
                if (res.isNotEmpty()) Text(res, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
            }
        }
    }
}

// =====================================================================
// GeminiConfig.kt
// =====================================================================

/**
 * Gemini (Google AI) settings.
 * Paste your key once in Account (top-right on Home). It is saved on the phone.
 * Free-tier key: https://aistudio.google.com/apikey
 *
 * When ON, photos are sent to Google for analysis and identified by Gemini.
 */
object GeminiConfig {
    /** Optional: you can also hard-code a key here. A key saved in the app takes priority. */
    const val BUILT_IN_KEY = ""

    // If you get "model not found", try another current Flash model from
    // https://ai.google.dev/gemini-api/docs/models
    const val MODEL = "gemini-flash-latest"

    var key by mutableStateOf(BUILT_IN_KEY)
        private set

    /** AI photo recognition is always used when a key exists (add it in Account). */
    val active: Boolean get() = AiConfig.anyActive

    private fun prefs(context: Context) = context.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    fun load(context: Context) {
        val p = prefs(context)
        val saved = p.getString("gemini_key", null)
        key = if (!saved.isNullOrBlank()) saved.trim() else BUILT_IN_KEY
    }

    fun save(context: Context, newKey: String) {
        val k = newKey.trim()
        prefs(context).edit().putString("gemini_key", k).apply()
        key = if (k.isNotEmpty()) k else BUILT_IN_KEY
    }
}

// =====================================================================
// Auth.kt
// =====================================================================

/**
 * Google sign-in uses the Web client ID that comes with your Firebase project (google-services.json),
 * so you normally do not have to paste anything. Only fill this if you use Google sign-in WITHOUT Firebase.
 */
object AuthConfig {
    const val GOOGLE_WEB_CLIENT_ID = "525360085254-sd6fea430g9uv7902qifgm86o4hq4cgh.apps.googleusercontent.com"

    fun webClientId(context: Context): String {
        if (GOOGLE_WEB_CLIENT_ID.isNotBlank()) return GOOGLE_WEB_CLIENT_ID
        // generated by the google-services plugin when google-services.json contains the Web client
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id != 0) context.getString(id) else ""
    }
}

fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Real accounts via Firebase Authentication (e-mail + password, Google, Apple) when google-services.json
 * is added to the project (see SETUP-ACCOUNTS.txt). Without it the app falls back to accounts stored
 * on this phone only, so it still runs.
 */
object AuthManager {
    var name by mutableStateOf("")
        private set
    var email by mutableStateOf("")
        private set
    var provider by mutableStateOf("")
        private set
    var photoUrl by mutableStateOf("")
        private set
    var verified by mutableStateOf(false)
        private set
    var signedIn by mutableStateOf(false)
        private set
    var guest by mutableStateOf(false)
        private set
    /** True when Firebase is configured (real cloud accounts). */
    var cloud by mutableStateOf(false)
        private set

    val needsAuth: Boolean get() = !signedIn && !guest

    private fun prefs(c: Context) = c.getSharedPreferences("freshplate_auth", Context.MODE_PRIVATE)
    private fun auth(): FirebaseAuth? = if (cloud) FirebaseAuth.getInstance() else null

    fun load(c: Context) {
        cloud = try { FirebaseApp.getApps(c).isNotEmpty() } catch (_: Throwable) { false }
        val p = prefs(c)
        guest = p.getBoolean("guest", false)
        if (cloud) {
            applyUser(FirebaseAuth.getInstance().currentUser)
            FirebaseAuth.getInstance().currentUser?.reload()?.addOnCompleteListener {
                applyUser(FirebaseAuth.getInstance().currentUser)
            }
        } else {
            email = p.getString("session_email", "") ?: ""
            name = p.getString("session_name", "") ?: ""
            provider = p.getString("session_provider", "") ?: ""
            signedIn = email.isNotEmpty()
        }
    }

    private fun applyUser(u: FirebaseUser?) {
        if (u == null) {
            name = ""; email = ""; provider = ""; photoUrl = ""; verified = false; signedIn = false
            return
        }
        email = u.email ?: ""
        name = u.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
        photoUrl = u.photoUrl?.toString() ?: ""
        verified = u.isEmailVerified
        provider = when (u.providerData.map { it.providerId }.firstOrNull { it != "firebase" }) {
            "google.com" -> "Google"
            "apple.com" -> "Apple"
            "microsoft.com" -> "Microsoft"
            "github.com" -> "GitHub"
            "password" -> "E-mail"
            else -> "Account"
        }
        signedIn = true
        guest = false
    }

    private fun friendly(e: Exception?): String = when (e) {
        is FirebaseAuthUserCollisionException ->
            if (e.errorCode == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL")
                "This e-mail is already registered with another sign-in method (e-mail, Google or Microsoft). Use that one."
            else "An account with this e-mail already exists. Try signing in."
        is FirebaseAuthWeakPasswordException -> "That password is too weak. Use at least 6 characters."
        is FirebaseAuthInvalidUserException -> "No account found for this e-mail."
        is FirebaseAuthInvalidCredentialsException -> "Wrong e-mail or password."
        is FirebaseNetworkException -> "No internet connection. Cloud accounts need internet."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a bit and try again."
        null -> "Something went wrong."
        else -> when {
            e.message?.contains("INVALID_CREDENTIAL_OR_PROVIDER_ID") == true || e.message?.contains("Invalid IdP response") == true ->
                "That sign-in could not be completed. Please try again."
            e.message?.contains("INVALID_APP_ID") == true ->
                "Firebase does not recognise this app (INVALID_APP_ID). Add package com.example.freshplate in the Firebase console and replace google-services.json."
            e.message?.contains("CONFIGURATION_NOT_FOUND") == true || e.message?.contains("operation-not-allowed") == true ->
                "This sign-in method is switched off in the Firebase console (Authentication > Sign-in method)."
            else -> e.message ?: "Something went wrong."
        }
    }

    // ---------- local (offline fallback) helpers
    private fun hash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 20_000, 160)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun accounts(c: Context) = try {
        JSONObject(prefs(c).getString("accounts", "{}") ?: "{}")
    } catch (_: Exception) {
        JSONObject()
    }

    private fun startLocalSession(c: Context, n: String, e: String, prov: String) {
        prefs(c).edit().putString("session_email", e).putString("session_name", n)
            .putString("session_provider", prov).putBoolean("guest", false).apply()
        name = n; email = e; provider = prov; signedIn = true; guest = false; verified = false; photoUrl = ""
    }

    // ---------- public API (onResult(null) = success, otherwise an error message)
    fun signUp(c: Context, n: String, e: String, password: String, onResult: (String?) -> Unit) {
        val mail = e.trim().lowercase()
        if (n.trim().isEmpty()) return onResult("Please enter your name.")
        if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) return onResult("Please enter a valid e-mail address.")
        if (password.length < 6) return onResult("Use a password with at least 6 characters.")
        val fa = auth()
        if (fa != null) {
            fa.createUserWithEmailAndPassword(mail, password).addOnCompleteListener { t ->
                val user = if (t.isSuccessful) t.result?.user else null
                if (t.isSuccessful && user != null) {
                    user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(n.trim()).build())
                        .addOnCompleteListener {
                            user.sendEmailVerification()
                            applyUser(FirebaseAuth.getInstance().currentUser)
                            onResult(null)
                        }
                } else onResult(friendly(t.exception))
            }
            return
        }
        val acc = accounts(c)
        if (acc.has(mail)) return onResult("An account with this e-mail already exists on this phone. Try signing in.")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        acc.put(mail, JSONObject().put("name", n.trim()).put("salt", Base64.encodeToString(salt, Base64.NO_WRAP)).put("hash", hash(password, salt)))
        prefs(c).edit().putString("accounts", acc.toString()).apply()
        startLocalSession(c, n.trim(), mail, "E-mail")
        onResult(null)
    }

    fun signIn(c: Context, e: String, password: String, onResult: (String?) -> Unit) {
        val mail = e.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) return onResult("Please enter a valid e-mail address.")
        val fa = auth()
        if (fa != null) {
            fa.signInWithEmailAndPassword(mail, password).addOnCompleteListener { t ->
                if (t.isSuccessful) {
                    applyUser(FirebaseAuth.getInstance().currentUser)
                    onResult(null)
                } else onResult(friendly(t.exception))
            }
            return
        }
        val o = accounts(c).optJSONObject(mail) ?: return onResult("No account found for this e-mail on this phone. Create one first.")
        val salt = Base64.decode(o.getString("salt"), Base64.NO_WRAP)
        if (hash(password, salt) != o.getString("hash")) return onResult("Wrong password.")
        startLocalSession(c, o.optString("name", mail.substringBefore('@')), mail, "E-mail")
        onResult(null)
    }

    fun signInWithGoogle(c: Context, idToken: String?, n: String, e: String, onResult: (String?) -> Unit) {
        val fa = auth()
        if (fa != null && !idToken.isNullOrBlank()) {
            fa.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).addOnCompleteListener { t ->
                if (t.isSuccessful) {
                    applyUser(FirebaseAuth.getInstance().currentUser)
                    onResult(null)
                } else onResult(friendly(t.exception))
            }
        } else {
            startLocalSession(c, n, e.lowercase(), "Google")
            onResult(null)
        }
    }

    /** Google sign-in through Firebase's web flow: opens Google's own "Sign in / Use your Google Account" page. Needs cloud accounts. */
    fun signInWithGoogleWeb(activity: Activity, onResult: (String?) -> Unit) {
        val fa = auth() ?: return onResult("Google sign-in needs cloud accounts. See SETUP-ACCOUNTS.txt.")
        val provider = OAuthProvider.newBuilder("google.com")
            .setScopes(listOf("email", "profile"))
            .addCustomParameter("prompt", "select_account")
            .build()
        val pending = fa.pendingAuthResult
        val task = pending ?: fa.startActivityForSignInWithProvider(activity, provider)
        task.addOnSuccessListener {
            applyUser(FirebaseAuth.getInstance().currentUser)
            onResult(null)
        }.addOnFailureListener { onResult(friendly(it)) }
    }

    /** Microsoft sign-in with Microsoft's own Android library (MSAL): shown inside the app, no browser, no address bar. */
    private fun signInWithMicrosoftNative(fa: FirebaseAuth, activity: Activity, onResult: (String?) -> Unit) {
        val scopes = listOf("User.Read")
        // If Firebase will not take the in-app tokens, fall back to Firebase's own Microsoft page so sign-in still works.
        fun web() {
            val task = fa.pendingAuthResult ?: fa.startActivityForSignInWithProvider(activity, OAuthProvider.newBuilder("microsoft.com").build())
            task.addOnSuccessListener {
                applyUser(FirebaseAuth.getInstance().currentUser)
                onResult(null)
            }.addOnFailureListener { onResult(friendly(it)) }
        }
        fun finish(accessToken: String, idToken: String?) {
            val b = OAuthProvider.newCredentialBuilder("microsoft.com").setAccessToken(accessToken)
            if (!idToken.isNullOrBlank()) b.setIdToken(idToken)
            fa.signInWithCredential(b.build()).addOnCompleteListener { t ->
                if (t.isSuccessful) {
                    applyUser(FirebaseAuth.getInstance().currentUser)
                    onResult(null)
                } else if (t.exception is FirebaseAuthUserCollisionException) onResult(friendly(t.exception))
                else web()
            }
        }
        try {
            com.microsoft.identity.client.PublicClientApplication.createMultipleAccountPublicClientApplication(
                activity.applicationContext, R.raw.msal_config,
                object : com.microsoft.identity.client.IPublicClientApplication.IMultipleAccountApplicationCreatedListener {
                    override fun onCreated(app: com.microsoft.identity.client.IMultipleAccountPublicClientApplication) {
                        val params = com.microsoft.identity.client.AcquireTokenParameters.Builder()
                            .startAuthorizationFromActivity(activity)
                            .withScopes(scopes)
                            .withPrompt(com.microsoft.identity.client.Prompt.SELECT_ACCOUNT)
                            .withCallback(object : com.microsoft.identity.client.AuthenticationCallback {
                                override fun onSuccess(r: com.microsoft.identity.client.IAuthenticationResult) = finish(r.accessToken, r.account?.idToken)
                                override fun onError(e: com.microsoft.identity.client.exception.MsalException) {
                                    val m = e.message ?: ""
                                    if (e is com.microsoft.identity.client.exception.MsalUiRequiredException || m.contains("cancel", true) || e.errorCode.contains("cancel", true)) onResult(null)
                                    else onResult("Microsoft sign-in did not finish: ${m.ifBlank { e.errorCode }}")
                                }
                                override fun onCancel() = onResult(null)
                            }).build()
                        app.acquireToken(params)
                    }
                    override fun onError(e: com.microsoft.identity.client.exception.MsalException) {
                        onResult("Microsoft sign-in is not ready: ${e.message ?: e.errorCode}")
                    }
                })
        } catch (e: Exception) {
            onResult("Microsoft sign-in is not ready: ${e.message}")
        }
    }

    /** Microsoft / GitHub sign-in through Firebase's web flow (free, no developer fee). Needs cloud accounts. */
    fun signInWithProvider(providerId: String, activity: Activity, onResult: (String?) -> Unit) {
        val fa = auth() ?: return onResult("This sign-in needs cloud accounts. See SETUP-ACCOUNTS.txt.")
        if (providerId == "microsoft.com") return signInWithMicrosoftNative(fa, activity, onResult)
        val builder = OAuthProvider.newBuilder(providerId)
        if (providerId == "github.com") builder.setScopes(listOf("user:email"))
        val pending = fa.pendingAuthResult
        val task = pending ?: fa.startActivityForSignInWithProvider(activity, builder.build())
        task.addOnSuccessListener {
            applyUser(FirebaseAuth.getInstance().currentUser)
            onResult(null)
        }.addOnFailureListener { onResult(friendly(it)) }
    }

    fun resetPassword(e: String, onResult: (String?) -> Unit) {
        val mail = e.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) return onResult("Enter your e-mail above first.")
        val fa = auth() ?: return onResult("Password reset e-mails need cloud accounts (SETUP-ACCOUNTS.txt). Local accounts cannot be reset: create a new one.")
        fa.sendPasswordResetEmail(mail).addOnCompleteListener { t ->
            onResult(if (t.isSuccessful) null else friendly(t.exception))
        }
    }

    fun sendVerification(onResult: (String?) -> Unit) {
        val u = auth()?.currentUser ?: return onResult("Not available for this account.")
        u.sendEmailVerification().addOnCompleteListener { t -> onResult(if (t.isSuccessful) null else friendly(t.exception)) }
    }

    fun refreshVerified() {
        auth()?.currentUser?.reload()?.addOnCompleteListener { applyUser(FirebaseAuth.getInstance().currentUser) }
    }

    fun updateName(c: Context, newName: String, onResult: (String?) -> Unit) {
        val n = newName.trim()
        if (n.isEmpty()) return onResult("Name cannot be empty.")
        val u = auth()?.currentUser
        if (u != null) {
            u.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(n).build()).addOnCompleteListener { t ->
                if (t.isSuccessful) { applyUser(FirebaseAuth.getInstance().currentUser); onResult(null) } else onResult(friendly(t.exception))
            }
        } else {
            val acc = accounts(c)
            acc.optJSONObject(email)?.put("name", n)
            prefs(c).edit().putString("accounts", acc.toString()).putString("session_name", n).apply()
            name = n
            onResult(null)
        }
    }

    fun deleteAccount(c: Context, onResult: (String?) -> Unit) {
        val u = auth()?.currentUser
        if (u != null) {
            u.delete().addOnCompleteListener { t ->
                if (t.isSuccessful) { signOut(c); onResult(null) }
                else onResult("For safety, sign out and sign in again, then delete. (${friendly(t.exception)})")
            }
        } else {
            val acc = accounts(c)
            acc.remove(email)
            prefs(c).edit().putString("accounts", acc.toString()).apply()
            signOut(c)
            onResult(null)
        }
    }

    fun continueAsGuest(c: Context) {
        prefs(c).edit().putBoolean("guest", true).apply()
        guest = true
    }

    fun signOut(c: Context) {
        auth()?.signOut()
        // Also forget the Google and Microsoft sign-ins on this phone, so the next sign-in asks which account to use.
        try {
            androidx.credentials.CredentialManager.create(c).clearCredentialStateAsync(
                androidx.credentials.ClearCredentialStateRequest(),
                android.os.CancellationSignal(),
                java.util.concurrent.Executors.newSingleThreadExecutor(),
                object : androidx.credentials.CredentialManagerCallback<Void?, androidx.credentials.exceptions.ClearCredentialException> {
                    override fun onResult(result: Void?) {}
                    override fun onError(e: androidx.credentials.exceptions.ClearCredentialException) {}
                })
        } catch (_: Throwable) {}
        try {
            com.microsoft.identity.client.PublicClientApplication.createMultipleAccountPublicClientApplication(
                c.applicationContext, R.raw.msal_config,
                object : com.microsoft.identity.client.IPublicClientApplication.IMultipleAccountApplicationCreatedListener {
                    override fun onCreated(app: com.microsoft.identity.client.IMultipleAccountPublicClientApplication) {
                        try {
                            for (a in app.accounts) app.removeAccount(a)
                        } catch (_: Throwable) {}
                    }
                    override fun onError(e: com.microsoft.identity.client.exception.MsalException) {}
                })
        } catch (_: Throwable) {}
        prefs(c).edit().remove("session_email").remove("session_name").remove("session_provider").putBoolean("guest", false).apply()
        name = ""; email = ""; provider = ""; photoUrl = ""; verified = false; signedIn = false; guest = false
    }
}

/** Body data used for the suggested calorie goal. Saved on the phone only. */
object ProfileData {
    var age by mutableStateOf("")
    var heightCm by mutableStateOf("")
    var weightKg by mutableStateOf("")
    var male by mutableStateOf(true)
    var activity by mutableStateOf(1) // 0 low, 1 light, 2 moderate, 3 high

    private fun prefs(c: Context) = c.getSharedPreferences("freshplate_profile", Context.MODE_PRIVATE)

    fun load(c: Context) {
        val p = prefs(c)
        age = p.getString("age", "") ?: ""
        heightCm = p.getString("height", "") ?: ""
        weightKg = p.getString("weight", "") ?: ""
        male = p.getBoolean("male", true)
        activity = p.getInt("activity", 1)
    }

    fun save(c: Context) {
        prefs(c).edit().putString("age", age).putString("height", heightCm).putString("weight", weightKg)
            .putBoolean("male", male).putInt("activity", activity).apply()
    }

    val bmi: Double?
        get() {
            val h = heightCm.toDoubleOrNull() ?: return null
            val w = weightKg.toDoubleOrNull() ?: return null
            if (h < 80 || w < 20) return null
            return w / ((h / 100) * (h / 100))
        }

    /** Maintenance calories (Mifflin-St Jeor equation). */
    val maintenanceKcal: Int?
        get() {
            val h = heightCm.toDoubleOrNull() ?: return null
            val w = weightKg.toDoubleOrNull() ?: return null
            val a = age.toDoubleOrNull() ?: return null
            if (h < 80 || w < 20 || a < 10) return null
            val bmr = 10 * w + 6.25 * h - 5 * a + if (male) 5 else -161
            val factor = listOf(1.2, 1.375, 1.55, 1.725)[activity.coerceIn(0, 3)]
            return (bmr * factor).toInt()
        }
}

// ---- Real brand logos (vector paths, no image files needed) and the pill-shaped social buttons ----
private fun logoVector(name: String, vararg parts: Pair<String, Color>): ImageVector {
    val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    for ((d, c) in parts) b.addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(c))
    return b.build()
}

private val GoogleLogo: ImageVector by lazy {
    logoVector(
        "google",
        "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" to Color(0xFF4285F4),
        "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" to Color(0xFF34A853),
        "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" to Color(0xFFFBBC05),
        "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" to Color(0xFFEA4335)
    )
}

private val MicrosoftLogo: ImageVector by lazy {
    logoVector(
        "microsoft",
        "M1,1h10v10H1z" to Color(0xFFF25022),
        "M13,1h10v10H13z" to Color(0xFF7FBA00),
        "M1,13h10v10H1z" to Color(0xFF00A4EF),
        "M13,13h10v10H13z" to Color(0xFFFFB900)
    )
}

private val GitHubLogo: ImageVector by lazy {
    logoVector(
        "github",
        ("M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12") to Color.Black
    )
}

/** Outlined pill button: logo on the left, bold label centred (same look as Spotify/Google/Apple sign-in screens). */
@Composable
private fun SocialButton(label: String, logo: ImageVector, tintLogo: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, scheme.outline),
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                imageVector = logo, contentDescription = null,
                modifier = Modifier.size(22.dp).align(Alignment.CenterStart),
                colorFilter = if (tintLogo) androidx.compose.ui.graphics.ColorFilter.tint(scheme.onBackground) else null
            )
            Text(label, fontWeight = FontWeight.Bold, color = scheme.onBackground, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AuthScreen() {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var createMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mail by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }

    dialog?.let { text ->
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Almost there") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("OK") } }
        )
    }

    fun done(err: String?) {
        busy = false
        // Closing or cancelling a sign-in window is not an error: stay silent.
        error = if (err != null && (err.contains("cancel", true) || err.contains("dismiss", true) || err.contains("closed", true))) null else err
    }

    fun webSignIn(providerId: String, name: String) {
        val act = context.findActivity()
        if (!AuthManager.cloud || act == null) {
            dialog = "$name sign-in needs cloud accounts (Firebase). Use e-mail, Google or guest for now."
        } else if (!busy) {
            busy = true
            error = null
            AuthManager.signInWithProvider(providerId, act) { done(it) }
        }
    }

    // Google without Firebase: Android's own account chooser (lists the Google accounts already on this phone).
    val accountPicker = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val email = res.data?.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME)
        if (res.resultCode == Activity.RESULT_OK && !email.isNullOrBlank()) {
            val nm = email.substringBefore('@').replace('.', ' ').replace('_', ' ')
                .split(' ').filter { it.isNotBlank() }.joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
            AuthManager.signInWithGoogle(context, null, nm.ifBlank { "Google user" }, email) { done(it) }
        } else {
            done(null)
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(76.dp).background(scheme.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Restaurant, null, tint = scheme.onPrimary, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Welcome to FreshPlate", style = MaterialTheme.typography.headlineMedium, color = scheme.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            if (AuthManager.cloud) "Sign in to keep your profile and goals safe in your account."
            else "Create a profile to keep your goals and settings together.",
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !createMode, onClick = { createMode = false; error = null }, label = { Text("Sign in") })
            FilterChip(selected = createMode, onClick = { createMode = true; error = null }, label = { Text("Create account") })
        }
        Spacer(Modifier.height(14.dp))

        if (createMode) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Your name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(
            value = mail, onValueChange = { mail = it }, label = { Text("E-mail") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = pass, onValueChange = { pass = it }, label = { Text("Password") }, singleLine = true,
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPass = !showPass }) {
                    Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Show password")
                }
            },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
        )
        if (!createMode) {
            TextButton(
                onClick = {
                    AuthManager.resetPassword(mail) { err -> if (err == null) { info = "Password reset e-mail sent. Check your inbox."; error = null } else { error = err; info = null } }
                },
                modifier = Modifier.align(Alignment.End)
            ) { Text("Forgot password?") }
        }
        error?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
        }
        info?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = scheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (busy) return@Button
                busy = true; error = null; info = null
                if (createMode) AuthManager.signUp(context, name, mail, pass) { done(it) }
                else AuthManager.signIn(context, mail, pass) { done(it) }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(50)
        ) { Text(if (busy) "Please wait…" else if (createMode) "Create account" else "Sign in", fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f))
            Text("  or  ", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))

        SocialButton(
            label = "Continue with Google", logo = GoogleLogo, tintLogo = false,
            onClick = {
                val clientId = AuthConfig.webClientId(context)
                if (clientId.isBlank()) {
                    try {
                        val chooser = android.accounts.AccountManager.newChooseAccountIntent(
                            null, null, arrayOf("com.google"), null, null, null, null
                        )
                        accountPicker.launch(chooser)
                    } catch (e: Exception) {
                        dialog = "No Google account was found on this phone. Add one in Settings > Accounts, or use email sign-up below."
                    }
                } else if (!busy) {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val cm = CredentialManager.create(context)
                            val option = GetSignInWithGoogleOption.Builder(clientId).build()
                            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                            val cred = cm.getCredential(context, request).credential
                            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                val g = GoogleIdTokenCredential.createFrom(cred.data)
                                AuthManager.signInWithGoogle(context, g.idToken, g.displayName ?: g.id.substringBefore('@'), g.id) { done(it) }
                            } else {
                                done("Google returned an unexpected answer.")
                            }
                        } catch (e: GetCredentialException) {
                            val m = e.message ?: ""
                            // Closing the Google picker is not an error: stay quiet.
                            if (e is androidx.credentials.exceptions.GetCredentialCancellationException || m.contains("cancel", true)) done(null)
                            else done("Google sign-in did not finish: ${m.ifBlank { e.type }}")
                        } catch (e: Exception) {
                            done("Google sign-in failed: ${e.message}")
                        }
                    }
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        SocialButton(
            label = "Continue with Microsoft", logo = MicrosoftLogo, tintLogo = false,
            onClick = { webSignIn("microsoft.com", "Microsoft") }
        )
        Spacer(Modifier.height(10.dp))
        SocialButton(
            label = "Continue with GitHub", logo = GitHubLogo, tintLogo = true,
            onClick = { webSignIn("github.com", "GitHub") }
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { AuthManager.continueAsGuest(context) }) { Text("Continue as guest") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(store: AppStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var key by remember { mutableStateOf("") }
    var keySaved by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(AuthManager.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        ProfileData.load(context)
        AuthManager.refreshVerified()
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete your account?") },
            text = { Text("This removes your account. Your diary and favourites on this phone are kept. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; AuthManager.deleteAccount(context) { message = it ?: "Account deleted." } }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Profile & settings", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
        }

        // ---- profile
        FpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(scheme.primary), contentAlignment = Alignment.Center) {
                        if (AuthManager.photoUrl.isNotEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(AuthManager.photoUrl), contentDescription = null,
                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val initial = (AuthManager.name.firstOrNull() ?: 'G').uppercaseChar().toString()
                            Text(initial, color = scheme.onPrimary, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (AuthManager.signedIn) AuthManager.name else "Guest", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                        Text(
                            if (AuthManager.signedIn) AuthManager.email else "Not signed in",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                        )
                        if (AuthManager.signedIn) {
                            Text(
                                "Signed in with ${AuthManager.provider}" +
                                        if (AuthManager.cloud && AuthManager.provider == "E-mail") (if (AuthManager.verified) " · e-mail verified" else " · e-mail not verified") else "",
                                style = MaterialTheme.typography.labelMedium, color = scheme.primary
                            )
                        }
                    }
                }
                if (AuthManager.signedIn) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editName, onValueChange = { editName = it }, label = { Text("Display name") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { AuthManager.updateName(context, editName) { message = it ?: "Name updated." } },
                            enabled = editName.isNotBlank() && editName.trim() != AuthManager.name, shape = RoundedCornerShape(14.dp)
                        ) { Text("Save name") }
                        if (AuthManager.cloud && AuthManager.provider == "E-mail" && !AuthManager.verified) {
                            OutlinedButton(
                                onClick = { AuthManager.sendVerification { message = it ?: "Verification e-mail sent." } },
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("Verify e-mail") }
                        }
                    }
                }
                message?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.primary)
                }
            }
        }

        // ---- appearance
        FpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeMode.values().forEach { m ->
                        val selected = ThemeSettings.mode == m
                        Column(
                            Modifier.weight(1f).clickable { ThemeSettings.set(context, m) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(16.dp))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) scheme.primary else scheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                when (m) {
                                    // Auto: left half light, right half dark, so it never looks like "Dark".
                                    ThemeMode.SYSTEM -> Row(Modifier.fillMaxSize()) {
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFF7FBF4)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF1C221C)))
                                    }
                                    ThemeMode.LIGHT -> Box(Modifier.fillMaxSize().background(Color(0xFFFFFFFF)))
                                    ThemeMode.DARK -> Box(Modifier.fillMaxSize().background(Color(0xFF000000)))
                                    ThemeMode.GLASS -> Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF8E5CFF), Color(0xFF00D4FF), Color(0xFF6EE7B0)))))
                                }
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        when (m) {
                                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                            ThemeMode.LIGHT -> Icons.Default.LightMode
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                            ThemeMode.GLASS -> Icons.Default.AutoAwesome
                                        },
                                        null,
                                        tint = when (m) {
                                            ThemeMode.LIGHT -> Color(0xFF1B5E20)
                                            ThemeMode.SYSTEM -> Color(0xFF7FBF86)
                                            else -> Color.White
                                        }
                                    )
                                }
                                if (selected) Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.TopEnd) {
                                    Icon(Icons.Default.Check, null, tint = if (m == ThemeMode.LIGHT) Color(0xFF1B5E20) else Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(m.label, style = MaterialTheme.typography.labelMedium, color = if (selected) scheme.primary else scheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when (ThemeSettings.mode) {
                        ThemeMode.SYSTEM -> "Auto: follows your phone's light or dark setting."
                        ThemeMode.LIGHT -> "Light: bright and clean."
                        ThemeMode.DARK -> "Dark: true black, easy on the eyes and saves battery on OLED screens."
                        ThemeMode.GLASS -> "Glass: frosted, see-through cards over a colourful backdrop."
                    },
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))
                Text("App colour", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AccentColor.values().forEach { ac ->
                        val sel = ThemeSettings.accent == ac
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(ac.light)
                                .border(if (sel) 3.dp else 0.dp, if (sel) scheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { ThemeSettings.setAccent(context, ac) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (sel) Icon(Icons.Default.Check, ac.label, tint = Color.White)
                        }
                    }
                }
                Text(
                    "Colour: ${ThemeSettings.accent.label}" + if (ThemeSettings.dynamic && ThemeSettings.mode != ThemeMode.GLASS) " (wallpaper colours are on, so this is used when they are off)" else "",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)
                )

                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Wallpaper colours", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text("Match the colours of your phone's wallpaper (Android 12 and newer).", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Switch(checked = ThemeSettings.dynamic, onCheckedChange = { ThemeSettings.setDynamic(context, it) })
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Text size", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.values().forEach { t ->
                        FilterChip(selected = ThemeSettings.textSize == t, onClick = { ThemeSettings.setTextSize(context, t) }, label = { Text(t.label) })
                    }
                }
                Text("The whole app changes size, so you can read it comfortably.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }

        // ---- privacy and data
        FpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privacy and data", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Text("Your diary, favourites, chat history and settings are stored on this phone only.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = { store.clearHistory(); message = "Scan history cleared." },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                ) { Text("Clear scan history") }
                OutlinedButton(
                    onClick = { ThemeSettings.reset(context); message = "Appearance reset to the defaults." },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                ) { Text("Reset appearance to defaults") }
            }
        }

        // ---- about
        FpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("About FreshPlate AI", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Text("Version 1.0", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                Text(
                    "FreshPlate AI gives food and nutrition guidance for decision support only. It does not diagnose, treat or replace advice from a doctor or dietitian.",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                )
                TextButton(onClick = { showAdvanced = !showAdvanced }) { Text(if (showAdvanced) "Hide advanced" else "Advanced") }
                if (showAdvanced) {
                    AiKeysSection()
                }
            }
        }

        // ---- account actions
        FpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                if (AuthManager.signedIn && AuthManager.cloud && AuthManager.provider == "E-mail") {
                    OutlinedButton(
                        onClick = { AuthManager.resetPassword(AuthManager.email) { message = it ?: "Password reset e-mail sent to ${AuthManager.email}." } },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                    ) { Text("Change password (send reset e-mail)") }
                }
                OutlinedButton(
                    onClick = { AuthManager.signOut(context); onBack() },
                    modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)
                ) { Text(if (AuthManager.signedIn) (if (AuthManager.provider.isNotBlank()) "Sign out of ${AuthManager.provider}" else "Sign out") else "Sign in or create account") }
                if (AuthManager.signedIn) {
                    TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete my account", color = scheme.error)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// =====================================================================
// Store.kt
// =====================================================================

data class DiaryEntry(
    val name: String,
    val grams: Double,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val time: Long
)

private fun JSONObject.numOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return if (v.isNaN()) null else v
}

private fun JSONObject.putIfNotNull(key: String, value: Any?): JSONObject {
    if (value != null) put(key, value)
    return this
}

fun Nutrition.toJson(): JSONObject = JSONObject()
    .put("name", name).put("brand", brand)
    .putIfNotNull("isVeg", isVeg)
    .putIfNotNull("calories", calories).putIfNotNull("protein", protein)
    .putIfNotNull("carbs", carbs).putIfNotNull("fat", fat)
    .putIfNotNull("saturatedFat", saturatedFat).putIfNotNull("fiber", fiber)
    .putIfNotNull("sugar", sugar).putIfNotNull("sodiumMg", sodiumMg)
    .putIfNotNull("potassiumMg", potassiumMg)
    .put("servingGrams", servingGrams).put("score", score).put("grade", grade)
    .put("verdict", verdict).put("source", source)
    .putIfNotNull("imageUrl", imageUrl)
    .put("estimated", estimated)
    .putIfNotNull("ingredients", ingredients).putIfNotNull("allergens", allergens)
    .putIfNotNull("query", query).putIfNotNull("servingNote", servingNote)
    .put("time", time)

fun nutritionFromJson(o: JSONObject): Nutrition = Nutrition(
    name = o.optString("name"),
    brand = o.optString("brand"),
    isVeg = if (o.has("isVeg")) o.optBoolean("isVeg") else null,
    calories = o.numOrNull("calories"),
    protein = o.numOrNull("protein"),
    carbs = o.numOrNull("carbs"),
    fat = o.numOrNull("fat"),
    saturatedFat = o.numOrNull("saturatedFat"),
    fiber = o.numOrNull("fiber"),
    sugar = o.numOrNull("sugar"),
    sodiumMg = o.numOrNull("sodiumMg"),
    potassiumMg = o.numOrNull("potassiumMg"),
    servingGrams = o.optDouble("servingGrams", 100.0),
    score = o.optInt("score", 50),
    grade = o.optString("grade", "Good"),
    verdict = o.optString("verdict"),
    source = o.optString("source"),
    imageUrl = if (o.has("imageUrl")) o.optString("imageUrl") else null,
    estimated = o.optBoolean("estimated", false),
    ingredients = if (o.has("ingredients")) o.optString("ingredients") else null,
    allergens = if (o.has("allergens")) o.optString("allergens") else null,
    query = if (o.has("query")) o.optString("query") else null,
    time = o.optLong("time", System.currentTimeMillis()),
    servingNote = if (o.has("servingNote")) o.optString("servingNote") else null
)

/** Saves recent scans, the food diary and the calorie goal on the phone. */
/** One chat message (declared only here, so Store.kt must be the only file that declares it). */
data class ChatMsg(val text: String, val isUser: Boolean)

data class ChatSession(val id: Long, val title: String, val time: Long, val messages: List<ChatMsg>)

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    val history = mutableStateListOf<Nutrition>()
    val diary = mutableStateListOf<DiaryEntry>()
    val favorites = mutableStateListOf<Nutrition>()
    val chats = mutableStateListOf<ChatSession>()

    var goalKcal by mutableStateOf(2000)
        private set

    /** Glasses of water drunk today (resets every day). */
    var waterToday by mutableStateOf(0)
        private set
    val waterGoal = 8

    init {
        goalKcal = prefs.getInt("goal", 2000)
        try {
            val fa = JSONArray(prefs.getString("favorites", "[]"))
            for (i in 0 until fa.length()) favorites.add(nutritionFromJson(fa.getJSONObject(i)))
        } catch (_: Exception) {}
        try {
            val ca = JSONArray(prefs.getString("chats", "[]"))
            for (i in 0 until ca.length()) {
                val o = ca.getJSONObject(i)
                val ma = o.getJSONArray("m")
                val msgs = buildList { for (k in 0 until ma.length()) { val m = ma.getJSONObject(k); add(ChatMsg(m.optString("t"), m.optBoolean("u"))) } }
                chats.add(ChatSession(o.optLong("id"), o.optString("title", "Chat"), o.optLong("time"), msgs))
            }
        } catch (_: Exception) {}
        waterToday = if (prefs.getString("water_day", "") == dayKey(System.currentTimeMillis())) prefs.getInt("water_count", 0) else 0
        try {
            val a = JSONArray(prefs.getString("history", "[]"))
            for (i in 0 until a.length()) history.add(nutritionFromJson(a.getJSONObject(i)))
        } catch (_: Exception) {
        }
        try {
            val a = JSONArray(prefs.getString("diary", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                diary.add(
                    DiaryEntry(
                        o.optString("name"), o.optDouble("grams"), o.optDouble("kcal"),
                        o.optDouble("protein"), o.optDouble("carbs"), o.optDouble("fat"),
                        o.optLong("time")
                    )
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun saveHistory() {
        val a = JSONArray()
        history.forEach { a.put(it.toJson()) }
        prefs.edit().putString("history", a.toString()).apply()
    }

    private fun saveDiary() {
        val a = JSONArray()
        diary.forEach {
            a.put(
                JSONObject().put("name", it.name).put("grams", it.grams).put("kcal", it.kcal)
                    .put("protein", it.protein).put("carbs", it.carbs).put("fat", it.fat)
                    .put("time", it.time)
            )
        }
        prefs.edit().putString("diary", a.toString()).apply()
    }

    fun addHistory(n: Nutrition) {
        history.removeAll { it.name == n.name && it.source == n.source }
        history.add(0, n)
        while (history.size > 20) history.removeAt(history.lastIndex)
        saveHistory()
    }

    private fun saveChats() {
        val ca = JSONArray()
        chats.forEach { c ->
            val ma = JSONArray()
            c.messages.forEach { ma.put(JSONObject().put("t", it.text).put("u", it.isUser)) }
            ca.put(JSONObject().put("id", c.id).put("title", c.title).put("time", c.time).put("m", ma))
        }
        prefs.edit().putString("chats", ca.toString()).apply()
    }

    /** Saves (or updates) a conversation; newest first, max 50. */
    fun saveChat(id: Long, msgs: List<ChatMsg>) {
        val clean = msgs.filter { it.text.isNotBlank() }
        if (clean.none { it.isUser }) return
        val title = clean.first { it.isUser }.text.replace("\n", " ").take(42)
        chats.removeAll { it.id == id }
        chats.add(0, ChatSession(id, title, System.currentTimeMillis(), clean))
        while (chats.size > 50) chats.removeAt(chats.lastIndex)
        saveChats()
    }

    fun deleteChat(id: Long) { chats.removeAll { it.id == id }; saveChats() }
    fun clearChats() { chats.clear(); saveChats() }

    fun clearHistory() {
        history.clear()
        saveHistory()
    }

    fun addDiary(n: Nutrition, grams: Double) {
        val f = grams / 100.0
        diary.add(
            DiaryEntry(
                n.name, grams, (n.calories ?: 0.0) * f, (n.protein ?: 0.0) * f,
                (n.carbs ?: 0.0) * f, (n.fat ?: 0.0) * f, System.currentTimeMillis()
            )
        )
        while (diary.size > 500) diary.removeAt(0)
        saveDiary()
    }

    fun removeDiary(e: DiaryEntry) {
        diary.remove(e)
        saveDiary()
    }

    private fun saveFavorites() {
        val a = JSONArray()
        favorites.forEach { a.put(it.toJson()) }
        prefs.edit().putString("favorites", a.toString()).apply()
    }

    fun isFavorite(n: Nutrition) = favorites.any { it.name == n.name && it.source == n.source }

    fun toggleFavorite(n: Nutrition) {
        if (isFavorite(n)) favorites.removeAll { it.name == n.name && it.source == n.source }
        else favorites.add(0, n)
        while (favorites.size > 30) favorites.removeAt(favorites.lastIndex)
        saveFavorites()
    }

    fun addWater(delta: Int) {
        waterToday = (waterToday + delta).coerceIn(0, 20)
        prefs.edit().putString("water_day", dayKey(System.currentTimeMillis())).putInt("water_count", waterToday).apply()
    }

    fun setGoal(kcal: Int) {
        goalKcal = kcal.coerceIn(1000, 5000)
        prefs.edit().putInt("goal", goalKcal).apply()
    }

    private fun dayKey(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

    fun todayEntries(): List<DiaryEntry> {
        val today = dayKey(System.currentTimeMillis())
        return diary.filter { dayKey(it.time) == today }
    }
}

// =====================================================================
// Lang.kt
// =====================================================================

/**
 * App translation. Every Text() in the app goes through the Text() function below (same package, so it is picked
 * up automatically). In English nothing changes. For any other language the visible texts are translated by your
 * AI key in small batches, saved on the phone, and shown from the saved copy afterwards (so it works offline).
 */
object Lang {
    class L(val name: String, val native: String)

    val all: List<L> = listOf(
        "Afrikaans|Afrikaans", "Akan|Akan", "Albanian|Shqip", "Amharic|አማርኛ", "Arabic|العربية", "Armenian|Հայերեն",
        "Assamese|অসমীয়া", "Aymara|Aymara", "Azerbaijani|Azərbaycan", "Bambara|Bamanankan", "Bashkir|Башҡортса",
        "Basque|Euskara", "Belarusian|Беларуская", "Bengali|বাংলা", "Bhojpuri|भोजपुरी", "Bosnian|Bosanski",
        "Breton|Brezhoneg", "Bulgarian|Български", "Burmese|မြန်မာ", "Cantonese|粵語", "Catalan|Català", "Cebuano|Cebuano",
        "Chichewa|Chichewa", "Chinese (Simplified)|简体中文", "Chinese (Traditional)|繁體中文", "Chuvash|Чӑвашла",
        "Corsican|Corsu", "Croatian|Hrvatski", "Czech|Čeština", "Danish|Dansk", "Dhivehi|ދިވެހި", "Dogri|डोगरी",
        "Dutch|Nederlands", "Dzongkha|རྫོང་ཁ", "English|English", "Esperanto|Esperanto", "Estonian|Eesti", "Ewe|Eʋegbe",
        "Faroese|Føroyskt", "Fijian|Vosa Vakaviti", "Filipino|Filipino", "Finnish|Suomi", "French|Français",
        "Frisian|Frysk", "Galician|Galego", "Georgian|ქართული", "German|Deutsch", "Greek|Ελληνικά", "Greenlandic|Kalaallisut",
        "Guarani|Avañe'ẽ", "Gujarati|ગુજરાતી", "Haitian Creole|Kreyòl ayisyen", "Hausa|Hausa", "Hawaiian|ʻŌlelo Hawaiʻi",
        "Hebrew|עברית", "Hindi|हिन्दी", "Hmong|Hmoob", "Hungarian|Magyar", "Icelandic|Íslenska", "Igbo|Igbo",
        "Ilocano|Ilokano", "Indonesian|Bahasa Indonesia", "Irish|Gaeilge", "Italian|Italiano", "Japanese|日本語",
        "Javanese|Basa Jawa", "Kannada|ಕನ್ನಡ", "Kashmiri|कॉशुर", "Kazakh|Қазақша", "Khmer|ខ្មែរ", "Kikuyu|Gĩkũyũ",
        "Kinyarwanda|Kinyarwanda", "Konkani|कोंकणी", "Korean|한국어", "Krio|Krio", "Kurdish (Kurmanji)|Kurdî",
        "Kurdish (Sorani)|کوردی", "Kyrgyz|Кыргызча", "Lao|ລາວ", "Latin|Latina", "Latvian|Latviešu", "Lingala|Lingála",
        "Lithuanian|Lietuvių", "Luganda|Luganda", "Luxembourgish|Lëtzebuergesch", "Macedonian|Македонски",
        "Maithili|मैथिली", "Malagasy|Malagasy", "Malay|Bahasa Melayu", "Malayalam|മലയാളം", "Maltese|Malti", "Maori|Māori",
        "Marathi|मराठी", "Meiteilon (Manipuri)|ꯃꯩꯇꯩꯂꯣꯟ", "Mizo|Mizo", "Mongolian|Монгол", "Nepali|नेपाली",
        "Northern Sotho|Sepedi", "Norwegian|Norsk", "Odia (Oriya)|ଓଡ଼ିଆ", "Oromo|Afaan Oromoo", "Pashto|پښتو",
        "Persian|فارسی", "Polish|Polski", "Portuguese|Português", "Punjabi|ਪੰਜਾਬੀ", "Quechua|Runasimi", "Rajasthani|राजस्थानी",
        "Romanian|Română", "Rundi|Ikirundi", "Russian|Русский", "Samoan|Gagana Samoa", "Sango|Sängö", "Sanskrit|संस्कृतम्",
        "Scots|Scots", "Scots Gaelic|Gàidhlig", "Serbian|Српски", "Sesotho|Sesotho", "Shona|chiShona", "Sindhi|سنڌي",
        "Sinhala|සිංහල", "Slovak|Slovenčina", "Slovenian|Slovenščina", "Somali|Soomaali", "Spanish|Español",
        "Sundanese|Basa Sunda", "Swahili|Kiswahili", "Swati|SiSwati", "Swedish|Svenska", "Tajik|Тоҷикӣ", "Tamil|தமிழ்",
        "Tatar|Татарча", "Telugu|తెలుగు", "Thai|ไทย", "Tibetan|བོད་སྐད", "Tigrinya|ትግርኛ", "Tok Pisin|Tok Pisin",
        "Tongan|Lea faka-Tonga", "Tsonga|Xitsonga", "Tswana|Setswana", "Turkish|Türkçe", "Turkmen|Türkmençe",
        "Ukrainian|Українська", "Urdu|اردو", "Uyghur|ئۇيغۇرچە", "Uzbek|Oʻzbekcha", "Venda|Tshivenda", "Vietnamese|Tiếng Việt",
        "Welsh|Cymraeg", "Wolof|Wolof", "Xhosa|isiXhosa", "Yiddish|ייִדיש", "Yoruba|Yorùbá", "Zulu|isiZulu"
    ).map { val p = it.split("|"); L(p[0], p[1]) }

    var current by mutableStateOf("English")
        private set
    var version by mutableIntStateOf(0)       // changes whenever new translations arrive, so screens redraw
        private set
    var status by mutableStateOf("")
        private set
    var total by mutableIntStateOf(0)
        private set
    var done by mutableIntStateOf(0)
        private set

    private val cache = ConcurrentHashMap<String, String>()
    private val queue = ConcurrentLinkedDeque<String>()
    private val queued = ConcurrentHashMap.newKeySet<String>()
    private var appCtx: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var worker: Job? = null

    private fun prefs() = appCtx!!.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    fun init(context: Context) {
        appCtx = context.applicationContext
        val saved = prefs().getString("app_language", "English") ?: "English"
        current = if (all.any { it.name == saved }) saved else "English"
        loadCache()
        if (current != "English") fillPreload()
        kick()
    }

    fun select(context: Context, name: String) {
        appCtx = context.applicationContext
        prefs().edit().putString("app_language", name).apply()
        queue.clear(); queued.clear(); cache.clear()
        current = name
        status = ""
        if (name != "English") {
            loadCache()
            fillPreload()
        }
        version++
        kick()
    }

    private fun loadCache() {
        cache.clear()
        try {
            val o = JSONObject(prefs().getString("tr_$current", "{}") ?: "{}")
            o.keys().forEach { cache[it] = o.getString(it) }
        } catch (_: Exception) {
        }
    }

    private fun saveCache() {
        try {
            val o = JSONObject()
            cache.forEach { (k, v) -> o.put(k, v) }
            prefs().edit().putString("tr_$current", o.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun fillPreload() {
        var count = 0
        UiStrings.all().forEach { s ->
            val (tpl, _) = split(s)
            if (translatable(tpl) && !cache.containsKey(tpl) && queued.add(tpl)) { queue.addLast(tpl); count++ }
        }
        total = count
        done = 0
    }

    // ---- numbers are swapped for {0} {1} so "Nutrition for 250 g" and "... 100 g" share one translation
    private val numRx = Regex("\\d+(?:[.,]\\d+)?")

    private fun split(s: String): Pair<String, List<String>> {
        val nums = ArrayList<String>()
        val tpl = numRx.replace(s) { nums.add(it.value); "{" + (nums.size - 1) + "}" }
        return tpl to nums
    }

    private fun fill(t: String, nums: List<String>): String {
        var r = t
        nums.forEachIndexed { i, v -> r = r.replace("{$i}", v) }
        return r
    }

    private fun translatable(t: String): Boolean =
        t.length in 2..160 && t.any { it.isLetter() } && !t.startsWith("http") && !t.contains("@") && !t.contains("://")

    /** Returns the translation if it is already known, otherwise the original text (and asks for it in the background). */
    fun tr(s: String): String {
        if (current == "English") return s
        val (tpl, nums) = split(s)
        if (!translatable(tpl)) return s
        val c = cache[tpl]
        if (c != null) return fill(c, nums)
        if (queued.add(tpl)) { queue.addFirst(tpl); kick() }
        return s
    }

    private fun kick() {
        if (current == "English") return
        if (worker?.isActive == true) return
        worker = scope.launch { delay(400); runQueue() }
    }

    private suspend fun runQueue() {
        var fails = 0
        while (true) {
            val lang = current
            if (lang == "English") return
            if (!AiConfig.anyActive) { status = "Add an AI key in Profile > Advanced to translate the app."; return }
            val batch = ArrayList<String>()
            while (batch.size < 35) {
                val s = queue.pollFirst() ?: break
                queued.remove(s)
                if (!cache.containsKey(s)) batch.add(s)
            }
            if (batch.isEmpty()) { status = if (total > 0) "Translation ready" else ""; return }
            status = "Translating… " + done + " of " + total
            try {
                val out = translateBatch(lang, batch)
                if (current != lang) return
                batch.forEachIndexed { i, s -> cache[s] = out.getOrNull(i)?.takeIf { it.isNotBlank() } ?: s }
                saveCache()
                done += batch.size
                if (done > total) total = done
                version++
                fails = 0
            } catch (e: Exception) {
                fails++
                batch.asReversed().forEach { if (queued.add(it)) queue.addFirst(it) }
                status = "Translation paused (" + (e.message?.take(90) ?: "error") + "). Retrying…"
                if (fails >= 4) { status = "Translation stopped: " + (e.message?.take(120) ?: "error"); return }
                delay(8_000L * fails)
            }
            delay(300)
        }
    }

    private fun translateBatch(lang: String, batch: List<String>): List<String> {
        val input = JSONObject()
        batch.forEachIndexed { i, s -> input.put(i.toString(), s) }
        val prompt = "Translate these app interface texts from English to $lang. Keep placeholders like {0} and {1}, emojis, " +
                "numbers, units (g, kcal, mg) and brand names (FreshPlate, Gemini, Llama, USDA, Groq, OpenAI) unchanged. " +
                "Keep each translation short and natural, about the same length as the English. " +
                "Reply with ONLY a JSON object with the same keys as the input, where each value is the translation.\n" + input.toString()
        val j = AiConfig.call(JSONArray().put(JSONObject().put("text", prompt)), deadlineMs = 40_000)
        return batch.indices.map { j.optString(it.toString(), "") }
    }
}

// ------------------------------------------------------------------ Text() that translates

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val lang = Lang.current
    val ver = Lang.version
    val shown = if (lang == "English") text else remember(text, lang, ver) { Lang.tr(text) }
    androidx.compose.material3.Text(
        text = shown, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    androidx.compose.material3.Text(
        text = text, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style
    )
}

// =====================================================================
// LanguageScreen.kt
// =====================================================================

// Country flag for each language (a flag is only a hint of where the language is mostly spoken).
private val flagCodes = mapOf(
    "Afrikaans" to "ZA",
    "Akan" to "GH",
    "Albanian" to "AL",
    "Amharic" to "ET",
    "Arabic" to "SA",
    "Armenian" to "AM",
    "Assamese" to "IN",
    "Aymara" to "BO",
    "Azerbaijani" to "AZ",
    "Bambara" to "ML",
    "Bashkir" to "RU",
    "Basque" to "ES",
    "Belarusian" to "BY",
    "Bengali" to "BD",
    "Bhojpuri" to "IN",
    "Bosnian" to "BA",
    "Breton" to "FR",
    "Bulgarian" to "BG",
    "Burmese" to "MM",
    "Cantonese" to "HK",
    "Catalan" to "ES",
    "Cebuano" to "PH",
    "Chichewa" to "MW",
    "Chinese (Simplified)" to "CN",
    "Chinese (Traditional)" to "TW",
    "Chuvash" to "RU",
    "Corsican" to "FR",
    "Croatian" to "HR",
    "Czech" to "CZ",
    "Danish" to "DK",
    "Dhivehi" to "MV",
    "Dogri" to "IN",
    "Dutch" to "NL",
    "Dzongkha" to "BT",
    "English" to "GB",
    "Estonian" to "EE",
    "Ewe" to "GH",
    "Faroese" to "FO",
    "Fijian" to "FJ",
    "Filipino" to "PH",
    "Finnish" to "FI",
    "French" to "FR",
    "Frisian" to "NL",
    "Galician" to "ES",
    "Georgian" to "GE",
    "German" to "DE",
    "Greek" to "GR",
    "Greenlandic" to "GL",
    "Guarani" to "PY",
    "Gujarati" to "IN",
    "Haitian Creole" to "HT",
    "Hausa" to "NG",
    "Hawaiian" to "US",
    "Hebrew" to "IL",
    "Hindi" to "IN",
    "Hmong" to "LA",
    "Hungarian" to "HU",
    "Icelandic" to "IS",
    "Igbo" to "NG",
    "Ilocano" to "PH",
    "Indonesian" to "ID",
    "Irish" to "IE",
    "Italian" to "IT",
    "Japanese" to "JP",
    "Javanese" to "ID",
    "Kannada" to "IN",
    "Kashmiri" to "IN",
    "Kazakh" to "KZ",
    "Khmer" to "KH",
    "Kikuyu" to "KE",
    "Kinyarwanda" to "RW",
    "Konkani" to "IN",
    "Korean" to "KR",
    "Krio" to "SL",
    "Kurdish (Kurmanji)" to "TR",
    "Kurdish (Sorani)" to "IQ",
    "Kyrgyz" to "KG",
    "Lao" to "LA",
    "Latin" to "VA",
    "Latvian" to "LV",
    "Lingala" to "CD",
    "Lithuanian" to "LT",
    "Luganda" to "UG",
    "Luxembourgish" to "LU",
    "Macedonian" to "MK",
    "Maithili" to "IN",
    "Malagasy" to "MG",
    "Malay" to "MY",
    "Malayalam" to "IN",
    "Maltese" to "MT",
    "Maori" to "NZ",
    "Marathi" to "IN",
    "Meiteilon (Manipuri)" to "IN",
    "Mizo" to "IN",
    "Mongolian" to "MN",
    "Nepali" to "NP",
    "Northern Sotho" to "ZA",
    "Norwegian" to "NO",
    "Odia (Oriya)" to "IN",
    "Oromo" to "ET",
    "Pashto" to "AF",
    "Persian" to "IR",
    "Polish" to "PL",
    "Portuguese" to "PT",
    "Punjabi" to "IN",
    "Quechua" to "PE",
    "Rajasthani" to "IN",
    "Romanian" to "RO",
    "Rundi" to "BI",
    "Russian" to "RU",
    "Samoan" to "WS",
    "Sango" to "CF",
    "Sanskrit" to "IN",
    "Scots" to "GB",
    "Scots Gaelic" to "GB",
    "Serbian" to "RS",
    "Sesotho" to "LS",
    "Shona" to "ZW",
    "Sindhi" to "PK",
    "Sinhala" to "LK",
    "Slovak" to "SK",
    "Slovenian" to "SI",
    "Somali" to "SO",
    "Spanish" to "ES",
    "Sundanese" to "ID",
    "Swahili" to "TZ",
    "Swati" to "SZ",
    "Swedish" to "SE",
    "Tajik" to "TJ",
    "Tamil" to "IN",
    "Tatar" to "RU",
    "Telugu" to "IN",
    "Thai" to "TH",
    "Tibetan" to "CN",
    "Tigrinya" to "ER",
    "Tok Pisin" to "PG",
    "Tongan" to "TO",
    "Tsonga" to "ZA",
    "Tswana" to "BW",
    "Turkish" to "TR",
    "Turkmen" to "TM",
    "Ukrainian" to "UA",
    "Urdu" to "PK",
    "Uyghur" to "CN",
    "Uzbek" to "UZ",
    "Venda" to "ZA",
    "Vietnamese" to "VN",
    "Welsh" to "GB",
    "Wolof" to "SN",
    "Xhosa" to "ZA",
    "Yiddish" to "IL",
    "Yoruba" to "NG",
    "Zulu" to "ZA"
)

private fun flagOf(language: String): String {
    if (language == "Esperanto") return "\uD83C\uDF0D"          // no country: globe
    val cc = flagCodes[language] ?: return "\uD83C\uDF10"
    return String(Character.toChars(0x1F1E6 + (cc[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (cc[1] - 'A')))
}

/** Pick the app language (150+ languages). English is the original; the others are translated by your AI key. */
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val list = remember(q) {
        Lang.all.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.native.lowercase().contains(q) }
    }
    BackHandler { onBack() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("Language", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Search a language") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp)
        )
        val st = Lang.status
        if (Lang.current != "English") {
            Spacer(Modifier.height(8.dp))
            if (Lang.total > 0 && Lang.done < Lang.total && st.startsWith("Translating")) {
                LinearProgressIndicator(
                    progress = { (Lang.done.toFloat() / Lang.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
            if (st.isNotEmpty()) Text(st, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = scheme.primary)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(list) { l ->
                val sel = Lang.current == l.name
                androidx.compose.material3.Surface(
                    onClick = { Lang.select(context, l.name) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (sel) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surface,
                            modifier = Modifier.size(52.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Text(flagOf(l.name), fontSize = 28.sp)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.native, style = MaterialTheme.typography.titleMedium, color = if (sel) scheme.onPrimaryContainer else scheme.onSurface)
                            if (l.native != l.name) Text(l.name, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        if (sel) Icon(Icons.Default.Check, null, tint = scheme.primary)
                    }
                }
            }
        }
    }
}

// =====================================================================
// UiStrings.kt
// =====================================================================

/** Texts of the app, translated in the background when you choose a language (generated list). */
object UiStrings {
    private val part0 = listOf(
        "Google",
        "Apple",
        "E-mail",
        "Account",
        "An account with this e-mail already exists. Try signing in.",
        "That password is too weak. Use at least 6 characters.",
        "No account found for this e-mail.",
        "Wrong e-mail or password.",
        "No internet connection. Cloud accounts need internet.",
        "Too many attempts. Please wait a bit and try again.",
        "Something went wrong.",
        "PBKDF2WithHmacSHA1",
        "Please enter your name.",
        "Please enter a valid e-mail address.",
        "Use a password with at least 6 characters.",
        "An account with this e-mail already exists on this phone. Try signing in.",
        "No account found for this e-mail on this phone. Create one first.",
        "Wrong password.",
        "Apple sign-in needs cloud accounts. See SETUP-ACCOUNTS.txt.",
        "Enter your e-mail above first.",
        "Not available for this account.",
        "Name cannot be empty.",
        "Almost there",
        "Google user",
        "Sign in to keep your profile and goals safe in your account.",
        "Create a profile to keep your goals and settings together.",
        "Sign in",
        "Create account",
        "Your name",
        "Password",
        "Show password",
        "Password reset e-mail sent. Check your inbox.",
        "Forgot password?",
        "Please wait…",
        "Google returned an unexpected answer.",
        "Continue with Google",
        "Continue with Apple",
        "Continue as guest",
        "Cloud accounts are on: your profile follows you to other phones.",
        "Delete your account?",
        "This removes your account. Your diary and favourites on this phone are kept. This cannot be undone.",
        "Account deleted.",
        "Delete",
        "Cancel",
        "Back",
        "Profile & settings",
        "Guest",
        "Not signed in",
        "Display name",
        "Name updated.",
        "Save name",
        "Verification e-mail sent.",
        "Verify e-mail",
        "Appearance",
        "Auto: follows your phone's light or dark setting.",
        "Light: bright and clean.",
        "Dark: true black, easy on the eyes and saves battery on OLED screens.",
        "Glass: frosted, see-through cards over a colourful backdrop.",
        "App colour",
        "Wallpaper colours",
        "Match the colours of your phone's wallpaper (Android 12 and newer).",
        "Text size",
        "The whole app changes size, so you can read it comfortably.",
        "Privacy and data",
        "Your diary, favourites, chat history and settings are stored on this phone only.",
        "Scan history cleared.",
        "Clear scan history",
        "Appearance reset to the defaults.",
        "Reset appearance to defaults",
        "About FreshPlate AI",
        "Version 1.0",
        "Hide advanced",
        "Advanced",
        "Cloud account (Firebase): your sign-in works on other phones too.",
        "Change password (send reset e-mail)",
        "Sign out",
        "Sign in or create account",
        "Delete my account",
        "Good morning",
        "Good afternoon",
        "Good evening",
        "What are you eating today?",
        "Language",
        "English",
        "LATEST FOOD & NUTRITION NEWS",
        "Swipe  ·  Tap to read",
        "Nutrition science fact",
        "DEPRECATION",
        "Drinking water before meals can help you feel fuller.",
        "Aim for around 30 g of fibre a day from vegetables, fruit, legumes and whole grains.",
        "Unsaturated fats (olive oil, nuts, avocado, oily fish) are better for your heart than saturated fats.",
        "A short walk after eating helps keep blood sugar steady.",
        "Check the sodium on packaged food: more than 600 mg per 100 g is high.",
        "Analyzing your photo with AI…",
        "Recognizing on your phone…",
        "Could not read the photo. Please try again.",
        "Searching online food data…",
        "Analyzing your photo with AI… (usually 3 to 6 seconds)",
        "INFO:Loaded from your saved scans (works offline).",
        "Search failed.",
        "Home",
        "Photo",
        "Scan",
        "Diary",
        "Llama",
        "Profile",
        "Clear recent scans?",
        "This removes the list of recent scans from the Home screen. Your food diary is not affected.",
        "Clear",
        "Look up any food",
        "Search",
        "Ask AI for an estimate",
        "Today's diary",
        "Favourites",
        "Recent scans",
        "Healthy restaurants near me",
        "Water today",
        "Add a glass",
        "Grant camera permission",
        "Camera permission is needed to photograph food."
    )
    private val part1 = listOf(
        "Put one meal in the frame, in good light",
        "Capture & analyze",
        "Gallery",
        "Camera permission is needed to scan codes.",
        "Barcode",
        "QR code",
        "Point at a QR code",
        "Point at the product barcode (EAN/UPC)",
        "Food news",
        "Live from around the world",
        "Refresh",
        "You are offline - showing the last news saved on this phone.",
        "No news yet. Check your internet connection and tap refresh.",
        "Close article",
        "Article",
        "Couldn't get a result",
        "Try one of these:",
        "Try again",
        "QR code content",
        "This QR code doesn't contain a product barcode number, so there is no nutrition data to look up.",
        "Open link",
        "Scan again",
        "Result",
        "Favourite",
        "Veg",
        "Non-veg",
        "Veg status unknown",
        "AI estimate",
        "Portion",
        "Calories",
        "Protein",
        "Carbs",
        "Fat",
        "AI portion estimate: ",
        "Carbohydrates",
        "Sugars",
        "Saturated fat",
        "Fibre",
        "Sodium",
        "Potassium",
        "Percentages are of a typical daily reference (2,000 kcal diet).",
        "Ingredients",
        "Allergens",
        "Source",
        "AI estimates can be off by 20-30%. Use them as a guide, not as exact values.",
        "Compare with AI estimate",
        "Check food database instead",
        "Not right? Try:",
        "Added to today's diary",
        "Share / Print",
        "Scan another",
        "WhatsApp bot number",
        "Number",
        "Save and open",
        "Share or print",
        "PDF document",
        "Nicely formatted A4 report",
        "Image (PNG)",
        "A picture you can post or send in chats",
        "Word document (.docx)",
        "Editable in Word, Google Docs, Pages",
        "Plain text",
        "Paste into any message",
        "Print",
        "Print-friendly A4 page (saves ink)",
        "Identified",
        "Good to know",
        "Search Google",
        "Excellent",
        "Good",
        "Quick add",
        "What did you eat?",
        "Calories (kcal)",
        "Custom entry",
        "Entered by you",
        "Add",
        "Daily goal",
        "Lower goal",
        "Raise goal",
        "Last 7 days",
        "Quick add (type any food and calories)",
        "Nothing logged yet. Scan or search a food and tap \"Add to diary\".",
        "Eaten today",
        "Remove",
        "EEEE, d MMMM",
        "Search a language",
        "Translating"
    )
    fun all(): List<String> = part0 + part1
}

// =====================================================================
// LlamaLang.kt
// =====================================================================

/**
 * Lets the Llama chat be used in the language chosen in the app (any of the 150+ languages).
 * Llama itself only works well in English, so the chat is bridged:
 *   your message -> English -> Llama (on the phone) -> English answer -> your language.
 * Offline: about 60 languages through Google ML Kit (one-time download of roughly 30 MB per language).
 * Other languages use your saved AI key (needs internet). If nothing works the text is left as it is.
 */
object LlamaLang {

    /** True when the app language is not English, so the bridge is needed. */
    val active: Boolean get() = Lang.current != "English"

    // App language name -> ML Kit language tag (only languages ML Kit can do offline).
    private val tags = mapOf(
        "Afrikaans" to "af", "Albanian" to "sq", "Arabic" to "ar", "Belarusian" to "be", "Bengali" to "bn",
        "Bulgarian" to "bg", "Catalan" to "ca", "Chinese (Simplified)" to "zh", "Chinese (Traditional)" to "zh",
        "Cantonese" to "zh", "Croatian" to "hr", "Czech" to "cs", "Danish" to "da", "Dutch" to "nl",
        "Esperanto" to "eo", "Estonian" to "et", "Filipino" to "tl", "Finnish" to "fi", "French" to "fr",
        "Galician" to "gl", "Georgian" to "ka", "German" to "de", "Greek" to "el", "Gujarati" to "gu",
        "Haitian Creole" to "ht", "Hebrew" to "he", "Hindi" to "hi", "Hungarian" to "hu", "Icelandic" to "is",
        "Indonesian" to "id", "Irish" to "ga", "Italian" to "it", "Japanese" to "ja", "Kannada" to "kn",
        "Korean" to "ko", "Latvian" to "lv", "Lithuanian" to "lt", "Macedonian" to "mk", "Malay" to "ms",
        "Maltese" to "mt", "Marathi" to "mr", "Norwegian" to "no", "Persian" to "fa", "Polish" to "pl",
        "Portuguese" to "pt", "Romanian" to "ro", "Russian" to "ru", "Slovak" to "sk", "Slovenian" to "sl",
        "Spanish" to "es", "Swahili" to "sw", "Swedish" to "sv", "Tamil" to "ta", "Telugu" to "te",
        "Thai" to "th", "Turkish" to "tr", "Ukrainian" to "uk", "Urdu" to "ur", "Vietnamese" to "vi", "Welsh" to "cy"
    )

    private val translators = HashMap<String, Translator>()
    private val toEnCache = HashMap<String, String>()   // text in your language -> English

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { c ->
            addOnSuccessListener { c.resume(it) }
            addOnFailureListener { c.resumeWithException(it) }
        }

    private suspend fun mlKit(text: String, from: String, to: String): String {
        val f = TranslateLanguage.fromLanguageTag(from) ?: throw IllegalStateException("language")
        val t = TranslateLanguage.fromLanguageTag(to) ?: throw IllegalStateException("language")
        val tr = translators.getOrPut("$f>$t") {
            Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(f).setTargetLanguage(t).build())
        }
        tr.downloadModelIfNeeded().awaitResult()
        return tr.translate(text).awaitResult()
    }

    private suspend fun viaAi(text: String, from: String, to: String): String = withContext(Dispatchers.IO) {
        val prompt = "Translate the following text from $from to $to. Keep numbers, units and names unchanged. " +
                "Reply with ONLY a JSON object {\"t\": \"<translation>\"}.\n" + text
        AiConfig.call(JSONArray().put(JSONObject().put("text", prompt)), deadlineMs = 25_000).optString("t", "")
    }

    private suspend fun translate(text: String, from: String, to: String): String {
        if (text.isBlank()) return text
        val ft = tags[from]; val tt = tags[to]
        if (ft != null || tt != null) {
            try {
                val r = mlKit(text, ft ?: "en", tt ?: "en")
                if (r.isNotBlank()) return r
            } catch (_: Throwable) { }
        }
        return try { viaAi(text, from, to).ifBlank { text } } catch (_: Throwable) { text }
    }

    /** Your text -> English. Remembers results so each message is translated only once. */
    suspend fun toEnglish(text: String): String {
        if (!active) return text
        toEnCache[text]?.let { return it }
        val en = translate(text, Lang.current, "English")
        toEnCache[text] = en
        return en
    }

    /** English answer -> your language. */
    suspend fun fromEnglish(text: String): String = if (!active) text else translate(text, "English", Lang.current)

    /** Remember that [shown] (in your language) means [english], so it is not translated again. */
    fun remember(shown: String, english: String) { if (shown.isNotBlank()) toEnCache[shown] = english }

    /** The chat history in English for Llama (only the latest messages are translated; Llama can't use more anyway). */
    suspend fun historyForLlama(history: List<ChatMsg>): List<ChatMsg> {
        if (!active) return history
        val keepFrom = (history.size - 6).coerceAtLeast(0)
        return history.mapIndexed { i, m -> if (i < keepFrom) m else ChatMsg(toEnglish(m.text), m.isUser) }
    }
}