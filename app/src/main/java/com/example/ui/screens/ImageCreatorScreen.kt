package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ArtStyle
import com.example.data.CreationItem
import com.example.data.ImageCreatorMode
import com.example.data.MediaStorageHelper
import com.example.data.PosterFrameStyle
import com.example.data.PosterTheme
import com.example.data.StudioAspectRatio
import com.example.data.expandedQuickImageIdeas
import com.example.ui.ImageCreatorState
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OnCinemaAmber
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh

@Composable
fun ImageCreatorScreen(
    state: ImageCreatorState,
    onSelectMode: (ImageCreatorMode) -> Unit,
    onDesignerHeadlineChange: (String) -> Unit,
    onDesignerSubtitleChange: (String) -> Unit,
    onDesignerBadgeChange: (String) -> Unit,
    onSelectDesignerTheme: (PosterTheme) -> Unit,
    onSelectDesignerFrame: (PosterFrameStyle) -> Unit,
    onToggleDesignerAlignCenter: (Boolean) -> Unit,
    onPickDesignerBgUri: (android.net.Uri) -> Unit,
    onClearDesignerBg: () -> Unit,
    onExportFreeDesign: () -> Unit,
    onPromptChange: (String) -> Unit,
    onSelectStyle: (ArtStyle) -> Unit,
    onSelectRatio: (StudioAspectRatio) -> Unit,
    onPickReferenceUri: (android.net.Uri) -> Unit,
    onClearReference: () -> Unit,
    onEnhancePrompt: () -> Unit,
    onGenerate: () -> Unit,
    onCancelGenerate: () -> Unit,
    onSaveToPhone: (CreationItem) -> Unit,
    onEditCurrent: () -> Unit,
    onSendToVideo: (CreationItem) -> Unit,
    onOpenPhotoToVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickReferenceUri(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.mode == ImageCreatorMode.FREE_DESIGNER) {
                        "مصمم الصور والبطاقات"
                    } else if (state.referenceBitmap != null) {
                        "تعديل صورة بالذكاء الاصطناعي"
                    } else {
                        "توليد صورة بالذكاء الاصطناعي"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = if (state.mode == ImageCreatorMode.FREE_DESIGNER)
                        "صمّم بطاقات، إعلانات واقتباسات عربية مجاناً وفوراً"
                    else if (state.referenceBitmap != null)
                        "صف التعديلات التي تريد إضافتها أو تغييرها في صورتك"
                    else
                        "اكتب فكرتك بالعربية واختر الأسلوب والمقاس (يتطلب Blaze)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode Switcher: Free Offline Designer vs Firebase AI Logic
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
                    ImageCreatorMode.entries.forEach { mode ->
                        val selected = mode == state.mode
                        val activeBg = if (mode == ImageCreatorMode.FREE_DESIGNER) ElectricTeal else CinemaAmber
                        val activeFg = if (mode == ImageCreatorMode.FREE_DESIGNER) OnElectricTeal else OnCinemaAmber
                        Surface(
                            color = if (selected) activeBg else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("image_mode_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.mode == ImageCreatorMode.FREE_DESIGNER) {
            item {
                FreeDesignerCard(
                    state = state.designer,
                    selectedRatio = state.selectedRatio,
                    onHeadlineChange = onDesignerHeadlineChange,
                    onSubtitleChange = onDesignerSubtitleChange,
                    onBadgeChange = onDesignerBadgeChange,
                    onSelectTheme = onSelectDesignerTheme,
                    onSelectFrame = onSelectDesignerFrame,
                    onToggleAlignCenter = onToggleDesignerAlignCenter,
                    onPickBackgroundPhoto = onPickDesignerBgUri,
                    onClearBackgroundPhoto = onClearDesignerBg,
                    onSelectRatio = onSelectRatio,
                    onExportFreeImage = onExportFreeDesign
                )
            }
        } else {
        if (!state.isFirebaseConfigured) {
            item {
                Surface(
                    color = CinemaAmberContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CinemaAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .testTag("image_firebase_missing_banner")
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
                                text = "توليد الصور يحتاج ربط Firebase",
                                style = MaterialTheme.typography.titleSmall,
                                color = CinemaAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "ملف الربط app/google-services.json غير موجود في هذه النسخة، لذلك لن يعمل توليد الصور أو تحسين الوصف بالذكاء الاصطناعي. صانع الفيديو من صور هاتفك ومعرض أعمالي يعملان بالكامل بدون Firebase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        OutlinedButton(
                            onClick = onOpenPhotoToVideo,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieCreation,
                                contentDescription = null,
                                tint = ElectricTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("الانتقال لصانع الفيديو من صورك", color = ElectricTeal)
                        }
                    }
                }
            }
        }

        // Reference Image Slot (Image-to-Image editing)
        item {
            ReferenceImageStrip(
                referenceBitmap = state.referenceBitmap,
                onPickClick = {
                    singlePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearClick = onClearReference
            )
        }

        // Prompt Input Card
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.prompt,
                        onValueChange = onPromptChange,
                        placeholder = {
                            Text(
                                text = if (state.referenceBitmap != null)
                                    "مثال: غيّر الخلفية إلى شاطئ عند الغروب وأضف إضاءة دافئة..."
                                else
                                    "مثال: زجاجة عطر فاخرة على رخام أسود مع إضاءة ذهبية سينمائية...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_prompt_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaAmber,
                            unfocusedBorderColor = StudioOutline,
                            focusedContainerColor = StudioSurfaceHigh,
                            unfocusedContainerColor = StudioSurfaceHigh,
                            cursorColor = CinemaAmber
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onEnhancePrompt,
                            enabled = !state.isEnhancingPrompt && !state.isGenerating && state.prompt.isNotBlank(),
                            modifier = Modifier.testTag("enhance_prompt_button")
                        ) {
                            if (state.isEnhancingPrompt) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricTeal
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "تحسين الوصف",
                                    tint = ElectricTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.isEnhancingPrompt) "جاري التحسين..." else "حسّن الوصف بالذكاء",
                                color = ElectricTeal,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (state.prompt.isNotEmpty()) {
                            TextButton(onClick = { onPromptChange("") }) {
                                Text(
                                    text = "مسح",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Ideas
        if (state.referenceBitmap == null) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(expandedQuickImageIdeas) { idea ->
                        Surface(
                            color = StudioSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .border(1.dp, StudioOutline, RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .clickable { onPromptChange(idea) }
                        ) {
                            Text(
                                text = idea,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Art Style Selector
        if (state.referenceBitmap == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الأسلوب الفني",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ArtStyle.entries, key = { it.id }) { style ->
                            val selected = style == state.selectedStyle
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectStyle(style) },
                                label = {
                                    Text(
                                        text = style.labelAr,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CinemaAmberContainer,
                                    selectedLabelColor = CinemaAmber,
                                    containerColor = StudioSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = StudioOutline,
                                    selectedBorderColor = CinemaAmber
                                )
                            )
                        }
                    }
                }
            }
        }

        // Aspect Ratio Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "المقاس والأبعاد",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StudioAspectRatio.entries, key = { it.id }) { ratio ->
                        val selected = ratio == state.selectedRatio
                        Surface(
                            color = if (selected) CinemaAmberContainer else StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CinemaAmber else StudioOutline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectRatio(ratio) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .wrapAspectPreview(ratio.widthRatio, ratio.heightRatio)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (selected) CinemaAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                )
                                Text(
                                    text = "${ratio.labelAr} ${ratio.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) CinemaAmber else Color.White
                                )
                                Text(
                                    text = ratio.hintAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generate Primary Button
        item {
            Button(
                onClick = onGenerate,
                enabled = !state.isGenerating && !state.isEnhancingPrompt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_image_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaAmber,
                    contentColor = OnCinemaAmber
                )
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = OnCinemaAmber
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "جاري الإنشاء... (${state.elapsedSeconds}ث)",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.referenceBitmap != null) "تطبيق التعديل الآن" else "إنشاء الصورة بالذكاء الاصطناعي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "خطأ",
                                tint = ErrorCoral,
                                modifier = Modifier.size(22.dp)
                            )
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

        // Loading Shimmer Card
        if (state.isGenerating) {
            item {
                ShimmerGeneratingCard(
                    aspectRatio = state.selectedRatio,
                    elapsedSeconds = state.elapsedSeconds,
                    onCancel = onCancelGenerate
                )
            }
        }
        } // end AI_GENERATE branch

        // Generated Result Card
        val resultBitmap = state.generatedBitmap
        val resultItem = state.generatedItem
        if (!state.isGenerating && resultBitmap != null && resultItem != null) {
            item {
                GeneratedImageResultCard(
                    bitmap = resultBitmap,
                    item = resultItem,
                    onSaveToPhone = { onSaveToPhone(resultItem) },
                    onShare = { MediaStorageHelper.shareMedia(context, resultItem.filePath, isVideo = false) },
                    onEdit = onEditCurrent,
                    onSendToVideo = { onSendToVideo(resultItem) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

private fun Modifier.wrapAspectPreview(w: Float, h: Float): Modifier {
    val max = maxOf(w, h)
    val rw = (w / max).coerceIn(0.45f, 1f)
    val rh = (h / max).coerceIn(0.45f, 1f)
    return this.size(width = (22f * rw).dp, height = (22f * rh).dp)
}

@Composable
private fun ReferenceImageStrip(
    referenceBitmap: Bitmap?,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPickClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (referenceBitmap != null) {
                Image(
                    bitmap = referenceBitmap.asImageBitmap(),
                    contentDescription = "صورة مرجعية للتعديل",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "وضع تعديل الصورة مفعّل",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricTeal
                    )
                    Text(
                        text = "سيتم تطبيق وصفك مباشرة على هذه الصورة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClearClick) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إزالة الصورة المرجعية",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "إضافة صورة للتعديل",
                        tint = CinemaAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "إرفاق صورة للتعديل عليها (اختياري)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "اختر صورة من هاتفك وعدّلها بوصفك النصي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerGeneratingCard(
    aspectRatio: StudioAspectRatio,
    elapsedSeconds: Int,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(StudioSurface, StudioSurfaceHigh, CinemaAmber.copy(alpha = 0.16f), StudioSurface),
        start = Offset(shift - 400f, 0f),
        end = Offset(shift, 400f)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio((aspectRatio.widthRatio / aspectRatio.heightRatio).coerceIn(0.65f, 1.8f))
            .clip(RoundedCornerShape(22.dp))
            .background(brush)
            .border(1.dp, CinemaAmber.copy(alpha = 0.3f), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CinemaAmberContainer),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    color = CinemaAmber,
                    strokeWidth = 3.dp
                )
            }
            Text(
                text = "جاري رسم وتوليد صورتك بالذكاء الاصطناعي...",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "قد تستغرق العملية 30 إلى 60 ثانية • ${elapsedSeconds} ثانية",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_image_generation_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "إلغاء",
                    tint = ErrorCoral,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("إلغاء الإنشاء", color = ErrorCoral)
            }
        }
    }
}

@Composable
private fun GeneratedImageResultCard(
    bitmap: Bitmap,
    item: CreationItem,
    onSaveToPhone: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onSendToVideo: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveToPhone,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_image_gallery_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaAmber,
                        contentColor = OnCinemaAmber
                    )
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة", style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديلها بالذكاء", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onSendToVideo,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.MovieCreation,
                        contentDescription = null,
                        tint = ElectricTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("تحويل لفيديو", color = ElectricTeal, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
