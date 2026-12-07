@file:kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.freshplate

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

// =====================================================================
// MainActivity.kt
// =====================================================================

const val APP_VERSION = "v4"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { setTaskDescription(android.app.ActivityManager.TaskDescription("FreshPlate AI")) } catch (_: Throwable) {}
        enableEdgeToEdge()
        // Keyboard: the window must RESIZE (not pan), otherwise the chat bar floats far above the keyboard.
        @Suppress("DEPRECATION")
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        GeminiConfig.load(applicationContext)
        NutritionRepository.init(applicationContext)
        AiConfig.load(applicationContext)
        Lang.init(applicationContext)
        AuthManager.load(applicationContext)
        ThemeSettings.load(applicationContext)
        ProfileData.load(applicationContext)
        setContent {
            FreshPlateTheme {
                FreshPlateApp()
            }
        }
    }
}

private val dailyTips = listOf(
    "Drinking water before meals can help you feel fuller.",
    "Aim for around 30 g of fibre a day from vegetables, fruit, legumes and whole grains.",
    "Unsaturated fats (olive oil, nuts, avocado, oily fish) are better for your heart than saturated fats.",
    "A short walk after eating helps keep blood sugar steady.",
    "Check the sodium on packaged food: more than 600 mg per 100 g is high."
)

private const val SCREEN_RESULT = 100
private const val SCREEN_ACCOUNT = 101
private const val SCREEN_NEWS = 102
private const val SCREEN_IDENTIFY = 104
private const val SCREEN_LANG = 103
private const val SCREEN_ICON = 105

// ---------------------------------------------------------------- App shell

@Composable
fun FreshPlateApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val store = remember { AppStore(context.applicationContext) }
    // Kept here so the loaded model and the conversation survive tab switches.
    val llama = remember { LlamaEngine(context.applicationContext) }
    // Warm up Llama in the background right when the app opens (not only when you open the Llama tab).
    LaunchedEffect(Unit) { llama.prepare() }
    val chatMessages = remember { mutableStateListOf<ChatMsg>() }
    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState()

    var tab by remember { mutableStateOf(0) }
    var state by remember { mutableStateOf<ScanState>(ScanState.Idle) }
    // How the current result was found: shown as a label on the result screen.
    var how by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var showAccount by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var showNews by remember { mutableStateOf(false) }
    var showLang by remember { mutableStateOf(false) }
    var showIcons by remember { mutableStateOf(false) }
    var identifyUri by remember { mutableStateOf<Uri?>(null) }
    val photoToken = remember { intArrayOf(0) }

    // Sign-in screen first (or "Continue as guest").
    if (AuthManager.needsAuth) {
        AuthScreen()
        return
    }

    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasCamera = it }

    LaunchedEffect(state) {
        val s = state
        // The quick on-device result is replaced by the AI one a moment later; only save the final one.
        if (s is ScanState.Success) store.addHistory(s.nutrition)
    }

    BackHandler(enabled = state !is ScanState.Idle) { photoToken[0]++; state = ScanState.Idle }
    BackHandler(enabled = state is ScanState.Idle && identifyUri != null) { identifyUri = null }
    BackHandler(enabled = state is ScanState.Idle && showAccount) { showAccount = false }
    BackHandler(enabled = state is ScanState.Idle && showNews) { showNews = false }
    BackHandler(enabled = state is ScanState.Idle && showLang) { showLang = false }
    BackHandler(enabled = state is ScanState.Idle && showIcons) { showIcons = false }
    BackHandler(enabled = state is ScanState.Idle && !showAccount && !showNews && !showLang && !showIcons && tab != 0) { tab = 0 }

    fun go(t: Int) {
        if ((t == 1 || t == 2) && !hasCamera) permissionLauncher.launch(Manifest.permission.CAMERA)
        tab = t
        showAccount = false
        showNews = false
        showLang = false
        showIcons = false
        identifyUri = null
        photoToken[0]++
        state = ScanState.Idle
    }

    fun analysePhoto(uri: Uri) {
        how = "Identified from a photo"
        photoUri = uri
        val my = ++photoToken[0]
        state = ScanState.Loading(
            if (NutritionRepository.aiAvailable) "Analyzing your photo with AI…" else "Recognizing on your phone…"
        )
        scope.launch {
            // 1) Shrink the photo once (fast), then start the AI and the on-device recognizer AT THE SAME TIME.
            val bmp = FastScan.loadBitmap(context, uri)
            if (my != photoToken[0]) return@launch
            if (bmp == null) {
                state = ScanState.Failure("Could not read the photo. Please try again.")
                return@launch
            }
            val ai = if (AiConfig.anyActive) {
                async(Dispatchers.IO) { runCatching { FastScan.askPhoto(bmp) } }
            } else null

            if (ai == null) {
                // No AI key (or offline use): the on-device answer, or the online food database as a second chance.
                val quick = FastScan.local(bmp)
                if (my != photoToken[0]) return@launch
                if (quick != null) {
                    state = quick.copy(notice = "INFO:On-device guess (works offline, can be wrong). Add an AI key in Account > Advanced for accurate answers.")
                } else {
                    state = ScanState.Loading("Searching online food data…")
                    val full = identifyFood(context, uri)
                    if (my == photoToken[0]) state = full
                }
                return@launch
            }

            // With AI on, the on-device guess is NOT shown first: a wrong early guess is worse than waiting a few seconds.
            state = ScanState.Loading("Analyzing your photo with AI… (usually 3 to 6 seconds)")
            val result = ai.await()
            if (my != photoToken[0]) return@launch
            val answer = result.getOrNull()
            if (answer is ScanState.Failure && answer.message.contains("doesn't look like food")) {
                // Not food: identify whatever it is instead of giving up.
                Identify.preset = FastScan.lastItem?.let { Identify.fromItem(it) }
                state = ScanState.Idle
                identifyUri = uri
            } else if (answer != null) {
                state = answer
            } else {
                // AI failed (quota, offline...): fall back to the phone, and say why.
                val why = result.exceptionOrNull()?.message ?: "The AI is busy right now."
                val quick = FastScan.local(bmp)
                if (my != photoToken[0]) return@launch
                state = if (quick != null) {
                    quick.copy(notice = "INFO:$why Showing a quick on-device guess instead (works offline, can be wrong).")
                } else {
                    val fallback = identifyFood(context, uri)
                    if (fallback is ScanState.Success) fallback.copy(notice = "INFO:$why Showing the best available result.")
                    else ScanState.Failure(why, (fallback as? ScanState.Failure)?.candidates ?: emptyList())
                }
            }
        }
    }

    fun analyseCode(raw: String, wantQr: Boolean) {
        val text = raw.trim()
        how = if (wantQr) "Scanned with QR code" else "Scanned with barcode"
        val looksLikeProductCode = text.length in 8..14 && text.all { it.isDigit() }
        if (looksLikeProductCode) {
            photoUri = null
            val seen = store.history.firstOrNull { it.source.contains(text) }
            if (seen != null) {
                state = ScanState.Success(seen, notice = "INFO:Loaded from your saved scans (works offline).")
                return
            }
            state = ScanState.Loading("Looking up barcode $text…")
            scope.launch {
                state = NutritionRepository.lookupAnyBarcode(text)
            }
        } else if (wantQr) {
            state = ScanState.RawQr(text)
        } else {
            state = ScanState.Failure("This barcode (\"$text\") is not a standard product code (EAN/UPC).")
        }
    }

    fun search(q: String, source: SearchSource, keepPhoto: Boolean) {
        how = "Found by searching"
        if (!keepPhoto) photoUri = null
        val useAi = AiConfig.anyActive && (source == SearchSource.AI || (source != SearchSource.FAST && q.trim().contains(' ')))
        state = ScanState.Loading(
            if (useAi) "Asking AI about \"$q\"…" else "Searching nutrition data for \"$q\"…"
        )
        scope.launch {
            if (useAi) {
                val ai = withContext(Dispatchers.IO) { runCatching { FastScan.askText(q) } }
                val n = ai.getOrNull()
                if (n != null) { state = ScanState.Success(n); return@launch }
                // AI failed: use the food databases / built-in table instead, and say why.
                val why = ai.exceptionOrNull()?.message ?: "unknown error"
                val r = NutritionRepository.searchFood(q, SearchSource.FAST)
                state = r.fold(
                    onSuccess = { ScanState.Success(it, notice = "INFO:AI did not answer ($why). Showing database result.") },
                    onFailure = { ScanState.Failure("AI did not answer ($why).") }
                )
                return@launch
            }
            val r = NutritionRepository.searchFood(q, source)
            state = r.fold(
                onSuccess = { ScanState.Success(it) },
                onFailure = { ScanState.Failure(it.message ?: "Search failed.") }
            )
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r -> r.data?.data?.let { analysePhoto(it) } }

    fun openOtherSources() {
        // Google Photos, Files and other sources, chosen from the phone's own picker.
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        galleryLauncher.launch(pick)
    }
    val mediaPermission = if (android.os.Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
    else Manifest.permission.READ_EXTERNAL_STORAGE
    val mediaPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) showGallery = true else openOtherSources()
    }
    if (showGallery) {
        LocalPhotoPicker(
            onPick = { showGallery = false; analysePhoto(it) },
            onOther = { showGallery = false; openOtherSources() },
            onDismiss = { showGallery = false }
        )
    }

    val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    Scaffold(
        bottomBar = {
            if (!imeOpen) NavigationBar {
                val items: List<Triple<String, ImageVector, Int>> = listOf(
                    Triple("Home", Icons.Default.Home, 0),
                    Triple("Photo", Icons.Default.CameraAlt, 1),
                    Triple("Scan", Icons.Default.QrCodeScanner, 2),
                    Triple("Compare", Icons.Default.CompareArrows, 3),
                    Triple("Llama", Icons.AutoMirrored.Filled.Chat, 4),
                    Triple("Profile", Icons.Default.Person, 5)
                )
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = tab == index && state is ScanState.Idle,
                        onClick = { go(index) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).statusBarsPadding().imePadding().fillMaxSize()) {
            run {
                val screen = if (state !is ScanState.Idle) SCREEN_RESULT else if (identifyUri != null) SCREEN_IDENTIFY else if (showAccount) SCREEN_ACCOUNT else if (showNews) SCREEN_NEWS else if (showLang) SCREEN_LANG else if (showIcons) SCREEN_ICON else tab
                when (screen) {
                    SCREEN_RESULT -> ResultScreen(
                        how = how,
                        state = state,
                        photoUri = photoUri,
                        store = store,
                        onBack = { photoToken[0]++; state = ScanState.Idle },
                        onSearch = { q, src -> search(q, src, keepPhoto = true) }
                    )
                    SCREEN_IDENTIFY -> {
                        val idUri = identifyUri
                        if (idUri != null) IdentifyScreen(idUri, onBack = { identifyUri = null })
                    }
                    SCREEN_ACCOUNT -> AccountScreen(store, onBack = { showAccount = false })
                    SCREEN_NEWS -> NewsScreen(onBack = { showNews = false })
                    SCREEN_LANG -> LanguageScreen(onBack = { showLang = false })
                    SCREEN_ICON -> IconScreen(onBack = { showIcons = false })
                    0 -> HomeScreen(
                        store = store,
                        onSearch = { q, src -> search(q, src, keepPhoto = false) },
                        onOpen = { how = "From your saved scans"; state = ScanState.Success(it) },
                        onGo = { go(it) },
                        onAccount = { go(5) },
                        onLanguage = { showLang = true },
                        onIcons = { showIcons = true },
                        listState = homeListState,
                        onNews = { showNews = true }
                    )
                    1 -> PhotoScreen(
                        hasCamera = hasCamera,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onPhoto = { analysePhoto(it) },
                        onError = { state = ScanState.Failure(it) },
                        onGallery = {
                            if (ContextCompat.checkSelfPermission(context, mediaPermission) == PackageManager.PERMISSION_GRANTED) showGallery = true
                            else mediaPermLauncher.launch(mediaPermission)
                        }
                    )
                    2 -> ScannerScreen(
                        hasCamera = hasCamera,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onCode = { raw, qr -> analyseCode(raw, qr) }
                    )
                    3 -> CompareScreen()
                    4 -> LlamaChatScreen(llama, chatMessages, store)
                    5 -> AccountScreen(store, onBack = { tab = 0 })
                    else -> {}
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Home

@Composable
fun HomeScreen(
    store: AppStore,
    onSearch: (String, SearchSource) -> Unit,
    onOpen: (Nutrition) -> Unit,
    onGo: (Int) -> Unit,
    onAccount: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    onNews: () -> Unit = {},
    onLanguage: () -> Unit = {},
    onIcons: () -> Unit = {}
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val todayKcal = store.todayEntries().sumOf { it.kcal }
    val goal = store.goalKcal
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear recent scans?") },
            text = { Text("This removes the list of recent scans from the Home screen. Your food diary is not affected.") },
            confirmButton = { TextButton(onClick = { store.clearHistory(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HomeHeaderWithIcon(onLanguage, onIcons)
        }

        item {
            NewsAndFacts(onOpenNews = onNews)
        }

        item {
            Staggered(1) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Look up any food", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = query, onValueChange = { query = it },
                                placeholder = { Text("e.g. banana, pad thai, oat milk") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    if (query.isNotBlank()) onSearch(query, SearchSource.AUTO)
                                })
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { if (query.isNotBlank()) onSearch(query, SearchSource.AUTO) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(56.dp)
                            ) { Icon(Icons.Default.Search, contentDescription = "Search") }
                        }
                        val suggestions = remember(query) { if (query.trim().length >= 2) LocalFoods.suggest(query, 8) else emptyList() }
                        if (suggestions.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestions.forEach { sug ->
                                    Row(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(scheme.secondaryContainer)
                                            .clickable { query = sug; onSearch(sug, SearchSource.AUTO) }
                                            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FoodThumb(sug, 34.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(sug, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (NutritionRepository.aiAvailable) {
                            TextButton(onClick = { if (query.isNotBlank()) onSearch(query, SearchSource.AI) }) {
                                Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ask AI for an estimate")
                            }
                        } else {
                            Text(
                                "Tip: add a free AI key in Account > Advanced for accurate AI answers.",
                                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Staggered(3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { SwapsCard() }
            }
        }

        if (store.favorites.isNotEmpty()) {
            item {
                Text("Favourites", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            }
            items(store.favorites.take(8)) { n ->
                FpCard(Modifier.fillMaxWidth(), onClick = { onOpen(n) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        FoodThumb(n.name, 44.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(n.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
                            Text(
                                "${n.calories?.roundToInt() ?: "?"} kcal per 100 g",
                                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1
                            )
                        }
                        GradeChip(n.grade, n.score)
                    }
                }
            }
        }

        if (store.history.isNotEmpty()) {
            item {
                Staggered(4) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent scans", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.weight(1f))
                        TextButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Default.Delete, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }
            items(store.history.take(6)) { n ->
                Staggered(5) {
                    FpCard(Modifier.fillMaxWidth(), onClick = { onOpen(n) }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            FoodThumb(n.name, 44.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(n.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
                                Text(
                                    "${n.calories?.roundToInt() ?: "?"} kcal per 100 g · ${if (n.estimated) "AI estimate" else n.brand}",
                                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            GradeChip(n.grade, n.score)
                        }
                    }
                }
            }
        }

        item {
            Staggered(7) {
                OutlinedButton(
                    onClick = {
                        val uri = "https://www.google.com/maps/search/?api=1&query=${Uri.encode("healthy restaurants near me")}".toUri()
                        try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) {}
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Map, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Healthy restaurants near me")
                }
            }
        }
    }
}

@Composable
private fun WaterCard(store: AppStore) {
    val scheme = MaterialTheme.colorScheme
    val blue = Color(0xFF3F7FE0)
    FpCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WaterDrop, null, tint = blue)
                Spacer(Modifier.width(8.dp))
                Text("Water today", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.weight(1f))
                Text("${store.waterToday} / ${store.waterGoal} glasses", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            val progress by animateFloatAsState(
                (store.waterToday.toFloat() / store.waterGoal).coerceIn(0f, 1f), tween(220), label = "water"
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                color = blue, trackColor = scheme.surfaceContainerHighest
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { store.addWater(-1) }, enabled = store.waterToday > 0, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Remove, null)
                }
                Button(onClick = { store.addWater(1) }, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add a glass")
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Camera helpers

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    imageCapture: ImageCapture? = null,
    analyzer: ImageAnalysis.Analyzer? = null,
    onCamera: ((androidx.camera.core.Camera) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, imageCapture, analyzer) {
        val future = ProcessCameraProvider.getInstance(context)
        val bound = mutableListOf<UseCase>()
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)
                bound.add(preview)
                if (imageCapture != null) bound.add(imageCapture)
                if (analyzer != null) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor, analyzer)
                    bound.add(analysis)
                }
                provider.unbindAll()
                val cam = provider.bindToLifecycle(
                    lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, *bound.toTypedArray()
                )
                onCamera?.invoke(cam)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            // Only unbind what this screen bound, so a screen switching in isn't affected.
            try { future.get().unbind(*bound.toTypedArray()) } catch (_: Exception) {}
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { executor.shutdown() } }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
fun PermissionNeeded(text: String, onRequest: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRequest) { Text("Grant camera permission") }
        }
    }
}

/** Round, see-through green button used on the camera screens. */
@Composable
fun GlassCircle(
    size: androidx.compose.ui.unit.Dp,
    on: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val green = Color(0xFF2EE66B)
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(green.copy(alpha = if (on) 0.55f else 0.22f))
            .border(1.5.dp, green.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

// ---------------------------------------------------------------- Local photo picker

private fun queryLocalPhotos(c: Context): List<Uri> {
    val out = ArrayList<Uri>()
    val base = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    try {
        c.contentResolver.query(
            base, arrayOf(android.provider.MediaStore.Images.Media._ID), null, null,
            "${android.provider.MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cur ->
            val idCol = cur.getColumnIndexOrThrow(android.provider.MediaStore.Images.Media._ID)
            while (cur.moveToNext() && out.size < 1500) out.add(android.content.ContentUris.withAppendedId(base, cur.getLong(idCol)))
        }
    } catch (_: Exception) {
    }
    return out
}

/** Shows the photos that are on this phone (newest first) in a large grid. Google Photos is one tap away. */
@Composable
fun LocalPhotoPicker(onPick: (Uri) -> Unit, onOther: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val photos by produceState<List<Uri>>(emptyList()) { value = withContext(Dispatchers.IO) { queryLocalPhotos(context) } }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                    Text("Photos on this phone", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOther) { Text("Google Photos / more") }
                }
                if (photos.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No photos found on this phone.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(photos.size) { i ->
                            androidx.compose.foundation.Image(
                                painter = rememberAsyncImagePainter(photos[i]),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.aspectRatio(1f).clickable { onPick(photos[i]) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Photo tab

@Composable
fun PhotoScreen(
    hasCamera: Boolean,
    onRequestPermission: () -> Unit,
    onPhoto: (Uri) -> Unit,
    onError: (String) -> Unit,
    onGallery: () -> Unit
) {
    val context = LocalContext.current
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }

    if (!hasCamera) {
        PermissionNeeded("Camera permission is needed to photograph food.", onRequestPermission)
        return
    }

    Box(Modifier.fillMaxSize()) {
        CameraPreview(Modifier.fillMaxSize(), imageCapture = imageCapture)

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircle(size = 72.dp, onClick = {
                val file = File(context.cacheDir, "food_${System.currentTimeMillis()}.jpg")
                imageCapture.takePicture(
                    ImageCapture.OutputFileOptions.Builder(file).build(),
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            onPhoto(Uri.fromFile(file))
                        }

                        override fun onError(exception: ImageCaptureException) {
                            onError("Could not take the photo: ${exception.message}")
                        }
                    }
                ) 
            }) { Icon(Icons.Default.CameraAlt, "Capture", tint = Color.White, modifier = Modifier.size(32.dp)) }
            GlassCircle(size = 72.dp, onClick = onGallery) {
                Icon(Icons.Default.Image, "Gallery", tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- Barcode / QR tab

@androidx.annotation.OptIn(ExperimentalGetImage::class)
class CodeAnalyzer(
    private val wantQr: () -> Boolean,
    private val onCode: (String, Boolean) -> Unit
) : ImageAnalysis.Analyzer {
    // Only the formats we use: scanning fewer formats makes detection noticeably faster.
    private val scanner = BarcodeScanning.getClient(
        com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39, Barcode.FORMAT_QR_CODE
            ).build()
    )
    private val locked = AtomicBoolean(false)

    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null || locked.get()) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val qr = wantQr()
                val hit = barcodes.firstOrNull {
                    it.rawValue != null && ((it.format == Barcode.FORMAT_QR_CODE) == qr)
                }
                if (hit != null && locked.compareAndSet(false, true)) {
                    onCode(hit.rawValue!!, qr)
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}

// ScannerScreen (barcode / QR tab) now lives in ScannerStyles.kt


class IconItem(val name: String, val emoji: String, val bg: Long)

/** The 100 launcher icons. Index 0 is the original app icon, 1..100 are these. */
object IconCatalog {
    val items: List<IconItem> = listOf(
        IconItem("Apple", "🍎", 0xFFFFF3E0),
        IconItem("Banana", "🍌", 0xFFE8F5E9),
        IconItem("Grapes", "🍇", 0xFFE3F2FD),
        IconItem("Watermelon", "🍉", 0xFFFCE4EC),
        IconItem("Orange", "🍊", 0xFFF3E5F5),
        IconItem("Lemon", "🍋", 0xFFFFFDE7),
        IconItem("Pineapple", "🍍", 0xFFE0F7FA),
        IconItem("Mango", "🥭", 0xFFFBE9E7),
        IconItem("Peach", "🍑", 0xFFEDE7F6),
        IconItem("Cherries", "🍒", 0xFFF1F8E9),
        IconItem("Strawberry", "🍓", 0xFF2E7D32),
        IconItem("Blueberries", "🫐", 0xFF1565C0),
        IconItem("Kiwi", "🥝", 0xFFC62828),
        IconItem("Tomato", "🍅", 0xFF6A1B9A),
        IconItem("Coconut", "🥥", 0xFFEF6C00),
        IconItem("Avocado", "🥑", 0xFF00695C),
        IconItem("Aubergine", "🍆", 0xFF283593),
        IconItem("Potato", "🥔", 0xFFAD1457),
        IconItem("Carrot", "🥕", 0xFF4E342E),
        IconItem("Corn", "🌽", 0xFF37474F),
        IconItem("Chilli", "🌶️", 0xFFFFF3E0),
        IconItem("Pepper", "🫑", 0xFFE8F5E9),
        IconItem("Cucumber", "🥒", 0xFFE3F2FD),
        IconItem("Greens", "🥬", 0xFFFCE4EC),
        IconItem("Broccoli", "🥦", 0xFFF3E5F5),
        IconItem("Garlic", "🧄", 0xFFFFFDE7),
        IconItem("Onion", "🧅", 0xFFE0F7FA),
        IconItem("Mushroom", "🍄", 0xFFFBE9E7),
        IconItem("Peanuts", "🥜", 0xFFEDE7F6),
        IconItem("Chestnut", "🌰", 0xFFF1F8E9),
        IconItem("Bread", "🍞", 0xFF2E7D32),
        IconItem("Croissant", "🥐", 0xFF1565C0),
        IconItem("Baguette", "🥖", 0xFFC62828),
        IconItem("Pretzel", "🥨", 0xFF6A1B9A),
        IconItem("Bagel", "🥯", 0xFFEF6C00),
        IconItem("Pancakes", "🥞", 0xFF00695C),
        IconItem("Waffle", "🧇", 0xFF283593),
        IconItem("Cheese", "🧀", 0xFFAD1457),
        IconItem("Meat", "🍖", 0xFF4E342E),
        IconItem("Chicken", "🍗", 0xFF37474F),
        IconItem("Steak", "🥩", 0xFFFFF3E0),
        IconItem("Bacon", "🥓", 0xFFE8F5E9),
        IconItem("Burger", "🍔", 0xFFE3F2FD),
        IconItem("Fries", "🍟", 0xFFFCE4EC),
        IconItem("Pizza", "🍕", 0xFFF3E5F5),
        IconItem("Hot dog", "🌭", 0xFFFFFDE7),
        IconItem("Sandwich", "🥪", 0xFFE0F7FA),
        IconItem("Taco", "🌮", 0xFFFBE9E7),
        IconItem("Burrito", "🌯", 0xFFEDE7F6),
        IconItem("Pita", "🥙", 0xFFF1F8E9),
        IconItem("Falafel", "🧆", 0xFF2E7D32),
        IconItem("Egg", "🥚", 0xFF1565C0),
        IconItem("Fried egg", "🍳", 0xFFC62828),
        IconItem("Paella", "🥘", 0xFF6A1B9A),
        IconItem("Stew", "🍲", 0xFFEF6C00),
        IconItem("Bowl", "🥣", 0xFF00695C),
        IconItem("Salad", "🥗", 0xFF283593),
        IconItem("Popcorn", "🍿", 0xFFAD1457),
        IconItem("Butter", "🧈", 0xFF4E342E),
        IconItem("Bento", "🍱", 0xFF37474F),
        IconItem("Rice cracker", "🍘", 0xFFFFF3E0),
        IconItem("Rice ball", "🍙", 0xFFE8F5E9),
        IconItem("Rice", "🍚", 0xFFE3F2FD),
        IconItem("Curry", "🍛", 0xFFFCE4EC),
        IconItem("Noodles", "🍜", 0xFFF3E5F5),
        IconItem("Spaghetti", "🍝", 0xFFFFFDE7),
        IconItem("Sweet potato", "🍠", 0xFFE0F7FA),
        IconItem("Oden", "🍢", 0xFFFBE9E7),
        IconItem("Sushi", "🍣", 0xFFEDE7F6),
        IconItem("Shrimp", "🍤", 0xFFF1F8E9),
        IconItem("Fish cake", "🍥", 0xFF2E7D32),
        IconItem("Mooncake", "🥮", 0xFF1565C0),
        IconItem("Dango", "🍡", 0xFFC62828),
        IconItem("Dumpling", "🥟", 0xFF6A1B9A),
        IconItem("Fortune cookie", "🥠", 0xFFEF6C00),
        IconItem("Takeaway", "🥡", 0xFF00695C),
        IconItem("Crab", "🦀", 0xFF283593),
        IconItem("Lobster", "🦞", 0xFFAD1457),
        IconItem("Prawn", "🦐", 0xFF4E342E),
        IconItem("Squid", "🦑", 0xFF37474F),
        IconItem("Oyster", "🦪", 0xFFFFF3E0),
        IconItem("Ice cream", "🍦", 0xFFE8F5E9),
        IconItem("Shaved ice", "🍧", 0xFFE3F2FD),
        IconItem("Sundae", "🍨", 0xFFFCE4EC),
        IconItem("Donut", "🍩", 0xFFF3E5F5),
        IconItem("Cookie", "🍪", 0xFFFFFDE7),
        IconItem("Cake", "🎂", 0xFFE0F7FA),
        IconItem("Shortcake", "🍰", 0xFFFBE9E7),
        IconItem("Cupcake", "🧁", 0xFFEDE7F6),
        IconItem("Pie", "🥧", 0xFFF1F8E9),
        IconItem("Chocolate", "🍫", 0xFF2E7D32),
        IconItem("Candy", "🍬", 0xFF1565C0),
        IconItem("Lollipop", "🍭", 0xFFC62828),
        IconItem("Custard", "🍮", 0xFF6A1B9A),
        IconItem("Honey", "🍯", 0xFFEF6C00),
        IconItem("Milk", "🥛", 0xFF00695C),
        IconItem("Coffee", "☕", 0xFF283593),
        IconItem("Green tea", "🍵", 0xFFAD1457),
        IconItem("Juice box", "🧃", 0xFF4E342E),
        IconItem("Bubble tea", "🧋", 0xFF37474F)
    )
}

/**
 * Icons are drawn in code (emoji on a coloured square), so no icon image files are needed.
 * Tapping an icon asks the launcher to add it to the home screen as a shortcut that opens FreshPlate.
 */
object IconChanger {
    private const val PREF = "app_icon"

    fun current(context: Context): Int =
        context.getSharedPreferences("freshplate", Context.MODE_PRIVATE).getInt(PREF, 0)

    private fun draw(emoji: String, bg: Long): android.graphics.Bitmap {
        val size = 432 // adaptive icon canvas: 108 dp at 4x
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(bg.toInt())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 190f
            textAlign = android.graphics.Paint.Align.CENTER
        }
        c.drawText(emoji, size / 2f, size / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
        return bmp
    }

    /** Remembers the choice and asks the launcher to pin it. Returns false if the launcher cannot pin shortcuts. */
    fun addToHome(context: Context, index: Int): Boolean {
        context.getSharedPreferences("freshplate", Context.MODE_PRIVATE).edit().putInt(PREF, index).apply()
        if (!androidx.core.content.pm.ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val item = IconCatalog.items.getOrNull(index - 1)
        val bmp = draw(item?.emoji ?: "\uD83C\uDF7D\uFE0F", item?.bg ?: 0xFF2E7D32)
        val intent = android.content.Intent(context, MainActivity::class.java).setAction(android.content.Intent.ACTION_MAIN)
        val info = androidx.core.content.pm.ShortcutInfoCompat.Builder(context, "fp_icon_$index")
            .setShortLabel("FreshPlate")
            .setLongLabel("FreshPlate AI")
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithAdaptiveBitmap(bmp))
            .setIntent(intent)
            .build()
        return androidx.core.content.pm.ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }
}

@Composable
fun IconScreen(onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    var current by remember { mutableStateOf(IconChanger.current(context)) }

    fun pick(i: Int) {
        try {
            val ok = IconChanger.addToHome(context, i)
            current = i
            android.widget.Toast.makeText(
                context,
                if (ok) "Confirm the shortcut when your phone asks, and the icon appears on your home screen."
                else "Your launcher cannot add home-screen shortcuts.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        } catch (e: Throwable) {
            android.widget.Toast.makeText(context, "Could not add the icon: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("App icon", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, fontWeight = FontWeight.Bold)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(84.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Pick any of the 100 icons to add it to your home screen as a shortcut that opens FreshPlate. You can add as many as you like.",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
                )
            }
            item {
                IconTile("Original", "\uD83C\uDF7D\uFE0F", 0xFF2E7D32, current == 0) { pick(0) }
            }
            items(IconCatalog.items.size) { i ->
                val ic = IconCatalog.items[i]
                IconTile(ic.name, ic.emoji, ic.bg, current == i + 1) { pick(i + 1) }
            }
        }
    }
}

@Composable
private fun IconTile(name: String, emoji: String, bg: Long, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(68.dp).clip(RoundedCornerShape(18.dp)).background(Color(bg))
                .border(if (selected) BorderStroke(3.dp, scheme.primary) else BorderStroke(0.dp, Color.Transparent), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(emoji, fontSize = 34.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (selected) "$name ✓" else name, style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant, maxLines = 1, textAlign = TextAlign.Center
        )
    }
}

// =====================================================================
// FreshTheme.kt
// =====================================================================

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF0B3D12),
    secondary = Color(0xFF00796B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00332D),
    tertiary = Color(0xFFEF6C00),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7FBF4),
    onBackground = Color(0xFF181C18),
    surface = Color(0xFFF7FBF4),
    onSurface = Color(0xFF181C18),
    surfaceVariant = Color(0xFFDDE5DA),
    onSurfaceVariant = Color(0xFF424A41),
    outline = Color(0xFF727971),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5EC),
    surfaceContainer = Color(0xFFE9F0E6),
    surfaceContainerHigh = Color(0xFFE3EAE0),
    surfaceContainerHighest = Color(0xFFDDE5DA)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF81C784),
    onPrimary = Color(0xFF003A0B),
    primaryContainer = Color(0xFF1B5E20),
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF00332D),
    secondaryContainer = Color(0xFF004D40),
    onSecondaryContainer = Color(0xFFB2DFDB),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF4A2800),
    background = Color(0xFF101410),
    onBackground = Color(0xFFE1E4DD),
    surface = Color(0xFF101410),
    onSurface = Color(0xFFE1E4DD),
    surfaceVariant = Color(0xFF2E362D),
    onSurfaceVariant = Color(0xFFC2CBBF),
    outline = Color(0xFF8B948A),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF0B0F0B),
    surfaceContainerLow = Color(0xFF181D18),
    surfaceContainer = Color(0xFF1C221C),
    surfaceContainerHigh = Color(0xFF262C26),
    surfaceContainerHighest = Color(0xFF313731)
)

/** "Dark": true black (good on OLED screens). "Auto" uses the softer charcoal DarkColors when the phone is dark. */
private val BlackColors = DarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceVariant = Color(0xFF1F1F1F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0C0C),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceContainerHighest = Color(0xFF262626)
)

private val Sans = FontFamily.SansSerif

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"), LIGHT("Light"), DARK("Dark"), GLASS("Glass")
}

/** App colour the user can pick in Profile > Appearance. */
enum class AccentColor(val label: String, val light: Color, val lightOn: Color, val lightContainer: Color, val lightOnContainer: Color,
                       val dark: Color, val darkOn: Color, val darkContainer: Color, val darkOnContainer: Color) {
    GREEN("Green", Color(0xFF2E7D32), Color.White, Color(0xFFC8E6C9), Color(0xFF0B3D12), Color(0xFF81C784), Color(0xFF003A0B), Color(0xFF1B5E20), Color(0xFFC8E6C9)),
    BLUE("Blue", Color(0xFF1565C0), Color.White, Color(0xFFD3E4FF), Color(0xFF001C3B), Color(0xFF90CAF9), Color(0xFF00315C), Color(0xFF0D47A1), Color(0xFFD3E4FF)),
    PURPLE("Purple", Color(0xFF6A1B9A), Color.White, Color(0xFFF0DBFF), Color(0xFF2B0040), Color(0xFFCE93D8), Color(0xFF3F0058), Color(0xFF4A148C), Color(0xFFF0DBFF)),
    ORANGE("Orange", Color(0xFFE65100), Color.White, Color(0xFFFFDBC8), Color(0xFF3A1200), Color(0xFFFFB74D), Color(0xFF4A2800), Color(0xFFBF360C), Color(0xFFFFDBC8)),
    PINK("Pink", Color(0xFFC2185B), Color.White, Color(0xFFFFD9E3), Color(0xFF3E001D), Color(0xFFF48FB1), Color(0xFF5D0030), Color(0xFF880E4F), Color(0xFFFFD9E3)),
    TEAL("Teal", Color(0xFF00796B), Color.White, Color(0xFFB2DFDB), Color(0xFF00201C), Color(0xFF80CBC4), Color(0xFF00332D), Color(0xFF004D40), Color(0xFFB2DFDB))
}

enum class TextSize(val label: String, val scale: Float) {
    SMALL("Small", 0.9f), DEFAULT("Default", 1.0f), LARGE("Large", 1.15f), XLARGE("Extra large", 1.3f)
}

/** Everything the user picked in Profile > Appearance. Saved on the phone. */
object ThemeSettings {
    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var accent by mutableStateOf(AccentColor.GREEN)
        private set
    var textSize by mutableStateOf(TextSize.DEFAULT)
        private set
    /** Android 12+ only: use the colours of the phone's wallpaper. */
    var dynamic by mutableStateOf(false)
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("freshplate", Context.MODE_PRIVATE)

    fun load(context: Context) {
        val p = prefs(context)
        mode = ThemeMode.values().firstOrNull { it.name == p.getString("theme", null) } ?: ThemeMode.SYSTEM
        accent = AccentColor.values().firstOrNull { it.name == p.getString("accent", null) } ?: AccentColor.GREEN
        textSize = TextSize.values().firstOrNull { it.name == p.getString("text_size", null) } ?: TextSize.DEFAULT
        dynamic = p.getBoolean("dynamic", false) && Build.VERSION.SDK_INT >= 31
    }

    fun set(context: Context, m: ThemeMode) { mode = m; prefs(context).edit().putString("theme", m.name).apply() }
    fun setAccent(context: Context, a: AccentColor) { accent = a; prefs(context).edit().putString("accent", a.name).apply() }
    fun setTextSize(context: Context, t: TextSize) { textSize = t; prefs(context).edit().putString("text_size", t.name).apply() }
    fun setDynamic(context: Context, on: Boolean) { dynamic = on && Build.VERSION.SDK_INT >= 31; prefs(context).edit().putBoolean("dynamic", dynamic).apply() }

    fun reset(context: Context) {
        mode = ThemeMode.SYSTEM; accent = AccentColor.GREEN; textSize = TextSize.DEFAULT; dynamic = false
        prefs(context).edit().remove("theme").remove("accent").remove("text_size").remove("dynamic").apply()
    }
}

/**
 * "Glass": a dark, colourful backdrop with frosted, see-through cards and thin light edges, in the spirit of
 * Apple's glass look. (Real background blur is not used; the glass effect comes from translucency.)
 */
private val GlassColors = darkColorScheme(
    primary = Color(0xFF6EE7B0),
    onPrimary = Color(0xFF00351D),
    primaryContainer = Color(0x4D6EE7B0),
    onPrimaryContainer = Color(0xFFE6FFF3),
    secondary = Color(0xFF64D2FF),
    onSecondary = Color(0xFF00334A),
    secondaryContainer = Color(0x4064D2FF),
    onSecondaryContainer = Color(0xFFE3F6FF),
    tertiary = Color(0xFFFFB86B),
    onTertiary = Color(0xFF4A2800),
    background = Color.Transparent,
    onBackground = Color(0xFFF5F7FA),
    surface = Color.Transparent,
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0x24FFFFFF),
    onSurfaceVariant = Color(0xBFFFFFFF),
    outline = Color(0x66FFFFFF),
    outlineVariant = Color(0x33FFFFFF),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xB3A3263A),
    onErrorContainer = Color(0xFFFFE3E6),
    surfaceContainerLowest = Color(0x14FFFFFF),
    surfaceContainerLow = Color(0x24FFFFFF),
    surfaceContainer = Color(0x33FFFFFF),
    surfaceContainerHigh = Color(0xF21D2150),
    surfaceContainerHighest = Color(0x47FFFFFF)
)

private fun ColorScheme.withAccent(a: AccentColor, dark: Boolean): ColorScheme =
    if (dark) copy(primary = a.dark, onPrimary = a.darkOn, primaryContainer = a.darkContainer, onPrimaryContainer = a.darkOnContainer)
    else copy(primary = a.light, onPrimary = a.lightOn, primaryContainer = a.lightContainer, onPrimaryContainer = a.lightOnContainer)

@Composable
fun FreshPlateTheme(content: @Composable () -> Unit) {
    val mode = ThemeSettings.mode
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.GLASS -> true
    }
    val useDynamic = ThemeSettings.dynamic && Build.VERSION.SDK_INT >= 31 && mode != ThemeMode.GLASS
    val scheme = when {
        mode == ThemeMode.GLASS -> GlassColors.withAccent(ThemeSettings.accent, true).copy(primaryContainer = GlassColors.primaryContainer, onPrimaryContainer = GlassColors.onPrimaryContainer)
        useDynamic -> {
            val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (mode == ThemeMode.DARK) base.copy(background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0C0C0C), surfaceContainer = Color(0xFF141414)) else base
        }
        mode == ThemeMode.DARK -> BlackColors.withAccent(ThemeSettings.accent, true)
        dark -> DarkColors.withAccent(ThemeSettings.accent, true)
        else -> LightColors.withAccent(ThemeSettings.accent, false)
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * ThemeSettings.textSize.scale)) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            val backdrop = if (mode == ThemeMode.GLASS) {
                Modifier
                    .background(Brush.linearGradient(listOf(Color(0xFF1A1250), Color(0xFF0B3C5D), Color(0xFF0E5E55))))
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        drawCircle(Brush.radialGradient(listOf(Color(0x80FF5EA8), Color.Transparent), Offset(w * 0.95f, h * 0.08f), w * 0.8f), w * 0.8f, Offset(w * 0.95f, h * 0.08f))
                        drawCircle(Brush.radialGradient(listOf(Color(0x7000D4FF), Color.Transparent), Offset(w * 0.05f, h * 0.92f), w * 0.9f), w * 0.9f, Offset(w * 0.05f, h * 0.92f))
                        drawCircle(Brush.radialGradient(listOf(Color(0x728E5CFF), Color.Transparent), Offset(w * 0.1f, h * 0.4f), w * 0.7f), w * 0.7f, Offset(w * 0.1f, h * 0.4f))
                    }
            } else Modifier.background(scheme.background)
            Box(Modifier.fillMaxSize().then(backdrop)) { content() }
        }
    }
}

// =====================================================================
// UiComponents.kt
// =====================================================================

fun gradeColor(grade: String): Color = when (grade) {
    "Excellent" -> Color(0xFF2E9E44)
    "Good" -> Color(0xFFEF8A00)
    else -> Color(0xFFD64545)
}

/** Card with the app's rounded look. Pass onClick to make it tappable. */
@Composable
fun FpCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = ThemeSettings.mode == ThemeMode.GLASS
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val shape = RoundedCornerShape(if (glass) 26.dp else 20.dp)
    // Glass look: see-through card with a thin light edge.
    val border = if (glass) androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.30f)) else null
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors, border = border, content = content)
    } else {
        Card(modifier = modifier, shape = shape, colors = colors, border = border, content = content)
    }
}

/** Kept for compatibility: shows its content immediately (no per-item animation, so lists scroll smoothly). */
@Composable
fun Staggered(index: Int, content: @Composable () -> Unit) {
    content()
}

/** Animated circular progress with text in the middle. */
@Composable
fun ProgressRing(
    fraction: Float,
    centerText: String,
    color: Color,
    diameter: Dp = 88.dp,
    subText: String? = null
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        anim.animateTo(fraction.coerceIn(0f, 1f), tween(200, easing = FastOutSlowInEasing))
    }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = diameter.toPx() * 0.11f
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color, startAngle = -90f, sweepAngle = 360f * anim.value, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerText, style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subText != null) {
                Text(
                    subText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** A label + value row with a bar that grows to [fraction] (0..1). */
@Composable
fun NutrientBar(label: String, valueText: String, fraction: Float, color: Color) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateFloatAsState(
        targetValue = if (go) fraction.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "bar"
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                valueText, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier.fillMaxWidth(shown).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color)
            )
        }
    }
}

@Composable
fun GradeChip(grade: String, score: Int) {
    val c = gradeColor(grade)
    Surface(color = c.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
        Text(
            "$score · $grade", color = c, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun TypingDots(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "dots")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(3) { i ->
            val a by inf.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse, initialStartOffset = StartOffset(i * 160)),
                label = "dot$i"
            )
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = a))
            )
        }
    }
}

private val loadingFruits = listOf("🍎", "🍌", "🍇", "🍊", "🍓", "🍉", "🍍", "🥭", "🍒", "🥝", "🍑", "🍋")

@Composable
fun LoadingView(@Suppress("UNUSED_PARAMETER") message: String) {
    val inf = rememberInfiniteTransition(label = "load")
    val scale by inf.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    // A different fruit every second.
    var fruit by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            fruit = (fruit + 1) % loadingFruits.size
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(96.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.Crossfade(targetState = fruit, animationSpec = tween(300), label = "fruit") { i ->
                    Text(loadingFruits[i], fontSize = 44.sp)
                }
            }
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(Modifier.width(170.dp))
        }
    }
}

// =====================================================================
// HomeExtras.kt
// =====================================================================

/** Greeting row at the top of Home. The button on the right opens the language list (Profile is now in the bottom bar). */
@Composable
fun HomeHeader(onLanguage: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    val first = AuthManager.name.trim().substringBefore(' ')
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (first.isNotEmpty()) "$greeting, $first" else greeting,
                style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface
            )
            Text("What are you eating today?", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        // Language button: shows the current language name in its own script (not translated)
        Row(
            Modifier.clip(RoundedCornerShape(26.dp)).background(scheme.surfaceContainer).clickable(onClick = onLanguage)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Translate, "Language", tint = scheme.primary)
            Spacer(Modifier.width(6.dp))
            androidx.compose.material3.Text(
                Lang.all.firstOrNull { it.name == Lang.current }?.native ?: "English",
                style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1
            )
        }
    }
}

/** Latest food and nutrition headlines (online) with the last ones cached for offline, plus a built-in science fact. */
@Composable
fun NewsAndFacts(onOpenNews: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var items by remember { mutableStateOf(NewsRepository.cached(context)) }
    var index by remember { mutableIntStateOf(0) }
    val fact = remember { NewsRepository.facts.random() }

    LaunchedEffect(Unit) {
        NewsRepository.loadChoice(context)
        items = NewsRepository.cached(context)
        val fresh = NewsRepository.refresh(context)
        if (fresh.isNotEmpty()) {
            items = fresh
            index = 0
        }
    }
    // Auto-advance, but restart the timer whenever the user swipes (index changes) so it never fights the swipe.
    LaunchedEffect(items.size, index) {
        if (items.size > 1) {
            delay(8000)
            index = (index + 1) % items.size
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (items.isNotEmpty()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(scheme.primary, scheme.secondary)))
                    .pointerInput(items.size) {
                        var dx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dx = 0f },
                            onDragEnd = {
                                val n = items.size
                                if (n > 1) {
                                    if (dx < -50f) index = (index + 1) % n
                                    else if (dx > 50f) index = (index - 1 + n) % n
                                }
                            },
                            onHorizontalDrag = { change, amount -> change.consume(); dx += amount }
                        )
                    }
                    .clickable { onOpenNews() }
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        "LATEST FOOD & NUTRITION NEWS", color = scheme.onPrimary.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimatedContent(
                        targetState = index % items.size,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
                        label = "news"
                    ) { i ->
                        val item = items[i]
                        Column(Modifier.fillMaxWidth().height(112.dp)) {
                            Text(
                                item.title, color = scheme.onPrimary, style = MaterialTheme.typography.titleLarge,
                                maxLines = 4, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(item.source, color = scheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items.indices.take(12).forEach { i ->
                            Box(
                                Modifier.size(if (i == index % items.size) 18.dp else 6.dp, 6.dp)
                                    .background(Color.White.copy(alpha = if (i == index % items.size) 0.95f else 0.45f), RoundedCornerShape(3.dp))
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Swipe  ·  Tap to read", color = scheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        FpCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = scheme.tertiary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Nutrition science fact", style = MaterialTheme.typography.titleSmall, color = scheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(fact, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                }
            }
        }
    }
}

// =====================================================================
// DiaryScreen.kt
// =====================================================================

@Composable
fun DiaryScreen(store: AppStore) {
    val scheme = MaterialTheme.colorScheme
    val entries = store.todayEntries()
    val kcal = entries.sumOf { it.kcal }
    val protein = entries.sumOf { it.protein }
    val carbs = entries.sumOf { it.carbs }
    val fat = entries.sumOf { it.fat }
    val goal = store.goalKcal
    val dateText = remember_date()
    var showAdd by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customKcal by remember { mutableStateOf("") }

    // Last 7 days of calories
    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val week = (6 downTo 0).map { off ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -off) }
        val key = dayFmt.format(cal.time)
        labelFmt.format(cal.time) to store.diary.filter { dayFmt.format(Date(it.time)) == key }.sumOf { it.kcal }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Quick add") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(customName, { customName = it }, label = { Text("What did you eat?") }, singleLine = true)
                    OutlinedTextField(
                        customKcal, { customKcal = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Calories (kcal)") }, singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val k = customKcal.toDoubleOrNull()
                    if (customName.isNotBlank() && k != null) {
                        store.addDiary(
                            Nutrition(
                                name = customName.trim(), brand = "Custom entry", isVeg = null, calories = k,
                                protein = 0.0, carbs = 0.0, fat = 0.0, saturatedFat = null, fiber = null, sugar = null,
                                sodiumMg = null, potassiumMg = null, servingGrams = 100.0, score = 50, grade = "Good",
                                verdict = "", source = "Entered by you"
                            ), 100.0
                        )
                        customName = ""; customKcal = ""; showAdd = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Staggered(0) {
                Column {
                    Text("Today's diary", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    Text(dateText, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
        }

        item {
            Staggered(1) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(
                                fraction = (kcal / goal).toFloat(),
                                centerText = "${kcal.roundToInt()}",
                                color = if (kcal > goal) Color(0xFFD64545) else scheme.primary,
                                diameter = 110.dp,
                                subText = "kcal"
                            )
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (kcal > goal) "${(kcal - goal).roundToInt()} kcal over your goal"
                                    else "${(goal - kcal).roundToInt()} kcal left",
                                    style = MaterialTheme.typography.titleMedium, color = scheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Daily goal", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { store.setGoal(goal - 100) }) {
                                        Icon(Icons.Default.Remove, "Lower goal", tint = scheme.onSurface)
                                    }
                                    Text("$goal", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                    IconButton(onClick = { store.setGoal(goal + 100) }) {
                                        Icon(Icons.Default.Add, "Raise goal", tint = scheme.onSurface)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        NutrientBar("Protein", "${protein.roundToInt()} g", (protein / 50.0).toFloat(), Color(0xFF2E9E44))
                        NutrientBar("Carbohydrates", "${carbs.roundToInt()} g", (carbs / 275.0).toFloat(), Color(0xFF3F7FE0))
                        NutrientBar("Fat", "${fat.roundToInt()} g", (fat / 78.0).toFloat(), Color(0xFF9B59B6))
                    }
                }
            }
        }

        item {
            Staggered(2) {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Last 7 days", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Spacer(Modifier.height(10.dp))
                        val maxV = maxOf(week.maxOf { it.second }, goal.toDouble())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                            week.forEach { (label, total) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (total > 0) "${total.roundToInt()}" else "", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    Box(
                                        Modifier.width(22.dp).height(((total / maxV) * 80).coerceAtLeast(3.0).dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (total > goal) Color(0xFFD64545) else scheme.primary.copy(alpha = if (total > 0) 1f else 0.25f))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Quick add (type any food and calories)")
                        }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Staggered(2) {
                    Text(
                        "Nothing logged yet. Scan or search a food and tap \"Add to diary\".",
                        style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item {
                Text("Eaten today", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            }
            items(entries.asReversed()) { e ->
                FpCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text(
                                "${e.grams.roundToInt()} g · ${e.kcal.roundToInt()} kcal · P ${e.protein.roundToInt()} · C ${e.carbs.roundToInt()} · F ${e.fat.roundToInt()}",
                                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { store.removeDiary(e) }) {
                            Icon(Icons.Default.Delete, "Remove", tint = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun remember_date(): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())

// =====================================================================
// Features.kt
// =====================================================================

// ------------------------------------------------------------------ Food pictures from the internet

/** Finds a plain photo of a food (no brand labels or packaging) on Wikipedia. Needs internet; results are remembered. */
object FoodImages {
    private val cache = ConcurrentHashMap<String, String>()
    private val missing = ConcurrentHashMap.newKeySet<String>()

    private fun get(params: String): String? {
        val c = URL("https://en.wikipedia.org/w/api.php?action=query&format=json&redirects=1&prop=pageimages&piprop=thumbnail&pithumbsize=500&$params")
            .openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        c.setRequestProperty("User-Agent", "FreshPlateAI/1.0 (student project)")
        val text = c.inputStream.bufferedReader().use { it.readText() }
        val pages = JSONObject(text).optJSONObject("query")?.optJSONObject("pages") ?: return null
        val it = pages.keys()
        var best: String? = null
        var bestIndex = Int.MAX_VALUE
        while (it.hasNext()) {
            val p = pages.getJSONObject(it.next())
            val src = p.optJSONObject("thumbnail")?.optString("source")
            if (!src.isNullOrBlank() && p.optInt("index", 0) < bestIndex) { best = src; bestIndex = p.optInt("index", 0) }
        }
        return best
    }

    private val bitmaps = ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()

    /** Downloads the picture with a proper User-Agent (Wikimedia refuses the default one). Blocking: run off the main thread. */
    fun bitmap(url: String): androidx.compose.ui.graphics.ImageBitmap? {
        bitmaps[url]?.let { return it }
        return try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 10000
            c.setRequestProperty("User-Agent", "FreshPlateAI/1.0 (student project)")
            val bmp = c.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } ?: return null
            val ib = bmp.asImageBitmap()
            if (bitmaps.size > 60) bitmaps.clear()
            bitmaps[url] = ib
            ib
        } catch (_: Exception) {
            null
        }
    }

    /** Blocking call: run it off the main thread. */
    fun find(name: String): String? {
        val key = name.lowercase().trim()
        if (key.length < 2) return null
        cache[key]?.let { return it }
        if (key in missing) return null
        val enc = URLEncoder.encode(key, "UTF-8")
        val found = try {
            get("titles=" + URLEncoder.encode(key.replaceFirstChar { it.titlecase() }, "UTF-8"))
                ?: get("generator=search&gsrlimit=3&gsrnamespace=0&gsrsearch=$enc+food")
        } catch (_: Exception) {
            return null   // offline: try again next time
        }
        if (found != null) cache[key] = found else missing.add(key)
        return found
    }
}

/** A picture from the internet (url given as text) or from the phone (Uri). */
@Composable
fun AnyFoodImage(model: Any?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Fit) {
    if (model is String) {
        val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, model) {
            value = withContext(Dispatchers.IO) { FoodImages.bitmap(model) }
        }
        val b = bmp
        if (b != null) Image(bitmap = b, contentDescription = null, modifier = modifier, contentScale = contentScale)
    } else if (model != null) {
        Image(painter = rememberAsyncImagePainter(model), contentDescription = null, modifier = modifier, contentScale = contentScale)
    }
}

/** Small picture of a food, from the internet. Shows a plate while loading or when none exists. */
@Composable
fun FoodThumb(name: String, size: Dp = 40.dp) {
    val url by produceState<String?>(null, name) { value = withContext(Dispatchers.IO) { FoodImages.find(name) } }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val u = url
        androidx.compose.material3.Text("\uD83C\uDF7D\uFE0F")
        if (u != null) AnyFoodImage(u, Modifier.size(size), ContentScale.Crop)
    }
}

// ------------------------------------------------------------------ Feature 1: compare two foods

internal class Metric(val label: String, val get: (Nutrition) -> Double?, val unit: String, val decimals: Int, val better: Boolean?, val color: Color)

internal val METRICS = listOf(
    Metric("Calories", { n -> n.calories }, "kcal", 0, false, Color(0xFFEF8A00)),
    Metric("Protein", { n -> n.protein }, "g", 1, true, Color(0xFF2E9E44)),
    Metric("Carbohydrates", { n -> n.carbs }, "g", 1, null, Color(0xFF3F7FE0)),
    Metric("Sugars", { n -> n.sugar }, "g", 1, false, Color(0xFFD64545)),
    Metric("Fat", { n -> n.fat }, "g", 1, null, Color(0xFF9B59B6)),
    Metric("Saturated fat", { n -> n.saturatedFat }, "g", 1, false, Color(0xFFD64545)),
    Metric("Fibre", { n -> n.fiber }, "g", 1, true, Color(0xFF2E9E44)),
    Metric("Sodium", { n -> n.sodiumMg }, "mg", 0, false, Color(0xFFD64545)),
    Metric("Potassium", { n -> n.potassiumMg }, "mg", 0, true, Color(0xFF3F7FE0))
)

private const val CMP_KEY = "compare_history"

private fun loadCompareHistory(context: android.content.Context): List<Pair<String, String>> = try {
    val arr = org.json.JSONArray(context.getSharedPreferences("freshplate", android.content.Context.MODE_PRIVATE).getString(CMP_KEY, "[]"))
    (0 until arr.length()).map { i -> arr.getJSONArray(i).let { it.getString(0) to it.getString(1) } }
} catch (_: Exception) {
    emptyList()
}

private fun saveCompareHistory(context: android.content.Context, list: List<Pair<String, String>>) {
    try {
        val arr = org.json.JSONArray()
        list.forEach { (x, y) -> arr.put(org.json.JSONArray().put(x).put(y)) }
        context.getSharedPreferences("freshplate", android.content.Context.MODE_PRIVATE).edit().putString(CMP_KEY, arr.toString()).apply()
    } catch (_: Exception) {
    }
}

internal fun fmtV(v: Double?, m: Metric): String =
    if (v == null) "—" else (if (m.decimals == 0) v.roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", v)) + " " + m.unit

/** Food name suggestions while typing, with a small picture each (same list as the Home search bar). */
@Composable
private fun SuggestRow(query: String, onPick: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val q = query.trim()
    val list = remember(q) { if (q.length >= 2) LocalFoods.suggest(q, 8).filter { !it.equals(q, ignoreCase = true) } else emptyList() }
    if (list.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEach { sug ->
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(scheme.secondaryContainer)
                        .clickable { onPick(sug) }
                        .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FoodThumb(sug, 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(sug, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer)
                }
            }
        }
    }
}

@Composable
fun CompareScreen() {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var na by remember { mutableStateOf<Nutrition?>(null) }
    var nb by remember { mutableStateOf<Nutrition?>(null) }
    var active by remember { mutableStateOf(0) }            // which food box is being typed in (for suggestions)
    var perServing by remember { mutableStateOf(false) }   // true = each food's own typical serving
    var grams by remember { mutableStateOf(100f) }
    var gramsText by remember { mutableStateOf("100") }
    var sliderMax by remember { mutableStateOf(1000f) }      // grows when you reach the end: no upper limit
    fun setGrams(v: Float, fromText: Boolean = false) {
        val g = v.coerceAtLeast(1f)
        grams = g
        perServing = false
        if (g >= sliderMax * 0.95f) sliderMax = g * 1.6f
        if (!fromText) gramsText = g.roundToInt().toString()
    }
    val history = remember { androidx.compose.runtime.mutableStateListOf<Pair<String, String>>().apply { addAll(loadCompareHistory(context)) } }
    val good = Color(0xFF2E9E44)

    fun run(first: String = a, second: String = b) {
        if (first.isBlank() || second.isBlank() || loading) return
        focus.clearFocus()
        a = first; b = second
        loading = true; error = null; na = null; nb = null
        scope.launch {
            val ra = NutritionRepository.searchFood(first, SearchSource.FAST)
            val rb = NutritionRepository.searchFood(second, SearchSource.FAST)
            na = ra.getOrNull(); nb = rb.getOrNull()
            if (na == null || nb == null) {
                error = "Could not find " + listOfNotNull(if (na == null) "\"$first\"" else null, if (nb == null) "\"$second\"" else null).joinToString(" and ") +
                        ". Try a simpler name."
            } else {
                history.removeAll { h -> h.first.equals(first, true) && h.second.equals(second, true) }
                history.add(0, first.trim() to second.trim())
                while (history.size > 8) history.removeAt(history.size - 1)
                saveCompareHistory(context, history.toList())
            }
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Compare two foods", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, fontWeight = FontWeight.Bold)
            Text("Type two foods and see which one is the better choice.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        item {
            FpCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = a, onValueChange = { a = it }, singleLine = true, label = { Text("First food") },
                        placeholder = { Text("e.g. white rice") },
                        modifier = Modifier.fillMaxWidth().onFocusChanged { st -> if (st.isFocused) active = 1 },
                        shape = RoundedCornerShape(16.dp)
                    )
                    if (active == 1) SuggestRow(a) { a = it; active = 0; focus.clearFocus() }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(1.dp).background(scheme.outlineVariant))
                        androidx.compose.material3.Surface(
                            color = Color(0xFF2E9E44).copy(alpha = 0.16f), shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                "\u2694\uFE0F  VS  \u2694\uFE0F", color = Color(0xFF2E9E44), fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        Box(Modifier.weight(1f).height(1.dp).background(scheme.outlineVariant))
                    }
                    OutlinedTextField(
                        value = b, onValueChange = { b = it }, singleLine = true, label = { Text("Second food") },
                        placeholder = { Text("e.g. brown rice") },
                        modifier = Modifier.fillMaxWidth().onFocusChanged { st -> if (st.isFocused) active = 2 },
                        shape = RoundedCornerShape(16.dp)
                    )
                    if (active == 2) SuggestRow(b) { b = it; active = 0; focus.clearFocus() }
                    Button(
                        onClick = { run() }, enabled = a.isNotBlank() && b.isNotBlank() && !loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)
                    ) { Text(if (loading) "Comparing…" else "Compare") }

                    if (history.isNotEmpty()) {
                        Text("Recent comparisons", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            history.toList().forEach { (hx, hy) ->
                                FilterChip(selected = false, onClick = { run(hx, hy) }, label = { Text("$hx vs $hy") })
                            }
                        }
                        androidx.compose.material3.TextButton(onClick = { history.clear(); saveCompareHistory(context, emptyList()) }) { Text("Clear recent") }
                    }
                }
            }
        }
        error?.let { msg -> item { Text(msg, color = scheme.error, style = MaterialTheme.typography.bodyMedium) } }

        val x = na
        val y = nb
        if (x != null && y != null) {
            val gx = if (perServing) x.servingGrams else grams.toDouble()
            val gy = if (perServing) y.servingGrams else grams.toDouble()
            val fx = gx / 100.0
            val fy = gy / 100.0

            // wins
            var winsX = 0
            var winsY = 0
            METRICS.forEach { m ->
                val vx = m.get(x)?.times(fx); val vy = m.get(y)?.times(fy)
                if (m.better != null && vx != null && vy != null && vx != vy) {
                    if ((vx > vy) == m.better) winsX++ else winsY++
                }
            }
            val overall = when {
                x.score > y.score -> x
                y.score > x.score -> y
                winsX > winsY -> x
                winsY > winsX -> y
                else -> null
            }

            // header with photos + score rings
            item {
                FpCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
                        listOf(x, y).forEachIndexed { i, f ->
                            if (i == 1) Text("vs", color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 40.dp))
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                FoodThumb(f.name, 84.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(f.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                ProgressRing(fraction = f.score / 100f, centerText = "${f.score}", color = gradeColor(f.grade), diameter = 64.dp)
                                Text(f.grade, style = MaterialTheme.typography.labelLarge, color = gradeColor(f.grade))
                            }
                        }
                    }
                }
            }

            // winner banner
            item {
                androidx.compose.material3.Surface(color = good.copy(alpha = 0.16f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("\uD83C\uDFC6", fontSize = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp))
                        Text(
                            if (overall != null) "Better overall: ${overall.name}" else "It's a tie",
                            style = MaterialTheme.typography.titleMedium, color = good, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${x.name} wins $winsX nutrients · ${y.name} wins $winsY",
                            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
                        )
                    }
                }
            }

            // portion switch + table with bars
            item {
                FpCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Portion", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.weight(1f))
                            Text(
                                if (perServing) "One serving each" else "${grams.roundToInt()} g",
                                style = MaterialTheme.typography.titleMedium, color = good, fontWeight = FontWeight.Bold
                            )
                        }
                        androidx.compose.material3.Slider(
                            value = grams.coerceIn(1f, sliderMax), onValueChange = { setGrams(it) }, valueRange = 1f..sliderMax
                        )
                        OutlinedTextField(
                            value = gramsText,
                            onValueChange = { t ->
                                val d = t.filter { ch -> ch.isDigit() }.take(7)
                                gramsText = d
                                d.toFloatOrNull()?.let { setGrams(it, fromText = true) }
                            },
                            singleLine = true, label = { Text("Type any amount (grams)") },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !perServing && grams.roundToInt() == 100, onClick = { setGrams(100f) }, label = { Text("100 g") })
                            FilterChip(selected = !perServing && grams.roundToInt() == 250, onClick = { setGrams(250f) }, label = { Text("250 g") })
                            FilterChip(selected = perServing, onClick = { perServing = true }, label = { Text("One serving each") })
                        }
                        if (perServing) {
                            Text("${x.name}: ${gx.roundToInt()} g · ${y.name}: ${gy.roundToInt()} g", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(12.dp))
                        METRICS.forEach { m ->
                            val vx = m.get(x)?.times(fx)
                            val vy = m.get(y)?.times(fy)
                            val xWins = m.better != null && vx != null && vy != null && vx != vy && ((vx > vy) == m.better)
                            val yWins = m.better != null && vx != null && vy != null && vx != vy && ((vy > vx) == m.better)
                            val top = maxOf(vx ?: 0.0, vy ?: 0.0).takeIf { it > 0.0 } ?: 1.0
                            val fracX = ((vx ?: 0.0) / top).toFloat().coerceIn(0.04f, 1f)
                            val fracY = ((vy ?: 0.0) / top).toFloat().coerceIn(0.04f, 1f)
                            fun barColor(win: Boolean, lose: Boolean) = when {
                                win -> good
                                lose -> scheme.outline.copy(alpha = 0.55f)
                                else -> m.color
                            }
                            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(fmtV(vx, m), modifier = Modifier.weight(1f), color = if (xWins) good else scheme.onSurface,
                                        fontWeight = if (xWins) FontWeight.Bold else FontWeight.Normal)
                                    Text(m.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                    Text(fmtV(vy, m), modifier = Modifier.weight(1f), color = if (yWins) good else scheme.onSurface,
                                        fontWeight = if (yWins) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth().height(8.dp)) {
                                    Box(Modifier.weight(1f).fillMaxSize()) {
                                        Box(Modifier.fillMaxWidth(fracX).fillMaxSize().align(Alignment.CenterEnd)
                                            .clip(RoundedCornerShape(4.dp)).background(barColor(xWins, yWins)))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Box(Modifier.weight(1f).fillMaxSize()) {
                                        Box(Modifier.fillMaxWidth(fracY).fillMaxSize().align(Alignment.CenterStart)
                                            .clip(RoundedCornerShape(4.dp)).background(barColor(yWins, xWins)))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Green = the better value for that nutrient. Bars show the size of each value.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
            }

            // what stands out
            val insights = ArrayList<String>()
            listOf("Calories" to false, "Sugars" to false, "Saturated fat" to false, "Sodium" to false, "Protein" to true, "Fibre" to true).forEach { (label, higher) ->
                val m = METRICS.first { it.label == label }
                val vx = m.get(x)?.times(fx); val vy = m.get(y)?.times(fy)
                if (vx != null && vy != null && vx > 0 && vy > 0) {
                    val diff = kotlin.math.abs(vx - vy) / maxOf(vx, vy)
                    if (diff >= 0.15) {
                        val winner = if (higher == (vx > vy)) x.name else y.name
                        val pct = (diff * 100).roundToInt()
                        insights += if (higher) "$winner has $pct% more ${label.lowercase()}." else "$winner is $pct% lower in ${label.lowercase()}."
                    }
                }
            }
            if (insights.isNotEmpty()) {
                item {
                    FpCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("What stands out", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                            Spacer(Modifier.height(6.dp))
                            insights.take(4).forEach { line ->
                                Text("•  $line", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            // share
            item {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        val portion = if (perServing) "per serving" else "per ${grams.roundToInt()} g"
                        scope.launch {
                            try {
                                val bmp = withContext(Dispatchers.IO) {
                                    val px = FoodImages.find(x.name)?.let { FoodImages.bitmap(it)?.asAndroidBitmap() }
                                    val py = FoodImages.find(y.name)?.let { FoodImages.bitmap(it)?.asAndroidBitmap() }
                                    CompareImage.render(x, y, fx, fy, portion, overall?.name, winsX, winsY, insights, px, py)
                                }
                                ReportShare.shareBitmapPng(context, bmp, "FreshPlate_comparison.png", "FreshPlate AI comparison: ${x.name} vs ${y.name}")
                            } catch (e: Throwable) {
                                android.widget.Toast.makeText(context, "Could not share: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)
                ) {
                    androidx.compose.material3.Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share comparison")
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Feature 2: healthier swaps (AI)

private const val SWAPS_KEY = "swaps_history"

private fun loadSwapHistory(context: android.content.Context): List<Pair<String, List<Pair<String, String>>>> = try {
    val arr = org.json.JSONArray(context.getSharedPreferences("freshplate", android.content.Context.MODE_PRIVATE).getString(SWAPS_KEY, "[]"))
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        val sw = o.getJSONArray("swaps")
        o.getString("food") to (0 until sw.length()).map { k -> sw.getJSONObject(k).let { it.getString("name") to it.optString("why") } }
    }
} catch (_: Exception) {
    emptyList()
}

private fun saveSwapHistory(context: android.content.Context, list: List<Pair<String, List<Pair<String, String>>>>) {
    try {
        val arr = org.json.JSONArray()
        list.forEach { (food, swaps) ->
            arr.put(JSONObject().put("food", food).put("swaps", org.json.JSONArray().also { a ->
                swaps.forEach { (n, w) -> a.put(JSONObject().put("name", n).put("why", w)) }
            }))
        }
        context.getSharedPreferences("freshplate", android.content.Context.MODE_PRIVATE).edit().putString(SWAPS_KEY, arr.toString()).apply()
    } catch (_: Exception) {
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SwapsCard() {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val fieldRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var food by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var swaps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var shownFor by remember { mutableStateOf("") }
    val history = remember { androidx.compose.runtime.mutableStateListOf<Pair<String, List<Pair<String, String>>>>().apply { addAll(loadSwapHistory(context)) } }

    fun clearSearch() {
        food = ""; swaps = emptyList(); error = null; shownFor = ""
    }

    fun ask() {
        val q = food.trim()
        if (q.isEmpty() || loading) return
        focus.clearFocus()   // hides the keyboard so the results are visible
        loading = true; error = null; swaps = emptyList(); shownFor = q
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val prompt = "Suggest 3 healthier everyday swaps for this food: \"$q\". Each swap must be a real, common food that can replace it. " +
                            "Reply with ONLY a JSON object: {\"swaps\": [{\"name\": \"short food name\", \"why\": \"one short sentence with a concrete nutritional reason\"}]}"
                    val j = AiConfig.call(org.json.JSONArray().put(JSONObject().put("text", prompt)), deadlineMs = 15_000)
                    val a = j.optJSONArray("swaps") ?: throw IllegalStateException("No suggestions came back.")
                    (0 until a.length()).mapNotNull { i ->
                        val o = a.optJSONObject(i) ?: return@mapNotNull null
                        val n = o.optString("name").trim()
                        if (n.isEmpty()) null else n to o.optString("why").trim()
                    }
                }
            }
            r.onSuccess {
                swaps = it
                if (it.isEmpty()) error = "No suggestions came back. Try another food."
                else {
                    history.removeAll { h -> h.first.equals(q, ignoreCase = true) }
                    history.add(0, q to it)
                    while (history.size > 15) history.removeAt(history.size - 1)
                    saveSwapHistory(context, history.toList())
                }
            }
            r.onFailure { error = "Could not get swaps: " + (it.message ?: "error") }
            loading = false
        }
    }

    FpCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Healthy swaps", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Text("Type a food you eat often and get 3 healthier alternatives.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            OutlinedTextField(
                value = food, onValueChange = { food = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .bringIntoViewRequester(fieldRequester)
                    .onFocusChanged { st -> if (st.isFocused) scope.launch { kotlinx.coroutines.delay(350); fieldRequester.bringIntoView() } },
                placeholder = { Text("e.g. white bread, cola, potato chips") }, shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (food.isNotEmpty() || swaps.isNotEmpty()) {
                        androidx.compose.material3.IconButton(onClick = { clearSearch() }) {
                            androidx.compose.material3.Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { ask() })
            )
            if (!AiConfig.anyActive) {
                Text("Add a free AI key in Profile > Advanced to use this.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            Button(
                onClick = { ask() }, enabled = food.isNotBlank() && !loading && AiConfig.anyActive,
                modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)
            ) { Text(if (loading) "Thinking…" else "Suggest swaps") }
            error?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall) }
            if (swaps.isNotEmpty()) {
                Text("Instead of $shownFor:", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            }
            swaps.forEach { (name, why) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FoodThumb(name, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        if (why.isNotEmpty()) Text(why, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
            }
            if (swaps.isNotEmpty()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { clearSearch() }, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(16.dp)
                ) { Text("New search") }
            }

            if (history.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("History", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { history.clear(); saveSwapHistory(context, emptyList()) }) { Text("Clear history") }
                }
                history.forEach { (hFood, hSwaps) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(scheme.secondaryContainer.copy(alpha = 0.5f))
                            .clickable { food = hFood; swaps = hSwaps; shownFor = hFood; error = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(hFood, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
                            Text(hSwaps.joinToString(", ") { it.first }, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                        androidx.compose.material3.IconButton(onClick = {
                            history.removeAll { h -> h.first == hFood }
                            saveSwapHistory(context, history.toList())
                        }) {
                            androidx.compose.material3.Icon(Icons.Default.Close, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
    }
}


// ------------------------------------------------------------------ Home header with the small app-icon button

/** The greeting + language button, with a small round button beside it that opens the app-icon picker. */
@Composable
fun HomeHeaderWithIcon(onLanguage: () -> Unit, onIcons: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val cur = remember { IconChanger.current(context) }
    val item = IconCatalog.items.getOrNull(cur - 1)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { HomeHeader(onLanguage) }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                .background(item?.let { Color(it.bg) } ?: Color(0xFF2E7D32))
                .clickable { onIcons() },
            contentAlignment = Alignment.Center
        ) { androidx.compose.material3.Text(item?.emoji ?: "\uD83C\uDF7D\uFE0F", fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp)) }
    }
}

// =====================================================================
// CompareImage.kt
// =====================================================================

/** Draws the comparison as one picture that can be shared like the result report. */
object CompareImage {
    private const val W = 1240
    private const val PAGE_H = 1754   // A4 proportions
    private const val M = 48f
    private val GREEN = AColor.parseColor("#2E7D32")
    private val GOOD = AColor.parseColor("#2E9E44")
    private val TEXT = AColor.parseColor("#181C18")
    private val MUTED = AColor.parseColor("#5B635A")
    private val TRACK = AColor.parseColor("#E3EAE0")
    private val LOSE = AColor.parseColor("#B8C0B6")
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val med = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val reg = Typeface.create("sans-serif", Typeface.NORMAL)

    private fun p(size: Float, color: Int, face: Typeface = reg) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face }

    private fun tp(size: Float, color: Int, face: Typeface = reg) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun alpha(c: Int, a: Int) = AColor.argb(a, AColor.red(c), AColor.green(c), AColor.blue(c))

    private fun gradeCol(g: String) = when (g) {
        "Excellent" -> AColor.parseColor("#2E9E44")
        "Good" -> AColor.parseColor("#EF8A00")
        else -> AColor.parseColor("#D64545")
    }

    private fun layout(text: String, paint: TextPaint, width: Int, maxLines: Int = 20, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, max(width, 10))
            .setAlignment(align).setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END).setLineSpacing(0f, 1.1f).build()

    private fun draw(c: ACanvas, l: StaticLayout, x: Float, y: Float) {
        c.save(); c.translate(x, y); l.draw(c); c.restore()
    }

    /**
     * Page-shaped picture (A4 proportions) so it shares, prints and saves as PDF without being cut off.
     * Call off the main thread (photos are passed in already downloaded).
     */
    fun render(
        x: Nutrition, y: Nutrition, fx: Double, fy: Double, portion: String,
        overall: String?, winsX: Int, winsY: Int, insights: List<String>, photoX: Bitmap?, photoY: Bitmap?
    ): Bitmap {
        val inner = (W - 2 * M).toInt()
        val insightLayouts = insights.take(4).map { layout("•  $it", tp(28f, MUTED), inner) }
        val insightsH = if (insightLayouts.isEmpty()) 0 else 76 + insightLayouts.sumOf { it.height + 12 }
        val rowH = 84
        val natural = 150 + 450 + 180 + 36 + METRICS.size * rowH + 30 + insightsH + 110
        val bmp = Bitmap.createBitmap(W, PAGE_H, Bitmap.Config.ARGB_8888)
        val c = ACanvas(bmp)
        c.drawColor(AColor.WHITE)
        // shrink everything evenly if it is taller than the page, and centre it
        val sc = min(1f, PAGE_H.toFloat() / natural)
        c.translate((W - W * sc) / 2f, 0f)
        c.scale(sc, sc)

        // header
        c.drawText("FreshPlate AI", M, 70f, p(54f, GREEN, bold))
        c.drawText("Food comparison · $portion", M, 114f, p(30f, MUTED, med))
        c.drawRect(M, 128f, W - M, 131f, fill(GREEN))
        var yy = 150f

        // the two foods
        val colW = (W - 2 * M - 100f) / 2f
        listOf(Triple(x, photoX, M), Triple(y, photoY, M + colW + 100f)).forEach { (f, photo, left) ->
            val cx = left + colW / 2f
            val box = RectF(cx - 100f, yy, cx + 100f, yy + 200f)
            c.save()
            c.clipPath(Path().apply { addRoundRect(box, 26f, 26f, Path.Direction.CW) })
            if (photo != null) {
                val side = min(photo.width, photo.height)
                val src = Rect((photo.width - side) / 2, (photo.height - side) / 2, (photo.width + side) / 2, (photo.height + side) / 2)
                c.drawBitmap(photo, src, box, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                c.drawRect(box, fill(TRACK))
            }
            c.restore()
            val nl = layout(f.name, tp(34f, TEXT, bold), colW.toInt(), 2, Layout.Alignment.ALIGN_CENTER)
            draw(c, nl, left, yy + 216f)
            val ry = yy + 216f + 82f + 50f
            val ring = RectF(cx - 42f, ry - 42f, cx + 42f, ry + 42f)
            val gc = gradeCol(f.grade)
            c.drawArc(ring, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 11f; color = TRACK })
            c.drawArc(ring, -90f, 360f * f.score.coerceIn(0, 100) / 100f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 11f; color = gc; strokeCap = Paint.Cap.ROUND
            })
            val sp = p(36f, TEXT, bold)
            c.drawText("${f.score}", cx - sp.measureText("${f.score}") / 2f, ry + 12f, sp)
            val gp = p(28f, gc, bold)
            c.drawText(f.grade, cx - gp.measureText(f.grade) / 2f, ry + 42f + 34f, gp)
        }
        val vp = p(34f, MUTED, med)
        c.drawText("vs", W / 2f - vp.measureText("vs") / 2f, yy + 115f, vp)
        yy += 450f

        // winner banner
        c.drawRoundRect(RectF(M, yy, W - M, yy + 160f), 34f, 34f, fill(alpha(GOOD, 40)))
        val head = if (overall != null) "\uD83C\uDFC6 Better overall: $overall" else "\uD83E\uDD1D It's a tie"
        val hp = p(42f, GOOD, bold)
        c.drawText(head, W / 2f - hp.measureText(head) / 2f, yy + 70f, hp)
        val sub0 = if (winsX == 0 && winsY == 0) "No clear difference between them" else "${x.name} wins $winsX nutrients · ${y.name} wins $winsY"
        val sub = if (p(29f, MUTED).measureText(sub0) > W - 2 * M - 40f) "$winsX vs $winsY nutrients won" else sub0
        val sp2 = p(29f, MUTED)
        c.drawText(sub, W / 2f - sp2.measureText(sub) / 2f, yy + 120f, sp2)
        yy += 180f + 36f

        // table with bars
        val mid = W / 2f
        METRICS.forEach { m ->
            val vx = m.get(x)?.times(fx)
            val vy = m.get(y)?.times(fy)
            val xWins = m.better != null && vx != null && vy != null && vx != vy && ((vx > vy) == m.better)
            val yWins = m.better != null && vx != null && vy != null && vx != vy && ((vy > vx) == m.better)
            val top = max(vx ?: 0.0, vy ?: 0.0).takeIf { it > 0.0 } ?: 1.0
            val fracX = (((vx ?: 0.0) / top).toFloat()).coerceIn(0.04f, 1f)
            val fracY = (((vy ?: 0.0) / top).toFloat()).coerceIn(0.04f, 1f)
            fun col(win: Boolean, lose: Boolean) = if (win) GOOD else if (lose) LOSE else m.color.toArgb()
            val lx = p(34f, if (xWins) GOOD else TEXT, if (xWins) bold else reg)
            val rx = p(34f, if (yWins) GOOD else TEXT, if (yWins) bold else reg)
            c.drawText(fmtV(vx, m), M, yy + 34f, lx)
            val rt = fmtV(vy, m)
            c.drawText(rt, W - M - rx.measureText(rt), yy + 34f, rx)
            val lab = p(28f, MUTED, med)
            c.drawText(m.label, mid - lab.measureText(m.label) / 2f, yy + 34f, lab)
            val barTop = yy + 48f
            val half = (W - 2 * M - 16f) / 2f
            c.drawRoundRect(RectF(M, barTop, M + half, barTop + 20f), 10f, 10f, fill(alpha(TRACK, 140)))
            c.drawRoundRect(RectF(mid + 8f, barTop, mid + 8f + half, barTop + 20f), 10f, 10f, fill(alpha(TRACK, 140)))
            c.drawRoundRect(RectF(M + half * (1f - fracX), barTop, M + half, barTop + 20f), 10f, 10f, fill(col(xWins, yWins)))
            c.drawRoundRect(RectF(mid + 8f, barTop, mid + 8f + half * fracY, barTop + 20f), 10f, 10f, fill(col(yWins, xWins)))
            yy += rowH
        }
        yy += 30f

        // insights
        if (insightLayouts.isNotEmpty()) {
            c.drawText("What stands out", M, yy + 38f, p(38f, TEXT, bold))
            yy += 76f
            insightLayouts.forEach { l -> draw(c, l, M, yy); yy += l.height + 12f }
        }

        // footer
        c.drawRect(M, yy + 24f, W - M, yy + 26f, fill(TRACK))
        c.drawText("Generated by FreshPlate AI · Values are estimates, not medical advice.", M, yy + 66f, p(24f, MUTED, med))
        return bmp
    }
}

// =====================================================================
// ScannerStyles.kt  (one clean look: white corners + green laser line, no dimming)
// =====================================================================

private fun DrawScope.drawScanFrame(qr: Boolean, line: Float) {
    val w = if (qr) size.width * 0.7f else size.width * 0.85f
    val h = if (qr) w else size.height * 0.18f
    val tl = Offset((size.width - w) / 2f, (size.height - h) / 2f)
    val y = tl.y + h * line
    val x1 = tl.x + 14f
    val x2 = tl.x + w - 14f
    val laser = Color(0xFF2EE66B)

    fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
        drawLine(Color.White, Offset(cx, cy), Offset(cx + dx * 54f, cy), 8f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, cy), Offset(cx, cy + dy * 54f), 8f, cap = StrokeCap.Round)
    }
    corner(tl.x, tl.y, 1f, 1f)
    corner(tl.x + w, tl.y, -1f, 1f)
    corner(tl.x, tl.y + h, 1f, -1f)
    corner(tl.x + w, tl.y + h, -1f, -1f)

    drawLine(laser.copy(alpha = 0.15f), Offset(x1, y), Offset(x2, y), 30f, cap = StrokeCap.Round)
    drawLine(laser.copy(alpha = 0.35f), Offset(x1, y), Offset(x2, y), 14f, cap = StrokeCap.Round)
    drawLine(laser, Offset(x1, y), Offset(x2, y), 4f, cap = StrokeCap.Round)
}

/** Pill switch: Barcode | QR code. Tap it, drag it, or swipe anywhere on the camera. */
@Composable
private fun ScanModeSwitch(qr: Boolean, onChange: (Boolean) -> Unit) {
    val width = 232.dp
    val half = width / 2
    val thumbX by androidx.compose.animation.core.animateDpAsState(if (qr) half else 0.dp, label = "thumb")
    Box(
        Modifier.width(width).height(44.dp).clip(RoundedCornerShape(50))
            .background(Color(0xFF2EE66B).copy(alpha = 0.22f))
            .border(1.5.dp, Color(0xFF2EE66B).copy(alpha = 0.55f), RoundedCornerShape(50))
            .pointerInput(Unit) {
                detectTapGestures { p -> onChange(p.x > size.width / 2f) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ -> onChange(change.position.x > size.width / 2f) }
            }
    ) {
        Box(
            Modifier.offset(x = thumbX).width(half).fillMaxHeight().padding(3.dp)
                .clip(RoundedCornerShape(50)).background(Color(0xFF2EE66B).copy(alpha = 0.55f))
        )
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text("Barcode", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text("QR code", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun ScannerScreen(
    hasCamera: Boolean,
    onRequestPermission: () -> Unit,
    onCode: (String, Boolean) -> Unit
) {
    if (!hasCamera) {
        PermissionNeeded("Camera permission is needed to scan codes.", onRequestPermission)
        return
    }

    val haptic = LocalHapticFeedback.current
    var qrMode by remember { mutableStateOf(false) }
    var torch by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    val camera = remember { arrayOfNulls<androidx.camera.core.Camera>(1) }
    val modeHolder = remember { booleanArrayOf(false) }
    modeHolder[0] = qrMode
    val analyzer = remember {
        CodeAnalyzer({ modeHolder[0] }, { raw, qr ->
            // A short vibration tells the user the code was read.
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onCode(raw, qr)
        })
    }

    LaunchedEffect(torch) { camera[0]?.cameraControl?.enableTorch(torch) }

    val inf = rememberInfiniteTransition(label = "scan")
    val line by inf.animateFloat(
        initialValue = 0.06f, targetValue = 0.94f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "line"
    )
    val drag = remember { floatArrayOf(0f) }

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { drag[0] = 0f },
                onHorizontalDrag = { _, d -> drag[0] += d },
                onDragEnd = {
                    if (drag[0] < -80f) qrMode = true else if (drag[0] > 80f) qrMode = false
                }
            )
        }
    ) {
        CameraPreview(
            Modifier.fillMaxSize(),
            analyzer = analyzer,
            onCamera = { c ->
                camera[0] = c
                hasFlash = c.cameraInfo.hasFlashUnit()
            }
        )

        Canvas(Modifier.fillMaxSize()) { drawScanFrame(qrMode, line) }

        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScanModeSwitch(qrMode) { qrMode = it }
                if (hasFlash) {
                    GlassCircle(size = 44.dp, on = torch, onClick = { torch = !torch }) {
                        Icon(
                            if (torch) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash", tint = Color.White
                        )
                    }
                }
            }
        }

    }
}
