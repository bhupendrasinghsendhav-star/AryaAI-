package ai.aryaai.mobile

/**
 * The router picks one profile for the current task. Profiles are not loaded
 * together. Chat/reasoning/coding initially share the starter general model;
 * dedicated specialist models can be added after compatibility verification.
 */
enum class AiTask {
    CHAT, REASONING, CODING, IMAGE, VOICE
}

data class ModelProfile(
    val id: String,
    val displayName: String,
    val tasks: Set<AiTask>,
    val downloadBytes: Long,
    val licenceName: String,
    val licenceUrl: String,
    val modelCardUrl: String,
    val runtimeId: String
)

object ModelCatalogue {
    val starter = ModelProfile(
        id = "qwen3-0.6b-dynamic-int4",
        displayName = "Qwen3 0.6B • Dynamic INT4",
        tasks = setOf(AiTask.CHAT, AiTask.REASONING, AiTask.CODING),
        downloadBytes = 329L * 1024L * 1024L,
        licenceName = "Apache-2.0",
        licenceUrl = "https://huggingface.co/Qwen/Qwen3-0.6B/blob/main/LICENSE",
        modelCardUrl = "https://huggingface.co/litert-community/Qwen3-0.6B",
        runtimeId = "litert-lm"
    )
}

interface ModelRouter {
    fun choose(task: AiTask, availableProfiles: List<ModelProfile>): ModelProfile?
}

class DefaultModelRouter : ModelRouter {
    override fun choose(task: AiTask, availableProfiles: List<ModelProfile>): ModelProfile? =
        availableProfiles.firstOrNull { task in it.tasks }
}

/** Future model-store API. Downloads must require an explicit user action. */
interface ModelManager {
    suspend fun importModel(sourceUri: String): String
    suspend fun load(profile: ModelProfile)
    suspend fun unloadActiveModel()
    suspend fun deleteDownloadedModel(profile: ModelProfile)
}
