package ai.aryaai.mobile

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors

data class LocalModelFile(val name: String, val sizeBytes: Long, val sha256: String = "")
data class ChatMessage(val question: String, val answer: String)

data class AryaUiState(
    val models: List<LocalModelFile> = emptyList(),
    val selectedModelName: String? = null,
    val loadedModelName: String? = null,
    val selectedTask: AiTask = AiTask.CHAT,
    val loading: Boolean = false,
    val importing: Boolean = false,
    val busy: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val error: String? = null,
    val status: String = "पहले compatible .litertlm model import करें।"
)

class AryaChatViewModel(app: Application) : AndroidViewModel(app) {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutex = Mutex()
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private val modelsDir = File(app.filesDir, "models").apply { mkdirs() }
    private val prefs = app.getSharedPreferences("aryaai_models", Application.MODE_PRIVATE)
    private val _state = MutableStateFlow(AryaUiState())
    val state: StateFlow<AryaUiState> = _state.asStateFlow()

    init { refreshModels() }

    fun refreshModels() {
        val models = modelsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("litertlm", ignoreCase = true) }
            ?.map { LocalModelFile(it.name, it.length()) }
            .orEmpty()
        val saved = prefs.getString("selected_model", null)
        val selected = saved?.takeIf { name -> models.any { it.name == name } } ?: models.firstOrNull()?.name
        _state.update {
            it.copy(
                models = models,
                selectedModelName = selected,
                status = if (models.isEmpty()) "कोई local model नहीं मिला। Model import करें।"
                else "Model फोन में सुरक्षित है; अभी RAM में load नहीं है।"
            )
        }
    }

    fun selectTask(task: AiTask) {
        val routed = DefaultModelRouter().choose(task, listOf(ModelCatalogue.starter))
        if (routed == null) {
            _state.update { it.copy(error = "इस task का on-device specialist model अभी उपलब्ध नहीं है।") }
            return
        }
        _state.update { it.copy(selectedTask = task, error = null) }
    }

    fun selectModel(name: String) {
        if (engine != null) {
            _state.update { it.copy(error = "Model बदलने से पहले Unload दबाएँ।") }
            return
        }
        if (_state.value.models.none { it.name == name }) return
        prefs.edit().putString("selected_model", name).apply()
        _state.update { it.copy(selectedModelName = name, error = null, status = "चुना गया: $name") }
    }

    fun importModel(uri: Uri) {
        scope.launch {
            mutex.withLock {
                _state.update { it.copy(importing = true, loadedModelName = null, error = null, status = "Model import हो रहा है…") }
                try {
                    releaseEngine()
                    val app = getApplication<Application>()
                    val displayName = app.contentResolver.query(
                        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                        ?: "imported-model.litertlm"

                    if (!displayName.endsWith(".litertlm", ignoreCase = true)) {
                        error("केवल .litertlm model file चुनें।")
                    }

                    val sourceSize = app.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                    val available = StatFs(modelsDir.absolutePath).availableBytes
                    if (sourceSize > 0 && available < sourceSize + 100L * 1024L * 1024L) {
                        error("फोन में पर्याप्त खाली storage नहीं है।")
                    }

                    val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val target = File(modelsDir, safeName)
                    val temp = File(modelsDir, "$safeName.partial")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        temp.outputStream().buffered().use { output -> input.copyTo(output) }
                    } ?: error("चुनी गई file पढ़ी नहीं जा सकी।")

                    if (!temp.exists() || temp.length() < 10L * 1024L * 1024L) {
                        temp.delete()
                        error("Model file अधूरी या बहुत छोटी लग रही है।")
                    }
                    if (target.exists()) target.delete()
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }

                    val fingerprint = sha256(target)
                    prefs.edit().putString("selected_model", target.name).apply()
                    val updated = modelsDir.listFiles()
                        ?.filter { it.isFile && it.extension.equals("litertlm", true) }
                        ?.map { LocalModelFile(it.name, it.length(), if (it.name == target.name) fingerprint else "") }
                        .orEmpty()
                    _state.update {
                        it.copy(
                            models = updated,
                            selectedModelName = target.name,
                            importing = false,
                            status = "Model import हो गया • SHA-256 fingerprint बनाया गया।"
                        )
                    }
                } catch (e: Exception) {
                    _state.update { it.copy(importing = false, error = e.message ?: "Model import विफल हुआ।") }
                }
            }
        }
    }

    fun loadSelectedModel() {
        scope.launch {
            mutex.withLock {
                val selected = _state.value.selectedModelName ?: run {
                    _state.update { it.copy(error = "पहले model import करें।") }
                    return@withLock
                }
                val modelFile = File(modelsDir, selected)
                if (!modelFile.isFile) {
                    _state.update { it.copy(error = "Model file नहीं मिली। दोबारा import करें।") }
                    return@withLock
                }
                _state.update { it.copy(loading = true, error = null, status = "Local AI model RAM में load हो रहा है…") }
                var initialized = false
                try {
                    val app = getApplication<Application>()
                    val candidate = Engine(
                        EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = Backend.CPU(),
                            cacheDir = app.cacheDir.absolutePath
                        )
                    )
                    candidate.initialize()
                    initialized = true
                    engine = candidate
                    val newConversation = candidate.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(
                                "You are AryaAI, a helpful assistant. Reply in the user's language. Be accurate and say when you are unsure."
                            )
                        )
                    )
                    conversation = newConversation
                    _state.update {
                        it.copy(
                            loading = false,
                            loadedModelName = selected,
                            messages = emptyList(),
                            status = "Local AI तैयार है • इंटरनेट के बिना chat कर सकते हैं।"
                        )
                    }
                } catch (e: Exception) {
                    if (initialized) {
                        runCatching { conversation?.close() }
                        conversation = null
                        runCatching { engine?.close() }
                        engine = null
                    }
                    _state.update {
                        it.copy(loading = false, loadedModelName = null, error = e.message ?: "Model load नहीं हो पाया।")
                    }
                }
            }
        }
    }

    fun sendMessage(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty()) return
        scope.launch {
            mutex.withLock {
                val activeConversation = conversation
                if (activeConversation == null) {
                    _state.update { it.copy(error = "पहले Load model दबाएँ।") }
                    return@withLock
                }
                _state.update {
                    it.copy(busy = true, error = null, messages = it.messages + ChatMessage(prompt, ""))
                }
                try {
                    val taskInstruction = when (_state.value.selectedTask) {
                        AiTask.CHAT -> "Answer helpfully and naturally in the user's language."
                        AiTask.REASONING -> "Work through the problem carefully and provide a clear, accurate answer."
                        AiTask.CODING -> "Act as a coding helper. Provide correct, readable code and a brief explanation."
                        AiTask.IMAGE -> "Image generation is not available in this starter build."
                        AiTask.VOICE -> "Voice features are not available in this starter build."
                    }
                    activeConversation.sendMessageAsync("$taskInstruction\n\n$prompt").collect { chunk ->
                        val piece = chunk.toString()
                        _state.update { current ->
                            val updated = current.messages.toMutableList()
                            if (updated.isNotEmpty()) {
                                val last = updated.last()
                                updated[updated.lastIndex] = last.copy(answer = last.answer + piece)
                            }
                            current.copy(messages = updated)
                        }
                    }
                } catch (e: Exception) {
                    _state.update { it.copy(error = e.message ?: "उत्तर बनाते समय त्रुटि हुई।") }
                } finally {
                    _state.update { it.copy(busy = false) }
                }
            }
        }
    }

    fun unloadModel() {
        scope.launch {
            mutex.withLock {
                releaseEngine()
                _state.update {
                    it.copy(loadedModelName = null, busy = false, status = "Model RAM से unload हो गया। File storage में सुरक्षित है।")
                }
            }
        }
    }

    fun deleteSelectedModel() {
        scope.launch {
            mutex.withLock {
                val selected = _state.value.selectedModelName ?: return@withLock
                if (_state.value.loadedModelName == selected) releaseEngine()
                File(modelsDir, selected).delete()
                prefs.edit().remove("selected_model").apply()
                refreshModels()
                _state.update { it.copy(loadedModelName = null, status = "Model file फोन से delete कर दी गई।") }
            }
        }
    }

    private fun releaseEngine() {
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    override fun onCleared() {
        scope.launch {
            mutex.withLock { releaseEngine() }
            dispatcher.close()
            executor.shutdown()
        }
    }
}
