package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ArtStyle
import com.example.data.StoryboardResult
import com.example.data.StoryboardSceneDraft
import com.example.data.StudioAspectRatio
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "AiStudioService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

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

class AiStudioService {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private val promptEnhancerInstruction = content {
        text(
            "You are an expert creative visual prompt director for an Arabic AI image generator. " +
                "The user sends a short idea in Arabic. Rewrite and expand it into ONE vivid, detailed, visually rich Arabic prompt " +
                "(describing subject, lighting, mood, camera angle, colors, and fine textures). " +
                "Keep it 1-2 cohesive sentences in natural Arabic with no quotes, no headings, no bullet points, and no commentary."
        )
    }

    private val primaryEnhancerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = promptEnhancerInstruction
        )
    }

    private val fallbackEnhancerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = promptEnhancerInstruction
        )
    }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short catchy Arabic title for the video"),
            "hook" to Schema.string(description = "Opening Arabic hook line to grab viewer attention"),
            "scenes" to Schema.array(
                description = "Ordered list of video scenes",
                items = Schema.obj(
                    properties = mapOf(
                        "caption" to Schema.string(description = "Short punchy Arabic on-screen subtitle, max 10 words"),
                        "voiceover" to Schema.string(description = "Natural Arabic voiceover narration sentence for this scene"),
                        "imagePrompt" to Schema.string(description = "Detailed English image generation prompt describing visual composition, lighting, colors, camera framing, no text inside image"),
                        "motionHint" to Schema.enumeration(
                            values = listOf("zoom_in", "zoom_out", "pan_left", "pan_right"),
                            description = "Suggested camera motion for this scene"
                        )
                    )
                )
            )
        )
    )

    private fun storyboardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val storyboardInstruction = content {
        text(
            "You are a senior Arabic short-form video director and scriptwriter. " +
                "Given a user idea in Arabic, create a cohesive, visually striking storyboard tailored for Reels/TikTok/YouTube. " +
                "All captions and voiceovers MUST be in crisp, engaging modern Arabic. " +
                "All imagePrompt fields MUST be vivid English prompts suitable for photorealistic image generation, strictly avoiding any text/letters/watermarks in the image, and keeping a unified visual style across scenes."
        )
    }

    private val primaryStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = storyboardConfig(ThinkingLevel.LOW),
            systemInstruction = storyboardInstruction
        )
    }

    private val fallbackStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = storyboardConfig(ThinkingLevel.MINIMAL),
            systemInstruction = storyboardInstruction
        )
    }

    private val imageModelCache = ConcurrentHashMap<StudioAspectRatio, GenerativeModel>()

    private fun createImageModel(aspectRatio: StudioAspectRatio): GenerativeModel {
        return imageModelCache.getOrPut(aspectRatio) {
            val sdkRatio = when (aspectRatio) {
                StudioAspectRatio.SQUARE -> AspectRatio.SQUARE_1x1
                StudioAspectRatio.REELS -> AspectRatio.PORTRAIT_9x16
                StudioAspectRatio.LANDSCAPE -> AspectRatio.LANDSCAPE_16x9
                StudioAspectRatio.PORTRAIT -> AspectRatio.PORTRAIT_3x4
                StudioAspectRatio.CLASSIC -> AspectRatio.LANDSCAPE_4x3
            }
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(sdkRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
            Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = config
            )
        }
    }

    suspend fun enhancePromptStream(
        idea: String,
        style: ArtStyle,
        onPartialText: (String) -> Unit
    ): String {
        val request = "الفكرة: $idea\nالأسلوب الفني المطلوب: ${style.labelAr}"
        return runWithFallback(primaryEnhancerModel, fallbackEnhancerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(request).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString().trim())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateStoryboard(
        idea: String,
        sceneCount: Int = 4,
        aspectRatio: StudioAspectRatio = StudioAspectRatio.REELS
    ): StoryboardResult {
        val prompt = "أنشئ سيناريو فيديو متكامل مكون من $sceneCount مشاهد فقط حول الفكرة التالية:\n\"$idea\"\n" +
            "نسبة العرض المستهدفة: ${aspectRatio.id} (${aspectRatio.labelAr})."

        val jsonText = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            error("لم يُرجع النموذج أي بيانات للسيناريو.")
        }

        val json = JSONObject(jsonText)
        val title = json.optString("title", "فيديو جديد")
        val hook = json.optString("hook", "")
        val scenesArray = json.getJSONArray("scenes")
        val scenes = buildList {
            for (i in 0 until scenesArray.length()) {
                val obj = scenesArray.getJSONObject(i)
                add(
                    StoryboardSceneDraft(
                        caption = obj.optString("caption"),
                        voiceover = obj.optString("voiceover"),
                        imagePrompt = obj.optString("imagePrompt"),
                        motionHint = obj.optString("motionHint", "zoom_in")
                    )
                )
            }
        }
        return StoryboardResult(title = title, hook = hook, scenes = scenes)
    }

    suspend fun generateImage(
        prompt: String,
        style: ArtStyle,
        aspectRatio: StudioAspectRatio
    ): Bitmap {
        val model = createImageModel(aspectRatio)
        val finalPrompt = buildString {
            append(prompt.trim())
            append(". Visual style: ")
            append(style.promptModifier)
            append(". High quality, clean composition, no watermarks.")
        }

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(finalPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("لم يتم إرجاع أي صورة من النموذج.")
        }
    }

    suspend fun generateSceneImage(
        imagePrompt: String,
        aspectRatio: StudioAspectRatio
    ): Bitmap {
        val model = createImageModel(aspectRatio)
        val finalPrompt = "$imagePrompt. Cohesive cinematic lighting, crisp detail, clean frame, no text, no watermark."
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(finalPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("لم يتم إرجاع صورة للمشهد.")
        }
    }

    suspend fun editImage(
        inputBitmap: Bitmap,
        editInstruction: String,
        aspectRatio: StudioAspectRatio
    ): Bitmap {
        val model = createImageModel(aspectRatio)
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                content {
                    image(inputBitmap)
                    text(editInstruction.trim())
                }
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("لم يتم إرجاع صورة معدّلة من النموذج.")
        }
    }

    companion object {
        fun readableArabicError(e: Throwable): String {
            val msg = e.localizedMessage.orEmpty()
            val lower = msg.lowercase()
            Log.w(TAG, "AI error details: $msg", e)
            return when {
                "firebaseapp" in lower && ("not initialized" in lower || "default" in lower) ->
                    "ميزات الذكاء الاصطناعي تحتاج ملف ربط Firebase (app/google-services.json). يمكنك الآن استخدام صانع الفيديو من صور هاتفك ومعرض أعمالي بدون ربط."
                e is TimeoutCancellationException || e is RequestTimeoutException ->
                    "انتهت مهلة التوليد. يُرجى المحاولة مرة أخرى."
                ("limit: 0" in lower || "free_tier" in lower || "free tier" in lower) ->
                    "توليد الصور بالذكاء الاصطناعي غير متاح على الخطة المجانية (الحصة الحالية 0). فعّل خطة الدفع حسب الاستخدام (Blaze) في مشروع Firebase، أو استخدم صانع الفيديو من صور هاتفك حالياً."
                "billing" in lower || "blaze" in lower ->
                    "توليد الصور بالذكاء الاصطناعي يتطلب تفعيل خطة Blaze في مشروع Firebase. يمكنك الآن استخدام صانع الفيديو من صور هاتفك بدون ربط."
                e is QuotaExceededException || "429" in lower || "quota" in lower || "resource_exhausted" in lower ->
                    "تم تجاوز حد الاستخدام مؤقتاً. انتظر قليلاً ثم حاول مرة أخرى أو تحقق من خطة Firebase (Blaze)."
                "app check" in lower || "403" in lower ->
                    "رفض الوصول (403). تأكد من تسجيل رمز App Check وتفعيل Firebase AI Logic. التفاصيل: ${msg.take(400)}"
                msg.isNotBlank() -> msg.take(220)
                else -> "حدث خطأ غير متوقع أثناء التوليد."
            }
        }
    }
}
