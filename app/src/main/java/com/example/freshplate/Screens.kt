package com.example.freshplate

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Xml
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil.compose.rememberAsyncImagePainter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

// =====================================================================
// ResultScreen.kt
// =====================================================================

@Composable
fun ResultScreen(
    how: String = "",
    state: ScanState,
    photoUri: Uri?,
    store: AppStore,
    onBack: () -> Unit,
    onSearch: (String, SearchSource) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        when (state) {
            is ScanState.Loading -> LoadingView(state.message)
            is ScanState.Failure -> FailureView(state, photoUri, onBack, onSearch)
            is ScanState.RawQr -> RawQrView(state.text, onBack)
            is ScanState.Success -> SuccessView(state.nutrition, (state.candidates + state.nutrition.similar).distinct(), state.notice, photoUri, store, onBack, onSearch)
            is ScanState.Thing -> ThingView(state.info, photoUri, onBack, onSearch)
            ScanState.Idle -> {}
        }
        if (how.isNotBlank() && (state is ScanState.Success || state is ScanState.Thing || state is ScanState.RawQr)) {
            val label = when (state) {
                is ScanState.Thing -> "$how · product info"
                is ScanState.RawQr -> how
                else -> "$how · food"
            }
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun FailureView(state: ScanState.Failure, photoUri: Uri?, onBack: () -> Unit, onSearch: (String, SearchSource) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (photoUri != null) {
            Image(
                painter = rememberAsyncImagePainter(photoUri), contentDescription = null,
                modifier = Modifier.widthIn(max = 150.dp).heightIn(max = 150.dp).clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(16.dp))
        }
        Icon(Icons.Default.ErrorOutline, null, tint = scheme.error, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(8.dp))
        Text("Couldn't get a result", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(
            state.message, style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        if (state.candidates.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("Try one of these:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.candidates.forEach { c ->
                    FilterChip(selected = false, onClick = { onSearch(c, SearchSource.AUTO) }, label = { Text(c) })
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text("Try again") }
    }
}

@Composable
private fun RawQrView(text: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("QR code content", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
        Spacer(Modifier.height(10.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            "This QR code doesn't contain a product barcode number, so there is no nutrition data to look up.",
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (text.startsWith("http://") || text.startsWith("https://")) {
            OutlinedButton(onClick = {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, text.toUri())) } catch (_: Exception) {}
            }) { Text("Open link") }
            Spacer(Modifier.height(8.dp))
        }
        Button(onClick = onBack) { Text("Scan again") }
    }
}

private fun fmt(v: Double, decimals: Int): String = String.format("%.${decimals}f", v)

@Composable
private fun SuccessView(
    n: Nutrition,
    candidates: List<String>,
    notice: String?,
    photoUri: Uri?,
    store: AppStore,
    onBack: () -> Unit,
    onSearch: (String, SearchSource) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var grams by remember(n) { mutableStateOf(n.servingGrams.toFloat().coerceAtLeast(1f)) }
    var gramsText by remember(n) { mutableStateOf(n.servingGrams.roundToInt().toString()) }
    var sliderMax by remember(n) { mutableStateOf(maxOf(600f, n.servingGrams.toFloat() * 2f)) }
    fun setGrams(v: Float, fromText: Boolean = false) {
        val g = v.coerceAtLeast(1f)
        grams = g
        if (g >= sliderMax * 0.95f) sliderMax = g * 1.6f   // no upper limit: the slider keeps growing
        if (!fromText) gramsText = g.roundToInt().toString()
    }
    var showShare by remember { mutableStateOf(false) }
    var added by remember(n) { mutableStateOf(false) }
    val f = grams / 100.0
    val gColor = gradeColor(n.grade)
    // Where the numbers really came from: the AI bot that answered, the phone itself, or an internet food database.
    val origin = when {
        n.source.startsWith("On-device") -> "On-device"
        n.estimated -> "AI"
        else -> "Internet"
    }
    val webImage by produceState<String?>(null, n.name, n.imageUrl, photoUri) {
        // Only search the web by name when neither a photo nor the product's own picture exists.
        value = if (photoUri == null && n.imageUrl == null) withContext(Dispatchers.IO) { FoodImages.find(n.name) } else null
    }
    val image: Any? = photoUri ?: n.imageUrl ?: webImage

    if (showShare) ShareDialog(n, grams.toDouble(), photoUri) { showShare = false }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Staggered(0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = scheme.onSurface)
                    }
                    Text("Result", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                }
            }
        }

        if (notice != null) {
            item {
                Staggered(1) {
                    val info = notice.startsWith("INFO:")
                    Surface(
                        color = if (info) scheme.secondaryContainer else scheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            notice.removePrefix("INFO:"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (info) scheme.onSecondaryContainer else scheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }

        item {
            Staggered(1) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        if (image != null) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                AnyFoodImage(image, Modifier.heightIn(max = 240.dp).clip(RoundedCornerShape(16.dp)))
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(n.name, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                                val fav = store.isFavorite(n)
                                androidx.compose.material3.IconButton(onClick = { store.toggleFavorite(n) }) {
                                    Icon(
                                        if (fav) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favourite",
                                        tint = if (fav) Color(0xFFEF8A00) else scheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (n.brand != "AI estimate") Text(n.brand, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val vegText = when (n.isVeg) {
                                    true -> "Veg"
                                    false -> "Non-veg"
                                    null -> "Veg status unknown"
                                }
                                val vegColor = when (n.isVeg) {
                                    true -> Color(0xFF2E9E44)
                                    false -> Color(0xFFD64545)
                                    null -> scheme.onSurfaceVariant
                                }
                                Surface(color = vegColor.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        vegText, color = vegColor, style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            val tags = remember(n, grams.roundToInt()) { FastScan.notesFor(n) ?: HealthTags.of(n, grams.toDouble()) }
                            if (tags.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tags.forEach { tag ->
                                        val c = when (tag.level) {
                                            1 -> Color(0xFF2E9E44)
                                            0 -> Color(0xFFEF8A00)
                                            else -> Color(0xFFD64545)
                                        }
                                        Surface(color = c.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp)) {
                                            Text(
                                                tag.text, color = c, style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Staggered(2) {
                FpCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(n.score / 100f, "${n.score}", gColor, subText = "/ 100")
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(n.grade, style = MaterialTheme.typography.titleLarge, color = gColor)
                            Spacer(Modifier.height(4.dp))
                            Text(n.verdict, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            Staggered(3) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Portion", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.weight(1f))
                            Text("${grams.roundToInt()} g", style = MaterialTheme.typography.titleLarge, color = scheme.primary)
                        }
                        Slider(value = grams.coerceAtMost(sliderMax), onValueChange = { setGrams(it) }, valueRange = 1f..sliderMax)
                        // Quick view of what this portion gives you (replaces the typing box).
                        run {
                            val fd = f.toDouble()
                            val kc = (n.calories ?: 0.0) * fd
                            val pg = (n.protein ?: 0.0) * fd
                            val cg = (n.carbs ?: 0.0) * fd
                            val fg = (n.fat ?: 0.0) * fd
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("Calories", "${kc.roundToInt()}", Color(0xFFEF8A00)),
                                    Triple("Protein", "${pg.roundToInt()} g", Color(0xFF2E9E44)),
                                    Triple("Carbs", "${cg.roundToInt()} g", Color(0xFF3F7FE0)),
                                    Triple("Fat", "${fg.roundToInt()} g", Color(0xFF9B59B6))
                                ).forEach { (label, value, c) ->
                                    Surface(color = c.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(value, style = MaterialTheme.typography.titleMedium, color = c)
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            val pk = pg * 4; val ck = cg * 4; val fk = fg * 9
                            val tot = pk + ck + fk
                            if (tot > 0.0) {
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
                                    Box(Modifier.weight(pk.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(Color(0xFF2E9E44)))
                                    Box(Modifier.weight(ck.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(Color(0xFF3F7FE0)))
                                    Box(Modifier.weight(fk.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(Color(0xFF9B59B6)))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Energy from protein ${(pk / tot * 100).roundToInt()}%, carbs ${(ck / tot * 100).roundToInt()}%, fat ${(fk / tot * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        if (n.servingNote != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (if (n.estimated) "$origin portion estimate: " else "") + n.servingNote,
                                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Staggered(4) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Nutrition for ${grams.roundToInt()} g", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        NutrientLine("Calories", n.calories?.times(f), "kcal", 2000.0, 0, Color(0xFFEF8A00))
                        NutrientLine("Protein", n.protein?.times(f), "g", 50.0, 1, Color(0xFF2E9E44))
                        NutrientLine("Carbohydrates", n.carbs?.times(f), "g", 275.0, 1, Color(0xFF3F7FE0))
                        NutrientLine("Sugars", n.sugar?.times(f), "g", 50.0, 1, Color(0xFFD64545))
                        NutrientLine("Fat", n.fat?.times(f), "g", 78.0, 1, Color(0xFF9B59B6))
                        NutrientLine("Saturated fat", n.saturatedFat?.times(f), "g", 20.0, 1, Color(0xFFD64545))
                        NutrientLine("Fibre", n.fiber?.times(f), "g", 28.0, 1, Color(0xFF2E9E44))
                        NutrientLine("Sodium", n.sodiumMg?.times(f), "mg", 2300.0, 0, Color(0xFFD64545))
                        NutrientLine("Potassium", n.potassiumMg?.times(f), "mg", 3500.0, 0, Color(0xFF3F7FE0))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Percentages are of a typical daily reference (2,000 kcal diet).",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (n.ingredients != null || n.allergens != null) {
            item {
                Staggered(5) {
                    FpCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            if (n.ingredients != null) {
                                Text("Ingredients", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(n.ingredients, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            }
                            if (n.allergens != null) {
                                Spacer(Modifier.height(10.dp))
                                Text("Allergens", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(n.allergens, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
                            }
                        }
                    }
                }
            }
        }

        val healthTips = FastScan.tipsFor(n)
        if (!healthTips.isNullOrEmpty()) {
            item {
                Staggered(5) {
                    FpCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Make it healthier", style = MaterialTheme.typography.titleMedium, color = Color(0xFF2E9E44))
                            Spacer(Modifier.height(6.dp))
                            healthTips.forEach { tip ->
                                Text("•  $tip", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Staggered(6) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        val kcalNow = (n.calories ?: 0.0) * f
                        Text("Burn it off", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Text(
                            "About ${kcalNow.roundToInt()} kcal in ${grams.roundToInt()} g. Roughly how long it takes an average adult:",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        val acts = listOf(
                            Triple("Walking", "\uD83D\uDEB6", 4.7),
                            Triple("Cycling", "\uD83D\uDEB4", 7.5),
                            Triple("Running", "\uD83C\uDFC3", 10.0),
                            Triple("Swimming", "\uD83C\uDFCA", 8.0)
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            acts.forEach { (name, icon, rate) ->
                                val mins = (kcalNow / rate).roundToInt()
                                Surface(color = scheme.primary.copy(alpha = 0.12f), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(icon, fontSize = 22.sp)
                                        Text(if (mins >= 60) "${mins / 60} h ${mins % 60} min" else "$mins min", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (n.estimated) "Rough figures. AI estimates can be off by 20-30%; use them as a guide." else "Rough figures for an average adult (about 70 kg).",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (candidates.isNotEmpty()) {
            item {
                Staggered(7) {
                    Column {
                        Text("Not right? Try:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            candidates.forEach { c ->
                                FilterChip(selected = false, onClick = { onSearch(c, SearchSource.AUTO) }, label = { Text(c) })
                            }
                        }
                    }
                }
            }
        }

        item {
            Staggered(8) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                try { ReportShare.shareImage(context, n, grams.toDouble(), photoUri) }
                                catch (e: Throwable) {
                                    android.widget.Toast.makeText(context, "Could not share: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Share, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = {
                                try { ReportShare.print(context, n, grams.toDouble(), photoUri) }
                                catch (e: Throwable) {
                                    android.widget.Toast.makeText(context, "Could not print: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(0.7f).height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) { Icon(Icons.Default.Print, "Print") }
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) { Text("Scan another") }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientLine(label: String, value: Double?, unit: String, reference: Double, decimals: Int, color: Color) {
    val text = if (value == null) "—" else "${fmt(value, decimals)} $unit · ${(value / reference * 100).roundToInt()}%"
    NutrientBar(label, text, if (value == null) 0f else (value / reference).toFloat(), color)
}


@Composable
private fun ShareDialog(n: Nutrition, grams: Double, photoUri: Uri?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var showNumber by remember { mutableStateOf(false) }
    var numberText by remember { mutableStateOf("") }
    fun run(label: String, block: () -> Unit) {
        try { block(); onDismiss() } catch (e: Throwable) {
            android.widget.Toast.makeText(context, "Could not create $label: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    if (showNumber) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNumber = false },
            title = { Text("WhatsApp bot number") },
            text = {
                Column {
                    Text("Enter the WhatsApp number of your FreshPlate bot with country code, e.g. 15551234567. You get it from Meta's WhatsApp Cloud API setup (see the bot README).", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = numberText, onValueChange = { numberText = it.filter { c -> c.isDigit() || c == '+' } },
                        singleLine = true, label = { Text("Number") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    if (numberText.filter { it.isDigit() }.length >= 8) {
                        ReportShare.saveBotNumber(context, numberText)
                        showNumber = false
                        run("the WhatsApp chat") { ReportShare.openBotChat(context, ReportShare.botNumber(context)) }
                    }
                }) { Text("Save and open") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showNumber = false }) { Text("Cancel") } }
        )
    }
    @Composable
    fun Option(index: Int, icon: String, accent: Color, title: String, sub: String, onClick: () -> Unit) {
        val appear = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(index * 70L)
            appear.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.65f, stiffness = 260f))
        }
        val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.95f else 1f, label = "press")
        Surface(
            onClick = onClick, interactionSource = source, shape = RoundedCornerShape(16.dp),
            color = accent.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                val p = appear.value
                alpha = p.coerceIn(0f, 1f)
                translationX = (1f - p) * 80f
                scaleX = press * (0.92f + 0.08f * p.coerceAtMost(1f))
                scaleY = press * (0.92f + 0.08f * p.coerceAtMost(1f))
            }
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = accent.copy(alpha = 0.25f), shape = RoundedCornerShape(12.dp)) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { Text(icon, fontSize = 22.sp) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share or print") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Option(0, "\uD83D\uDCC4", Color(0xFFE5484D), "PDF document", "Nicely formatted A4 report") {
                    run("the PDF") { ReportShare.sharePdf(context, n, grams, photoUri) }
                }
                Option(1, "\uD83D\uDDBC\uFE0F", Color(0xFF3F7FE0), "Image (PNG)", "A picture you can post or send in chats") {
                    run("the image") { ReportShare.shareImage(context, n, grams, photoUri) }
                }
                Option(2, "\uD83D\uDCDD", Color(0xFF2B6CB0), "Word document (.docx)", "Editable in Word, Google Docs, Pages") {
                    run("the Word file") { ReportShare.shareWord(context, n, grams) }
                }
                Option(3, "\uD83D\uDCAC", Color(0xFF2E9E44), "Plain text", "Paste into any message") {
                    run("the text") { ReportShare.shareText(context, n, grams) }
                }
                Option(4, "\uD83D\uDDA8\uFE0F", Color(0xFFEF8A00), "Print", "Print-friendly A4 page (saves ink)") {
                    run("the print job") { ReportShare.print(context, n, grams, photoUri) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ThingView(t: ThingInfo, photoUri: Uri?, onBack: () -> Unit, onSearch: (String, SearchSource) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val image: Any? = photoUri ?: t.imageUrl
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = scheme.onSurface) }
                Text("Identified", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            }
        }
        item {
            FpCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    if (image != null) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Image(
                                painter = rememberAsyncImagePainter(image), contentDescription = null,
                                modifier = Modifier.heightIn(max = 300.dp).clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(t.name, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Surface(color = scheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            t.category, style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (t.description.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(t.description, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                    }
                }
            }
        }
        if (t.facts.isNotEmpty()) {
            item {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Good to know", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        t.facts.forEach {
                            Text("•  $it", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
        item {
            Text("Source: ${t.source}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(t.name))))
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)
                ) { Text("Search Google") }
                Button(onClick = onBack, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) { Text("Scan another") }
            }
        }
    }
}

// =====================================================================
// ReportPdf.kt
// =====================================================================

/**
 * The report (PDF, print and share image) now repeats everything shown on the result screen:
 * photo, name, notes, score and description, portion and macro tiles, the nutrition table, ingredients,
 * allergens, healthier tips and the source. Content flows onto extra A4 pages when needed, so nothing is cut off.
 */
object ReportPdf {
    private const val W = 595
    private const val H = 842
    private const val M = 36f
    private const val CW = W - 2 * M
    private const val FOOT = 62f

    /** Number of pages of the last PDF made (used by printing). */
    @Volatile var lastPages = 1

    private val GREEN = AColor.parseColor("#2E7D32")
    private val TEXT = AColor.parseColor("#181C18")
    private val MUTED = AColor.parseColor("#5B635A")
    private val TRACK = AColor.parseColor("#E3EAE0")
    private val CARD_LINE = AColor.parseColor("#CFD8CC")

    private val sans = Typeface.create("sans-serif", Typeface.NORMAL)
    private val sansMed = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val sansBold = Typeface.create("sans-serif", Typeface.BOLD)

    private class Block(val h: Float, val draw: (Canvas, Float) -> Unit)

    private fun paint(size: Float, color: Int, face: Typeface = sans) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face }

    private fun tp(size: Float, color: Int, face: Typeface = sans) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun alpha(color: Int, a: Int) = AColor.argb(a, AColor.red(color), AColor.green(color), AColor.blue(color))

    private fun gradeColor(grade: String) = when (grade) {
        "Excellent" -> AColor.parseColor("#2E9E44")
        "Good" -> AColor.parseColor("#EF8A00")
        else -> AColor.parseColor("#D64545")
    }

    private fun fmt(v: Double, decimals: Int) = if (decimals == 0) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)

    private fun layoutOf(text: String, p: TextPaint, width: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.1f).build()

    private fun drawLayout(c: Canvas, l: StaticLayout, x: Float, y: Float) {
        c.save(); c.translate(x, y); l.draw(c); c.restore()
    }

    private fun card(c: Canvas, r: RectF) {
        c.drawRoundRect(r, 14f, 14f, fill(AColor.WHITE))
        c.drawRoundRect(r, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1f; color = CARD_LINE
        })
    }

    private fun loadPhoto(context: Context, uri: Uri?): Bitmap? {
        if (uri == null) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 900) sample *= 2
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun cleanSource(s: String) =
        s.replace(Regex("(?i)(google gemini|gemini|groq|openai|llama|mistral|openrouter|cerebras|together|deepseek)\\s*"), "").trim()

    private fun buildBlocks(context: Context, n: Nutrition, grams: Double, photoUri: Uri?): List<Block> {
        val f = grams / 100.0
        val gc = gradeColor(n.grade)
        val blocks = ArrayList<Block>()

        // 1. header
        blocks += Block(74f) { c, y ->
            c.drawText("FreshPlate AI", M, y + 28f, paint(26f, GREEN, sansBold))
            c.drawText("Nutrition report", M, y + 48f, paint(13f, MUTED, sansMed))
            val date = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
            val dp = paint(12f, MUTED)
            c.drawText(date, W - M - dp.measureText(date), y + 28f, dp)
            c.drawRect(M, y + 58f, W - M, y + 60f, fill(GREEN))
        }

        // 2. the whole photo, never cropped
        val photo = loadPhoto(context, photoUri)
        if (photo != null) {
            val sc = min(CW / photo.width, 240f / photo.height)
            val sw = photo.width * sc
            val sh = photo.height * sc
            blocks += Block(sh + 16f) { c, y ->
                val left = M + (CW - sw) / 2f
                val box = RectF(left, y, left + sw, y + sh)
                c.save()
                c.clipPath(Path().apply { addRoundRect(box, 14f, 14f, Path.Direction.CW) })
                c.drawBitmap(photo, null, box, Paint(Paint.FILTER_BITMAP_FLAG))
                c.restore()
            }
        }

        // 3. name + veg chip
        val titleLayout = layoutOf(n.name, tp(22f, TEXT, sansBold), CW)
        val vegText = when (n.isVeg) { true -> "Veg"; false -> "Non-veg"; null -> "Veg status unknown" }
        val vegColor = when (n.isVeg) { true -> AColor.parseColor("#2E9E44"); false -> AColor.parseColor("#D64545"); null -> MUTED }
        blocks += Block(titleLayout.height + 40f) { c, y ->
            drawLayout(c, titleLayout, M, y)
            val vp = paint(11.5f, vegColor, sansMed)
            val chipW = vp.measureText(vegText) + 22f
            val cy = y + titleLayout.height + 8f
            c.drawRoundRect(RectF(M, cy, M + chipW, cy + 22f), 11f, 11f, fill(alpha(vegColor, 40)))
            c.drawText(vegText, M + 11f, cy + 15f, vp)
        }

        // 4. the notes shown under the name
        val tags = FastScan.notesFor(n) ?: HealthTags.of(n, grams)
        for (t in tags) {
            val col = when (t.level) { 1 -> AColor.parseColor("#2E9E44"); 0 -> AColor.parseColor("#EF8A00"); else -> AColor.parseColor("#D64545") }
            val l = layoutOf(t.text, tp(12f, col, sansMed), CW - 24f)
            blocks += Block(l.height + 24f) { c, y ->
                c.drawRoundRect(RectF(M, y, W - M, y + l.height + 16f), 12f, 12f, fill(alpha(col, 34)))
                drawLayout(c, l, M + 12f, y + 8f)
            }
        }

        // 5. score ring + grade + description
        val vLayout = if (n.verdict.isNotBlank()) layoutOf(n.verdict, tp(12.5f, TEXT), CW - 130f) else null
        val scoreH = max(130f, 50f + (vLayout?.height ?: 0) + 20f)
        blocks += Block(scoreH + 14f) { c, y ->
            card(c, RectF(M, y, W - M, y + scoreH))
            val cx = M + 18f + 44f
            val cyy = y + scoreH / 2f
            val ring = RectF(cx - 38f, cyy - 38f, cx + 38f, cyy + 38f)
            c.drawArc(ring, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 9f; color = TRACK })
            c.drawArc(ring, -90f, 360f * n.score.coerceIn(0, 100) / 100f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 9f; color = gc; strokeCap = Paint.Cap.ROUND
            })
            val sp = paint(26f, TEXT, sansBold)
            val st = n.score.toString()
            c.drawText(st, cx - sp.measureText(st) / 2f, cyy + 4f, sp)
            val sub = paint(10f, MUTED)
            c.drawText("/ 100", cx - sub.measureText("/ 100") / 2f, cyy + 18f, sub)
            val tx = M + 18f + 100f
            c.drawText(n.grade, tx, y + 34f, paint(18f, gc, sansBold))
            if (vLayout != null) drawLayout(c, vLayout, tx, y + 44f)
        }

        // 6. portion + calorie/protein/carb/fat tiles + energy split
        val cal = (n.calories ?: 0.0) * f
        val pro = (n.protein ?: 0.0) * f
        val carb = (n.carbs ?: 0.0) * f
        val fat = (n.fat ?: 0.0) * f
        val eP = pro * 4; val eC = carb * 4; val eF = fat * 9
        val eT = (eP + eC + eF).takeIf { it > 0.0 } ?: 1.0
        blocks += Block(158f) { c, y ->
            card(c, RectF(M, y, W - M, y + 146f))
            c.drawText("Portion", M + 18f, y + 30f, paint(14f, TEXT, sansBold))
            val gp = paint(18f, GREEN, sansBold)
            val gt = "${grams.roundToInt()} g"
            c.drawText(gt, W - M - 18f - gp.measureText(gt), y + 31f, gp)
            val tiles = listOf(
                Triple("Calories", fmt(cal, 0), AColor.parseColor("#EF8A00")),
                Triple("Protein", fmt(pro, 0) + " g", AColor.parseColor("#2E9E44")),
                Triple("Carbs", fmt(carb, 0) + " g", AColor.parseColor("#3F7FE0")),
                Triple("Fat", fmt(fat, 0) + " g", AColor.parseColor("#9B59B6"))
            )
            val gap = 8f
            val tw = (CW - 36f - 3 * gap) / 4f
            tiles.forEachIndexed { i, t ->
                val left = M + 18f + i * (tw + gap)
                c.drawRoundRect(RectF(left, y + 46f, left + tw, y + 98f), 12f, 12f, fill(alpha(t.third, 40)))
                val vp = paint(16f, t.third, sansBold)
                c.drawText(t.second, left + (tw - vp.measureText(t.second)) / 2f, y + 70f, vp)
                val lp = paint(10.5f, MUTED, sansMed)
                c.drawText(t.first, left + (tw - lp.measureText(t.first)) / 2f, y + 88f, lp)
            }
            val barL = M + 18f
            val barW = CW - 36f
            val by = y + 110f
            val wP = (barW * (eP / eT)).toFloat(); val wC = (barW * (eC / eT)).toFloat()
            c.drawRoundRect(RectF(barL, by, barL + barW, by + 8f), 4f, 4f, fill(TRACK))
            c.drawRect(barL, by, barL + wP, by + 8f, fill(AColor.parseColor("#2E9E44")))
            c.drawRect(barL + wP, by, barL + wP + wC, by + 8f, fill(AColor.parseColor("#3F7FE0")))
            c.drawRect(barL + wP + wC, by, barL + barW, by + 8f, fill(AColor.parseColor("#9B59B6")))
            c.drawText(
                "Energy from protein ${(eP / eT * 100).roundToInt()}%, carbs ${(eC / eT * 100).roundToInt()}%, fat ${(eF / eT * 100).roundToInt()}%",
                barL, y + 134f, paint(10.5f, MUTED)
            )
        }

        // 7. full nutrition table
        data class Row(val label: String, val v: Double?, val unit: String, val ref: Double, val dec: Int, val color: Int)
        val rows = listOf(
            Row("Calories", n.calories?.times(f), "kcal", 2000.0, 0, AColor.parseColor("#EF8A00")),
            Row("Protein", n.protein?.times(f), "g", 50.0, 1, AColor.parseColor("#2E9E44")),
            Row("Carbohydrates", n.carbs?.times(f), "g", 275.0, 1, AColor.parseColor("#3F7FE0")),
            Row("Sugars", n.sugar?.times(f), "g", 50.0, 1, AColor.parseColor("#D64545")),
            Row("Fat", n.fat?.times(f), "g", 78.0, 1, AColor.parseColor("#9B59B6")),
            Row("Saturated fat", n.saturatedFat?.times(f), "g", 20.0, 1, AColor.parseColor("#D64545")),
            Row("Fibre", n.fiber?.times(f), "g", 28.0, 1, AColor.parseColor("#2E9E44")),
            Row("Sodium", n.sodiumMg?.times(f), "mg", 2300.0, 0, AColor.parseColor("#D64545")),
            Row("Potassium", n.potassiumMg?.times(f), "mg", 3500.0, 0, AColor.parseColor("#3F7FE0"))
        )
        val tableH = 56f + rows.size * 36f + 26f
        blocks += Block(tableH + 14f) { c, y ->
            card(c, RectF(M, y, W - M, y + tableH))
            c.drawText("Nutrition for ${grams.roundToInt()} g", M + 18f, y + 30f, paint(16f, TEXT, sansBold))
            var ry = y + 62f
            val trackL = M + 18f
            val trackR = W - M - 18f
            for (r in rows) {
                val value = if (r.v == null) "—" else "${fmt(r.v, r.dec)} ${r.unit} · ${(r.v / r.ref * 100).roundToInt()}%"
                c.drawText(r.label, trackL, ry, paint(12.5f, TEXT, sansMed))
                val vp2 = paint(12.5f, MUTED)
                c.drawText(value, trackR - vp2.measureText(value), ry, vp2)
                c.drawRoundRect(RectF(trackL, ry + 7f, trackR, ry + 14f), 3.5f, 3.5f, fill(TRACK))
                val frac = if (r.v == null) 0f else min(1f, (r.v / r.ref).toFloat())
                if (frac > 0f) c.drawRoundRect(RectF(trackL, ry + 7f, trackL + (trackR - trackL) * max(frac, 0.02f), ry + 14f), 3.5f, 3.5f, fill(r.color))
                ry += 36f
            }
            c.drawText("Percentages are of a typical daily reference (2,000 kcal diet).", trackL, y + tableH - 12f, paint(10f, MUTED))
        }

        // 8. ingredients + allergens (full text)
        val innerW = CW - 36f
        val ingL = n.ingredients?.let { layoutOf(it, tp(12f, MUTED), innerW) }
        val allL = n.allergens?.let { layoutOf(it, tp(12f, AColor.parseColor("#B3261E")), innerW) }
        if (ingL != null || allL != null) {
            val boxH = 20f + (if (ingL != null) 28f + ingL.height + 6f else 0f) + (if (allL != null) 28f + allL.height + 6f else 0f)
            blocks += Block(boxH + 14f) { c, y ->
                card(c, RectF(M, y, W - M, y + boxH))
                var iy = y + 28f
                if (ingL != null) {
                    c.drawText("Ingredients", M + 18f, iy, paint(14f, TEXT, sansBold))
                    drawLayout(c, ingL, M + 18f, iy + 8f)
                    iy += 28f + ingL.height + 6f
                }
                if (allL != null) {
                    c.drawText("Allergens", M + 18f, iy, paint(14f, TEXT, sansBold))
                    drawLayout(c, allL, M + 18f, iy + 8f)
                }
            }
        }

        // 9. healthier tips
        val tips = FastScan.tipsFor(n)
        if (!tips.isNullOrEmpty()) {
            val tl = tips.map { layoutOf("•  $it", tp(12f, TEXT), innerW) }
            val boxH = 22f + 26f + tl.sumOf { it.height + 6 } + 8f
            blocks += Block(boxH + 14f) { c, y ->
                card(c, RectF(M, y, W - M, y + boxH))
                c.drawText("Make it healthier", M + 18f, y + 30f, paint(14f, GREEN, sansBold))
                var ty = y + 42f
                tl.forEach { l -> drawLayout(c, l, M + 18f, ty); ty += l.height + 6f }
            }
        }

        // 10. source
        val src = "Source: ${cleanSource(n.source)}" + if (n.estimated) "\nThis is an AI estimate, not laboratory data. Estimates can be off by 20-30%." else ""
        val sl = layoutOf(src, tp(10.5f, MUTED), CW - 8f)
        blocks += Block(sl.height + 14f) { c, y -> drawLayout(c, sl, M + 4f, y) }

        return blocks
    }

    private fun footer(c: Canvas, page: Int) {
        c.drawRect(M, H - 46f, W - M, H - 45f, fill(TRACK))
        c.drawText("Generated by FreshPlate AI · Nutrition values are estimates, not medical advice.", M, H - 28f, paint(10f, MUTED, sansMed))
        val pp = paint(10f, MUTED)
        val pt = "Page $page"
        c.drawText(pt, W - M - pp.measureText(pt), H - 28f, pp)
    }

    fun create(context: Context, n: Nutrition, grams: Double, photoUri: Uri?): File {
        val blocks = buildBlocks(context, n, grams, photoUri)
        val doc = PdfDocument()
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
        var c = page.canvas
        c.drawColor(AColor.WHITE)
        var y = M
        for (b in blocks) {
            if (y + b.h > H - FOOT && y > M + 1f) {
                footer(c, pageNo)
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
                c = page.canvas
                c.drawColor(AColor.WHITE)
                y = M
            }
            b.draw(c, y)
            y += b.h
        }
        footer(c, pageNo)
        doc.finishPage(page)
        lastPages = pageNo
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        dir.listFiles()?.forEach { if (it.name.endsWith(".pdf")) it.delete() }
        val safe = n.name.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(30).ifEmpty { "food" }
        val out = File(dir, "FreshPlate_$safe.pdf")
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
        return out
    }

    /** One tall picture with everything on it (used when sharing as an image). */
    fun createBitmap(context: Context, n: Nutrition, grams: Double, photoUri: Uri?): Bitmap {
        val blocks = buildBlocks(context, n, grams, photoUri)
        val total = M + blocks.sumOf { it.h.toDouble() }.toFloat() + 70f
        val bmp = Bitmap.createBitmap(W * 2, (total * 2).roundToInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(2f, 2f)
        c.drawColor(AColor.WHITE)
        var y = M
        for (b in blocks) { b.draw(c, y); y += b.h }
        c.drawRect(M, y + 6f, W - M, y + 7f, fill(TRACK))
        c.drawText("Generated by FreshPlate AI · Nutrition values are estimates, not medical advice.", M, y + 26f, paint(10f, MUTED, sansMed))
        return bmp
    }
}

// =====================================================================
// ReportShare.kt
// =====================================================================

/** Share a result as PDF, image, Word document, plain text, or send it to a printer. */
object ReportShare {

    private fun safeName(n: Nutrition) =
        n.name.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(30).ifEmpty { "food" }

    private fun v(x: Double?, f: Double, unit: String, dec: Int = 1) =
        if (x == null) "-" else (if (dec == 0) (x * f).roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", x * f)) + " " + unit

    private fun rows(n: Nutrition, grams: Double): List<Pair<String, String>> {
        val f = grams / 100.0
        return listOf(
            "Calories" to v(n.calories, f, "kcal", 0),
            "Protein" to v(n.protein, f, "g"),
            "Carbohydrates" to v(n.carbs, f, "g"),
            "Sugars" to v(n.sugar, f, "g"),
            "Fat" to v(n.fat, f, "g"),
            "Saturated fat" to v(n.saturatedFat, f, "g"),
            "Fibre" to v(n.fiber, f, "g"),
            "Sodium" to v(n.sodiumMg, f, "mg", 0),
            "Potassium" to v(n.potassiumMg, f, "mg", 0)
        )
    }

    /** Saves a copy to Downloads (or Pictures for images) and returns a shareable Uri. */
    private fun publish(context: Context, file: File, mime: String, isImage: Boolean): Uri {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            try {
                val col = if (isImage) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, (if (isImage) "Pictures/" else "Download/") + "FreshPlate")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val item = resolver.insert(col, values)
                if (item != null) {
                    resolver.openOutputStream(item)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(item, values, null, null)
                    return item
                }
            } catch (_: Throwable) {
            }
        }
        return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    }

    private fun send(context: Context, uri: Uri, mime: String, subject: String, chooser: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(i, chooser).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun outDir(context: Context) = File(context.cacheDir, "reports").apply { mkdirs() }

    fun sharePdf(context: Context, n: Nutrition, grams: Double, photo: Uri?) {
        val f = ReportPdf.create(context, n, grams, photo)
        send(context, publish(context, f, "application/pdf", false), "application/pdf", "FreshPlate AI: ${n.name}", "Share PDF")
    }

    fun shareImage(context: Context, n: Nutrition, grams: Double, photo: Uri?) {
        val bmp = ReportPdf.createBitmap(context, n, grams, photo)
        val f = File(outDir(context), "FreshPlate_${safeName(n)}.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        send(context, publish(context, f, "image/png", true), "image/png", "FreshPlate AI: ${n.name}", "Share image")
    }

    /** Shares any picture (used by the Compare tab) through the same Android share sheet. */
    fun shareBitmapPng(context: Context, bmp: android.graphics.Bitmap, fileName: String, subject: String) {
        val f = File(outDir(context), fileName)
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        send(context, publish(context, f, "image/png", true), "image/png", subject, "Share image")
    }

    fun shareWord(context: Context, n: Nutrition, grams: Double) {
        val f = File(outDir(context), "FreshPlate_${safeName(n)}.docx")
        writeDocx(f, n, grams)
        val mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        send(context, publish(context, f, mime, false), mime, "FreshPlate AI: ${n.name}", "Share Word document")
    }

    fun summaryText(n: Nutrition, grams: Double): String {
        val sb = StringBuilder()
        sb.append("*FreshPlate AI - ${n.name}*\n")
        sb.append("Portion: ${grams.roundToInt()} g\n")
        sb.append("Health score: ${n.score}/100 (${n.grade})\n")
        rows(n, grams).forEach { sb.append("${it.first}: ${it.second}\n") }
        if (n.verdict.isNotBlank()) sb.append("\n${n.verdict}\n")
        sb.append("\nSource: ${n.source}")
        if (n.estimated) sb.append(" (AI estimate)")
        return sb.toString()
    }

    fun shareText(context: Context, n: Nutrition, grams: Double) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "FreshPlate AI: ${n.name}")
            putExtra(Intent.EXTRA_TEXT, summaryText(n, grams))
        }
        context.startActivity(Intent.createChooser(i, "Share text").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Sends the result card (PNG) with the nutrition summary as caption straight to WhatsApp (or WhatsApp Business). */
    fun shareWhatsApp(context: Context, n: Nutrition, grams: Double, photo: Uri?) {
        val bmp = ReportPdf.createBitmap(context, n, grams, photo)
        val f = File(outDir(context), "FreshPlate_${safeName(n)}.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = publish(context, f, "image/png", true)
        fun intent(pkg: String?) = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summaryText(n, grams))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pkg != null) setPackage(pkg)
        }
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try { context.startActivity(intent(pkg)); return } catch (_: android.content.ActivityNotFoundException) {}
        }
        context.startActivity(Intent.createChooser(intent(null), "WhatsApp is not installed - share with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---- WhatsApp bot (the FreshPlate server that answers photos sent to a WhatsApp number) ----

    private const val PREFS = "freshplate"
    fun botNumber(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("wa_bot_number", "") ?: ""

    fun saveBotNumber(context: Context, raw: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("wa_bot_number", raw.filter { it.isDigit() }).apply()
    }

    /** Opens a WhatsApp chat with the bot number (country code + number, digits only). */
    fun openBotChat(context: Context, number: String, text: String = "Hi FreshPlate! Send me a photo of your meal.") {
        val uri = Uri.parse("https://wa.me/$number?text=" + Uri.encode(text))
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun print(context: Context, n: Nutrition, grams: Double, photo: Uri?) {
        val pdf = ReportPdf.create(context, n, grams, photo)
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val attrs = PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
        pm.print("FreshPlate ${n.name}", object : PrintDocumentAdapter() {
            override fun onLayout(
                old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?,
                cb: LayoutResultCallback?, extras: Bundle?
            ) {
                if (cancel?.isCanceled == true) { cb?.onLayoutCancelled(); return }
                cb?.onLayoutFinished(
                    PrintDocumentInfo.Builder(pdf.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(ReportPdf.lastPages).build(), true
                )
            }

            override fun onWrite(
                pages: Array<out PageRange>?, dest: ParcelFileDescriptor?, cancel: CancellationSignal?,
                cb: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdf).use { input ->
                        FileOutputStream(dest!!.fileDescriptor).use { out -> input.copyTo(out) }
                    }
                    cb?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    cb?.onWriteFailed(e.message)
                }
            }
        }, attrs)
    }

    // ------------------------------------------------------------ Word (.docx) written by hand: no library needed

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun para(text: String, size: Int = 22, bold: Boolean = false, color: String = "222222"): String =
        "<w:p><w:r><w:rPr>" + (if (bold) "<w:b/>" else "") +
            "<w:color w:val=\"$color\"/><w:sz w:val=\"$size\"/></w:rPr><w:t xml:space=\"preserve\">${esc(text)}</w:t></w:r></w:p>"

    private fun cell(text: String, bold: Boolean, w: Int): String =
        "<w:tc><w:tcPr><w:tcW w:w=\"$w\" w:type=\"dxa\"/></w:tcPr>" + para(text, 22, bold) + "</w:tc>"

    fun docxDocumentXml(n: Nutrition, grams: Double): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>")
        sb.append(para("FreshPlate AI - Nutrition report", 36, true, "2E7D32"))
        sb.append(para(n.name, 30, true))
        sb.append(para("Portion: ${grams.roundToInt()} g   |   Health score: ${n.score}/100 (${n.grade})", 22))
        val veg = when (n.isVeg) { true -> "Veg"; false -> "Non-veg"; null -> "Veg status unknown" }
        sb.append(para(veg, 22))
        if (n.verdict.isNotBlank()) sb.append(para(n.verdict, 22, false, "555555"))
        sb.append(para("Nutrition for ${grams.roundToInt()} g", 26, true, "2E7D32"))
        sb.append("<w:tbl><w:tblPr><w:tblW w:w=\"9000\" w:type=\"dxa\"/><w:tblBorders>")
        for (b in listOf("top", "left", "bottom", "right", "insideH", "insideV"))
            sb.append("<w:$b w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BBBBBB\"/>")
        sb.append("</w:tblBorders></w:tblPr>")
        rows(n, grams).forEach { (k, value) ->
            sb.append("<w:tr>").append(cell(k, true, 4500)).append(cell(value, false, 4500)).append("</w:tr>")
        }
        sb.append("</w:tbl>")
        n.ingredients?.let { sb.append(para("Ingredients", 26, true, "2E7D32")).append(para(it, 22)) }
        n.allergens?.let { sb.append(para("Allergens", 26, true, "B3261E")).append(para(it, 22)) }
        sb.append(para("Source: ${n.source}" + if (n.estimated) " (AI estimate, not laboratory data)" else "", 18, false, "777777"))
        sb.append(para("Generated by FreshPlate AI. Nutrition values are estimates, not medical advice.", 18, false, "777777"))
        sb.append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\"/></w:sectPr>")
        sb.append("</w:body></w:document>")
        return sb.toString()
    }

    private fun writeDocx(file: File, n: Nutrition, grams: Double) {
        ZipOutputStream(FileOutputStream(file)).use { z ->
            fun add(name: String, text: String) {
                z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
            add(
                "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                    "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                    "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                    "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
                    "</Types>"
            )
            add(
                "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                    "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
                    "</Relationships>"
            )
            add("word/document.xml", docxDocumentXml(n, grams))
        }
    }
}

// =====================================================================
// News.kt
// =====================================================================

data class NewsItem(val title: String, val source: String, val link: String, val time: String = "")

/** What the user wants to read about. Each topic is a live news search. */
enum class NewsTopic(val label: String, val query: String) {
    ALL("Top food news", "food OR nutrition OR \"healthy eating\""),
    NUTRITION("Nutrition and health", "nutrition OR \"healthy diet\" OR vitamins OR \"gut health\""),
    SAFETY("Food safety", "\"food safety\" OR \"food recall\" OR \"food poisoning\""),
    RECIPES("Recipes and cooking", "recipes OR cooking OR chef"),
    DIETS("Diets and weight", "diet OR \"weight loss\" OR \"intermittent fasting\" OR protein"),
    PLANT("Plant-based", "vegan OR \"plant-based\" OR vegetarian"),
    SCIENCE("Food science", "\"food science\" OR \"nutrition study\" OR \"diet study\""),
    CUISINE("World cuisine", "cuisine OR \"street food\" OR \"food culture\""),
    FARMING("Farming and food supply", "agriculture OR \"food supply\" OR \"food prices\" OR \"food security\"")
}

/** Which country edition of the news to read. */
enum class NewsRegion(val label: String, val hl: String, val gl: String, val ceid: String) {
    WORLD("Worldwide", "en", "US", "US:en"),
    UK("United Kingdom", "en-GB", "GB", "GB:en"),
    US("United States", "en-US", "US", "US:en"),
    INDIA("India", "en-IN", "IN", "IN:en"),
    AUSTRALIA("Australia", "en-AU", "AU", "AU:en"),
    CANADA("Canada", "en-CA", "CA", "CA:en"),
    IRELAND("Ireland", "en-IE", "IE", "IE:en"),
    SINGAPORE("Singapore", "en-SG", "SG", "SG:en"),
    SOUTH_AFRICA("South Africa", "en-ZA", "ZA", "ZA:en"),
    NEW_ZEALAND("New Zealand", "en-NZ", "NZ", "NZ:en")
}

/**
 * Live food / nutrition news from Google News RSS (no key needed). The user picks the topic and country edition,
 * and the choice is saved on the phone. The last good result for each choice is cached, so news also shows offline.
 * [facts] are built in and always work offline.
 */
object NewsRepository {
    var topic by mutableStateOf(NewsTopic.ALL)
        private set
    var region by mutableStateOf(NewsRegion.WORLD)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    fun loadChoice(context: Context) {
        val p = prefs(context)
        topic = NewsTopic.values().firstOrNull { it.name == p.getString("news_topic", null) } ?: NewsTopic.ALL
        region = NewsRegion.values().firstOrNull { it.name == p.getString("news_region", null) } ?: NewsRegion.WORLD
    }

    fun choose(context: Context, t: NewsTopic = topic, r: NewsRegion = region) {
        topic = t
        region = r
        prefs(context).edit().putString("news_topic", t.name).putString("news_region", r.name).apply()
    }

    val facts = listOf(
        "Fibre-rich diets are linked to a lower risk of heart disease and type 2 diabetes. Beans, oats, fruit and vegetables are great sources.",
        "Vitamin C helps your body absorb iron from plant foods, so squeeze lemon over lentils or spinach.",
        "Cooking carrots makes their beta-carotene easier for your body to absorb.",
        "The WHO suggests keeping free sugars under 10% of daily energy, and ideally under 5%.",
        "Adults are advised to eat less than 5 g of salt a day, which is about 2 g of sodium.",
        "Oats contain beta-glucan, a fibre that can help lower LDL (bad) cholesterol.",
        "Fermented foods like yogurt, kefir and kimchi contain live microbes that may support gut health.",
        "Berries get their colour from anthocyanins, plant pigments that act as antioxidants.",
        "Potassium helps balance sodium and blood pressure. Bananas, potatoes, beans and spinach are rich in it.",
        "Fullness signals take around 20 minutes to build up, so eating slowly can help you stop at the right amount.",
        "Whole grains keep the bran and germ, so they have more fibre and minerals than refined grains.",
        "Dark leafy greens are among the best sources of vitamin K and folate.",
        "Your body makes vitamin D from sunlight. Few foods contain it: oily fish, eggs and fortified milk are the main ones.",
        "Plant proteins such as lentils, chickpeas and tofu can cover protein needs when you vary them through the day.",
        "Olive oil is rich in monounsaturated fats and polyphenols and is a staple of the Mediterranean diet.",
        "One kilocalorie (kcal) is about 4.18 kilojoules (kJ). 'Calories' on labels usually means kcal.",
        "Short sleep can raise hunger hormones, which is one reason tired people often crave sugary food.",
        "Iodine from fish, dairy or iodised salt is needed to make thyroid hormones.",
        "Tomatoes are botanically a fruit, and cooking them makes the antioxidant lycopene easier to absorb.",
        "Even mild dehydration can affect concentration and mood, so keep water close.",
        "Comparing Nutri-Score grades (A to E) is a quick way to choose between similar packaged products."
    )

    private fun cacheKey(t: NewsTopic, r: NewsRegion) = "news_cache_${t.name}_${r.name}"

    fun cached(context: Context, t: NewsTopic = topic, r: NewsRegion = region): List<NewsItem> = try {
        val a = JSONArray(prefs(context).getString(cacheKey(t, r), "[]"))
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            NewsItem(o.getString("t"), o.optString("s"), o.getString("l"), o.optString("d"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun save(context: Context, t: NewsTopic, r: NewsRegion, items: List<NewsItem>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("t", it.title).put("s", it.source).put("l", it.link).put("d", it.time)) }
        prefs(context).edit().putString(cacheKey(t, r), a.toString()).apply()
    }

    private fun feedUrl(t: NewsTopic, r: NewsRegion): String {
        val q = URLEncoder.encode("(${t.query}) when:7d", "UTF-8")
        return "https://news.google.com/rss/search?q=$q&hl=${r.hl}&gl=${r.gl}&ceid=${r.ceid}"
    }

    /** Downloads fresh headlines for the chosen topic and country. Returns the cached ones if the phone is offline. */
    suspend fun refresh(context: Context, t: NewsTopic = topic, r: NewsRegion = region): List<NewsItem> = withContext(Dispatchers.IO) {
        val fresh = runCatching { parse(download(feedUrl(t, r))) }.getOrDefault(emptyList())
        if (fresh.isNotEmpty()) {
            save(context, t, r, fresh)
            fresh
        } else {
            cached(context, t, r)
        }
    }

    private fun download(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 6_000
            c.readTimeout = 8_000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) FreshPlate")
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** "2 h ago", "3 d ago" from an RSS date such as "Wed, 25 Nov 2026 14:00:00 GMT". */
    private fun ago(pubDate: String): String = try {
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.ENGLISH)
        val mins = (System.currentTimeMillis() - (fmt.parse(pubDate)?.time ?: return "")) / 60_000
        when {
            mins < 1 -> "just now"
            mins < 60 -> "$mins min ago"
            mins < 60 * 24 -> "${mins / 60} h ago"
            else -> "${mins / (60 * 24)} d ago"
        }
    } catch (_: Exception) {
        ""
    }

    private fun parse(xml: String): List<NewsItem> {
        val out = mutableListOf<NewsItem>()
        val seen = HashSet<String>()
        val p = Xml.newPullParser()
        p.setInput(StringReader(xml))
        var inItem = false
        var title = ""
        var link = ""
        var source = ""
        var date = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> { inItem = true; title = ""; link = ""; source = ""; date = "" }
                    "title" -> if (inItem) title = p.nextText().trim()
                    "link" -> if (inItem) link = p.nextText().trim()
                    "source" -> if (inItem) source = p.nextText().trim()
                    "pubDate" -> if (inItem) date = p.nextText().trim()
                }
                XmlPullParser.END_TAG -> if (p.name == "item" && inItem) {
                    inItem = false
                    var t = title
                    var s = source
                    // Google News titles look like "Headline - Publisher".
                    val cut = t.lastIndexOf(" - ")
                    if (cut > 10) {
                        if (s.isEmpty()) s = t.substring(cut + 3)
                        t = t.substring(0, cut)
                    }
                    if (t.isNotBlank() && link.startsWith("http") && seen.add(t.lowercase().take(60))) out.add(NewsItem(t, s, link, ago(date)))
                }
            }
            ev = p.next()
        }
        return out.take(25)
    }
}

// =====================================================================
// NewsScreen.kt
// =====================================================================

/**
 * Food news page: the user picks a topic (chips) and a country edition (menu).
 * Tapping a headline opens the article inside the app (WebView) - the external browser is never used.
 */
@Composable
fun NewsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(NewsRepository.cached(context)) }
    var loading by remember { mutableStateOf(true) }
    var offline by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<NewsItem?>(null) }
    var regionMenu by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    val topic = NewsRepository.topic
    val region = NewsRepository.region

    // Runs on open, whenever the user changes topic or country, and on refresh.
    LaunchedEffect(topic, region, reload) {
        items = NewsRepository.cached(context, topic, region)
        loading = true
        val fresh = NewsRepository.refresh(context, topic, region)
        offline = fresh.isEmpty()
        if (fresh.isNotEmpty()) items = fresh
        loading = false
    }

    val article = open
    if (article != null) {
        ArticleReader(article, onClose = { open = null })
        return
    }

    BackHandler { onBack() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("Food news", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                Text("Live from around the world", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            IconButton(onClick = { reload++ }) { Icon(Icons.Default.Refresh, "Refresh") }
        }

        // Country / edition picker
        Box(Modifier.padding(horizontal = 16.dp)) {
            OutlinedButton(onClick = { regionMenu = true }) {
                Icon(Icons.Default.Public, null)
                Spacer(Modifier.width(8.dp))
                Text(region.label)
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                NewsRegion.values().forEach { r ->
                    DropdownMenuItem(
                        text = { Text(r.label) },
                        onClick = { NewsRepository.choose(context, r = r); regionMenu = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // Topic picker - swipe sideways, tap to swap what you read
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NewsTopic.values().forEach { t ->
                FilterChip(
                    selected = t == topic,
                    onClick = { NewsRepository.choose(context, t = t) },
                    label = { Text(t.label) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        if (offline && items.isNotEmpty()) {
            Text(
                "You are offline - showing the last news saved on this phone.",
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
            )
        }

        if (items.isEmpty() && !loading) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "No news yet. Check your internet connection and tap refresh.",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items) { n ->
                    FpCard(Modifier.fillMaxWidth().clickable { open = n }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                n.title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface,
                                maxLines = 4, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                listOf(n.source, n.time).filter { it.isNotBlank() }.joinToString("  ·  "),
                                style = MaterialTheme.typography.bodySmall, color = scheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

/** In-app article reader. Back goes to the previous page inside the article first, then returns to the list. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ArticleReader(item: NewsItem, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var progress by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var web by remember { mutableStateOf<WebView?>(null) }

    BackHandler {
        val w = web
        if (w != null && w.canGoBack()) w.goBack() else onClose()
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Close article") }
            Column(Modifier.weight(1f)) {
                Text(
                    item.source.ifBlank { "Article" }, style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(item.title, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (loading) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    // Keeps every link (including Google News redirects) inside this WebView.
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) { loading = true }
                        override fun onPageFinished(view: WebView?, url: String?) { loading = false }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                    }
                    loadUrl(item.link)
                    web = this
                }
            },
            onRelease = { it.stopLoading(); it.destroy(); web = null }
        )
    }
}
