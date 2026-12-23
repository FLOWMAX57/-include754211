package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatAlignCenter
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PosterFrameStyle
import com.example.data.PosterTheme
import com.example.data.StudioAspectRatio
import com.example.data.arabicQuotePresets
import com.example.data.designerBadges
import com.example.data.posterThemes
import com.example.ui.FreeDesignerState
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh

@Composable
fun FreeDesignerCard(
    state: FreeDesignerState,
    selectedRatio: StudioAspectRatio,
    onHeadlineChange: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onBadgeChange: (String) -> Unit,
    onSelectTheme: (PosterTheme) -> Unit,
    onSelectFrame: (PosterFrameStyle) -> Unit,
    onToggleAlignCenter: (Boolean) -> Unit,
    onPickBackgroundPhoto: (android.net.Uri) -> Unit,
    onClearBackgroundPhoto: () -> Unit,
    onSelectRatio: (StudioAspectRatio) -> Unit,
    onExportFreeImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickBackgroundPhoto(uri)
    }

    val theme = state.selectedTheme
    val startColor = Color(theme.startColor)
    val endColor = Color(theme.endColor)
    val accentColor = Color(theme.accentColor)
    val textColor = Color(theme.textColor)
    val subtitleColor = Color(theme.subtitleColor)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Honest Free Badge
        Surface(
            color = ElectricTealContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricTeal.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Brush,
                    contentDescription = null,
                    tint = ElectricTeal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "تصميم بطاقات وصور مجاني 100% — فوري بدون ربط Firebase أو أي رسوم",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
        }

        // Live Poster Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio((selectedRatio.widthRatio / selectedRatio.heightRatio).coerceIn(0.68f, 1.75f))
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(22.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            state.backgroundBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "خلفية التصميم",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    startColor.copy(alpha = 0.45f),
                                    startColor.copy(alpha = 0.78f),
                                    endColor.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
            }

            if (state.frameStyle == PosterFrameStyle.SLIM) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .border(1.5.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = if (state.alignCenter) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.badge.isNotBlank()) {
                    Surface(
                        color = accentColor,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = state.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF121016),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
                Text(
                    text = state.headline.ifBlank { "اكتب عنوان تصميمك هنا" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = if (state.alignCenter) TextAlign.Center else TextAlign.Start,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.subtitle.isNotBlank()) {
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                        textAlign = if (state.alignCenter) TextAlign.Center else TextAlign.Start,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "ستوديو إبداع",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            )
        }

        // Inputs Card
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
                    value = state.headline,
                    onValueChange = onHeadlineChange,
                    label = { Text("العنوان الرئيسي") },
                    placeholder = { Text("مثال: عرض خاص لفترة محدودة") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("designer_headline_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricTeal,
                        unfocusedBorderColor = StudioOutline,
                        focusedContainerColor = StudioSurfaceHigh,
                        unfocusedContainerColor = StudioSurfaceHigh
                    )
                )

                OutlinedTextField(
                    value = state.subtitle,
                    onValueChange = onSubtitleChange,
                    label = { Text("نص فرعي (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricTeal,
                        unfocusedBorderColor = StudioOutline,
                        focusedContainerColor = StudioSurfaceHigh,
                        unfocusedContainerColor = StudioSurfaceHigh
                    )
                )

                // Quick Arabic quote presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(arabicQuotePresets) { (title, sub) ->
                        Surface(
                            color = StudioSurfaceHigh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .border(1.dp, StudioOutline, RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onHeadlineChange(title)
                                    onSubtitleChange(sub)
                                }
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Badge chips
                Text("شارة علوية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = state.badge.isBlank(),
                            onClick = { onBadgeChange("") },
                            label = { Text("بدون") }
                        )
                    }
                    items(designerBadges) { badgeText ->
                        FilterChip(
                            selected = state.badge == badgeText,
                            onClick = { onBadgeChange(badgeText) },
                            label = { Text(badgeText) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricTealContainer,
                                selectedLabelColor = ElectricTeal
                            )
                        )
                    }
                }

                // Background photo picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            bgPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.backgroundBitmap == null) "خلفية من صورك" else "تغيير الخلفية")
                    }
                    if (state.backgroundBitmap != null) {
                        IconButton(onClick = onClearBackgroundPhoto) {
                            Icon(Icons.Default.Close, contentDescription = "إزالة الخلفية", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onToggleAlignCenter(!state.alignCenter) }) {
                        Icon(
                            imageVector = if (state.alignCenter) Icons.Default.FormatAlignCenter else Icons.AutoMirrored.Filled.FormatAlignRight,
                            contentDescription = "تبديل محاذاة النص",
                            tint = ElectricTeal
                        )
                    }
                }
            }
        }

        // Theme Library (10 Themes)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "مكتبة الثيمات والألوان (${posterThemes.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(posterThemes, key = { it.id }) { item ->
                    val selected = item.id == theme.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTheme(item) }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(Color(item.startColor), Color(item.endColor)))
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color(item.accentColor) else StudioOutline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "مختار",
                                    tint = Color(item.accentColor),
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(item.accentColor))
                                )
                            }
                        }
                        Text(
                            text = item.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Frame & Aspect Ratio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PosterFrameStyle.entries.forEach { frame ->
                FilterChip(
                    selected = frame == state.frameStyle,
                    onClick = { onSelectFrame(frame) },
                    label = { Text(frame.labelAr, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricTealContainer,
                        selectedLabelColor = ElectricTeal
                    )
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioAspectRatio.entries, key = { it.id }) { ratio ->
                FilterChip(
                    selected = ratio == selectedRatio,
                    onClick = { onSelectRatio(ratio) },
                    label = { Text("${ratio.labelAr} ${ratio.id}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricTealContainer,
                        selectedLabelColor = ElectricTeal
                    )
                )
            }
        }

        // Export Free High-Res Image Button
        Button(
            onClick = onExportFreeImage,
            enabled = !state.isExporting,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("export_free_design_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricTeal,
                contentColor = OnElectricTeal
            )
        ) {
            if (state.isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = OnElectricTeal
                )
                Spacer(Modifier.width(8.dp))
                Text("جاري حفظ التصميم...", style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "إنشاء الصورة مجاناً (فوري 1080p)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
