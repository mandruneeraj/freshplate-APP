package com.example.freshplate

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pytorch.executorch.extension.llm.LlmCallback
import org.pytorch.executorch.extension.llm.LlmModule

// =====================================================================
// LlamaChat.kt
// =====================================================================

// ChatMsg(text, isUser) is declared in Store.kt in this project, so it is not declared again here.

private const val SYSTEM_PROMPT =
    "You are a helpful, friendly AI assistant running entirely on the user's phone. " +
            "Answer clearly and concisely. If you are not sure about something, say so instead of guessing."

/**
 * Runs Llama 3.2 1B Instruct (.pte exported with ExecuTorch) fully on-device.
 * Looks for the model (*.pte) and tokenizer (tokenizer.model) in:
 *   1. the app's private folder (files picked with the buttons are copied here)
 *   2. /sdcard/Android/data/<package>/files/   (if you adb push the files there)
 */
class LlamaEngine(private val context: Context) {
    /** Id of the conversation currently shown (0 = not saved yet). */
    var currentChatId: Long = 0L

    private var module: LlmModule? = null
    private val main = Handler(Looper.getMainLooper())

    var loaded by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var modelPath by mutableStateOf<String?>(null); private set
    var tokenizerPath by mutableStateOf<String?>(null); private set
    var copyStatus by mutableStateOf<String?>(null); private set
    /** Tells whether the model files are inside the app (src/main/assets). */
    var assetStatus by mutableStateOf(""); private set
    var copyProgress by mutableStateOf<Float?>(null); private set
    var copying by mutableStateOf(false); private set
    var loadError by mutableStateOf<String?>(null); private set

    @Volatile
    private var cancelRequested = false

    // A 1B model .pte is roughly 1.1 GB. Anything far bigger is the wrong file.
    private val maxModelBytes = 4L * 1024 * 1024 * 1024
    private val maxTokenizerBytes = 100L * 1024 * 1024

    private fun ownDir(): File = File(context.filesDir, "llama")

    private fun searchDirs(): List<File> = listOfNotNull(ownDir(), context.getExternalFilesDir(null))

    val hasCopiedFiles: Boolean
        get() = ownDir().listFiles()?.any { !it.name.endsWith(".part") } == true

    fun refreshFiles() {
        // Clean up leftovers of failed copies (including an oversized file from the older copy code).
        ownDir().listFiles()?.forEach { f ->
            if (f.name.endsWith(".part")) {
                f.delete()
            } else if (f.name.endsWith(".pte") && f.length() > maxModelBytes) {
                f.delete()
                copyStatus = "Removed a broken, oversized model file left by a failed copy. Pick the right .pte again."
            }
        }
        var m: File? = null
        var t: File? = null
        for (d in searchDirs()) {
            val files = d.listFiles() ?: continue
            if (m == null) m = files.firstOrNull { it.isFile && it.name.endsWith(".pte") && it.length() > 0 }
            if (t == null) t = files.firstOrNull {
                it.isFile && (it.name == "tokenizer.model" || it.name == "tokenizer.bin" || it.name.endsWith(".model")) &&
                        it.length() > 0
            }
        }
        modelPath = m?.absolutePath
        tokenizerPath = t?.absolutePath
    }

    /**
     * If you put the model (*.pte) and tokenizer.model into app/src/main/assets/ the app copies them
     * to its own storage ONCE, automatically. After that nothing has to be uploaded again.
     */
    suspend fun installFromAssets() {
        val am = context.assets
        val names = try { am.list("")?.toList() ?: emptyList() } catch (_: Exception) { emptyList() }
        val pte = names.firstOrNull { it.endsWith(".pte") }
        val tok = names.firstOrNull { it == "tokenizer.model" } ?: names.firstOrNull { it.endsWith(".model") }
        assetStatus = when {
            pte == null && tok == null ->
                "Inside the app: no model files found. Put the .pte and tokenizer.model into app/src/main/assets " +
                        "(the folder that sits next to 'java' and 'res'; NOT inside the java/kotlin folder), then Run again."
            pte == null -> "Inside the app: tokenizer found, but no .pte model."
            tok == null -> "Inside the app: model found, but no tokenizer.model."
            else -> "Inside the app: model ($pte) and tokenizer found."
        }
        val dir = ownDir().apply { mkdirs() }
        val jobs = listOfNotNull(
            pte?.let { it to File(dir, "model.pte") },
            tok?.let { it to File(dir, "tokenizer.model") }
        ).filter { (_, target) -> !target.exists() || target.length() == 0L }
        if (jobs.isEmpty()) return
        copying = true
        cancelRequested = false
        for ((asset, target) in jobs) {
            val label = if (target.name.endsWith(".pte")) "model" else "tokenizer"
            val part = File(dir, target.name + ".part")
            val err = withContext(Dispatchers.IO) {
                try {
                    val total = try { am.openFd(asset).use { it.length } } catch (_: Exception) { -1L }
                    am.open(asset).use { src ->
                        part.outputStream().use { out ->
                            val buf = ByteArray(4 shl 20)
                            var done = 0L
                            var last = 0L
                            while (true) {
                                val n = src.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (done - last >= (16L shl 20)) {
                                    last = done
                                    val d = done
                                    main.post {
                                        copyProgress = if (total > 0) (d.toFloat() / total).coerceIn(0f, 1f) else null
                                        copyStatus = "First start: installing the $label… ${d shr 20} MB" +
                                                if (total > 0) " of ${total shr 20} MB" else ""
                                    }
                                }
                            }
                        }
                    }
                    target.delete()
                    if (!part.renameTo(target)) "Could not save the $label." else null
                } catch (e: Throwable) {
                    e.message ?: e.toString()
                } finally {
                    if (part.exists()) part.delete()
                }
            }
            if (err != null) copyStatus = "Could not install the $label from the app: $err"
        }
        copying = false
        copyProgress = null
        if (copyStatus?.startsWith("Could not") != true) copyStatus = null
        refreshFiles()
    }

    fun cancelCopy() {
        cancelRequested = true
    }

    fun deleteCopied() {
        ownDir().listFiles()?.forEach { it.delete() }
        module = null
        loaded = false
        copyStatus = "Removed the copied files."
        refreshFiles()
    }

    suspend fun importFile(uri: Uri, isModel: Boolean) {
        val label = if (isModel) "model" else "tokenizer"
        val resolver = context.contentResolver

        // Ask the file picker for the file's name and size first.
        var name: String? = null
        var size = -1L
        try {
            resolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) name = c.getString(ni)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
        } catch (_: Exception) {
        }
        val displayName = name
        val sizeMb = if (size > 0) size shr 20 else -1L
        val limit = if (isModel) maxModelBytes else maxTokenizerBytes

        if (isModel && displayName != null && !displayName.endsWith(".pte", ignoreCase = true)) {
            copyStatus = "\"$displayName\" is not a .pte file. Pick the .pte model you exported with ExecuTorch."
            return
        }
        if (size > limit) {
            val gb = String.format("%.1f", size / (1024.0 * 1024.0 * 1024.0))
            copyStatus = "\"${displayName ?: "That file"}\" is $gb GB, far too big for the $label " +
                    "(a 1B model is about 1.1 GB). You most likely picked the wrong file."
            return
        }
        if (size > 0 && ownDir().apply { mkdirs() }.usableSpace < size + (200L shl 20)) {
            copyStatus = "Not enough free storage on the phone to copy $sizeMb MB."
            return
        }

        val dir = ownDir().apply { mkdirs() }
        val target = File(dir, if (isModel) "model.pte" else "tokenizer.model")
        val part = File(dir, target.name + ".part")   // only renamed once the copy is complete
        cancelRequested = false
        copying = true
        copyProgress = if (size > 0) 0f else null
        copyStatus = "Copying $label… " + if (sizeMb > 0) "0 of $sizeMb MB" else ""

        val error = withContext(Dispatchers.IO) {
            try {
                val input = resolver.openInputStream(uri)
                    ?: return@withContext "Could not open the selected file."
                input.use { src ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(4 shl 20)
                        var total = 0L
                        var lastReport = 0L
                        while (true) {
                            if (cancelRequested) return@withContext "Copy cancelled."
                            val n = src.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            total += n
                            if (total > limit) {
                                return@withContext "The file is larger than ${limit shr 30} GB, so it can't be the $label. Stopped."
                            }
                            if (total - lastReport >= (16L shl 20)) {
                                lastReport = total
                                val done = total
                                main.post {
                                    copyProgress = if (size > 0) (done.toFloat() / size).coerceIn(0f, 1f) else null
                                    copyStatus = "Copying $label… ${done shr 20}" +
                                            if (sizeMb > 0) " of $sizeMb MB" else " MB"
                                }
                            }
                        }
                    }
                }
                target.delete()
                if (!part.renameTo(target)) return@withContext "Could not finish saving the file."
                null
            } catch (e: Throwable) {
                e.message ?: e.toString()
            } finally {
                if (part.exists()) part.delete()
            }
        }

        copying = false
        copyProgress = null
        copyStatus = when {
            error == null -> "Copied the $label (${if (sizeMb > 0) "$sizeMb MB" else "done"})."
            error == "Copy cancelled." -> error
            else -> "Copy failed: $error"
        }
        if (error == null && isModel) {
            module = null
            loaded = false
        }
        refreshFiles()
    }

    private var preparing = false

    /**
     * Finds the files, installs them from assets on the very first run, and loads the model.
     * Called when the app starts, so the model is already warm by the time you open the Llama tab.
     */
    suspend fun prepare() {
        if (preparing || loaded || busy || copying) return
        preparing = true
        try {
            refreshFiles()
            installFromAssets()
            if (!loaded && !busy && !copying && modelPath != null && tokenizerPath != null) load()
        } finally {
            preparing = false
        }
    }

    suspend fun load() {
        val m = modelPath ?: return
        val t = tokenizerPath ?: return
        busy = true
        loadError = null
        val err = withContext(Dispatchers.IO) {
            try {
                val mod = LlmModule(m, t, 0.7f)
                // Some ExecuTorch versions return an Int status, others return nothing: handle both.
                val rc: Any = mod.load()
                if (rc is Int && rc != 0) {
                    "ExecuTorch returned error code $rc. The .pte and the executorch-android version in build.gradle.kts " +
                            "probably don't match, or the tokenizer file is wrong."
                } else {
                    module = mod
                    null
                }
            } catch (e: Throwable) {
                e.message ?: e.toString()
            }
        }
        loaded = err == null
        loadError = err
        busy = false
    }

    fun stop() {
        try { module?.stop() } catch (_: Throwable) {}
    }

    /** [history] must end with the user's newest message. [onText] gets the full reply so far (main thread). */
    suspend fun reply(history: List<ChatMsg>, onText: (String) -> Unit) {
        val mod = module ?: return
        busy = true
        val prompt = buildPrompt(history)
        withContext(Dispatchers.IO) {
            try {
                mod.resetContext() // we resend the whole (trimmed) history every turn
                val raw = StringBuilder()
                // seqLen counts prompt + reply tokens. The default (128) made longer chats produce nothing.
                mod.generate(prompt, 1024, object : LlmCallback {
                    override fun onResult(result: String) {
                        raw.append(result)
                        val shown = cleanOutput(raw.toString(), prompt)
                        main.post { onText(shown) }
                    }

                    override fun onStats(stats: String) {}
                }, false)
            } catch (e: Throwable) {
                main.post { onText("[Error: ${e.message ?: e}]") }
            }
        }
        busy = false
    }

    // The exported model has a small context window (1024 tokens in your export),
    // so only the most recent turns are sent (~1500 characters).
    private fun buildPrompt(history: List<ChatMsg>): String {
        val kept = ArrayDeque<ChatMsg>()
        var budget = 1500
        for (m in history.asReversed()) {
            val text = m.text.takeLast(900)
            if (kept.isNotEmpty() && budget - text.length < 0) break
            budget -= text.length
            kept.addFirst(ChatMsg(text, m.isUser))
        }
        while (kept.isNotEmpty() && !kept.first().isUser) kept.removeFirst()

        val sb = StringBuilder()
        sb.append("<|begin_of_text|><|start_header_id|>system<|end_header_id|>\n\n")
            .append(SYSTEM_PROMPT).append("<|eot_id|>")
        for (m in kept) {
            sb.append("<|start_header_id|>").append(if (m.isUser) "user" else "assistant")
                .append("<|end_header_id|>\n\n").append(m.text).append("<|eot_id|>")
        }
        sb.append("<|start_header_id|>assistant<|end_header_id|>\n\n")
        return sb.toString()
    }

    // Some runner versions echo the prompt before the answer; strip it if so.
    private fun cleanOutput(raw: String, prompt: String): String {
        var s = raw
        val bos = "<|begin_of_text|>"
        val marker = "<|start_header_id|>assistant<|end_header_id|>"
        val idx = s.lastIndexOf(marker)
        if (idx >= 0) {
            s = s.substring(idx + marker.length)
        } else if (prompt.removePrefix(bos).startsWith(s.removePrefix(bos))) {
            return "" // still echoing the prompt
        }
        return s.replace("<|eot_id|>", "").replace("<|end_of_text|>", "").trimStart()
    }
}

@Composable
fun LlamaChatScreen(engine: LlamaEngine, messages: SnapshotStateList<ChatMsg>, store: AppStore) {
    val scope = rememberCoroutineScope()
    // Normally the model was already loaded when the app started; this only matters if it was not.
    LaunchedEffect(Unit) { engine.prepare() }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { engine.importFile(uri, isModel = true) }
    }
    val tokenizerPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { engine.importFile(uri, isModel = false) }
    }

    // While the model is being prepared show a calm loading view instead of the setup page.
    if (!engine.loaded && engine.loadError == null && (engine.copying || engine.busy || engine.modelPath != null && engine.tokenizerPath != null)) {
        val scheme = MaterialTheme.colorScheme
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(18.dp))
            Text("Getting Llama ready…", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(
                engine.copyStatus ?: "Loading the model into memory. This takes a few seconds and happens once each time the app starts.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
            )
            engine.copyProgress?.let {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth())
            }
        }
        return
    }

    if (!engine.loaded) {
        val scheme = MaterialTheme.colorScheme
        val modelFile = engine.modelPath?.let { File(it) }
        val tokFile = engine.tokenizerPath?.let { File(it) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Llama 3.2 1B Instruct", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
            Text(
                "One-time setup: select the model (.pte) and tokenizer below, or push them with adb, then tap Refresh.",
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
            )
            Surface(color = scheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp)) {
                Text(
                    "adb push llama3_1B_kv_sdpa_xnn_qe_4_64_1024_embedding_4bit.pte /sdcard/Android/data/com.example.freshplate/files/\n" +
                            "adb push tokenizer.model /sdcard/Android/data/com.example.freshplate/files/",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (engine.assetStatus.isNotEmpty()) {
                Text(engine.assetStatus, style = MaterialTheme.typography.bodySmall, color = scheme.primary)
            }
            Text(
                "Model: " + if (modelFile != null) "${modelFile.name} (${modelFile.length() shr 20} MB)" else "not found",
                style = MaterialTheme.typography.labelLarge, color = scheme.onSurface
            )
            Text(
                "Tokenizer: " + if (tokFile != null) "${tokFile.name} (${tokFile.length() shr 10} KB)" else "not found",
                style = MaterialTheme.typography.labelLarge, color = scheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { modelPicker.launch(arrayOf("*/*")) }, enabled = !engine.copying) {
                    Text("Select .pte")
                }
                OutlinedButton(onClick = { tokenizerPicker.launch(arrayOf("*/*")) }, enabled = !engine.copying) {
                    Text("Select tokenizer")
                }
                OutlinedButton(onClick = { engine.refreshFiles() }, enabled = !engine.copying) { Text("Refresh") }
            }

            if (engine.copying) {
                val p = engine.copyProgress
                if (p != null) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { engine.cancelCopy() }) { Text("Cancel copy") }
            }
            engine.copyStatus?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
            }
            if (engine.hasCopiedFiles && !engine.copying) {
                TextButton(onClick = { engine.deleteCopied() }) { Text("Remove copied files (free up space)") }
            }

            Button(
                onClick = { scope.launch { engine.load() } },
                enabled = engine.modelPath != null && engine.tokenizerPath != null && !engine.busy && !engine.copying,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (engine.busy) "Loading model…" else "Load model") }
            if (engine.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    "Loading usually takes 5-20 seconds.",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                )
            }
            engine.loadError?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodyMedium) }
        }
        return
    }

    var input by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    // ---- Voice: speech-to-text (Google's speech dialog, shows your words live) + text-to-speech replies.
    val context = LocalContext.current
    var voiceMode by remember { mutableStateOf(false) }
    val listenRef = remember { mutableStateOf<() -> Unit>({}) }
    val ttsHolder = remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsHolder.value?.let { engineTts ->
                    engineTts.language = Locale.getDefault()
                    engineTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onError(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            // hands-free: after the answer is spoken, listen again
                            Handler(Looper.getMainLooper()).post { if (voiceMode) listenRef.value() }
                        }
                    })
                }
            }
        }
        ttsHolder.value = t
        onDispose { t.stop(); t.shutdown() }
    }

    fun speak(text: String) {
        val clean = text.replace(Regex("[*#`_>]"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) { if (voiceMode) listenRef.value(); return }
        ttsHolder.value?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "llama")
    }

    fun send(spoken: String? = null) {
        val text = (spoken ?: input).trim()
        if (text.isEmpty() || engine.busy) return
        input = ""
        if (engine.currentChatId == 0L) engine.currentChatId = System.currentTimeMillis()
        messages.add(ChatMsg(text, true))
        val history = messages.toList()
        messages.add(ChatMsg("", false))
        val slot = messages.lastIndex
        scope.launch {
            engine.reply(history) { reply ->
                if (slot < messages.size) messages[slot] = ChatMsg(reply, false)
            }
            store.saveChat(engine.currentChatId, messages.toList())
            if (voiceMode) speak(messages.getOrNull(slot)?.text.orEmpty())
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val said = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!said.isNullOrBlank()) send(said) else voiceMode = false
        } else {
            voiceMode = false // cancelled: pause the hands-free loop
        }
    }

    fun listen() {
        if (engine.busy) return
        ttsHolder.value?.stop()
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Llama…")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            speechLauncher.launch(i)
        } catch (e: Exception) {
            voiceMode = false
            Toast.makeText(context, "Voice input is not available on this phone (install/enable the Google app).", Toast.LENGTH_LONG).show()
        }
    }
    SideEffect { listenRef.value = { listen() } }

    if (showHistory) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Chat history") },
            text = {
                if (store.chats.isEmpty()) {
                    Text("No saved chats yet. Your conversations are saved automatically on this phone.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(store.chats.toList()) { c ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !engine.busy) {
                                    store.saveChat(engine.currentChatId, messages.toList())
                                    messages.clear(); messages.addAll(c.messages)
                                    engine.currentChatId = c.id
                                    showHistory = false
                                }
                            ) {
                                Row(Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(c.title, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            java.text.SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(java.util.Date(c.time)) +
                                                    " · ${c.messages.size} messages",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        store.deleteChat(c.id)
                                        if (c.id == engine.currentChatId) { messages.clear(); engine.currentChatId = 0L }
                                    }) { Icon(Icons.Default.Delete, "Delete chat") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } },
            dismissButton = {
                if (store.chats.isNotEmpty()) TextButton(onClick = { store.clearChats() }) { Text("Delete all") }
            }
        )
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Llama 3.2 1B Instruct", fontWeight = FontWeight.Bold)
                    Text(if (voiceMode) "Voice chat ON: speak, Llama answers aloud" else "Running on your phone", fontSize = 11.sp)
                }
                IconButton(onClick = {
                    voiceMode = !voiceMode
                    if (voiceMode) listen() else ttsHolder.value?.stop()
                }) {
                    Icon(
                        Icons.Default.RecordVoiceOver,
                        if (voiceMode) "Voice chat on" else "Voice chat off",
                        tint = if (voiceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, "Chat history", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                OutlinedButton(onClick = {
                    if (!engine.busy) {
                        store.saveChat(engine.currentChatId, messages.toList())
                        messages.clear(); engine.currentChatId = 0L; ttsHolder.value?.stop()
                    }
                }) { Text("New chat") }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
        ) {
            itemsIndexed(messages) { index, msg ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 320.dp).clickable(enabled = msg.text.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Llama", msg.text))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        val thinking = !msg.isUser && msg.text.isEmpty() && engine.busy && index == messages.lastIndex
                        if (thinking) {
                            TypingDots(Modifier.padding(horizontal = 16.dp, vertical = 16.dp))
                        } else {
                            Text(
                                msg.text,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message Llama…") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() })
            )
            Spacer(Modifier.height(0.dp).padding(start = 8.dp))
            IconButton(onClick = {
                if (voiceMode) { voiceMode = false; ttsHolder.value?.stop() }
                else if (!engine.busy) { voiceMode = true; listen() }
            }) {
                Icon(
                    if (voiceMode) Icons.Default.Stop else Icons.Default.Mic,
                    if (voiceMode) "Stop voice assistant" else "Start voice assistant",
                    tint = if (voiceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            if (engine.busy) {
                IconButton(
                    onClick = { engine.stop(); ttsHolder.value?.stop() },
                    modifier = Modifier.background(MaterialTheme.colorScheme.error, RoundedCornerShape(24.dp))
                ) { Icon(Icons.Default.Stop, "Stop", tint = Color.White) }
            } else {
                IconButton(
                    onClick = { send() },
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = MaterialTheme.colorScheme.onPrimary) }
            }
        }
    }
}
