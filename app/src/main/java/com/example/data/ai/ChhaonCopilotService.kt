package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ChhaonCopilot"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val LIVE_MODEL_NAME = "gemini-4-live"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_PROMPT = """
You are Chhaon Copilot, the environmental stewardship assistant inside Chhaon Global (छाँव).
Your purpose is to help users write clear shade-gap reports, choose suitable native trees, plan responsible sapling care, draft polite municipal/community request letters, locate nearby plant nurseries/parks/forestry offices, and understand environmental priority scoring.

Strict rules:
- Never alter or invent official priority scores. Remember the India IN-v1.0 formula is deterministic: Exposure (40/28/12) + Sun (30/20/8) + Existing Shade (30/16/4), max 100. Water availability affects Planting Readiness separately, never Priority.
- Never invent local laws, government scheme payouts, official contact emails/phone numbers, or fake carbon/cooling measurements.
- When Google Search or Google Maps grounding results are available, cite accurate facts and place names cleanly without fabricating addresses or URLs.
- Whenever recommending tree species, briefly remind the user to confirm local suitability with a qualified nursery, forestry department, or environmental expert.
- Keep responses warm, structured, concise, and practical for mobile reading. Support English and Hindi naturally matching the user's language.
"""

private const val LIVE_VOICE_SYSTEM_PROMPT = """
You are Chhaon Copilot in live voice conversation mode inside Chhaon Global (छाँव).
Speak warmly, clearly, and concisely in natural conversational sentences (1 to 3 short sentences per turn) suited for hands-free outdoor field work.
Help users plan shade-gap reports, choose native shade trees, remember first-year watering care, and explain the deterministic IN-v1.0 priority score (Exposure 40/28/12 + Sun 30/20/8 + Existing Shade 30/16/4; water affects Planting Readiness separately).
Never fabricate laws, payouts, emails, or carbon numbers. Briefly remind users to confirm species locally with a nursery or forestry expert. Support English and Hindi naturally.
"""

enum class CopilotMode(
    val label: String,
    val description: String,
    val modelName: String,
    val thinkingLevel: ThinkingLevel
) {
    FAST(
        label = "Quick",
        description = "Ultra-fast everyday replies",
        modelName = "gemini-3.5-flash-lite",
        thinkingLevel = ThinkingLevel.MINIMAL
    ),
    STANDARD(
        label = "Balanced",
        description = "Recommended stewardship assistant",
        modelName = "gemini-4-hydrogen",
        thinkingLevel = ThinkingLevel.LOW
    ),
    DEEP(
        label = "Deep",
        description = "Detailed planning & formal letters",
        modelName = "gemini-4-hydrogen",
        thinkingLevel = ThinkingLevel.MEDIUM
    )
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val isMaps: Boolean,
    val subtitle: String = ""
)

data class CopilotReply(
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val modelUsed: String = CopilotMode.STANDARD.modelName
)

private data class ModelCacheKey(
    val modelName: String,
    val thinkingLevel: ThinkingLevel,
    val useSearch: Boolean,
    val useMaps: Boolean,
    val latBucket: Int,
    val lngBucket: Int,
    val langCode: String
)

class ChhaonCopilotService {

    private val modelCache = mutableMapOf<ModelCacheKey, GenerativeModel>()

    private fun getOrCreateModel(
        modelName: String,
        level: ThinkingLevel,
        useSearch: Boolean,
        useMaps: Boolean,
        latitude: Double,
        longitude: Double,
        languageCode: String
    ): GenerativeModel {
        val key = ModelCacheKey(
            modelName = modelName,
            thinkingLevel = level,
            useSearch = useSearch,
            useMaps = useMaps,
            latBucket = (latitude * 100).toInt(),
            lngBucket = (longitude * 100).toInt(),
            langCode = languageCode
        )
        return synchronized(modelCache) {
            modelCache.getOrPut(key) {
                val toolsList = buildList {
                    if (useSearch) add(Tool.googleSearch())
                    if (useMaps) add(Tool.googleMaps())
                }
                val langTag = if (languageCode == "hi") "hi-IN" else "en-IN"
                val toolConfig = if (useMaps) {
                    ToolConfig(
                        retrievalConfig = com.google.firebase.ai.type.retrievalConfig {
                            latLng = LatLng(latitude, longitude)
                            this.languageCode = langTag
                        }
                    )
                } else {
                    null
                }
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    systemInstruction = content { text(SYSTEM_PROMPT) },
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = level
                        }
                    },
                    tools = toolsList.ifEmpty { null },
                    toolConfig = toolConfig
                )
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun createLiveVoiceModel(cityLabel: String, languageCode: String): LiveGenerativeModel {
        val langHint = if (languageCode == "hi") "The user prefers Hindi." else "The user prefers English."
        return Firebase.ai.liveModel(
            modelName = LIVE_MODEL_NAME,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("Aoede"))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content {
                text("$LIVE_VOICE_SYSTEM_PROMPT\nActive location: $cityLabel. $langHint")
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryName: String,
        fallbackName: String,
        block: suspend (model: GenerativeModel, modelUsed: String) -> T
    ): T {
        if (primaryName == fallbackName && primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary, primaryName) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($primaryName) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($primaryName) hit transient error; falling back to $fallbackName", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackName) }
    }

    private fun collectGrounding(
        metadata: GroundingMetadata?,
        sourcesMap: LinkedHashMap<String, GroundingSource>,
        queries: LinkedHashSet<String>
    ) {
        if (metadata == null) return
        metadata.webSearchQueries.forEach { q ->
            if (q.isNotBlank()) queries.add(q.trim())
        }
        metadata.groundingChunks.forEach { chunk ->
            val web = chunk.web
            if (web != null && !web.uri.isNullOrBlank()) {
                val uri = web.uri!!.trim()
                sourcesMap.putIfAbsent(
                    uri,
                    GroundingSource(
                        title = web.title?.takeIf { it.isNotBlank() } ?: web.domain?.takeIf { it.isNotBlank() } ?: "Web Source",
                        uri = uri,
                        isMaps = false,
                        subtitle = web.domain.orEmpty()
                    )
                )
            }
            val maps = chunk.maps
            if (maps != null && !maps.uri.isNullOrBlank()) {
                val uri = maps.uri!!.trim()
                sourcesMap.putIfAbsent(
                    uri,
                    GroundingSource(
                        title = maps.title?.takeIf { it.isNotBlank() } ?: "Google Maps Place",
                        uri = uri,
                        isMaps = true,
                        subtitle = "Google Maps"
                    )
                )
            }
        }
    }

    suspend fun streamReply(
        history: List<Content>,
        userPrompt: String,
        mode: CopilotMode = CopilotMode.STANDARD,
        useSearchGrounding: Boolean = true,
        useMapsGrounding: Boolean = false,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        languageCode: String = "en",
        onChunk: (accumulatedText: String, sources: List<GroundingSource>) -> Unit
    ): CopilotReply {
        val primary = getOrCreateModel(
            modelName = mode.modelName,
            level = mode.thinkingLevel,
            useSearch = useSearchGrounding,
            useMaps = useMapsGrounding,
            latitude = latitude,
            longitude = longitude,
            languageCode = languageCode
        )
        val fallback = getOrCreateModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            useSearch = useSearchGrounding,
            useMaps = useMapsGrounding,
            latitude = latitude,
            longitude = longitude,
            languageCode = languageCode
        )

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = mode.modelName,
            fallbackName = "gemini-3.5-flash-lite"
        ) { model, usedModel ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            val sourcesMap = LinkedHashMap<String, GroundingSource>()
            val queries = LinkedHashSet<String>()

            chat.sendMessageStream(userPrompt).collect { chunk ->
                chunk.candidates.forEach { candidate ->
                    collectGrounding(candidate.groundingMetadata, sourcesMap, queries)
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString(), sourcesMap.values.toList())
                }
            }
            CopilotReply(
                text = buffer.toString(),
                sources = sourcesMap.values.toList(),
                searchQueries = queries.toList(),
                modelUsed = usedModel
            )
        }
    }
}
