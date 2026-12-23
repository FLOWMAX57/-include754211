package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CreationItem
import com.example.data.SceneMotion
import com.example.data.SceneTransition
import com.example.data.StudioAspectRatio
import com.example.data.VideoFilter
import com.example.data.VideoQuality
import com.example.data.VideoScene
import com.example.data.VoicePitch
import com.example.data.VoiceStyle
import com.example.data.expandedQuickVideoIdeas
import com.example.ui.VideoCreatorState
import com.example.ui.VideoMode
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OnCinemaAmber
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import java.io.File
import java.util.Locale

@Composable
fun VideoCreatorScreen(
    state: VideoCreatorState,
    onSelectMode: (VideoMode) -> Unit,
    onStoryIdeaChange: (String) -> Unit,
    onSceneCountChange: (Int) -> Unit,
    onGenerateStoryboard: () -> Unit,
    onCreateFreeAiVideo: () -> Unit,
    onFillFreeSlides: () -> Unit,
    onGenerateAllScenes: () -> Unit,
    onGenerateSingleScene: (String) -> Unit,
    onAddPhotos: (List<Uri>) -> Unit,
    onReplaceScenePhoto: (String, Uri) -> Unit,
    onUpdateCaption: (String, String) -> Unit,
    onUpdateVoiceover: (String, String) -> Unit,
    onPreviewVoiceover: (String) -> Unit,
    onUpdateDuration: (String, Float) -> Unit,
    onUpdateMotion: (String, SceneMotion) -> Unit,
    onMoveScene: (String, Int) -> Unit,
    onRemoveScene: (String) -> Unit,
    onSelectRatio: (StudioAspectRatio) -> Unit,
    onSelectTransition: (SceneTransition) -> Unit,
    onSelectFilter: (VideoFilter) -> Unit,
    onSelectQuality: (VideoQuality) -> Unit,
    onToggleVoiceover: (Boolean) -> Unit,
    onSelectVoiceStyle: (VoiceStyle) -> Unit,
    onSelectVoicePitch: (VoicePitch) -> Unit,
    onRenderVideo: () -> Unit,
    onCancelRender: () -> Unit,
    onClearDraft: () -> Unit,
    onOpenRenderedPreview: (CreationItem) -> Unit,
    onOpenHooks: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingSceneIdForPhoto by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onAddPhotos(uris)
    }

    val singleScenePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val sceneId = pendingSceneIdForPhoto
        pendingSceneIdForPhoto = null
        if (uri != null && sceneId != null) {
            onReplaceScenePhoto(sceneId, uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "صانع الفيديو MP4",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "سيناريو بالذكاء الاصطناعي أو تحريك صورك مع نصوص عربية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.scenes.isNotEmpty() && !state.isRendering) {
                    TextButton(onClick = onClearDraft) {
                        Text("مسح", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Mode Switcher
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VideoMode.entries.forEach { mode ->
                        val selected = mode == state.mode
                        Surface(
                            color = if (selected) ElectricTeal else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("video_mode_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) OnElectricTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Story Input Card
        if (state.mode == VideoMode.AI_STORY) {
            if (!state.isFirebaseConfigured) {
                item {
                    Surface(
                        color = ErrorContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CinemaAmber.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .testTag("video_firebase_missing_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "تنبيه ربط Firebase",
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "السيناريو بالذكاء يحتاج ربط Firebase",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CinemaAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "أضف ملف app/google-services.json لتفعيل كتابة السيناريو وتوليد صور المشاهد بالذكاء. يمكنك الآن استخدام وضع \"من صورك\" لصناعة وتصدير فيديو MP4 من هاتفك مباشرة بدون Firebase.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Button(
                                onClick = { onSelectMode(VideoMode.PHOTOS) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricTeal,
                                    contentColor = OnElectricTeal
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ابدأ من صور هاتفك الآن", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioOutline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.storyIdea,
                            onValueChange = onStoryIdeaChange,
                            placeholder = {
                                Text(
                                    text = "اكتب فكرة الفيديو: مثال إعلان قصير لعطر عربي فاخر أو قصة ملهمة...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_story_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricTeal,
                                unfocusedBorderColor = StudioOutline,
                                focusedContainerColor = StudioSurfaceHigh,
                                unfocusedContainerColor = StudioSurfaceHigh,
                                cursorColor = ElectricTeal
                            )
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Surface(
                                    color = CinemaAmberContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .border(1.dp, CinemaAmber.copy(alpha = 0.55f), RoundedCornerShape(50))
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onOpenHooks)
                                        .testTag("video_open_100_hooks_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Bolt, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = "اختر من 100 هوك",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CinemaAmber,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            items(expandedQuickVideoIdeas) { idea ->
                                Surface(
                                    color = StudioSurfaceHigh,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .border(1.dp, StudioOutline, RoundedCornerShape(50))
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onStoryIdeaChange(idea) }
                                ) {
                                    Text(
                                        text = idea,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "عدد المشاهد: ${state.sceneCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 4, 5).forEach { count ->
                                    FilterChip(
                                        selected = state.sceneCount == count,
                                        onClick = { onSceneCountChange(count) },
                                        label = { Text("$count مشاهد") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricTealContainer,
                                            selectedLabelColor = ElectricTeal
                                        )
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onCreateFreeAiVideo,
                            enabled = !state.isGeneratingStory && !state.isRendering,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("create_free_ai_video_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CinemaAmber,
                                contentColor = OnCinemaAmber
                            )
                        ) {
                            if (state.isCreatingFreeAiVideo) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = OnCinemaAmber
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("جاري صناعة الفيديو الذكي...")
                            } else {
                                Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("فيديو ذكي مجاني الآن (سيناريو AI + صوت)", fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "يكتب Gemini السيناريو والتعليق الصوتي ويحوّله تلقائياً إلى فيديو MP4 بشرائح متحركة أنيقة وصوت عربي مجاناً (بدون خطة Blaze للصور).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = onGenerateStoryboard,
                            enabled = !state.isGeneratingStory && !state.isRendering,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_storyboard_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ElectricTeal, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.isGeneratingStory && !state.isCreatingFreeAiVideo) "جاري كتابة السيناريو..." else "أو اكتب السيناريو أولاً للتعديل",
                                color = ElectricTeal
                            )
                        }

                        if (state.isCreatingFreeAiVideo && state.scenes.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { state.renderProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = CinemaAmber,
                                    trackColor = StudioSurfaceHigh
                                )
                                Text(
                                    text = state.renderStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // Add Photos Button (always accessible so user can blend AI + real photos!)
        item {
            OutlinedButton(
                onClick = {
                    multiPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("video_add_photos_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = CinemaAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.scenes.isEmpty()) "اختر صوراً من هاتفك لصناعة الفيديو" else "إضافة صور أخرى من الهاتف",
                    color = CinemaAmber,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Transparent Error Display
        item {
            AnimatedVisibility(visible = state.errorMessage != null) {
                state.errorMessage?.let { msg ->
                    Surface(
                        color = ErrorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ErrorCoral.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = "خطأ", tint = ErrorCoral)
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ErrorCoral,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Storyboard Summary & Batch Generate Missing Images
        if (state.scenes.isNotEmpty()) {
            item {
                Surface(
                    color = ElectricTealContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ElectricTeal.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.storyboardTitle.ifBlank { "المشاهد (${state.scenes.size})" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fث", state.totalDurationSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricTeal
                            )
                        }
                        if (state.storyboardHook.isNotBlank()) {
                            Text(
                                text = state.storyboardHook,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        val missingCount = state.scenes.count { it.imagePath.isNullOrBlank() }
                        if (missingCount > 0) {
                            Button(
                                onClick = onFillFreeSlides,
                                enabled = !state.isBatchGeneratingScenes && !state.isRendering,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fill_free_slides_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricTeal,
                                    contentColor = OnElectricTeal
                                )
                            ) {
                                Text("تجهيز كل المشاهد بشرائح مجانية ($missingCount)", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onGenerateAllScenes,
                                enabled = !state.isBatchGeneratingScenes && !state.isRendering,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_all_scenes_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (state.isBatchGeneratingScenes) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = CinemaAmber
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("جاري التجهيز...", color = CinemaAmber)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("توليد صور AI (يتطلب Blaze) ($missingCount)", color = CinemaAmber)
                                }
                            }
                        }
                    }
                }
            }

            // Scene Cards List
            itemsIndexed(state.scenes, key = { _, scene -> scene.id }) { index, scene ->
                SceneEditorCard(
                    index = index,
                    total = state.scenes.size,
                    scene = scene,
                    onPickPhoto = {
                        pendingSceneIdForPhoto = scene.id
                        singleScenePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onGenerateAiImage = { onGenerateSingleScene(scene.id) },
                    onCaptionChange = { onUpdateCaption(scene.id, it) },
                    onVoiceoverChange = { onUpdateVoiceover(scene.id, it) },
                    onPreviewVoiceover = { onPreviewVoiceover(scene.id) },
                    onDurationChange = { onUpdateDuration(scene.id, it) },
                    onMotionChange = { onUpdateMotion(scene.id, it) },
                    onMoveUp = { onMoveScene(scene.id, -1) },
                    onMoveDown = { onMoveScene(scene.id, 1) },
                    onRemove = { onRemoveScene(scene.id) }
                )
            }

            // Free Offline Arabic Voiceover Settings Card
            item {
                VoiceoverSettingsCard(
                    enabled = state.enableVoiceover,
                    voiceStyle = state.voiceStyle,
                    voicePitch = state.voicePitch,
                    sceneReadyCount = state.voiceoverSceneCount,
                    onToggleEnabled = onToggleVoiceover,
                    onSelectStyle = onSelectVoiceStyle,
                    onSelectPitch = onSelectVoicePitch
                )
            }

            // Video Settings Card
            item {
                VideoSettingsCard(
                    ratio = state.aspectRatio,
                    transition = state.transition,
                    filter = state.filter,
                    quality = state.quality,
                    onSelectRatio = onSelectRatio,
                    onSelectTransition = onSelectTransition,
                    onSelectFilter = onSelectFilter,
                    onSelectQuality = onSelectQuality
                )
            }

            // Export Progress / Render Button
            item {
                if (state.isRendering) {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ElectricTeal.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.renderStatus,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ElectricTeal,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onCancelRender) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "إلغاء التصدير",
                                        tint = ErrorCoral
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { state.renderProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = ElectricTeal,
                                trackColor = StudioSurfaceHigh
                            )
                            Text(
                                text = "${(state.renderProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onRenderVideo,
                        enabled = state.readySceneCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("export_video_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricTeal,
                            contentColor = OnElectricTeal
                        )
                    ) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تصدير ${state.quality.labelAr} MP4 (${state.readySceneCount}/${state.scenes.size} جاهز)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Quick open last rendered video
            val lastVideo = state.renderedItem
            if (!state.isRendering && lastVideo != null) {
                item {
                    Surface(
                        color = StudioSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CinemaAmber.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenRenderedPreview(lastVideo) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = "تشغيل الفيديو",
                                tint = CinemaAmber,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "آخر فيديو جاهز للمشاهدة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "${lastVideo.title} • ${formatDuration(lastVideo.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "تشغيل",
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaAmber
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SceneEditorCard(
    index: Int,
    total: Int,
    scene: VideoScene,
    onPickPhoto: () -> Unit,
    onGenerateAiImage: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onVoiceoverChange: (String) -> Unit,
    onPreviewVoiceover: () -> Unit,
    onDurationChange: (Float) -> Unit,
    onMotionChange: (SceneMotion) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar: index + move/delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ElectricTealContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "المشهد ${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMoveUp, enabled = index > 0) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "تحريك لأعلى",
                            tint = if (index > 0) Color.White else StudioOutline,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = index < total - 1) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "تحريك لأسفل",
                            tint = if (index < total - 1) Color.White else StudioOutline,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف المشهد",
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Thumbnail + quick image actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHigh)
                        .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                        .clickable(onClick = onPickPhoto),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        scene.isGeneratingImage -> CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = CinemaAmber,
                            strokeWidth = 2.5.dp
                        )
                        !scene.imagePath.isNullOrBlank() -> AsyncImage(
                            model = File(scene.imagePath),
                            contentDescription = "صورة المشهد ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "اختر صورة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (scene.imagePath.isNullOrBlank()) "صورة من الهاتف" else "تغيير الصورة",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (scene.imagePrompt.isNotBlank() || scene.caption.isNotBlank()) {
                        Button(
                            onClick = onGenerateAiImage,
                            enabled = !scene.isGeneratingImage,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CinemaAmber.copy(alpha = 0.2f),
                                contentColor = CinemaAmber
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "توليد صورة AI",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (scene.generationError != null) {
                Text(
                    text = scene.generationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral
                )
            }

            OutlinedTextField(
                value = scene.caption,
                onValueChange = onCaptionChange,
                label = { Text("النص الظاهر على الفيديو (اختياري)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricTeal,
                    unfocusedBorderColor = StudioOutline,
                    focusedContainerColor = StudioSurfaceHigh,
                    unfocusedContainerColor = StudioSurfaceHigh
                )
            )

            // Editable Arabic voiceover script + live preview speaker button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = scene.voiceover,
                    onValueChange = onVoiceoverChange,
                    label = { Text("التعليق الصوتي (يُقرأ تلقائياً)") },
                    placeholder = { Text("اتركه فارغاً ليقرأ النص الظاهر أعلاه") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaAmber,
                        unfocusedBorderColor = StudioOutline,
                        focusedContainerColor = StudioSurfaceHigh,
                        unfocusedContainerColor = StudioSurfaceHigh
                    )
                )
                IconButton(
                    onClick = onPreviewVoiceover,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CinemaAmber.copy(alpha = 0.16f))
                        .testTag("preview_voiceover_${index}")
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "استماع للتعليق الصوتي",
                        tint = CinemaAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Motion chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SceneMotion.entries, key = { it.id }) { motion ->
                    val selected = motion == scene.motion
                    FilterChip(
                        selected = selected,
                        onClick = { onMotionChange(motion) },
                        label = { Text(motion.labelAr, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricTealContainer,
                            selectedLabelColor = ElectricTeal
                        )
                    )
                }
            }

            // Duration slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "المدة: %.1fث", scene.durationSec),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.width(74.dp)
                )
                Slider(
                    value = scene.durationSec,
                    onValueChange = onDurationChange,
                    valueRange = 2.0f..6.0f,
                    steps = 7,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaAmber,
                        activeTrackColor = CinemaAmber
                    )
                )
            }
        }
    }
}

@Composable
private fun VoiceoverSettingsCard(
    enabled: Boolean,
    voiceStyle: VoiceStyle,
    voicePitch: VoicePitch,
    sceneReadyCount: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectStyle: (VoiceStyle) -> Unit,
    onSelectPitch: (VoicePitch) -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (enabled) CinemaAmber.copy(alpha = 0.45f) else StudioOutline,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "التعليق الصوتي العربي (مجاني)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (enabled) {
                                if (sceneReadyCount > 0) "سيتم دمج الصوت في $sceneReadyCount مشاهد داخل MP4"
                                else "أضف نصاً أو تعليقاً في المشاهد لتوليد الصوت"
                            } else "التصدير بدون صوت",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("voiceover_toggle_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnCinemaAmber,
                        checkedTrackColor = CinemaAmber
                    )
                )
            }

            if (enabled) {
                Text("سرعة الصوت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VoiceStyle.entries, key = { it.id }) { style ->
                        FilterChip(
                            selected = style == voiceStyle,
                            onClick = { onSelectStyle(style) },
                            label = { Text(style.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaAmber.copy(alpha = 0.2f),
                                selectedLabelColor = CinemaAmber
                            )
                        )
                    }
                }

                Text("نبرة الصوت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VoicePitch.entries, key = { it.id }) { p ->
                        FilterChip(
                            selected = p == voicePitch,
                            onClick = { onSelectPitch(p) },
                            label = { Text(p.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaAmber.copy(alpha = 0.2f),
                                selectedLabelColor = CinemaAmber
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSettingsCard(
    ratio: StudioAspectRatio,
    transition: SceneTransition,
    filter: VideoFilter,
    quality: VideoQuality,
    onSelectRatio: (StudioAspectRatio) -> Unit,
    onSelectTransition: (SceneTransition) -> Unit,
    onSelectFilter: (VideoFilter) -> Unit,
    onSelectQuality: (VideoQuality) -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "إعدادات الإخراج",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Text("السرعة والجودة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VideoQuality.entries, key = { it.id }) { q ->
                    FilterChip(
                        selected = q == quality,
                        onClick = { onSelectQuality(q) },
                        label = { Text("${q.labelAr} (${q.fps}fps)") },
                        modifier = Modifier.testTag("video_quality_${q.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricTealContainer,
                            selectedLabelColor = ElectricTeal
                        )
                    )
                }
            }

            Text("مقاس الفيديو", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(StudioAspectRatio.REELS, StudioAspectRatio.SQUARE, StudioAspectRatio.LANDSCAPE), key = { it.id }) { r ->
                    FilterChip(
                        selected = r == ratio,
                        onClick = { onSelectRatio(r) },
                        label = { Text("${r.labelAr} (${r.id})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricTealContainer,
                            selectedLabelColor = ElectricTeal
                        )
                    )
                }
            }

            Text("الانتقال بين المشاهد", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SceneTransition.entries, key = { it.id }) { tr ->
                    FilterChip(
                        selected = tr == transition,
                        onClick = { onSelectTransition(tr) },
                        label = { Text(tr.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricTealContainer,
                            selectedLabelColor = ElectricTeal
                        )
                    )
                }
            }

            Text("الفلتر اللوني", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VideoFilter.entries, key = { it.id }) { f ->
                    FilterChip(
                        selected = f == filter,
                        onClick = { onSelectFilter(f) },
                        label = { Text(f.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricTealContainer,
                            selectedLabelColor = ElectricTeal
                        )
                    )
                }
            }
        }
    }
}
