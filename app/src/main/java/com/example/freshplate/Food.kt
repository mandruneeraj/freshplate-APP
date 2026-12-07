package com.example.freshplate

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

// =====================================================================
// NutritionRepository.kt
// =====================================================================

/** Nutrient values are per 100 g (or 100 ml). servingGrams is the default portion shown to the user. */
data class Nutrition(
    val name: String,
    val brand: String,
    val isVeg: Boolean?,          // null = unknown
    val calories: Double?,
    val protein: Double?,
    val carbs: Double?,
    val fat: Double?,
    val saturatedFat: Double?,
    val fiber: Double?,
    val sugar: Double?,
    val sodiumMg: Double?,
    val potassiumMg: Double?,
    val servingGrams: Double,
    val score: Int,               // 0..100
    val grade: String,            // "Excellent" / "Good" / "Poor"
    val verdict: String,
    val source: String,
    val imageUrl: String? = null,
    val estimated: Boolean = false,   // true = AI estimate, not lab/database data
    val ingredients: String? = null,
    val allergens: String? = null,
    val query: String? = null,
    val time: Long = System.currentTimeMillis(),
    val servingNote: String? = null,   // e.g. "about 1 plate, roughly 22 cm wide"
    val similar: List<String> = emptyList(),   // "Did you mean" names for searches
    val imageOfficial: Boolean = false   // true = the photo was supplied by the manufacturer
)

/** Result for things that are not food (a phone, a plant, a product...). */
data class ThingInfo(
    val name: String,
    val category: String,
    val description: String,
    val facts: List<String> = emptyList(),
    val source: String = "",
    val imageUrl: String? = null,
    val barcode: String? = null,
    val imageOfficial: Boolean = false
)

sealed interface ScanState {
    data object Idle : ScanState
    data class Loading(val message: String) : ScanState
    data class Success(
        val nutrition: Nutrition,
        val candidates: List<String> = emptyList(),
        val notice: String? = null
    ) : ScanState
    data class Failure(val message: String, val candidates: List<String> = emptyList()) : ScanState
    data class RawQr(val text: String) : ScanState
    data class Thing(val info: ThingInfo) : ScanState
}

enum class SearchSource { AUTO, DATABASE, AI, FAST }

class NotFoodException(message: String) : Exception(message)

/** The barcode is a real product, but not food (cosmetics, cleaning, household...). Carries the product info to show. */
class NonFoodProduct(val thing: ThingInfo) : Exception("Not a food product")

data class PhotoResult(val nutrition: Nutrition?, val alternatives: List<String>, val thing: ThingInfo? = null)

object NutritionRepository {

    private const val USDA_API_KEY = ApiKeys.USDA
    private const val USER_AGENT = "FreshPlateAI/2.0 (Android student project)"

    val aiAvailable: Boolean get() = GeminiConfig.active

    // ------------------------------------------------------------ HTTP helpers

    private fun keyInfo(): String {
        val k = ApiKeys.USDA.trim()
        return if (k == "DEMO_KEY") "DEMO_KEY (the default - your key is NOT being used)"
        else "${k.take(4)}... (${k.length} characters)"
    }

    /** One shared client: IPv4 first (fixes many "works on Wi-Fi but not here" problems), short timeouts, auto retry. */
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val all = Dns.SYSTEM.lookup(hostname)
                    return all.filterIsInstance<java.net.Inet4Address>() + all.filter { it !is java.net.Inet4Address }
                }
            })
            .build()
    }

    private fun networkMessage(e: IOException, who: String): String {
        val why = when (e) {
            is java.net.UnknownHostException -> "no internet connection (could not find $who)"
            is java.io.InterruptedIOException -> "$who took too long to answer"
            else -> "${e.javaClass.simpleName}"
        }
        return "Server unreachable: $why. Check Wi-Fi/mobile data and try again."
    }

    private fun httpGet(url: String): String? {
        val host = try { URL(url).host } catch (_: Exception) { "the server" }
        var last: IOException? = null
        repeat(2) { attempt ->
            try {
                val req = Request.Builder().url(url)
                    .header("User-Agent", USER_AGENT).header("Accept", "application/json").build()
                client.newCall(req).execute().use { resp ->
                    val code = resp.code
                    if (code == 429 || code == 401 || code == 403) {
                        val body = try { resp.body?.string()?.take(200) } catch (_: Exception) { null }
                        throw IllegalStateException(
                            "Server answered HTTP $code ($host). USDA key in use: ${keyInfo()}. ${body ?: ""}"
                        )
                    }
                    if (code in 200..299) return resp.body?.string()
                    if (code !in 500..599 || attempt > 0) return null
                    Thread.sleep(400)
                }
            } catch (e: IOException) {
                last = e
                if (attempt == 0) Thread.sleep(400)
            }
        }
        if (last != null) throw IllegalStateException(networkMessage(last!!, host))
        return null
    }

    private fun httpPostJson(url: String, headers: Map<String, String>, body: String): String {
        try {
            val b = Request.Builder().url(url).post(body.toRequestBody("application/json".toMediaType()))
            headers.forEach { (k, v) -> b.header(k, v) }
            // 15 s per model: if one is slow, the next model is tried instead of waiting.
            val fast = client.newBuilder().callTimeout(15, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
            fast.newCall(b.build()).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (resp.code !in 200..299) throw IllegalStateException(geminiError(resp.code, text))
                return text
            }
        } catch (e: IOException) {
            throw IllegalStateException(networkMessage(e, "Google"))
        }
    }

    private fun geminiError(code: Int, body: String): String {
        val msg = try {
            JSONObject(body).optJSONObject("error")?.optString("message")
        } catch (_: Exception) {
            null
        } ?: body.take(200)
        return when {
            code == 400 && msg.contains("API key", ignoreCase = true) ->
                "Gemini says the API key is not valid. Paste it again on the Home screen (AI photo recognition card)."
            code == 400 -> "Gemini rejected the request: $msg"
            code == 401 || code == 403 ->
                "Gemini refused the key (HTTP $code). Check the key on the Home screen. $msg"
            code == 404 ->
                "Gemini model \"${GeminiConfig.MODEL}\" was not found. Change MODEL in GeminiConfig.kt to a current Flash model name."
            code == 429 -> "Gemini free quota reached. Wait a minute and try again."
            else -> "Gemini error HTTP $code: $msg"
        }
    }

    private fun JSONObject.num(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN()) null else v
    }

    private fun JSONObject.strList(key: String): String? {
        val a = optJSONArray(key) ?: return null
        val items = buildList {
            for (i in 0 until a.length()) add(a.optString(i).trim())
        }.filter { it.isNotEmpty() }
        return if (items.isEmpty()) null else items.joinToString(", ")
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    // ------------------------------------------------------------ Vegetarian detection

    private val NON_VEG = Regex(
        "\\b(chicken|beef|pork|lamb|mutton|turkey|duck|bacon|ham|sausage|salami|pepperoni|fish|salmon|tuna|cod|" +
                "sardine|anchov|shrimp|prawn|crab|lobster|oyster|squid|meat|veal|steak|liver|venison|goose|clam|mussel)"
    )
    private val PLANT = Regex(
        "\\b(apple|banana|orange|berry|berries|fruit|grape|mango|melon|lemon|lime|peach|pear|plum|cherry|" +
                "vegetable|spinach|lettuce|salad|carrot|tomato|potato|onion|garlic|broccoli|cabbage|kale|bean|" +
                "lentil|pea|chickpea|tofu|rice|wheat|bread|oat|pasta|noodle|nut|almond|walnut|cashew|seed|quinoa|" +
                "corn|mushroom|avocado|olive|cucumber|pepper|pumpkin|squash|milk|cheese|yogurt|yoghurt|butter|egg|" +
                "honey|sugar|chocolate|coffee|tea|juice|cereal|flour|cracker|biscuit|cake|cookie)"
    )

    /** true = vegetarian, false = contains meat/fish, null = can't tell from the name. */
    fun vegStatus(name: String): Boolean? {
        val l = name.lowercase()
        if (NON_VEG.containsMatchIn(l)) return false
        return if (PLANT.containsMatchIn(l)) true else null
    }

    // ------------------------------------------------------------ Open Food Facts

    private const val OFF_FIELDS =
        "code,product_name,brands,nutriments,nutriscore_grade,ingredients_analysis_tags,image_front_small_url," +
                "ingredients_text,allergens_tags,serving_quantity,image_front_url,image_url,selected_images,data_sources_tags,categories_tags,categories,quantity"

    /**
     * Best product photo Open Food Facts has: the image its own product page shows (selected front image),
     * then the full-size front image, then any image, and only last the small thumbnail.
     */
    private fun bestOffImage(p: JSONObject): String? {
        val display = p.optJSONObject("selected_images")?.optJSONObject("front")?.optJSONObject("display")
        var selected = ""
        if (display != null) {
            selected = display.optString("en")
            if (selected.isBlank()) {
                val keys = display.keys()
                while (keys.hasNext() && selected.isBlank()) selected = display.optString(keys.next())
            }
        }
        return listOf(
            selected, p.optString("image_front_url"), p.optString("image_url"), p.optString("image_front_small_url")
        ).firstOrNull { it.isNotBlank() }
    }

    /** True when the manufacturer itself supplied the product data (Open Food Facts "producer" data source). */
    private fun isProducerData(p: JSONObject): Boolean {
        val a = p.optJSONArray("data_sources_tags") ?: return false
        for (i in 0 until a.length()) if (a.optString(i).startsWith("producer")) return true
        return false
    }

    private fun parseOff(p: JSONObject, source: String, query: String?): Nutrition {
        val n = p.optJSONObject("nutriments") ?: JSONObject()
        val calories = n.num("energy-kcal_100g") ?: n.num("energy_100g")?.let { it / 4.184 }
        val protein = n.num("proteins_100g")
        val carbs = n.num("carbohydrates_100g")
        val fat = n.num("fat_100g")
        val sat = n.num("saturated-fat_100g")
        val fiber = n.num("fiber_100g")
        val sugar = n.num("sugars_100g")
        val sodiumMg = n.num("sodium_100g")?.times(1000.0)
        val potassiumMg = n.num("potassium_100g")?.times(1000.0)

        val tags = p.optJSONArray("ingredients_analysis_tags")
        val tagList = buildList { if (tags != null) for (i in 0 until tags.length()) add(tags.getString(i)) }
        val name = p.optString("product_name").ifBlank { "Unnamed product" }
        val isVeg = when {
            "en:non-vegetarian" in tagList -> false
            "en:vegetarian" in tagList || "en:vegan" in tagList -> true
            else -> vegStatus(name)
        }

        val nutriScore = when (p.optString("nutriscore_grade").lowercase()) {
            "a" -> 92; "b" -> 77; "c" -> 55; "d" -> 35; "e" -> 15; else -> null
        }
        val score = nutriScore ?: estimateScore(calories, sat, sugar, sodiumMg, fiber, protein)

        val allergenTags = p.optJSONArray("allergens_tags")
        val allergens = buildList {
            if (allergenTags != null) for (i in 0 until allergenTags.length())
                add(allergenTags.getString(i).substringAfter(':').replace('-', ' '))
        }.joinToString(", ").ifBlank { null }

        val serving = p.optDouble("serving_quantity", Double.NaN)

        return Nutrition(
            name = name,
            brand = p.optString("brands").ifBlank { "Unknown brand" },
            isVeg = isVeg,
            calories = calories, protein = protein, carbs = carbs, fat = fat,
            saturatedFat = sat, fiber = fiber, sugar = sugar,
            sodiumMg = sodiumMg, potassiumMg = potassiumMg,
            servingGrams = if (serving.isNaN() || serving <= 0) 100.0 else serving,
            score = score, grade = gradeOf(score),
            verdict = buildVerdict(score, calories, sat, sugar, sodiumMg, fiber, protein) +
                    if (nutriScore != null) " (Official Nutri-Score ${p.optString("nutriscore_grade").uppercase()}.)" else "",
            source = source,
            imageUrl = bestOffImage(p),
            imageOfficial = isProducerData(p),
            ingredients = p.optString("ingredients_text").ifBlank { null },
            allergens = allergens,
            query = query
        )
    }

    private val NON_FOOD_WORDS = listOf(
        "cosmetic", "hygiene", "beauty", "shampoo", "soap", "toothpaste", "detergent", "cleaning", "household",
        "personal-care", "personal care", "deodorant", "skin-care", "skincare", "hair-care", "perfume", "fragrance",
        "makeup", "make-up", "lotion", "cream-for", "laundry", "dishwash", "disinfect", "toilet", "diaper", "nappies",
        "razor", "toothbrush", "sunscreen", "medicine", "pharma"
    )

    private fun isNonFoodProduct(p: JSONObject): Boolean {
        val cats = (p.optString("categories") + " " + p.optJSONArray("categories_tags")?.toString().orEmpty()).lowercase()
        return NON_FOOD_WORDS.any { cats.contains(it) }
    }

    suspend fun lookupBarcode(code: String): Result<Nutrition> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = code.trim()
            val url = "https://world.openfoodfacts.org/api/v2/product/${enc(clean)}.json?fields=$OFF_FIELDS"
            val body = httpGet(url)
                ?: throw IllegalStateException("Barcode $clean was not found in Open Food Facts.")
            val root = JSONObject(body)
            if (root.optInt("status") != 1) {
                throw IllegalStateException("Barcode $clean is not in the Open Food Facts database yet.")
            }
            val prod = root.getJSONObject("product")
            if (isNonFoodProduct(prod)) {
                throw NonFoodProduct(
                    ThingInfo(
                        name = prod.optString("product_name").ifBlank { "Product $clean" },
                        category = "Product (not food)",
                        description = listOf(prod.optString("brands"), prod.optString("quantity")).filter { it.isNotBlank() }
                            .joinToString(" · ").ifBlank { "Barcode $clean" },
                        facts = listOfNotNull(
                            prod.optString("categories").takeIf { it.isNotBlank() }?.let { "Categories: ${it.take(120)}" },
                            prod.optString("ingredients_text").takeIf { it.isNotBlank() }?.let { "Ingredients: ${it.take(300)}" }
                        ),
                        source = "Open Food Facts · barcode $clean",
                        imageUrl = bestOffImage(prod),
                        imageOfficial = isProducerData(prod),
                        barcode = clean
                    )
                )
            }
            parseOff(prod, "Open Food Facts · barcode $clean", null)
        }
    }

    private fun offSearch(q: String): Nutrition {
        val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=${enc(q)}" +
                "&search_simple=1&action=process&json=1&page_size=5&fields=$OFF_FIELDS"
        val body = httpGet(url) ?: throw IllegalStateException("Open Food Facts search failed.")
        val arr = JSONObject(body).optJSONArray("products")
        if (arr == null || arr.length() == 0) throw IllegalStateException("No products found for \"$q\".")
        for (i in 0 until arr.length()) {
            val p = arr.getJSONObject(i)
            val nut = p.optJSONObject("nutriments")
            if (p.optString("product_name").isNotBlank() && nut != null && nut.num("energy-kcal_100g") != null) {
                return parseOff(p, "Open Food Facts · \"${p.optString("product_name")}\"", q)
            }
        }
        throw IllegalStateException("No usable product found for \"$q\".")
    }

    // ------------------------------------------------------------ USDA FoodData Central

    private fun usdaSearch(q: String): Nutrition {
        val url = "https://api.nal.usda.gov/fdc/v1/foods/search?query=${enc(q)}" +
                "&pageSize=8&dataType=Foundation,SR%20Legacy,Survey%20%28FNDDS%29&api_key=${USDA_API_KEY.trim()}"
        val body = httpGet(url) ?: throw IllegalStateException("Nutrition server returned an error.")
        val foods = JSONObject(body).optJSONArray("foods")
        if (foods == null || foods.length() == 0) throw IllegalStateException("No nutrition data found for \"$q\".")

        // Pick the closest match instead of blindly taking result #1.
        val ql = q.lowercase().trim()
        val tokens = ql.split(' ').filter { it.length > 2 }
        var food = foods.getJSONObject(0)
        var bestScore = Int.MIN_VALUE
        for (i in 0 until foods.length()) {
            val f = foods.getJSONObject(i)
            val d = f.optString("description").lowercase()
            var score = 0
            if (d == ql) score += 100
            if (d.startsWith(ql)) score += 40 else if (d.contains(ql)) score += 20
            score += tokens.count { d.contains(it) } * 5
            score -= d.length / 10
            val nuts = f.optJSONArray("foodNutrients")
            var hasEnergy = false
            if (nuts != null) for (k in 0 until nuts.length()) {
                if (nuts.getJSONObject(k).optInt("nutrientId", -1) == 1008) { hasEnergy = true; break }
            }
            if (hasEnergy) score += 30
            if (score > bestScore) { bestScore = score; food = f }
        }
        val arr = food.optJSONArray("foodNutrients")
        val values = HashMap<Int, Double>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optInt("nutrientId", -1)
            val v = o.optDouble("value", Double.NaN)
            if (id != -1 && !v.isNaN()) values[id] = v
        }
        val calories = values[1008] ?: values[2047] ?: values[2048]
        val protein = values[1003]
        val fat = values[1004]
        val carbs = values[1005]
        val fiber = values[1079]
        val sugar = values[2000] ?: values[1063]
        val sodium = values[1093]
        val potassium = values[1092]
        val sat = values[1258]

        val desc = food.optString("description").ifBlank { q }
        val score = estimateScore(calories, sat, sugar, sodium, fiber, protein)
        return Nutrition(
            name = desc.lowercase().replaceFirstChar { it.titlecase() },
            brand = "USDA FoodData Central",
            isVeg = vegStatus(desc),
            calories = calories, protein = protein, carbs = carbs, fat = fat,
            saturatedFat = sat, fiber = fiber, sugar = sugar,
            sodiumMg = sodium, potassiumMg = potassium,
            servingGrams = 100.0,
            score = score, grade = gradeOf(score),
            verdict = buildVerdict(score, calories, sat, sugar, sodium, fiber, protein) +
                    " (Score is an estimate from the nutrient values.)",
            source = "USDA FoodData Central · \"$desc\"",
            query = q,
            similar = buildList {
                for (i in 0 until foods.length()) add(foods.getJSONObject(i).optString("description"))
            }.map { it.lowercase().replaceFirstChar { c -> c.titlecase() } }
                .filter { !it.equals(desc, true) }.distinct().take(5)
        )
    }

    // ------------------------------------------------------------ Gemini (Google AI)

    private const val SCHEMA_HINT =
        "Reply with ONLY a JSON object with these keys: " +
                "is_food (boolean), name (string, specific dish or food name in English), " +
                "vegetarian (\"yes\", \"no\" or \"unknown\"), serving_grams (number, estimated weight in grams of the whole portion shown), " +
                "serving_note (short string explaining the portion estimate, e.g. \"about 1 large plate\"), " +
                "calories (number, kcal), protein_g, carbs_g, fat_g, saturated_fat_g, fiber_g, sugar_g, sodium_mg, " +
                "potassium_mg (numbers, all for that whole portion), ingredients (array of short strings), " +
                "allergens (array of strings), confidence (\"low\", \"medium\" or \"high\"), " +
                "alternatives (array of up to 3 other possible food names), " +
                "verdict (one short sentence about how healthy it is)."

    // Models are tried as a race: the first one starts immediately; if it has not answered after 5 s the next one
    // starts too, and the first successful answer wins. This keeps results fast even when one model is busy.
    private val TEXT_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-flash-lite-latest", "gemini-flash-latest")
    private val PHOTO_MODELS = listOf("gemini-3.5-flash", "gemini-3.7-flash", "gemini-flash-latest", "gemini-3.5-flash-lite")

    private fun isRetryable(m: String) =
        m.contains("HTTP 503") || m.contains("HTTP 500") || m.contains("HTTP 504") || m.contains("high demand") ||
                m.contains("unreachable") || m.contains("too long") || m.contains("quota") || m.contains("was not found") ||
                m.contains("HTTP 404")

    private fun hedgedCall(models: List<String>, call: (String) -> String): String {
        val ex = java.util.concurrent.Executors.newFixedThreadPool(models.size)
        try {
            val cs = java.util.concurrent.ExecutorCompletionService<String>(ex)
            var launched = 0
            var pending = 0
            var lastError: IllegalStateException? = null
            fun startNext() {
                val m = models[launched++]
                pending++
                cs.submit(java.util.concurrent.Callable { call(m) })
            }
            startNext()
            val deadline = System.currentTimeMillis() + 40_000
            while (pending > 0 || launched < models.size) {
                if (pending == 0) startNext()
                val wait = if (launched < models.size) 5_000L else (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
                val f = cs.poll(wait, TimeUnit.MILLISECONDS)
                if (f == null) {
                    if (launched < models.size) { startNext(); continue }
                    break
                }
                pending--
                try {
                    return f.get()
                } catch (e: java.util.concurrent.ExecutionException) {
                    val cause = e.cause
                    if (cause is IllegalStateException) {
                        lastError = cause
                        if (!isRetryable(cause.message ?: "")) throw cause
                    } else lastError = IllegalStateException("Server unreachable: ${cause?.message ?: "Gemini failed"}")
                }
                if (System.currentTimeMillis() > deadline) break
            }
            throw lastError ?: IllegalStateException("Server unreachable: Gemini took too long to answer. Try again.")
        } finally {
            ex.shutdownNow()
        }
    }

    private fun geminiCall(parts: JSONArray, photo: Boolean = false): JSONObject {
        fun body(noThinking: Boolean): String {
            val cfg = JSONObject().put("responseMimeType", "application/json").put("temperature", 0.1)
            // Thinking off = much faster answers. Some models reject this field, so we retry without it.
            if (noThinking) cfg.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            return JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                .put("generationConfig", cfg)
                .toString()
        }
        val headers = mapOf("x-goog-api-key" to GeminiConfig.key.trim())
        val models = ((if (photo) PHOTO_MODELS else TEXT_MODELS) + GeminiConfig.MODEL).distinct()
        if (!isNetworkUp()) throw IllegalStateException("Server unreachable: no internet connection. Connect to Wi-Fi or mobile data and try again.")
        val resp: String = hedgedCall(models) { model ->
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            try {
                httpPostJson(url, headers, body(true))
            } catch (e: IllegalStateException) {
                val m = e.message ?: ""
                if (m.startsWith("Gemini rejected the request")) httpPostJson(url, headers, body(false)) else throw e
            }
        }
        val root = JSONObject(resp)
        val cands = root.optJSONArray("candidates")
        if (cands == null || cands.length() == 0) {
            val reason = root.optJSONObject("promptFeedback")?.optString("blockReason")
            throw IllegalStateException(
                "Gemini returned no answer" + if (!reason.isNullOrBlank()) " (blocked: $reason)." else "."
            )
        }
        val partsArr = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
        val sb = StringBuilder()
        if (partsArr != null) for (i in 0 until partsArr.length()) sb.append(partsArr.getJSONObject(i).optString("text"))
        if (sb.isBlank()) throw IllegalStateException("Gemini returned an empty answer. Try again.")
        return parseJsonLoose(sb.toString())
    }

    private fun parseJsonLoose(text: String): JSONObject {
        var t = text.trim()
        if (t.startsWith("```")) t = t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val s = t.indexOf('{')
        val e = t.lastIndexOf('}')
        if (s < 0 || e <= s) throw IllegalStateException("Gemini's answer was not in the expected format. Try again.")
        return JSONObject(t.substring(s, e + 1))
    }

    private fun nutritionFromGemini(j: JSONObject, sourcePrefix: String, query: String?): Nutrition {
        val serving = (j.num("serving_grams") ?: 100.0).coerceIn(5.0, 10000.0)
        fun p100(key: String): Double? = j.num(key)?.let { it / serving * 100.0 }
        val cal = p100("calories")
        val protein = p100("protein_g")
        val carbs = p100("carbs_g")
        val fat = p100("fat_g")
        val sat = p100("saturated_fat_g")
        val fiber = p100("fiber_g")
        val sugar = p100("sugar_g")
        val sodium = p100("sodium_mg")
        val potassium = p100("potassium_mg")
        val score = estimateScore(cal, sat, sugar, sodium, fiber, protein)
        val name = j.optString("name").ifBlank { query ?: "Food" }.trim()
        val confidence = j.optString("confidence").ifBlank { "medium" }
        val aiVerdict = j.optString("verdict").trim()
        val isVeg = when (j.optString("vegetarian").lowercase()) {
            "yes", "true" -> true
            "no", "false" -> false
            else -> vegStatus(name)
        }
        return Nutrition(
            name = name.replaceFirstChar { it.titlecase() },
            brand = "AI estimate",
            isVeg = isVeg,
            calories = cal, protein = protein, carbs = carbs, fat = fat,
            saturatedFat = sat, fiber = fiber, sugar = sugar,
            sodiumMg = sodium, potassiumMg = potassium,
            servingGrams = serving,
            score = score, grade = gradeOf(score),
            verdict = if (aiVerdict.isNotEmpty()) aiVerdict
            else buildVerdict(score, cal, sat, sugar, sodium, fiber, protein),
            source = "$sourcePrefix · confidence: $confidence",
            estimated = true,
            ingredients = j.strList("ingredients"),
            allergens = j.strList("allergens"),
            query = query ?: name,
            servingNote = j.optString("serving_note").trim().ifBlank { null }
        )
    }

    private fun geminiText(q: String): Nutrition {
        val prompt = "You are a nutrition expert. Give typical nutrition for one typical serving of: \"$q\". " +
                "If this is not a food or drink, set is_food to false. $SCHEMA_HINT"
        val j = geminiCall(JSONArray().put(JSONObject().put("text", prompt)))
        if (!j.optBoolean("is_food", true)) throw IllegalStateException("\"$q\" doesn't look like a food or drink.")
        return nutritionFromGemini(j, "Gemini AI estimate for \"$q\"", q)
    }

    private fun uriToJpegBase64(context: Context, uri: Uri, maxDim: Int = 1024): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalStateException("Could not read the image.")
        val scale = maxDim.toFloat() / max(bmp.width, bmp.height)
        val scaled = if (scale < 1f)
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        else bmp
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyzePhoto(context: Context, uri: Uri): Result<PhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val b64 = uriToJpegBase64(context, uri)
            val prompt = "You are an expert food and object recognition assistant. Look carefully at the photo. " +
                    "If it shows food or a drink, identify the SPECIFIC dish (look at the actual items: a roast chicken " +
                    "with vegetables is not a hamburger) and estimate the nutrition of the WHOLE portion visible. " +
                    "Estimate serving_grams from visible size cues: plate/bowl/cup size (a dinner plate is ~26 cm, a " +
                    "side plate ~20 cm), cutlery, hands, packaging, thickness and how much of the plate is covered. " +
                    "Portions can be small or very large (a whole pizza, a family platter, 2 kg of fruit): never cap " +
                    "the number, give your best honest estimate. " +
                    "If it is NOT food, set is_food to false and fill object_name (specific name), " +
                    "object_category (e.g. Electronics, Plant, Clothing, Animal, Vehicle, Tool, Furniture, Other), " +
                    "object_description (2 sentences) and object_facts (array of 3 short useful facts) and leave the " +
                    "nutrition numbers at 0. $SCHEMA_HINT Also include the object_* keys (empty strings for food). " +
                    "Accuracy rules: first write visible_items (array of every distinct food item you can see, each with a rough size) as the FIRST key, " +
                    "then base name, serving_grams and all nutrition on those items. For a mixed plate the nutrition must be the SUM of all items. " +
                    "Use real nutrition values per gram for the actual dish (cooking oil, sauces and rice count). " +
                    "Set confidence to low if the photo is blurry, dark or the food is partly hidden."
            val parts = JSONArray()
                .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
                .put(JSONObject().put("text", prompt))
            val j = geminiCall(parts, photo = true)
            if (!j.optBoolean("is_food", true)) {
                val nm = j.optString("object_name").trim()
                if (nm.isBlank()) throw NotFoodException("This photo doesn't look like food or a drink. Try a closer shot.")
                val facts = j.optJSONArray("object_facts")
                val fl = buildList { if (facts != null) for (i in 0 until facts.length()) add(facts.optString(i).trim()) }
                    .filter { it.isNotEmpty() }
                return@runCatching PhotoResult(
                    null, emptyList(),
                    ThingInfo(
                        name = nm.replaceFirstChar { it.titlecase() },
                        category = j.optString("object_category").ifBlank { "Object" },
                        description = j.optString("object_description"),
                        facts = fl,
                        source = "Gemini AI recognition from your photo"
                    )
                )
            }
            val n = nutritionFromGemini(j, "Gemini AI estimate from your photo", null)
            val alts = j.optJSONArray("alternatives")
            val altList = buildList {
                if (alts != null) for (i in 0 until alts.length()) add(alts.optString(i).trim())
            }.filter { it.isNotEmpty() && !it.equals(n.name, ignoreCase = true) }.take(3)
            PhotoResult(n, altList)
        }
    }

    fun isNetworkUp(): Boolean = try {
        val cm = appContext?.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        if (cm == null) true else {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    } catch (_: Throwable) { true }

    @Volatile private var appContext: Context? = null
    fun init(context: Context) { appContext = context.applicationContext }

    // ------------------------------------------------------------ Search by name

    suspend fun searchFood(query: String, source: SearchSource = SearchSource.AUTO): Result<Nutrition> =
        withContext(Dispatchers.IO) {
            val q = query.trim().replace(Regex("\\s+"), " ")
            if (q.isEmpty()) return@withContext Result.failure(IllegalStateException("Type a food name first."))
            searchCache[q.lowercase() + "|" + source.name]?.let { return@withContext Result.success(it) }
            // Instant answer from the built-in table (exact, plural or small typo) - also works offline.
            val local = if (source == SearchSource.AI) null else LocalFoods.find(q)
            if (local != null && local.second >= 85) {
                return@withContext Result.success(
                    LocalFoods.toNutrition(local.first, q).copy(similar = LocalFoods.suggest(q, 5, exclude = local.first.name))
                )
            }
            val order = when (source) {
                SearchSource.AI -> listOf("ai")
                SearchSource.FAST -> listOf("usda")
                SearchSource.DATABASE -> listOf("usda", "off")
                SearchSource.AUTO -> if (aiAvailable) listOf("ai", "usda", "off") else listOf("usda", "off")
            }
            var firstError: Throwable? = null
            for (step in order) {
                val r = runCatching {
                    when (step) {
                        "ai" -> geminiText(q)
                        "usda" -> usdaSearch(q)
                        else -> offSearch(q)
                    }
                }
                val found = r.getOrNull()
                if (found != null) {
                    val extra = if (found.similar.isEmpty()) LocalFoods.suggest(q, 5) else found.similar
                    val out = found.copy(similar = extra)
                    searchCache[q.lowercase() + "|" + source.name] = out
                    return@withContext Result.success(out)
                }
                if (firstError == null) firstError = r.exceptionOrNull()
            }
            if (local != null) {
                // Online sources failed or found nothing: fall back to the built-in table.
                return@withContext Result.success(
                    LocalFoods.toNutrition(local.first, q).copy(similar = LocalFoods.suggest(q, 5, exclude = local.first.name))
                )
            }
            Result.failure(firstError ?: IllegalStateException("No nutrition data found for \"$q\"."))
        }

    // ------------------------------------------------------------ Barcode for anything (not only food)

    private fun otherFactsLookup(host: String, code: String): ThingInfo? {
        val body = try { httpGet("https://$host/api/v2/product/${enc(code)}.json") } catch (_: Exception) { null } ?: return null
        val root = JSONObject(body)
        if (root.optInt("status") != 1) return null
        val p = root.optJSONObject("product") ?: return null
        val name = p.optString("product_name").ifBlank { return null }
        val brand = p.optString("brands")
        val qty = p.optString("quantity")
        val cats = p.optString("categories")
        return ThingInfo(
            name = name,
            category = "Product" + when {
                host.contains("beauty") -> " (beauty / personal care)"
                host.contains("petfood") -> " (pet food)"
                else -> " (general product)"
            },
            description = listOf(brand, qty).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Barcode $code" },
            facts = listOfNotNull(
                cats.takeIf { it.isNotBlank() }?.let { "Categories: ${it.take(120)}" },
                p.optString("ingredients_text").takeIf { it.isNotBlank() }?.let { "Ingredients: ${it.take(300)}" },
                p.optString("origins").takeIf { it.isNotBlank() }?.let { "Origin: $it" },
                p.optString("packaging").takeIf { it.isNotBlank() }?.let { "Packaging: $it" }
            ),
            source = "Open ${host.substringBefore('.').removePrefix("world-").replaceFirstChar { it.titlecase() }} Facts · barcode $code",
            imageUrl = bestOffImage(p),
            imageOfficial = isProducerData(p),
            barcode = code
        )
    }

    /** A barcode the food database knows but without nutrition numbers (shampoo, cleaner...): show product info only. */
    private fun thingFromFood(n: Nutrition, code: String) = ThingInfo(
        name = n.name,
        category = "Product (not a food with nutrition data)",
        description = n.brand.takeIf { it != "Unknown brand" } ?: "Barcode $code",
        facts = listOfNotNull(
            n.ingredients?.let { "Ingredients: ${it.take(300)}" },
            n.allergens?.let { "Allergens: $it" }
        ),
        source = n.source,
        imageUrl = n.imageUrl,
        barcode = code,
        imageOfficial = n.imageOfficial
    )

    private fun upcItemDb(code: String): ThingInfo? {
        val body = try { httpGet("https://api.upcitemdb.com/prod/trial/lookup?upc=${enc(code)}") } catch (_: Exception) { null } ?: return null
        val items = JSONObject(body).optJSONArray("items") ?: return null
        if (items.length() == 0) return null
        val it0 = items.getJSONObject(0)
        val title = it0.optString("title").ifBlank { return null }
        val imgs = it0.optJSONArray("images")
        return ThingInfo(
            name = title,
            category = it0.optString("category").ifBlank { "Product" },
            description = listOf(it0.optString("brand"), it0.optString("model"), it0.optString("size")).filter { x -> x.isNotBlank() }
                .joinToString(" · ").ifBlank { "Barcode $code" },
            facts = listOfNotNull(
                it0.optString("description").takeIf { d -> d.isNotBlank() }?.take(300),
                it0.optString("lowest_recorded_price").takeIf { d -> d.isNotBlank() && d != "0" }?.let { d -> "Lowest recorded price: $d" }
            ),
            source = "UPCitemdb · barcode $code",
            imageUrl = if (imgs != null && imgs.length() > 0) imgs.optString(0).ifBlank { null } else null,
            barcode = code
        )
    }

    /** Food database first; if the code is not food, try beauty, general-product and UPC databases. */
    private val barcodeCache = java.util.concurrent.ConcurrentHashMap<String, ScanState>()
    private val searchCache = java.util.concurrent.ConcurrentHashMap<String, Nutrition>()

    suspend fun lookupAnyBarcode(code: String): ScanState = withContext(Dispatchers.IO) {
        val clean = code.trim()
        barcodeCache[clean]?.let { return@withContext it }
        val result: ScanState = coroutineScope {
            // All databases are asked at the same time; the food database answer is used first if it has one.
            val foodD = async { lookupBarcode(clean) }
            val hosts = listOf("world.openbeautyfacts.org", "world.openproductsfacts.org", "world.openpetfoodfacts.org")
            val others = hosts.map { h -> async { runCatching { otherFactsLookup(h, clean) }.getOrNull() } } +
                    async { runCatching { upcItemDb(clean) }.getOrNull() }
            val food = foodD.await()
            val n = food.getOrNull()
            // Only treat it as food when the database really has nutrition numbers for it. No made-up defaults.
            val hasNutrition = n != null && n.calories != null
            if (n != null && hasNutrition) {
                // No photo in the food database: give the UPC database a few seconds to supply one.
                val withPhoto = if (n.imageUrl == null) {
                    val upc = kotlinx.coroutines.withTimeoutOrNull(4000) { others.last().await() }
                    if (upc?.imageUrl != null) n.copy(imageUrl = upc.imageUrl) else n
                } else n
                others.forEach { it.cancel() }
                return@coroutineScope ScanState.Success(withPhoto)
            }
            val foodErr = food.exceptionOrNull()?.message ?: ""
            val thing = (food.exceptionOrNull() as? NonFoodProduct)?.thing ?: others.awaitAll().firstOrNull { it != null } ?: n?.let { thingFromFood(it, clean) }
            when {
                thing != null -> ScanState.Thing(thing)
                foodErr.contains("unreachable", true) -> ScanState.Failure(foodErr)
                else -> ScanState.Failure("Barcode $clean was not found in the food, beauty, product or UPC databases. Try photographing the item with the Photo tab instead.")
            }
        }
        if (result is ScanState.Success || result is ScanState.Thing) barcodeCache[clean] = result
        result
    }

    // ------------------------------------------------------------ Scoring helpers

    fun estimateScore(cal: Double?, sat: Double?, sugar: Double?, sodiumMg: Double?, fiber: Double?, protein: Double?): Int {
        var s = 70
        if ((cal ?: 0.0) > 350) s -= 12
        if ((sat ?: 0.0) > 5) s -= 15
        if ((sugar ?: 0.0) > 15) s -= 15 else if ((sugar ?: 0.0) > 8) s -= 6
        if ((sodiumMg ?: 0.0) > 600) s -= 15 else if ((sodiumMg ?: 0.0) > 300) s -= 6
        if ((fiber ?: 0.0) >= 3) s += 12
        if ((protein ?: 0.0) >= 10) s += 8
        if ((cal ?: 999.0) < 80) s += 8
        return s.coerceIn(5, 98)
    }

    fun gradeOf(score: Int) = when {
        score >= 70 -> "Excellent"
        score >= 45 -> "Good"
        else -> "Poor"
    }

    fun buildVerdict(score: Int, cal: Double?, sat: Double?, sugar: Double?, sodiumMg: Double?, fiber: Double?, protein: Double?): String {
        val head = when {
            score >= 70 -> "Good choice for regular eating."
            score >= 45 -> "Okay in moderation."
            else -> "Best limited or eaten occasionally."
        }
        val notes = buildList {
            if ((sugar ?: 0.0) > 15) add("high in sugar")
            if ((sat ?: 0.0) > 5) add("high in saturated fat")
            if ((sodiumMg ?: 0.0) > 600) add("high in sodium")
            if ((cal ?: 0.0) > 350) add("energy-dense")
            if ((fiber ?: 0.0) >= 3) add("a good source of fibre")
            if ((protein ?: 0.0) >= 10) add("high in protein")
        }
        return if (notes.isEmpty()) head else "$head It is ${notes.joinToString(", ")}."
    }
}

// ---------------------------------------------------------------- Photo recognition

private val GENERIC_LABELS = setOf(
    "food", "dish", "cuisine", "ingredient", "tableware", "recipe", "produce", "natural foods", "staple food",
    "fast food", "comfort food", "junk food", "baked goods", "plate", "drinkware", "cup", "bowl", "fork", "table",
    "meal", "snack", "dishware", "serveware", "cutlery", "kitchen utensil", "hand", "finger", "person", "photograph",
    "still life photography", "plant", "flower", "leaf", "tree", "sky", "wood", "kitchen", "room", "furniture",
    "flowerpot", "houseplant", "petal", "event", "fun", "textile", "glass", "bottle", "container",
    "packaging and labeling", "toy", "vegetable", "fruit"
)

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}

/** Turns several vague labels (Fast food + Bun + Cheese) into one dish name when it is clear enough. */
private fun inferDish(all: List<String>): String? {
    val l = all.map { it.lowercase() }
    fun has(vararg words: String) = words.any { w -> l.any { it.contains(w) } }
    return when {
        has("hamburger", "cheeseburger", "burger") -> "hamburger"
        has("hot dog") -> "hot dog"
        has("pizza") -> "pizza"
        has("sushi") -> "sushi"
        has("sashimi") -> "sashimi"
        has("french fries") -> "french fries"
        has("sandwich") -> "sandwich"
        has("spaghetti", "pasta") -> "pasta"
        has("noodle") -> "noodles"
        has("salad") -> "salad"
        has("soup") -> "soup"
        has("taco") -> "taco"
        has("doughnut", "donut") -> "doughnut"
        has("ice cream") -> "ice cream"
        has("cake") -> "cake"
        else -> null
    }
}

/** ML Kit labels that mean "a product package / object", not a plate of food. */
private val PACKAGING = setOf(
    "packaged goods", "packaging and labeling", "product", "bottle", "box", "carton", "brand", "logo", "label",
    "cosmetics", "gadget", "electronics", "tin", "advertising", "poster", "book", "paper product", "plastic bottle"
)

private val FOODISH = setOf(
    "food", "dish", "cuisine", "ingredient", "produce", "fruit", "vegetable", "meal", "snack", "baked goods",
    "recipe", "fast food", "staple food", "natural foods", "drink", "beverage", "cocktail", "juice", "dessert",
    "breakfast", "lunch", "dinner", "comfort food", "junk food", "seafood", "meat", "bread", "cake", "pizza"
)

private fun thingFromLabels(all: List<String>, confs: Map<String, Float>): ScanState.Thing {
    val shown = all.filter { it.lowercase() !in setOf("photograph", "fun", "event") }.ifEmpty { all }
    val top = shown.first()
    return ScanState.Thing(
        ThingInfo(
            name = top,
            category = "Object (on-device guess)",
            description = "The on-device recognizer thinks this looks like: ${shown.take(5).joinToString(", ")}. " +
                    "Add your Gemini key in Account to get a detailed description and facts.",
            facts = shown.take(5).map { "$it (${((confs[it] ?: 0f) * 100).toInt()}% sure)" },
            source = "On-device image labeling (works offline, approximate)"
        )
    )
}

private suspend fun identifyWithMlKit(context: Context, uri: Uri): ScanState {
    val labels = try {
        val image = InputImage.fromFilePath(context, uri)
        mlKitLabeler.process(image).await().sortedByDescending { it.confidence }
    } catch (e: Exception) {
        return ScanState.Failure("Could not read the image: ${e.message}")
    }
    val all = labels.map { it.text }.distinct()
    if (all.isEmpty()) return ScanState.Failure("The on-device recognizer couldn't tell what this is. Try a closer, brighter photo.")
    val specific = all.filter { it.lowercase() !in GENERIC_LABELS }
    val vague = all.filter { it.lowercase() in setOf("vegetable", "fruit") }
    val candidates = (listOfNotNull(inferDish(all)) + specific + vague).distinct().take(5)
    val packaging = all.any { it.lowercase() in PACKAGING }
    val best = LocalFoods.findBest(candidates)
    // A product cover or package is not a meal: only call it food when the photo clearly shows food.
    val foodish = if (packaging) (best != null && best.second >= 90) else (all.any { it.lowercase() in FOODISH } || best != null)
    if (!foodish || candidates.isEmpty()) {
        return thingFromLabels(all, labels.associate { it.text to it.confidence })
    }

    // Look up the best few candidates at the same time instead of one after another.
    val results = coroutineScope {
        candidates.take(3).map { c -> async { c to NutritionRepository.searchFood(c, SearchSource.FAST) } }.awaitAll()
    }
    for ((c, r) in results) {
        val n = r.getOrNull() ?: continue
        return ScanState.Success(
            n.copy(
                name = c.replaceFirstChar { it.titlecase() },
                brand = "On-device guess (rough)",
                source = "Photo guess: \"$c\" · matched in ${n.source}",
                estimated = true,
                servingNote = "Portion is a default guess - set the grams yourself."
            ),
            candidates
        )
    }
    val firstError = results.firstNotNullOfOrNull { it.second.exceptionOrNull()?.message }
    return ScanState.Failure(firstError ?: "Could not fetch nutrition data.", candidates)
}

/**
 * INSTANT on-device result: ML Kit labels the photo (no internet) and the label is matched in the
 * built-in food table. Returns null when nothing in the table fits (then the online path is used).
 */
suspend fun identifyLocal(context: Context, uri: Uri, strict: Boolean = false): ScanState.Success? {
    val labels = try {
        val image = InputImage.fromFilePath(context, uri)
        mlKitLabeler.process(image).await().sortedByDescending { it.confidence }
    } catch (e: Exception) {
        return null
    }
    val all = labels.map { it.text }.distinct()
    val specific = all.filter { it.lowercase() !in GENERIC_LABELS }
    val vague = all.filter { it.lowercase() in setOf("vegetable", "fruit") }
    val candidates = (listOfNotNull(inferDish(all)) + specific + vague).distinct().take(6)
    if (candidates.isEmpty()) return null
    val hit = LocalFoods.findBest(candidates) ?: return null
    if (hit.second < 70) return null
    if (all.any { it.lowercase() in PACKAGING } && hit.second < 90) return null
    // When AI is available be picky: a weak on-device guess (e.g. a mixed plate called "Toast") is worse than waiting a moment.
    if (strict) {
        val conf = labels.firstOrNull { it.text.equals(hit.third, true) }?.confidence ?: labels.firstOrNull()?.confidence ?: 0f
        if (conf < 0.6f) return null
    }
    val n = LocalFoods.toNutrition(hit.first, hit.third).copy(
        brand = "Quick on-device result",
        source = "On-device photo recognition: \"${hit.third}\" matched in the built-in food table (approximate)"
    )
    return ScanState.Success(n, candidates.filter { !it.equals(hit.third, true) }.take(4),
        notice = "INFO:Quick on-device result. Checking with AI for a more accurate answer…")
}

private val mlKitLabeler by lazy {
    ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.25f).build())
}

suspend fun identifyFood(context: Context, uri: Uri): ScanState {
    if (NutritionRepository.aiAvailable) {
        // One AI call with a hard deadline, so the screen can never hang.
        val r = kotlinx.coroutines.withTimeoutOrNull(32_000) { NutritionRepository.analyzePhoto(context, uri) }
        val ok = r?.getOrNull()
        if (ok?.thing != null) return ScanState.Thing(ok.thing)
        if (ok?.nutrition != null) return ScanState.Success(ok.nutrition, ok.alternatives)
        val err = r?.exceptionOrNull()
        if (err is NotFoodException) return ScanState.Failure(err.message ?: "Not food.")
        val local = identifyWithMlKit(context, uri)
        val why = if (r == null) "the AI took too long to answer" else (err?.message ?: "unknown error")
        return when (local) {
            is ScanState.Success -> local.copy(notice = "AI could not be reached ($why). Showing a rough on-device guess instead - tap Retry for the accurate answer.")
            is ScanState.Thing -> local
            else -> ScanState.Failure("AI could not be reached: $why", (local as? ScanState.Failure)?.candidates ?: emptyList())
        }
    }
    val local = identifyWithMlKit(context, uri)
    val off = "INFO:Rough on-device guess. For accurate AI results (and exact portions) add your Gemini key in Account (top-right on Home)."
    return when (local) {
        is ScanState.Failure -> ScanState.Failure(local.message + " " + off, local.candidates)
        is ScanState.Success -> local.copy(notice = off)
        else -> local
    }
}

// =====================================================================
// LocalFoods.kt
// =====================================================================

/**
 * Built-in food table that works with NO internet. Values are typical averages per 100 g (rounded,
 * based on public food-composition data such as USDA), so they are approximate. It is used for
 * instant photo results, instant searches for common foods, and as an offline fallback.
 */
object LocalFoods {
    class Entry(
        val name: String,
        val aliases: List<String>,
        val cal: Double, val protein: Double, val carbs: Double, val fat: Double, val sat: Double,
        val fiber: Double, val sugar: Double, val sodium: Double, val potassium: Double,
        val serving: Double,
        val veg: Boolean?
    )

    // name;aliases(comma separated);kcal;protein;carbs;fat;sat fat;fibre;sugar;sodium mg;potassium mg;serving g;veg (1 yes, 0 no, 2 unknown)
    private const val TABLE = """
apple;apples;52;0.3;14;0.2;0;2.4;10;1;107;180;1
banana;bananas,plantain;89;1.1;23;0.3;0.1;2.6;12;1;358;118;1
orange;oranges,tangerine,mandarin,clementine;47;0.9;12;0.1;0;2.4;9;0;181;130;1
strawberry;strawberries;32;0.7;7.7;0.3;0;2;4.9;1;153;150;1
blueberry;blueberries;57;0.7;14;0.3;0;2.4;10;1;77;100;1
grapes;grape;69;0.7;18;0.2;0.1;0.9;16;2;191;150;1
watermelon;melon;30;0.6;7.6;0.2;0;0.4;6.2;1;112;280;1
mango;mangoes;60;0.8;15;0.4;0.1;1.6;14;1;168;165;1
pineapple;;50;0.5;13;0.1;0;1.4;10;1;109;165;1
pear;pears;57;0.4;15;0.1;0;3.1;10;1;116;180;1
peach;peaches,nectarine;39;0.9;10;0.3;0;1.5;8.4;0;190;150;1
cherry;cherries;63;1;16;0.2;0;2.1;13;0;222;120;1
lemon;lemons,lime,limes;29;1.1;9.3;0.3;0;2.8;2.5;2;138;60;1
avocado;avocados,guacamole;160;2;8.5;14.7;2.1;6.7;0.7;7;485;150;1
kiwi;kiwifruit;61;1.1;15;0.5;0;3;9;3;312;75;1
pomegranate;;83;1.7;19;1.2;0.1;4;14;3;236;100;1
coconut;;354;3.3;15;33;30;9;6;20;356;45;1
dates;date;282;2.5;75;0.4;0;8;63;2;696;40;1
raisins;;299;3.1;79;0.5;0.1;3.7;59;11;749;40;1
tomato;tomatoes;18;0.9;3.9;0.2;0;1.2;2.6;5;237;120;1
potato;potatoes,boiled potato,baked potato,mashed potato;77;2;17;0.1;0;2.2;0.8;6;421;170;1
sweet potato;;86;1.6;20;0.1;0;3;4.2;55;337;130;1
carrot;carrots;41;0.9;10;0.2;0;2.8;4.7;69;320;80;1
broccoli;;34;2.8;7;0.4;0.1;2.6;1.7;33;316;90;1
spinach;;23;2.9;3.6;0.4;0.1;2.2;0.4;79;558;60;1
lettuce;;15;1.4;2.9;0.2;0;1.3;0.8;28;194;50;1
cucumber;cucumbers;15;0.7;3.6;0.1;0;0.5;1.7;2;147;100;1
onion;onions;40;1.1;9.3;0.1;0;1.7;4.2;4;146;80;1
bell pepper;pepper,capsicum,peppers;31;1;6;0.3;0.1;2.1;4.2;4;211;120;1
mushroom;mushrooms;22;3.1;3.3;0.3;0;1;2;5;318;70;1
corn;sweetcorn,maize;96;3.4;21;1.5;0.2;2.4;4.5;15;270;100;1
peas;green peas;81;5.4;14;0.4;0.1;5.7;5.7;5;244;80;1
cauliflower;;25;1.9;5;0.3;0.1;2;1.9;30;299;100;1
cabbage;;25;1.3;5.8;0.1;0;2.5;3.2;18;170;90;1
eggplant;aubergine,brinjal;25;1;6;0.2;0;3;3.5;2;229;100;1
zucchini;courgette;17;1.2;3.1;0.3;0.1;1;2.5;8;261;120;1
pumpkin;squash;26;1;6.5;0.1;0.1;0.5;2.8;1;340;120;1
garlic;;149;6.4;33;0.5;0.1;2.1;1;17;401;5;1
french fries;fries,chips,potato fries,fried potato;312;3.4;41;15;2.3;3.8;0.3;210;579;120;1
potato chips;crisps;536;7;53;35;3.5;4.4;0.3;525;1275;30;1
egg;eggs,boiled egg,fried egg,scrambled eggs;143;12.6;0.7;9.5;3.1;0;0.4;142;138;50;1
omelette;omelet;154;10.6;0.6;12;3.5;0;0.5;155;132;120;1
chicken breast;chicken,grilled chicken,roast chicken;165;31;0;3.6;1;0;0;74;256;120;0
fried chicken;chicken wings,chicken nuggets,chicken fry,chicken drumstick;260;18;10;16;4;0.6;0.3;550;230;150;0
chicken curry;;150;12;5;9;2.5;1;2;400;250;250;0
butter chicken;chicken tikka masala,tikka masala;150;11;6;9;3;1;3;450;250;250;0
beef steak;steak,beef;250;26;0;15;6;0;0;60;318;150;0
ground beef;minced beef,mince;254;17;0;20;8;0;0;66;270;100;0
pork;pork chop,ham;242;27;0;14;5;0;0;62;423;120;0
bacon;;541;37;1.4;42;14;0;0;1717;565;20;0
sausage;sausages;301;12;2;27;9;0;1;800;200;70;0
meatballs;meatball;197;12;8;13;5;1;1.5;450;250;100;0
salmon;grilled salmon;208;20;0;13;3;0;0;59;363;140;0
tuna;;132;28;0;1.3;0.4;0;0;47;323;100;0
shrimp;prawn,prawns;99;24;0.2;0.3;0.1;0;0;111;259;100;0
fish;fish fillet,fried fish,fish and chips;190;18;8;9;2;0.3;0.3;350;300;150;0
tofu;;76;8;1.9;4.8;0.7;0.3;0.6;7;121;120;1
lentils;dal,daal,lentil soup,lentil;116;9;20;0.4;0.1;7.9;1.8;2;369;200;1
chickpeas;chickpea,garbanzo;164;8.9;27;2.6;0.3;7.6;4.8;7;291;100;1
hummus;;166;8;14;10;1.4;6;0.3;379;228;50;1
falafel;;333;13;32;18;2.4;5;0;294;585;100;1
hamburger;burger,cheeseburger,beef burger,hamburgers;250;13;24;11;4.5;1.3;5;480;220;200;0
chicken burger;;240;14;26;9;2;1.5;5;500;200;190;0
veggie burger;vegetable burger,veg burger;190;9;22;7;1.2;4;4;400;250;170;1
hot dog;hotdog;290;10;18;19;7;1;4;800;180;100;0
pizza;margherita,cheese pizza,pepperoni pizza,pizza slice;266;11;33;10;4.5;2.3;3.6;598;172;120;2
sandwich;sub,sandwiches,club sandwich,sub sandwich;250;11;30;9;2.5;2;4;500;180;200;2
toast;bread,slice of bread,loaf,bread roll,bun;265;9;49;3.2;0.7;2.7;5;491;115;40;1
bagel;;250;10;49;1.5;0.3;2.1;6;439;139;100;1
croissant;;406;8;46;21;12;2.6;11;400;118;60;1
pasta;spaghetti,macaroni,penne,fettuccine;158;5.8;31;0.9;0.2;1.8;0.6;1;44;200;1
spaghetti bolognese;bolognese;150;8;17;5;1.8;1.5;3;350;250;300;0
lasagna;lasagne;135;8;12;6;3;1;3;400;200;300;2
mac and cheese;macaroni and cheese;164;7;20;6;3;1;3;500;150;250;2
noodles;ramen,chow mein,instant noodles,noodle;138;4.5;25;2;0.5;1.2;1;480;70;250;2
rice;white rice,steamed rice,cooked rice;130;2.7;28;0.3;0.1;0.4;0;1;35;200;1
brown rice;;112;2.3;24;0.8;0.2;1.8;0.4;5;79;200;1
fried rice;;163;4;28;4;0.8;1;1;420;80;250;2
biryani;chicken biryani,pulao,pilaf;170;7;24;5;1.5;1;1;350;130;300;2
paneer;paneer tikka;265;18;1.2;20;13;0;1.2;22;100;100;1
vegetable curry;curry;100;3;12;5;1;3;4;350;300;250;1
samosa;samosas;262;4;24;17;4;2;1.5;350;250;80;1
naan;chapati,roti,flatbread,paratha;290;9;50;5;1.2;2;3;450;130;90;1
dosa;dosai;168;4;29;4;1;1.5;1;250;80;100;1
idli;;130;4;28;0.5;0.1;1;0.5;300;60;100;1
sushi;maki,sushi roll;145;5;28;1.5;0.3;0.8;4;350;100;180;2
sashimi;;127;20;0;5;1;0;0;40;300;100;0
taco;tacos;226;9;20;12;4.5;3;1.5;400;250;100;0
burrito;burritos,wrap,wraps;206;8;27;7;2.5;3;2;480;240;250;2
nachos;;346;8;36;19;6;4;2;600;250;100;1
quesadilla;;300;13;26;16;7;1.5;1.5;650;180;150;2
kebab;shawarma,doner,gyro,kebabs;215;15;8;13;5;1;2;600;250;200;0
spring roll;spring rolls,egg roll;220;6;28;9;2;2;3;450;150;100;2
dumplings;momos,dumpling,gyoza,momo;180;7;25;5;1.5;1.5;1.5;400;140;150;2
pancake;pancakes,waffle,waffles;227;6;28;10;2;1.2;5;480;130;100;1
cereal;corn flakes,muesli,granola;378;8;80;3;0.8;7;22;400;300;40;1
oatmeal;porridge,oats;71;2.5;12;1.5;0.3;1.7;0.3;49;100;250;1
yogurt;yoghurt,curd;61;3.5;4.7;3.3;2.1;0;4.7;46;155;150;1
milk;;61;3.2;4.8;3.3;1.9;0;5;43;132;240;1
cheese;cheddar,mozzarella;350;24;1.3;28;17;0;0.5;650;100;30;2
butter;;717;0.9;0.1;81;51;0;0.1;11;24;10;1
ice cream;gelato;207;3.5;24;11;7;0.7;21;80;199;100;1
chocolate;dark chocolate,chocolate bar;546;5;60;31;19;7;48;24;559;40;1
cake;chocolate cake,birthday cake,cupcake,cheesecake,sponge cake;371;5;53;16;6;1.5;38;350;110;100;1
cookie;cookies,biscuit,biscuits;488;5;64;24;11;2;34;400;130;30;1
doughnut;donut,donuts,doughnuts;452;5;51;25;11;1.7;22;326;90;60;1
brownie;;466;6;54;26;8;2;38;300;190;60;1
pie;apple pie;237;2;34;11;4.5;1.6;15;266;80;125;1
muffin;;377;5;50;18;3;1.5;30;400;110;110;1
gulab jamun;;350;5;50;15;8;1;40;100;100;60;1
popcorn;;387;13;78;4.5;0.6;15;0.9;8;329;30;1
peanut butter;;588;25;20;50;10;6;9;459;649;32;1
almonds;nuts,almond,walnuts,cashews,peanuts;579;21;22;50;3.8;12.5;4.4;1;733;30;1
honey;;304;0.3;82;0;0;0.2;82;4;52;21;1
sugar;;387;0;100;0;0;0;100;1;2;4;1
coffee;black coffee,espresso;2;0.3;0;0;0;0;0;5;49;240;1
latte;cappuccino,coffee with milk;45;2.5;4.5;1.8;1.1;0;4.5;35;130;300;1
tea;green tea;1;0;0.3;0;0;0;0;3;37;240;1
orange juice;fruit juice,juice,apple juice;45;0.7;10;0.2;0;0.2;8.4;1;200;250;1
smoothie;fruit smoothie,milkshake,shake,strawberry smoothie;75;2;15;1;0.5;1;12;40;180;300;1
cola;coke,soda,soft drink,fizzy drink,pepsi;42;0;10.6;0;0;0;10.6;4;2;330;1
beer;;43;0.5;3.6;0;0;0;0;4;27;330;1
wine;red wine,white wine,cocktail;85;0.1;2.6;0;0;0;0.6;4;127;150;1
water;;0;0;0;0;0;0;0;4;0;250;1
salad;green salad,caesar salad,greek salad,fruit salad;60;2.5;6;3;0.6;2;3;250;250;200;2
soup;tomato soup,vegetable soup,chicken soup;45;2;6;1.5;0.5;1;2;400;180;300;2
"""

    private val entries: List<Entry> by lazy {
        TABLE.lines().mapNotNull { line ->
            val p = line.trim().split(";")
            if (p.size < 13) return@mapNotNull null
            try {
                Entry(
                    name = p[0].trim(),
                    aliases = p[1].split(",").map { norm(it) }.filter { it.isNotEmpty() },
                    cal = p[2].toDouble(), protein = p[3].toDouble(), carbs = p[4].toDouble(),
                    fat = p[5].toDouble(), sat = p[6].toDouble(), fiber = p[7].toDouble(),
                    sugar = p[8].toDouble(), sodium = p[9].toDouble(), potassium = p[10].toDouble(),
                    serving = p[11].toDouble(),
                    veg = when (p[12].trim()) { "1" -> true; "0" -> false; else -> null }
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun norm(s: String) =
        s.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Best match for a food name with a 0..100 score (100 = exact). Null when nothing fits. */
    fun find(query: String): Pair<Entry, Int>? {
        val q = norm(query)
        if (q.length < 3) return null
        var best: Entry? = null
        var bestScore = 0
        for (e in entries) {
            for (k in listOf(norm(e.name)) + e.aliases) {
                val sc = when {
                    k == q -> 100
                    q == k + "s" || q + "s" == k -> 95
                    " $q ".contains(" $k ") -> 70 + min(k.length, 20) / 2
                    q.length >= 4 && " $k ".contains(" $q ") -> 60
                    else -> 0
                }
                if (sc > bestScore) {
                    bestScore = sc
                    best = e
                }
            }
        }
        if (best != null && bestScore >= 60) return best to bestScore
        // Typo tolerance: "bananna", "chiken", "pizzza"
        if (q.length >= 4) {
            var fb: Entry? = null
            var fd = 99
            for (e in entries) for (k in listOf(norm(e.name)) + e.aliases) {
                if (kotlin.math.abs(k.length - q.length) > 2 || k.length < 4) continue
                val d = distance(q, k)
                val limit = if (q.length >= 7) 2 else 1
                if (d <= limit && d < fd) { fd = d; fb = e }
            }
            if (fb != null) return fb to 86
        }
        return null
    }

    private fun distance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return dp[b.length]
    }

    /** Names that start with / contain what the user is typing (for the suggestion chips). */
    fun suggest(query: String, limit: Int = 6, exclude: String? = null): List<String> {
        val q = norm(query)
        if (q.length < 2) return emptyList()
        val starts = ArrayList<String>()
        val contains = ArrayList<String>()
        for (e in entries) {
            if (exclude != null && e.name.equals(exclude, true)) continue
            val keys = listOf(norm(e.name)) + e.aliases
            when {
                keys.any { it.startsWith(q) } -> starts.add(e.name)
                keys.any { it.contains(q) } -> contains.add(e.name)
            }
        }
        return (starts + contains).distinct().take(limit).map { it.replaceFirstChar { c -> c.titlecase() } }
    }

    /** Picks the best entry for a list of candidate names (earlier candidates are slightly preferred). */
    fun findBest(candidates: List<String>): Triple<Entry, Int, String>? {
        var best: Triple<Entry, Int, String>? = null
        var bestScore = 0
        candidates.forEachIndexed { i, c ->
            val r = find(c) ?: return@forEachIndexed
            val adj = r.second - i * 2
            if (adj > bestScore) {
                bestScore = adj
                best = Triple(r.first, r.second, c)
            }
        }
        return best
    }

    fun toNutrition(e: Entry, query: String? = null): Nutrition {
        val score = NutritionRepository.estimateScore(e.cal, e.sat, e.sugar, e.sodium, e.fiber, e.protein)
        return Nutrition(
            name = e.name.replaceFirstChar { it.titlecase() },
            brand = "Built-in food table (works offline)",
            isVeg = e.veg,
            calories = e.cal, protein = e.protein, carbs = e.carbs, fat = e.fat,
            saturatedFat = e.sat, fiber = e.fiber, sugar = e.sugar,
            sodiumMg = e.sodium, potassiumMg = e.potassium,
            servingGrams = e.serving,
            score = score,
            grade = NutritionRepository.gradeOf(score),
            verdict = NutritionRepository.buildVerdict(score, e.cal, e.sat, e.sugar, e.sodium, e.fiber, e.protein),
            source = "FreshPlate built-in food table (typical values, approximate, works offline)",
            estimated = false,
            query = query ?: e.name
        )
    }
}

// =====================================================================
// HealthTags.kt
// =====================================================================

/** One short, factual note shown under the food name. [level]: 1 = positive, 0 = be careful, -1 = limit. */
data class HealthTag(val text: String, val level: Int)

/**
 * Notes worked out from the real numbers of the chosen portion. General information only, not medical advice.
 */
object HealthTags {

    private fun named(t: String, vararg words: String) =
        words.any { w -> Regex("\\b" + Regex.escape(w) + "(s|es)?\\b").containsMatchIn(t) }

    private fun pct(part: Double, whole: Double) = (part / whole * 100.0).roundToInt()

    fun of(n: Nutrition, grams: Double): List<HealthTag> {
        val f = grams / 100.0
        val kcal = (n.calories ?: 0.0) * f
        val sodium = (n.sodiumMg ?: 0.0) * f
        val sat = (n.saturatedFat ?: 0.0) * f
        val sugar = (n.sugar ?: 0.0) * f
        val fibre100 = n.fiber ?: 0.0
        val proteinKcalShare = if ((n.calories ?: 0.0) > 0.0) (n.protein ?: 0.0) * 4.0 / (n.calories ?: 1.0) else 0.0

        // The name decides food-type notes (ingredient lists can mention a topping and mislead).
        val name = (n.name + " " + (n.query ?: "")).lowercase()
        val ingredients = (n.ingredients ?: "").lowercase()
        val all = "$name $ingredients"

        val dish = n.name.lowercase()
        val bad = mutableListOf<HealthTag>()
        val good = mutableListOf<HealthTag>()

        if (sodium >= 600.0)
            bad += HealthTag("This portion of $dish has ${sodium.roundToInt()} mg of sodium, ${pct(sodium, 2000.0)}% of a whole day's limit (2,000 mg). Regularly eating too much sodium raises blood pressure.", if (sodium >= 1000.0) -1 else 0)
        if (sat >= 6.0)
            bad += HealthTag("${"%.0f".format(sat)} g of saturated fat here is ${pct(sat, 22.0)}% of the roughly 22 g a day to stay under. Saturated fat raises LDL (bad) cholesterol.", if (sat >= 11.0) -1 else 0)
        if (sugar >= 15.0)
            bad += HealthTag("${"%.0f".format(sugar)} g of sugar is ${pct(sugar, 50.0)}% of the 50 g a day that most adults should stay under. Too much sugar adds to weight gain and tooth decay.", if (sugar >= 30.0) -1 else 0)
        if (kcal >= 600.0)
            bad += HealthTag("At about ${kcal.roundToInt()} kcal, this $dish portion covers ${pct(kcal, 2000.0)}% of an average 2,000 kcal day.", 0)
        if (named(all, "sausage", "bacon", "ham", "salami", "pepperoni", "hot dog", "processed meat"))
            bad += HealthTag("Processed meat such as the one in this $dish is linked to a higher risk of bowel cancer. It is best eaten rarely.", -1)

        if (fibre100 >= 6.0)
            good += HealthTag("${"%.0f".format(fibre100 * f)} g of fibre in this portion. A fibre-rich diet is linked to a lower risk of heart disease and type 2 diabetes.", 1)
        if (proteinKcalShare >= 0.20 && (n.protein ?: 0.0) * f >= 10.0)
            good += HealthTag("About ${((n.protein ?: 0.0) * f).roundToInt()} g of protein, over a fifth of the energy. Protein helps maintain muscle.", 1)
        if (named(name, "fish", "salmon", "tuna", "sardine", "mackerel", "trout", "herring"))
            good += HealthTag("Fish is a source of omega-3 fats. Eating about two portions of fish a week, one of them oily, is commonly advised.", 1)
        if (named(name, "milk", "yogurt", "yoghurt", "curd", "paneer", "cheese", "tofu", "ragi"))
            good += HealthTag("A source of calcium, which is needed to maintain normal bones and teeth.", 1)
        if (named(name, "banana", "potato", "beetroot", "beet", "avocado", "coconut water"))
            good += HealthTag("A source of potassium, which helps maintain normal blood pressure.", 1)
        if (named(name, "orange", "lemon", "lime", "guava", "kiwi", "amla", "strawberry", "papaya"))
            good += HealthTag("A source of vitamin C, which supports the normal function of the immune system.", 1)
        if (named(name, "carrot", "sweet potato", "pumpkin", "mango", "spinach", "kale"))
            good += HealthTag("Contains beta-carotene (provitamin A). Vitamin A contributes to normal vision and skin.", 1)

        // Strongest warnings first, then positives, at most 4 notes.
        return (bad.sortedBy { it.level } + good).distinctBy { it.text }.take(4)
    }
}

// =====================================================================
// Identify.kt
// =====================================================================

/**
 * "Identify anything": names any object, plant, animal, product, place item, device, document... from a photo.
 *
 * How accuracy is protected (no AI is 100% right, so the app shows how sure it is):
 *  1. The photo is sent at 1024 px (more detail than the food scan).
 *  2. The AI must list the visible evidence and any text/logos it can read, and give a confidence number.
 *  3. If it is not very sure (below 85), a SECOND independent check looks at the same photo and tries to
 *     confirm or correct the first answer. If the two checks disagree the confidence is capped and both are shown.
 *  4. Under 60 the app says "not sure" and tells the user how to take a better photo.
 */
object Identify {

    data class Guess(val name: String, val confidence: Int)

    data class Result(
        val name: String,
        val category: String,
        val confidence: Int,
        val evidence: List<String>,
        val textSeen: List<String>,
        val details: String,
        val alternatives: List<Guess>,
        val tip: String?,
        val checked: String,        // "confirmed", "corrected" or "single"
        val provider: String
    )

    private const val SCHEMA =
        "Reply with ONLY a JSON object (no markdown) with keys: " +
            "name (string: the most specific name the photo really supports, e.g. a species, a model, a product name; " +
            "if only a general type is certain, give that type), " +
            "category (string: one or two words such as Plant, Animal, Device, Vehicle, Tool, Clothing, Food, Furniture, Document, Medicine, Landmark, Other), " +
            "confidence (integer 0 to 100: how sure you are that name is right; be honest, 90+ only when it is unmistakable), " +
            "evidence (array of up to 5 short strings: the visible features that support the name), " +
            "text_seen (array of any readable words, brand names, model numbers or labels in the photo, copied exactly), " +
            "details (two or three sentences of useful, accurate facts about this item, written only for this item), " +
            "alternatives (array of up to 3 objects {name, confidence} for other things it could be), " +
            "tip (string: if confidence is below 70, say what kind of photo would settle it, for example 'show the label' or 'photograph the leaf from above'; otherwise empty). " +
            "Rules: identify only what is really visible; never invent brands, models or species; " +
            "if several objects are visible, identify the main (largest or most central) one; " +
            "if you cannot tell, say so with a low confidence instead of guessing."

    private fun toBase64(bmp: Bitmap): String {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun imagePart(b64: String) =
        JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64))

    private fun strings(a: JSONArray?): List<String> =
        if (a == null) emptyList() else (0 until a.length()).map { a.optString(it).trim() }.filter { it.isNotEmpty() }

    private fun parse(j: JSONObject, checked: String): Result {
        val alts = j.optJSONArray("alternatives")
        val guesses = if (alts == null) emptyList() else (0 until alts.length()).mapNotNull {
            val o = alts.optJSONObject(it)
            if (o != null) Guess(o.optString("name").trim(), o.optInt("confidence", 0).coerceIn(0, 100))
            else alts.optString(it).trim().takeIf { s -> s.isNotEmpty() }?.let { s -> Guess(s, 0) }
        }.filter { it.name.isNotEmpty() }
        return Result(
            name = j.optString("name").ifBlank { "Unknown item" }.trim(),
            category = j.optString("category").ifBlank { "Other" }.trim(),
            confidence = j.optInt("confidence", 50).coerceIn(0, 100),
            evidence = strings(j.optJSONArray("evidence")),
            textSeen = strings(j.optJSONArray("text_seen")),
            details = j.optString("details").trim(),
            alternatives = guesses.take(3),
            tip = j.optString("tip").trim().ifBlank { null },
            checked = checked,
            provider = AiConfig.lastUsed.substringBefore(" (").ifBlank { "AI" }
        )
    }

    /** Answer that already came with the food scan (when the photo was not food), shown instantly. */
    @Volatile var preset: Result? = null

    fun fromItem(j: JSONObject): Result = parse(j, "single")

    private fun same(a: String, b: String): Boolean {
        val x = a.lowercase().trim()
        val y = b.lowercase().trim()
        return x == y || x.contains(y) || y.contains(x)
    }

    /** Blocking: one fast request. [hint] is a name the user wants checked (tapped alternative). */
    fun first(bmp: Bitmap, hint: String? = null): Result {
        val b64 = toBase64(bmp)
        val ask = if (hint == null)
            "You are an expert identifier with broad knowledge of objects, plants, animals, products, devices and more. " +
                "Look carefully at this photo and identify the main item. $SCHEMA"
        else
            "Look carefully at this photo. The user thinks the main item may be \"$hint\". Decide honestly whether that is right; " +
                "if not, identify what it really is. $SCHEMA"
        return parse(
            AiConfig.call(JSONArray().put(imagePart(b64)).put(JSONObject().put("text", ask)), deadlineMs = 14_000),
            "single"
        )
    }

    /** Blocking: second independent check that confirms or corrects [first]. Returns [first] if the check fails. */
    fun verify(bmp: Bitmap, first: Result): Result {
        return try {
            val verify = "A first look at this photo said the main item is \"${first.name}\" (${first.confidence}% sure). " +
                "Check that carefully against the photo: which visible features confirm it and which contradict it? " +
                "If a different answer fits better, correct it. Keep the same JSON format. $SCHEMA"
            val second = parse(
                AiConfig.call(JSONArray().put(imagePart(toBase64(bmp))).put(JSONObject().put("text", verify)), deadlineMs = 14_000),
                "confirmed"
            )
            if (same(first.name, second.name)) {
                val best = if (second.evidence.size >= first.evidence.size) second else first
                best.copy(confidence = maxOf(first.confidence, second.confidence), checked = "confirmed")
            } else {
                val alts = (listOf(Guess(first.name, first.confidence)) + second.alternatives)
                    .filter { !same(it.name, second.name) }.distinctBy { it.name.lowercase() }.take(3)
                second.copy(confidence = minOf(second.confidence, 70), alternatives = alts, checked = "corrected")
            }
        } catch (e: Exception) {
            first
        }
    }

    /** Above this confidence the answer is shown without a second check (faster). */
    const val SURE = 80

    /** Blocking: answers a follow-up question about the same photo. */
    fun ask(bmp: Bitmap, itemName: String, question: String): String {
        val prompt = "The photo shows \"$itemName\". Answer the user's question about it accurately and briefly (at most 90 words), " +
            "using only what is visible or well-established facts. If you are not sure, say so. " +
            "Question: \"${question.take(400)}\". Reply with ONLY JSON: {\"answer\": string}."
        val j = AiConfig.call(JSONArray().put(imagePart(toBase64(bmp))).put(JSONObject().put("text", prompt)), deadlineMs = 14_000)
        return j.optString("answer").ifBlank { "I could not answer that. Try rephrasing the question." }
    }
}

// ------------------------------------------------------------------ small toggle shown above the camera

@Composable
fun ModeToggle(identify: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    @Composable
    fun pill(label: String, on: Boolean, click: () -> Unit) {
        Box(
            Modifier.clip(RoundedCornerShape(50))
                .background(if (on) scheme.primary else scheme.surfaceVariant)
                .clickable { click() }
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = if (on) scheme.onPrimary else scheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        pill("Food", !identify) { onChange(false) }
        pill("Identify anything", identify) { onChange(true) }
    }
}

// ------------------------------------------------------------------ result screen

@Composable
fun IdentifyScreen(uri: Uri, onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<Identify.Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(true) }
    var verifying by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf("Looking at your photo…") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf(false) }

    // Shows the first answer at once; the second check (only when it is not sure) runs in the background and updates the card.
    fun finishWithCheck(b: Bitmap, r: Identify.Result) {
        result = r
        busy = false
        if (r.confidence >= Identify.SURE) return
        verifying = true
        scope.launch {
            val v = withContext(Dispatchers.IO) { Identify.verify(b, r) }
            result = v
            verifying = false
        }
    }

    fun run(hint: String?) {
        val b = bmp ?: return
        busy = true; error = null; answer = null; verifying = false
        step = if (hint == null) "Identifying…" else "Checking \"$hint\"…"
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) { Identify.first(b, hint) }
                finishWithCheck(b, r)
            } catch (e: Exception) {
                error = e.message ?: "The AI did not answer."
                busy = false
            }
        }
    }

    LaunchedEffect(uri) {
        val pre = Identify.preset
        Identify.preset = null
        val b = FastScan.loadBitmap(context, uri, 800)
        if (b == null) { error = "Could not read the photo."; busy = false; return@LaunchedEffect }
        bmp = b
        if (pre != null) finishWithCheck(b, pre) else run(null)
    }
    BackHandler { onBack() }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Identify", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        bmp?.let {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    bitmap = it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.heightIn(max = 360.dp).clip(RoundedCornerShape(20.dp))
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (busy) {
            Text(step, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        error?.let {
            Surface(color = scheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = scheme.onErrorContainer, modifier = Modifier.padding(14.dp))
            }
        }

        val r = result
        if (r != null && !busy) {
            val sure = r.confidence >= 80
            val maybe = r.confidence in 60..79
            val tone = if (sure) Color(0xFF1F7A4D) else if (maybe) Color(0xFFB7791F) else Color(0xFFB3261E)
            val label = if (sure) "Confident" else if (maybe) "Probably" else "Not sure"

            Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(r.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    Text(r.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$label · ${r.confidence}%", color = tone, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(10.dp))
                        LinearProgressIndicator(
                            progress = { r.confidence / 100f }, color = tone,
                            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50))
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (verifying) {
                        Spacer(Modifier.height(6.dp))
                        Text("Double-checking this answer…", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                    Text(
                        when (r.checked) {
                            "confirmed" -> "Checked twice: both looks agree."
                            "corrected" -> "The second check changed the answer, so please verify it."
                            else -> "Answered by ${r.provider}."
                        },
                        style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant
                    )
                }
            }

            if (r.confidence < 60 || r.tip != null) {
                Spacer(Modifier.height(10.dp))
                Surface(color = tone.copy(alpha = 0.12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        r.tip ?: "I am not sure. Try a closer, brighter photo of the main item.",
                        color = tone, modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (r.details.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text("About it", fontWeight = FontWeight.Bold)
                Text(r.details)
            }
            if (r.evidence.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("What I can see", fontWeight = FontWeight.Bold)
                r.evidence.forEach { Text("• $it") }
            }
            if (r.textSeen.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Text found in the photo", fontWeight = FontWeight.Bold)
                Text(r.textSeen.joinToString("  ·  "))
            }
            if (r.alternatives.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Could also be (tap to check)", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.alternatives.forEach { g ->
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(scheme.secondaryContainer)
                                .clickable { run(g.name) }.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(if (g.confidence > 0) "${g.name} · ${g.confidence}%" else g.name, color = scheme.onSecondaryContainer)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("Ask about it", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = question, onValueChange = { question = it }, singleLine = true,
                    placeholder = { Text("e.g. Is it safe to touch? What is it used for?") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = question.isNotBlank() && !asking,
                    onClick = {
                        val b = bmp ?: return@IconButton
                        val q = question
                        asking = true; answer = null
                        scope.launch {
                            answer = try {
                                withContext(Dispatchers.IO) { Identify.ask(b, r.name, q) }
                            } catch (e: Exception) {
                                "The AI did not answer: ${e.message ?: ""}"
                            }
                            asking = false
                        }
                    }
                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask") }
            }
            if (asking) { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
            answer?.let {
                Spacer(Modifier.height(8.dp))
                Surface(color = scheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(it, modifier = Modifier.padding(14.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "AI identification can be wrong. For medicine, mushrooms, plants or anything safety-related, confirm with an expert or the original label.",
                style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// =====================================================================
// FastScan.kt
// =====================================================================

/**
 * The fast photo path.
 *  1. The photo is shrunk ONCE to 640 px (a 12 MP camera photo is far too big and was the main cause of slowness).
 *  2. The AI request is sent immediately, at the same time as the on-device recognizer runs.
 *  3. The on-device answer (works offline) appears at once; the AI answer replaces it when ready (normally 2 to 6 s).
 */
object FastScan {

    // ---------------------------------------------------------------- photo -> small bitmap

    suspend fun loadBitmap(context: Context, uri: Uri, maxDim: Int = 800): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { dec, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val s = maxDim.toFloat() / max(w, h)
                    if (s < 1f) dec.setTargetSize((w * s).toInt().coerceAtLeast(1), (h * s).toInt().coerceAtLeast(1))
                    dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val r = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                r.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
                val bmp = r.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: return@withContext null
                val s = maxDim.toFloat() / max(bmp.width, bmp.height)
                if (s < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true) else bmp
            }
        } catch (e: Throwable) {
            null
        }
    }

    // ---------------------------------------------------------------- on-device (offline) recognition

    private val labeler by lazy {
        ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.25f).build())
    }

    private suspend fun <T> Task<T>.await2(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }

    private val generic = setOf(
        "food", "dish", "cuisine", "ingredient", "tableware", "recipe", "produce", "natural foods", "staple food",
        "fast food", "comfort food", "junk food", "baked goods", "plate", "drinkware", "cup", "bowl", "fork", "table",
        "meal", "snack", "dishware", "serveware", "cutlery", "kitchen utensil", "hand", "finger", "person", "photograph",
        "still life photography", "plant", "flower", "leaf", "tree", "sky", "wood", "kitchen", "room", "furniture",
        "flowerpot", "houseplant", "petal", "event", "fun", "textile", "glass", "bottle", "container",
        "packaging and labeling", "toy", "vegetable", "fruit"
    )

    private fun dishFrom(all: List<String>): String? {
        val l = all.map { it.lowercase() }
        fun has(vararg w: String) = w.any { x -> l.any { it.contains(x) } }
        val fast = has("fast food", "junk food")
        return when {
            has("hamburger", "cheeseburger", "burger") -> "hamburger"
            has("hot dog") -> "hot dog"
            has("pizza") -> "pizza"
            has("sushi") -> "sushi"
            has("french fries") -> "french fries"
            fast && has("bun", "bread", "sandwich", "meat", "cheese") -> "hamburger"
            has("sandwich") -> "sandwich"
            has("spaghetti", "pasta") -> "pasta"
            has("noodle") -> "noodles"
            has("salad") -> "salad"
            has("soup") -> "soup"
            has("taco") -> "taco"
            has("doughnut", "donut") -> "doughnut"
            has("ice cream") -> "ice cream"
            has("cake") -> "cake"
            else -> null
        }
    }

    /** Instant answer from the phone only (ML Kit labels + built-in food table). Works with no internet. */
    suspend fun local(bmp: Bitmap): ScanState.Success? {
        val labels = try {
            labeler.process(InputImage.fromBitmap(bmp, 0)).await2().sortedByDescending { it.confidence }
        } catch (e: Exception) {
            return null
        }
        val all = labels.map { it.text }.distinct()
        val specific = all.filter { it.lowercase() !in generic }
        val vague = all.filter { it.lowercase() in setOf("vegetable", "fruit") }
        val candidates = (listOfNotNull(dishFrom(all)) + specific + vague).distinct().take(6)
        if (candidates.isEmpty()) return null
        val hit = LocalFoods.findBest(candidates) ?: return null
        if (hit.second < 70) return null
        val n0 = LocalFoods.toNutrition(hit.first, hit.third)
        val n = n0.copy(
            brand = "Quick on-device result",
            verdict = describe(hit.third, n0.servingGrams, n0.calories, n0.protein, n0.fat, n0.saturatedFat, n0.sugar, n0.sodiumMg, n0.fiber),
            source = "On-device photo recognition: \"${hit.third}\" matched in the built-in food table (approximate)"
        )
        return ScanState.Success(n, candidates.filter { !it.equals(hit.third, true) }.take(4))
    }

    // ---------------------------------------------------------------- AI

    /** When the photo is not food, the same AI answer also carries this identification of the main object (saves a second request). */
    @Volatile var lastItem: JSONObject? = null

    private const val SCHEMA =
        "Reply with ONLY a JSON object (no markdown) with these keys: " +
            "is_food (boolean), " +
            "name (string: a short common English name of the main dish, at most 4 words, e.g. \"Chicken burger\"; if the photo shows several different dishes use the main one plus \"and more\"), " +
            "vegetarian (\"yes\" or \"no\" - you MUST decide. \"no\" if it contains or may contain any meat, poultry, fish, seafood, egg, gelatin or animal fat, " +
            "including fast food, sandwiches, burgers, biryani, noodles with meat or egg; \"yes\" only when everything visible is plant or dairy based), " +
            "serving_grams (number: realistic total weight of ALL food visible, in grams), " +
            "calories (number, kcal), protein_g, carbs_g, fat_g, saturated_fat_g, fiber_g, sugar_g, sodium_mg, " +
            "potassium_mg (numbers, all for that whole visible portion, consistent with serving_grams), " +
            "ingredients (array of up to 8 short names of REAL EDIBLE ingredients that you can see or that this exact dish is made of, include any meat or fish. Never list plates, bowls, tables, cutlery, cups, packaging, colours or backgrounds. A single fruit or vegetable has only that item. When unsure, list fewer), allergens (array of strings), " +
            "healthier_tips (array of 2 or 3 short practical tips written for this exact dish on how to make it healthier or what to pair it with; for an already healthy food give tips to keep it that way), " +
            "confidence (\"low\", \"medium\" or \"high\"), " +
            "alternatives (array of up to 3 other possible dish names), " +
            "notes (array of 2 to 4 objects {text, level} written ONLY for this exact photo: each text is one short sentence about something specific you can see or that this dish is known for, such as the frying, a sauce, processed meat, lots of vegetables, fish or fibre; level is 1 for a positive, 0 for be careful, -1 for limit. Do NOT copy generic daily-limit sentences and do not quote gram or milligram totals, because the portion can be changed), " +
            "verdict (two sentences written ONLY for this exact photo: say what the dish is, name what you can actually see in it such as toppings, sauce, cooking style or sides, and say what stands out nutritionally with a concrete number from your own estimate. Never use stock phrases like \"good choice\" or \"best limited\"; every photo needs its own wording). Be accurate and careful with the dish identification. " +
            "If is_food is false, ALSO add key item: an object that identifies the main object in the photo with keys " +
            "name (most specific name the photo supports), category (one or two words), confidence (integer 0-100, honest), " +
            "evidence (array of up to 5 visible features), text_seen (array of readable words or labels), details (two or three accurate sentences), " +
            "alternatives (array of up to 3 objects {name, confidence}), tip (what photo would settle it, if confidence is below 70, else empty)."

    private fun JSONObject.dbl(k: String): Double? {
        if (!has(k) || isNull(k)) return null
        val v = optDouble(k, Double.NaN)
        return if (v.isNaN()) null else v
    }

    private fun JSONObject.list(k: String): String? {
        val a = optJSONArray(k) ?: return null
        val items = (0 until a.length()).map { a.optString(it).trim() }.filter { it.isNotEmpty() }
        return if (items.isEmpty()) null else items.joinToString(", ")
    }

    /** A description built from this photo's own numbers (used only when the AI sent no description), so it is never a stock sentence. */
    fun describe(name: String, serving: Double, cal: Double?, protein: Double?, fat: Double?, sat: Double?,
                 sugar: Double?, sodium: Double?, fiber: Double?): String {
        fun per(v: Double?) = (v ?: 0.0) * serving / 100.0
        val kcal = per(cal).toInt()
        val parts = mutableListOf<String>()
        parts += "${name.replaceFirstChar { it.titlecase() }}: about ${serving.toInt()} g gives roughly $kcal kcal"
        val macro = listOf("protein" to per(protein), "fat" to per(fat)).filter { it.second >= 1.0 }
            .joinToString(" and ") { "${it.second.toInt()} g ${it.first}" }
        if (macro.isNotEmpty()) parts[0] += ", with $macro"
        parts[0] += "."
        val high = mutableListOf<String>()
        if (per(sodium) >= 600) high += "sodium (${per(sodium).toInt()} mg)"
        if (per(sat) >= 6) high += "saturated fat (${per(sat).toInt()} g)"
        if (per(sugar) >= 15) high += "sugar (${per(sugar).toInt()} g)"
        if (high.isNotEmpty()) parts += "It is notably high in ${high.joinToString(" and ")}."
        else if (per(fiber) >= 4) parts += "It provides ${per(fiber).toInt()} g of fibre."
        return parts.joinToString(" ")
    }

    /** Notes written by the AI for the latest photo, looked up by the dish name + weight. */
    private val notesByDish = HashMap<String, List<HealthTag>>()
    private val tipsByDish = HashMap<String, List<String>>()

    fun tipsFor(n: Nutrition): List<String>? = tipsByDish["${n.name.lowercase()}|${n.servingGrams.toInt()}"]

    private val notFood = Regex(
        "\\b(plate|plates|bowl|table|tablecloth|fork|spoon|knife|cutlery|cup|glass|napkin|tray|background|surface|wood|wooden|" +
            "packaging|package|wrapper|container|bag|box|bottle|can|dish|saucer|cloth|paper|plastic|foil|straw|label)\\b", RegexOption.IGNORE_CASE
    )

    /** Ingredient names from the AI, with anything that is clearly not an ingredient (plates, tables ...) removed. */
    private fun ingredientList(j: JSONObject): String? {
        val a = j.optJSONArray("ingredients") ?: return null
        val items = (0 until a.length()).map { a.optString(it).trim() }
            .filter { it.length in 2..40 && !notFood.containsMatchIn(it) }
            .map { it.replaceFirstChar { c -> c.titlecase() } }
            .distinctBy { it.lowercase() }
        return if (items.isEmpty()) null else items.joinToString(", ")
    }

    fun notesFor(n: Nutrition): List<HealthTag>? = notesByDish["${n.name.lowercase()}|${n.servingGrams.toInt()}"]

    private fun parseNotes(j: JSONObject): List<HealthTag> {
        val a = j.optJSONArray("notes") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val t = o.optString("text").trim()
            if (t.isEmpty()) null else HealthTag(t, o.optInt("level", 0).coerceIn(-1, 1))
        }.take(4)
    }

    private fun toNutrition(j: JSONObject, sourceText: String, query: String?): Nutrition {
        val serving = (j.dbl("serving_grams") ?: 100.0).coerceIn(10.0, 2000.0)
        fun p100(k: String): Double? = j.dbl(k)?.let { it / serving * 100.0 }
        val cal = p100("calories"); val protein = p100("protein_g"); val carbs = p100("carbs_g")
        val fat = p100("fat_g"); val sat = p100("saturated_fat_g"); val fiber = p100("fiber_g")
        val sugar = p100("sugar_g"); val sodium = p100("sodium_mg"); val potassium = p100("potassium_mg")
        val score = NutritionRepository.estimateScore(cal, sat, sugar, sodium, fiber, protein)
        val name = j.optString("name").ifBlank { query ?: "Food" }.trim()
        val verdict = j.optString("verdict").trim()
        val ingredientsText = ingredientList(j) ?: ""
        val meatWords = Regex(
            "\\b(chicken|beef|pork|ham|bacon|turkey|lamb|mutton|fish|tuna|salmon|prawns?|shrimps?|crab|seafood|sausages?|salami|" +
                "pepperoni|meat|steak|eggs?|gelatin|anchovy|anchovies|duck|goat|pate|hot dogs?)\\b", RegexOption.IGNORE_CASE
        )
        val plantWords = Regex("\\b(vegan|veggie|plant[- ]based|meatless|meat[- ]free|eggless|mock)\\b", RegexOption.IGNORE_CASE)
        val allText = "$name $ingredientsText"
        val aiVeg = when (j.optString("vegetarian").lowercase()) {
            "yes", "true" -> true
            "no", "false" -> false
            else -> null
        }
        val veg: Boolean? = when {
            // If the ingredients or name clearly contain meat/fish/egg, it is non-veg whatever else was said.
            meatWords.containsMatchIn(allText) && !plantWords.containsMatchIn(allText) -> false
            aiVeg != null -> aiVeg
            else -> NutritionRepository.vegStatus(name) ?: NutritionRepository.vegStatus(ingredientsText)
        }
        val result = Nutrition(
            name = name.replaceFirstChar { it.titlecase() },
            brand = "AI estimate",
            isVeg = veg,
            calories = cal, protein = protein, carbs = carbs, fat = fat,
            saturatedFat = sat, fiber = fiber, sugar = sugar,
            sodiumMg = sodium, potassiumMg = potassium,
            servingGrams = serving,
            score = score, grade = NutritionRepository.gradeOf(score),
            verdict = if (verdict.isNotEmpty()) verdict
            else describe(name, serving, cal, protein, fat, sat, sugar, sodium, fiber),
            source = "$sourceText · confidence: ${j.optString("confidence").ifBlank { "medium" }}",
            estimated = true,
            ingredients = ingredientList(j),
            allergens = j.list("allergens"),
            query = query ?: name
        )
        val notes = parseNotes(j)
        if (notes.isNotEmpty()) notesByDish["${result.name.lowercase()}|${result.servingGrams.toInt()}"] = notes
        val tips = (0 until (j.optJSONArray("healthier_tips")?.length() ?: 0)).map { j.getJSONArray("healthier_tips").optString(it).trim() }
            .filter { it.isNotEmpty() }.take(3)
        if (tips.isNotEmpty()) tipsByDish["${result.name.lowercase()}|${result.servingGrams.toInt()}"] = tips
        return result
    }

    /** Sends the small photo to the AI. Returns the answer (or throws with a readable reason). Call off the main thread. */
    fun askPhoto(bmp: Bitmap): ScanState {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val prompt = "You are a nutrition expert. Identify the food or dish in this photo and estimate the nutrition " +
            "of the portion that is visible. If the photo does not show food or a drink, set is_food to false. $SCHEMA"
        val parts = JSONArray()
            .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
            .put(JSONObject().put("text", prompt))
        val j = AiConfig.call(parts, deadlineMs = 14_000)
        lastItem = null
        if (!j.optBoolean("is_food", true)) {
            lastItem = j.optJSONObject("item")
            return ScanState.Failure("This photo doesn't look like food or a drink. Try a closer shot of the meal.")
        }
        val alts = (0 until (j.optJSONArray("alternatives")?.length() ?: 0)).map { j.getJSONArray("alternatives").optString(it) }
            .filter { it.isNotBlank() }
        return ScanState.Success(toNutrition(j, "AI estimate from your photo", null), alts)
    }

    /** Asks the AI about a food typed by the user. */
    fun askText(q: String): Nutrition {
        val prompt = "You are a nutrition expert. Give typical nutrition for one typical serving of: \"$q\". " +
            "If this is not a food or drink, set is_food to false. $SCHEMA"
        val j = AiConfig.call(JSONArray().put(JSONObject().put("text", prompt)), deadlineMs = 12_000)
        if (!j.optBoolean("is_food", true)) throw IllegalStateException("\"$q\" doesn't look like a food or drink.")
        return toNutrition(j, "AI estimate for \"$q\"", q)
    }
}
