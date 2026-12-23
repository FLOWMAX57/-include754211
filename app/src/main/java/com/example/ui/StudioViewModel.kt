package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStudioService
import com.example.data.ArtStyle
import com.example.data.CreationDatabase
import com.example.data.CreationItem
import com.example.data.CreationRepository
import com.example.data.MediaKind
import com.example.data.MediaStorageHelper
import com.example.data.SceneMotion
import com.example.data.SceneTransition
import com.example.data.StudioAspectRatio
import com.example.data.StudioTemplate
import com.example.data.VideoFilter
import com.example.data.VideoScene
import com.example.video.VideoRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "StudioViewModel"

enum class StudioTab(val labelAr: String) {
    HOME("الاستوديو"),
    IMAGE("صورة"),
    VIDEO("فيديو"),
    GALLERY("أعمالي")
}

enum class VideoMode(val labelAr: String) {
    AI_STORY("قصة بالذكاء"),
    PHOTOS("من صورك")
}

enum class GalleryFilter(val labelAr: String) {
    ALL("الكل"),
    VIDEO("فيديوهات"),
    IMAGE("صور")
}

data class ImageCreatorState(
    val prompt: String = "",
    val selectedStyle: ArtStyle = ArtStyle.CINEMATIC,
    val selectedRatio: StudioAspectRatio = StudioAspectRatio.SQUARE,
    val referenceBitmap: Bitmap? = null,
    val isEnhancingPrompt: Boolean = false,
    val isGenerating: Boolean = false,
    val elapsedSeconds: Int = 0,
    val generatedBitmap: Bitmap? = null,
    val generatedItem: CreationItem? = null,
    val errorMessage: String? = null
)

data class VideoCreatorState(
    val mode: VideoMode = VideoMode.AI_STORY,
    val storyIdea: String = "",
    val storyboardTitle: String = "",
    val storyboardHook: String = "",
    val sceneCount: Int = 4,
    val isGeneratingStory: Boolean = false,
    val isBatchGeneratingScenes: Boolean = false,
    val scenes: List<VideoScene> = emptyList(),
    val aspectRatio: StudioAspectRatio = StudioAspectRatio.REELS,
    val transition: SceneTransition = SceneTransition.CROSSFADE,
    val filter: VideoFilter = VideoFilter.WARM_CINEMA,
    val isRendering: Boolean = false,
    val renderProgress: Float = 0f,
    val renderStatus: String = "",
    val renderedItem: CreationItem? = null,
    val errorMessage: String? = null
) {
    val totalDurationSec: Float get() = scenes.sumOf { it.durationSec.toDouble() }.toFloat()
    val readySceneCount: Int get() = scenes.count { !it.imagePath.isNullOrBlank() }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val aiService = AiStudioService()
    private val repository = CreationRepository(
        CreationDatabase.getInstance(application).creationDao()
    )

    private val _currentTab = MutableStateFlow(StudioTab.HOME)
    val currentTab: StateFlow<StudioTab> = _currentTab.asStateFlow()

    private val _imageState = MutableStateFlow(ImageCreatorState())
    val imageState: StateFlow<ImageCreatorState> = _imageState.asStateFlow()

    private val _videoState = MutableStateFlow(VideoCreatorState())
    val videoState: StateFlow<VideoCreatorState> = _videoState.asStateFlow()

    private val _galleryFilter = MutableStateFlow(GalleryFilter.ALL)
    val galleryFilter: StateFlow<GalleryFilter> = _galleryFilter.asStateFlow()

    private val _previewItem = MutableStateFlow<CreationItem?>(null)
    val previewItem: StateFlow<CreationItem?> = _previewItem.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    val creations: StateFlow<List<CreationItem>> = repository.allCreations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var timerJob: Job? = null
    private var renderJob: Job? = null

    fun selectTab(tab: StudioTab) {
        _currentTab.value = tab
    }

    fun openPreview(item: CreationItem) {
        _previewItem.value = item
    }

    fun closePreview() {
        _previewItem.value = null
    }

    fun setGalleryFilter(filter: GalleryFilter) {
        _galleryFilter.value = filter
    }

    fun applyTemplate(template: StudioTemplate) {
        if (template.forVideo) {
            _videoState.update {
                it.copy(
                    mode = VideoMode.AI_STORY,
                    storyIdea = template.promptAr,
                    aspectRatio = template.ratio,
                    errorMessage = null
                )
            }
            _currentTab.value = StudioTab.VIDEO
        } else {
            _imageState.update {
                it.copy(
                    prompt = template.promptAr,
                    selectedStyle = template.style,
                    selectedRatio = template.ratio,
                    errorMessage = null
                )
            }
            _currentTab.value = StudioTab.IMAGE
        }
    }

    // --- Image Creator ---

    fun updateImagePrompt(value: String) {
        _imageState.update { it.copy(prompt = value, errorMessage = null) }
    }

    fun selectImageStyle(style: ArtStyle) {
        _imageState.update { it.copy(selectedStyle = style) }
    }

    fun selectImageRatio(ratio: StudioAspectRatio) {
        _imageState.update { it.copy(selectedRatio = ratio) }
    }

    fun setReferenceImageFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                MediaStorageHelper.decodeScaledBitmap(getApplication(), uri, maxDimension = 1024)
            }.onSuccess { bmp ->
                if (bmp != null) {
                    _imageState.update { it.copy(referenceBitmap = bmp, errorMessage = null) }
                    _toastMessage.tryEmit("تم إضافة الصورة للتعديل بالذكاء الاصطناعي")
                } else {
                    _toastMessage.tryEmit("تعذر تحميل الصورة المختارة")
                }
            }.onFailure {
                _toastMessage.tryEmit("تعذر قراءة الصورة المختارة")
            }
        }
    }

    fun clearReferenceImage() {
        _imageState.update { it.copy(referenceBitmap = null) }
    }

    fun startEditingCurrentImage() {
        val current = _imageState.value.generatedBitmap ?: return
        _imageState.update {
            it.copy(
                referenceBitmap = current,
                prompt = "",
                errorMessage = null
            )
        }
        _toastMessage.tryEmit("اكتب التعديل المطلوب على الصورة ثم اضغط إنشاء")
    }

    fun enhanceImagePrompt() {
        val state = _imageState.value
        val idea = state.prompt.trim()
        if (idea.isBlank()) {
            _imageState.update { it.copy(errorMessage = "اكتب فكرة قصيرة أولاً لتحسينها بالذكاء الاصطناعي.") }
            return
        }
        if (state.isEnhancingPrompt || state.isGenerating) return

        viewModelScope.launch {
            _imageState.update { it.copy(isEnhancingPrompt = true, errorMessage = null) }
            try {
                val enhanced = aiService.enhancePromptStream(
                    idea = idea,
                    style = state.selectedStyle,
                    onPartialText = { partial ->
                        _imageState.update { it.copy(prompt = partial) }
                    }
                )
                if (enhanced.isNotBlank()) {
                    _imageState.update { it.copy(prompt = enhanced, isEnhancingPrompt = false) }
                } else {
                    _imageState.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            errorMessage = "لم يُرجع الذكاء الاصطناعي وصفاً محسّناً."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt enhancement failed", e)
                _imageState.update {
                    it.copy(
                        isEnhancingPrompt = false,
                        errorMessage = AiStudioService.readableArabicError(e)
                    )
                }
            }
        }
    }

    fun generateImage() {
        val state = _imageState.value
        val prompt = state.prompt.trim()
        if (prompt.isBlank()) {
            _imageState.update {
                it.copy(
                    errorMessage = if (state.referenceBitmap != null) {
                        "اكتب التعديل الذي تريد تطبيقه على الصورة."
                    } else {
                        "اكتب وصف الصورة التي تريد إنشاءها."
                    }
                )
            }
            return
        }
        if (state.isGenerating) return

        timerJob?.cancel()
        _imageState.update {
            it.copy(
                isGenerating = true,
                elapsedSeconds = 0,
                errorMessage = null
            )
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _imageState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }

        viewModelScope.launch {
            try {
                val bitmap = if (state.referenceBitmap != null) {
                    aiService.editImage(state.referenceBitmap, prompt, state.selectedRatio)
                } else {
                    aiService.generateImage(prompt, state.selectedStyle, state.selectedRatio)
                }

                val savedFile = MediaStorageHelper.saveBitmapInternal(
                    getApplication(),
                    bitmap,
                    prefix = "ai_img"
                )
                val shortTitle = prompt.take(36).ifBlank { "صورة بالذكاء الاصطناعي" }
                val newItem = CreationItem(
                    title = shortTitle,
                    prompt = prompt,
                    mediaKind = MediaKind.IMAGE.name,
                    filePath = savedFile.absolutePath,
                    thumbnailPath = savedFile.absolutePath,
                    aspectRatio = state.selectedRatio.id,
                    styleLabel = state.selectedStyle.labelAr
                )
                val id = repository.saveCreation(newItem)
                val persisted = newItem.copy(id = id)

                _imageState.update {
                    it.copy(
                        isGenerating = false,
                        generatedBitmap = bitmap,
                        generatedItem = persisted,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit("تم إنشاء الصورة وحفظها في أعمالي!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = AiStudioService.readableArabicError(e)
                    )
                }
            } finally {
                timerJob?.cancel()
            }
        }
    }

    fun sendImageToVideo(item: CreationItem) {
        if (item.isVideo) return
        val newScene = VideoScene(
            id = UUID.randomUUID().toString(),
            caption = item.title,
            imagePrompt = item.prompt,
            imagePath = item.filePath,
            durationSec = 3.5f,
            motion = SceneMotion.entries[_videoState.value.scenes.size % SceneMotion.entries.size]
        )
        _videoState.update {
            it.copy(
                mode = VideoMode.PHOTOS,
                scenes = it.scenes + newScene,
                aspectRatio = StudioAspectRatio.fromId(item.aspectRatio),
                errorMessage = null
            )
        }
        _previewItem.value = null
        _currentTab.value = StudioTab.VIDEO
        _toastMessage.tryEmit("تمت إضافة الصورة كمشهد في صانع الفيديو")
    }

    // --- Video Creator ---

    fun setVideoMode(mode: VideoMode) {
        _videoState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun updateStoryIdea(value: String) {
        _videoState.update { it.copy(storyIdea = value, errorMessage = null) }
    }

    fun setSceneCount(count: Int) {
        _videoState.update { it.copy(sceneCount = count.coerceIn(2, 6)) }
    }

    fun setVideoAspectRatio(ratio: StudioAspectRatio) {
        _videoState.update { it.copy(aspectRatio = ratio) }
    }

    fun setVideoTransition(transition: SceneTransition) {
        _videoState.update { it.copy(transition = transition) }
    }

    fun setVideoFilter(filter: VideoFilter) {
        _videoState.update { it.copy(filter = filter) }
    }

    fun generateStoryboard() {
        val state = _videoState.value
        val idea = state.storyIdea.trim()
        if (idea.isBlank()) {
            _videoState.update { it.copy(errorMessage = "اكتب فكرة الفيديو أو القصة أولاً.") }
            return
        }
        if (state.isGeneratingStory) return

        viewModelScope.launch {
            _videoState.update { it.copy(isGeneratingStory = true, errorMessage = null) }
            try {
                val result = aiService.generateStoryboard(
                    idea = idea,
                    sceneCount = state.sceneCount,
                    aspectRatio = state.aspectRatio
                )
                val scenes = result.scenes.mapIndexed { idx, draft ->
                    val motion = when (draft.motionHint) {
                        "zoom_out" -> SceneMotion.ZOOM_OUT
                        "pan_left" -> SceneMotion.PAN_LEFT
                        "pan_right" -> SceneMotion.PAN_RIGHT
                        else -> if (idx % 2 == 0) SceneMotion.ZOOM_IN else SceneMotion.PAN_LEFT
                    }
                    VideoScene(
                        id = UUID.randomUUID().toString(),
                        caption = draft.caption,
                        voiceover = draft.voiceover,
                        imagePrompt = draft.imagePrompt,
                        durationSec = 3.5f,
                        motion = motion
                    )
                }
                _videoState.update {
                    it.copy(
                        isGeneratingStory = false,
                        storyboardTitle = result.title,
                        storyboardHook = result.hook,
                        scenes = scenes,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit("تم إنشاء السيناريو! يمكنك توليد صور المشاهد أو اختيارها من هاتفك")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard generation failed", e)
                _videoState.update {
                    it.copy(
                        isGeneratingStory = false,
                        errorMessage = AiStudioService.readableArabicError(e)
                    )
                }
            }
        }
    }

    fun generateImageForScene(sceneId: String) {
        val target = _videoState.value.scenes.find { it.id == sceneId } ?: return
        val prompt = target.imagePrompt.ifBlank { target.caption }
        if (prompt.isBlank()) {
            _toastMessage.tryEmit("أضف وصفاً للمشهد أولاً")
            return
        }
        val ratio = _videoState.value.aspectRatio

        viewModelScope.launch {
            updateScene(sceneId) { it.copy(isGeneratingImage = true, generationError = null) }
            try {
                val bmp = aiService.generateSceneImage(prompt, ratio)
                val file = MediaStorageHelper.saveBitmapInternal(getApplication(), bmp, prefix = "ai_scene")
                bmp.recycle()
                updateScene(sceneId) {
                    it.copy(
                        imagePath = file.absolutePath,
                        isGeneratingImage = false,
                        generationError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene image generation failed", e)
                val msg = AiStudioService.readableArabicError(e)
                updateScene(sceneId) {
                    it.copy(
                        isGeneratingImage = false,
                        generationError = msg
                    )
                }
                _videoState.update { it.copy(errorMessage = msg) }
            }
        }
    }

    fun generateAllMissingSceneImages() {
        if (_videoState.value.isBatchGeneratingScenes) return
        val missing = _videoState.value.scenes.filter { it.imagePath.isNullOrBlank() }
        if (missing.isEmpty()) {
            _toastMessage.tryEmit("جميع المشاهد تحتوي على صور جاهزة!")
            return
        }
        val ratio = _videoState.value.aspectRatio

        viewModelScope.launch {
            _videoState.update { it.copy(isBatchGeneratingScenes = true, errorMessage = null) }
            var hadError = false
            for (scene in missing) {
                val prompt = scene.imagePrompt.ifBlank { scene.caption }
                if (prompt.isBlank()) continue
                updateScene(scene.id) { it.copy(isGeneratingImage = true, generationError = null) }
                try {
                    val bmp = aiService.generateSceneImage(prompt, ratio)
                    val file = MediaStorageHelper.saveBitmapInternal(getApplication(), bmp, prefix = "ai_scene")
                    bmp.recycle()
                    updateScene(scene.id) {
                        it.copy(
                            imagePath = file.absolutePath,
                            isGeneratingImage = false,
                            generationError = null
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    hadError = true
                    val msg = AiStudioService.readableArabicError(e)
                    Log.e(TAG, "Batch scene image failed", e)
                    updateScene(scene.id) {
                        it.copy(isGeneratingImage = false, generationError = msg)
                    }
                    _videoState.update { it.copy(errorMessage = msg) }
                    break // Stop fast so we don't spam errors (e.g., billing/quota/403)
                }
            }
            _videoState.update { it.copy(isBatchGeneratingScenes = false) }
            if (!hadError) {
                _toastMessage.tryEmit("تم توليد صور جميع المشاهد! اضغط تصدير الفيديو الآن")
            }
        }
    }

    fun addPhotosToVideo(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val newScenes = mutableListOf<VideoScene>()
            for ((index, uri) in uris.withIndex()) {
                runCatching {
                    MediaStorageHelper.copyUriToInternal(getApplication(), uri)
                }.onSuccess { file ->
                    newScenes.add(
                        VideoScene(
                            id = UUID.randomUUID().toString(),
                            caption = "",
                            imagePath = file.absolutePath,
                            durationSec = 3.0f,
                            motion = SceneMotion.entries[(_videoState.value.scenes.size + index) % 4]
                        )
                    )
                }
            }
            if (newScenes.isNotEmpty()) {
                _videoState.update {
                    it.copy(
                        mode = VideoMode.PHOTOS,
                        scenes = it.scenes + newScenes,
                        errorMessage = null
                    )
                }
                _currentTab.value = StudioTab.VIDEO
                _toastMessage.tryEmit("تمت إضافة ${newScenes.size} صور إلى الفيديو")
            } else {
                _toastMessage.tryEmit("تعذر قراءة الصور المختارة")
            }
        }
    }

    fun replaceSceneImageFromUri(sceneId: String, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                MediaStorageHelper.copyUriToInternal(getApplication(), uri)
            }.onSuccess { file ->
                updateScene(sceneId) {
                    it.copy(
                        imagePath = file.absolutePath,
                        generationError = null
                    )
                }
                _toastMessage.tryEmit("تم تحديث صورة المشهد")
            }.onFailure {
                _toastMessage.tryEmit("تعذر تحميل الصورة المختارة")
            }
        }
    }

    fun updateSceneCaption(sceneId: String, caption: String) {
        updateScene(sceneId) { it.copy(caption = caption) }
    }

    fun updateSceneDuration(sceneId: String, sec: Float) {
        updateScene(sceneId) { it.copy(durationSec = sec.coerceIn(1.5f, 6.0f)) }
    }

    fun updateSceneMotion(sceneId: String, motion: SceneMotion) {
        updateScene(sceneId) { it.copy(motion = motion) }
    }

    fun moveScene(sceneId: String, delta: Int) {
        _videoState.update { state ->
            val list = state.scenes.toMutableList()
            val idx = list.indexOfFirst { it.id == sceneId }
            val target = idx + delta
            if (idx == -1 || target !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(target, item)
            state.copy(scenes = list)
        }
    }

    fun removeScene(sceneId: String) {
        _videoState.update { state ->
            state.copy(scenes = state.scenes.filterNot { it.id == sceneId })
        }
    }

    fun clearVideoDraft() {
        _videoState.update { VideoCreatorState(mode = it.mode) }
    }

    fun renderVideo() {
        val state = _videoState.value
        val readyScenes = state.scenes.filter { !it.imagePath.isNullOrBlank() }
        if (readyScenes.isEmpty()) {
            _videoState.update {
                it.copy(errorMessage = "أضف صورة واحدة على الأقل (من هاتفك أو بالتوليد) لتصدير الفيديو.")
            }
            return
        }
        if (state.isRendering) return

        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            _videoState.update {
                it.copy(
                    isRendering = true,
                    renderProgress = 0.02f,
                    renderStatus = "جاري بدء محرك الفيديو...",
                    errorMessage = null
                )
            }
            try {
                val result = VideoRenderer.renderVideo(
                    context = getApplication(),
                    scenes = readyScenes,
                    aspectRatio = state.aspectRatio,
                    transition = state.transition,
                    filter = state.filter,
                    onProgress = { progress, status ->
                        _videoState.update {
                            it.copy(renderProgress = progress, renderStatus = status)
                        }
                    }
                )
                val title = state.storyboardTitle.ifBlank {
                    state.storyIdea.take(36).ifBlank { "فيديو ستوديو إبداع" }
                }
                val item = CreationItem(
                    title = title,
                    prompt = state.storyIdea.ifBlank { readyScenes.joinToString(" • ") { it.caption }.take(120) },
                    mediaKind = MediaKind.VIDEO.name,
                    filePath = result.videoFile.absolutePath,
                    thumbnailPath = result.thumbnailFile.absolutePath,
                    aspectRatio = state.aspectRatio.id,
                    styleLabel = state.filter.labelAr,
                    durationMs = result.durationMs
                )
                val id = repository.saveCreation(item)
                val saved = item.copy(id = id)

                _videoState.update {
                    it.copy(
                        isRendering = false,
                        renderProgress = 1f,
                        renderStatus = "تم إنشاء الفيديو بنجاح!",
                        renderedItem = saved
                    )
                }
                _previewItem.value = saved
                _toastMessage.tryEmit("تم تصدير الفيديو MP4 وحفظه في أعمالي!")
            } catch (e: CancellationException) {
                _videoState.update {
                    it.copy(isRendering = false, renderProgress = 0f, renderStatus = "")
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video rendering failed", e)
                _videoState.update {
                    it.copy(
                        isRendering = false,
                        renderProgress = 0f,
                        renderStatus = "",
                        errorMessage = "فشل تصدير الفيديو: ${e.localizedMessage ?: "خطأ غير معروف"}"
                    )
                }
            }
        }
    }

    fun cancelRender() {
        renderJob?.cancel()
    }

    // --- Gallery & Export ---

    fun exportItemToPhoneGallery(item: CreationItem) {
        viewModelScope.launch {
            val res = MediaStorageHelper.exportToPublicGallery(
                context = getApplication(),
                filePath = item.filePath,
                isVideo = item.isVideo,
                displayName = item.title
            )
            res.onSuccess {
                _toastMessage.tryEmit(
                    if (item.isVideo) "تم حفظ الفيديو في معرض الهاتف (Movies/EbdaaStudio)"
                    else "تم حفظ الصورة في معرض الهاتف (Pictures/EbdaaStudio)"
                )
            }.onFailure { e ->
                _toastMessage.tryEmit("تعذر الحفظ: ${e.localizedMessage}")
            }
        }
    }

    fun deleteCreation(item: CreationItem) {
        viewModelScope.launch {
            repository.deleteCreation(item)
            if (_previewItem.value?.id == item.id) _previewItem.value = null
            _toastMessage.tryEmit("تم حذف العنصر")
        }
    }

    private fun updateScene(sceneId: String, transform: (VideoScene) -> VideoScene) {
        _videoState.update { state ->
            state.copy(
                scenes = state.scenes.map { if (it.id == sceneId) transform(it) else it }
            )
        }
    }
}
