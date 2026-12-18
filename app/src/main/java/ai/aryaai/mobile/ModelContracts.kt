package ai.aryaai.mobile

/**
 * Capability requested by the user. Routing selects one suitable model profile;
 * it must not load every model at app startup.
 */
enum class AiTask {
    CHAT, REASONING, CODING, IMAGE, VOICE
}

data class ModelProfile(
    val id: String,
    val displayName: String,
    val tasks: Set<AiTask>,
    val downloadBytes: Long,
    val minimumRamBytes: Long,
    val sha256: String?,
    val licenceName: String,
    val licenceUrl: String?,
    val downloadUrl: String?,
    val runtimeId: String
)

sealed interface ModelAvailability {
    data object NotInstalled : ModelAvailability
    data object Installed : ModelAvailability
    data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : ModelAvailability
    data class Failed(val reason: String) : ModelAvailability
}

/** The router returns a profile only; loading and downloading are separate user-approved steps. */
interface ModelRouter {
    fun choose(task: AiTask, availableProfiles: List<ModelProfile>): ModelProfile?
}

/** Runtime implementation will wrap the chosen Android inference backend. */
interface LocalInferenceRuntime {
    suspend fun load(profile: ModelProfile, modelFilePath: String)
    suspend fun generate(prompt: String): String
    suspend fun unload()
}

/**
 * Model storage/lifecycle contract. Implementations must request consent in the UI
 * before download and must release native runtime memory when switching profiles.
 */
interface ModelManager {
    suspend fun availability(profile: ModelProfile): ModelAvailability
    suspend fun download(profile: ModelProfile, userApproved: Boolean)
    suspend fun load(profile: ModelProfile)
    suspend fun unloadActiveModel()
    suspend fun deleteDownloadedModel(profile: ModelProfile)
}
