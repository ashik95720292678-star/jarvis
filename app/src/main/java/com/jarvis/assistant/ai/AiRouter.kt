package com.jarvis.assistant.ai

import android.content.Context
import android.os.SystemClock
import com.jarvis.assistant.ModelProfile
import com.jarvis.assistant.Settings
import com.jarvis.assistant.memory.MemoryStore

/**
 * Online-only cloud routing. Local/embedded models are deliberately excluded; saved cloud
 * profiles are ordered by task type and the circuit breaker skips providers that recently failed.
 */
class AiRouter(
    private val context: Context,
    private val settings: Settings,
    private val server: LocalServerManager,
    private val memory: () -> MemoryStore?,
    @Suppress("unused") private val runtime: com.jarvis.assistant.runtime.EmbeddedRuntime? = null,
) : ModelGate {
    private val breaker = CircuitBreaker(SystemClock::elapsedRealtime)

    private companion object {
        val FREE_CLOUD_PROVIDERS = setOf("openrouter", "groq", "gemini")
    }

    override fun plan(task: String, kind: TaskKind): List<ModelProfile> {
        val saved = settings.modelsInOrder()
            .filter { !Endpoints.isLocal(it.baseUrl) }
            .filter { !settings.freeAiOnly || it.providerId in FREE_CLOUD_PROVIDERS }
            .map { profile ->
                when (profile.providerId) {
                    "openrouter" -> profile.copy(model = "openrouter/free")
                    "groq" -> profile.copy(model = "openai/gpt-oss-20b")
                    else -> profile
                }
            }
            .let { if (settings.fallbackEnabled) it else it.take(1) }
        val byId = saved.associateBy { it.id }
        val candidates = saved.map { Candidate(it.id, local = false, agentPreferred = it.providerId == "openrouter") }
        val ordered = RoutePolicy.order(candidates, AiMode.ONLINE, Connectivity.isOnline(context), kind, task, breaker)
        return ordered.mapNotNull { byId[it.id] }
    }

    override fun ready(profile: ModelProfile, hasAlternative: Boolean, status: (String) -> Unit): Boolean {
        if (Endpoints.isLocal(profile.toConfig().baseUrl)) {
            status("JARVIS now uses online AI only. Add a cloud AI connection.")
            return false
        }
        if (!Endpoints.secure(profile.toConfig().baseUrl)) {
            status("Cloud AI requires a secure HTTPS address.")
            return false
        }
        return true
    }

    override fun report(profile: ModelProfile, ok: Boolean) {
        if (ok) breaker.success(profile.id) else breaker.failure(profile.id)
    }

    override fun memoryContext(task: String, profile: ModelProfile): String = try {
        memory()?.promptContext(task, false, settings.shareMemoryWithCloud).orEmpty()
    } catch (_: RuntimeException) {
        ""
    }

    fun hasCloudModel(): Boolean = settings.modelsInOrder().any {
        !Endpoints.isLocal(it.baseUrl) && (!settings.freeAiOnly || it.providerId in FREE_CLOUD_PROVIDERS)
    }

    fun localFirst(): Boolean = false

    fun localFailureHint(): String = "Online AI connection unavailable. Check internet and configured cloud model keys."
}
