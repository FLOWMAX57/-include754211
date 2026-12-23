package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CreationItem
import com.example.data.LibraryTemplate
import com.example.data.TemplateCategory
import com.example.data.expandedLibraryTemplates
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.ReelMagenta
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import java.io.File

@Composable
fun HomeStudioScreen(
    recentCreations: List<CreationItem>,
    onOpenFreeDesigner: () -> Unit,
    onOpenAiImageCreator: () -> Unit,
    onOpenVideoCreator: () -> Unit,
    onPickPhotosForVideo: (List<android.net.Uri>) -> Unit,
    onSelectTemplate: (LibraryTemplate) -> Unit,
    onOpenPreview: (CreationItem) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenLearnAndHooks: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTemplates by remember(selectedCategory, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            expandedLibraryTemplates.filter { tpl ->
                val matchesCat = selectedCategory == TemplateCategory.ALL || tpl.category == selectedCategory
                val matchesQuery = q.isEmpty() ||
                    tpl.titleAr.contains(q, ignoreCase = true) ||
                    tpl.subtitleAr.contains(q, ignoreCase = true) ||
                    tpl.badgeAr.contains(q, ignoreCase = true) ||
                    tpl.promptAr.contains(q, ignoreCase = true)
                matchesCat && matchesQuery
            }
        }
    }
    val templateRows = remember(filteredTemplates) { filteredTemplates.chunked(2) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onPickPhotosForVideo(uris)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Modern Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(236.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                ElectricTeal.copy(alpha = 0.55f),
                                CinemaAmber.copy(alpha = 0.45f),
                                ReelMagenta.copy(alpha = 0.25f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio_1798032372900),
                    contentDescription = "خلفية ستوديو إبداع",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StudioBg.copy(alpha = 0.35f),
                                    StudioBg.copy(alpha = 0.72f),
                                    StudioBg.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = StudioBg.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(
                                1.dp,
                                ElectricTeal.copy(alpha = 0.45f),
                                RoundedCornerShape(50)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "ستوديو إبداع",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = CinemaAmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.dp, CinemaAmber.copy(alpha = 0.4f), RoundedCornerShape(50))
                        ) {
                            Text(
                                text = "${expandedLibraryTemplates.size} قالب جاهز",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "ابتكر صوراً وفيديوهات بصوت عربي\nفي ثوانٍ معدودة",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { HeroFeaturePill(Icons.Default.Brush, "مصمم مجاني", ElectricTeal) }
                            item { HeroFeaturePill(Icons.Default.RecordVoiceOver, "تعليق صوتي MP4", CinemaAmber) }
                            item { HeroFeaturePill(Icons.Default.MovieCreation, "تصدير سريع", ReelMagenta) }
                        }
                    }
                }
            }
        }

        // 3 Modern Primary Studio Action Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioQuickTile(
                    title = "مصمم مجاني",
                    subtitle = "بطاقات وصور فورية",
                    icon = Icons.Default.Brush,
                    accent = ElectricTeal,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_free_designer_card"),
                    onClick = onOpenFreeDesigner
                )
                StudioQuickTile(
                    title = "فيديو بصوت",
                    subtitle = "MP4 + تعليق صوتي",
                    icon = Icons.Default.MovieCreation,
                    accent = CinemaAmber,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_create_video_card"),
                    onClick = onOpenVideoCreator
                )
                StudioQuickTile(
                    title = "صورة AI",
                    subtitle = "توليد وتعديل",
                    icon = Icons.Default.AutoAwesome,
                    accent = ReelMagenta,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_create_image_card"),
                    onClick = onOpenAiImageCreator
                )
            }
        }

        // Quick Photo-to-Video Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        multiPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("home_photos_to_video_button"),
                color = StudioSurfaceHigh,
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(ElectricTeal.copy(alpha = 0.4f), CinemaAmber.copy(alpha = 0.35f))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ReelMagenta, CinemaAmber))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "اختيار صور من الهاتف",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حوّل صورك لفيديو بتعليق صوتي",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اختر حتى 8 صور وأضف نصاً وتعليقاً صوتياً عربياً مجاناً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Academy Tutorials & 100 Hooks Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onOpenLearnAndHooks(false) }
                    .testTag("home_learn_hooks_banner"),
                color = StudioSurface,
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(CinemaAmber.copy(alpha = 0.48f), ElectricTeal.copy(alpha = 0.45f))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .background(
                            Brush.horizontalGradient(
                                listOf(ElectricTeal.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ElectricTeal, CinemaAmber))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "الشروحات و100 هوك",
                            tint = StudioBg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "مقاطع شرح تعليمية + 100 هوك",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "8 دروس صوتية شاملة لكل الميزات و100 بداية جاهزة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = CinemaAmberContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenLearnAndHooks(true) }
                            .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "100 هوك",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Recent Creations Preview
        if (recentCreations.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "أحدث أعمالك",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenGallery)
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "عرض الكل (${recentCreations.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricTeal
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentCreations.take(8), key = { it.id }) { item ->
                            RecentCreationChip(
                                item = item,
                                onClick = { onOpenPreview(item) }
                            )
                        }
                    }
                }
            }
        }

        // Wide Categorized Template Library Header + Search + Chips
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المكتبة الواسعة للقوالب",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filteredTemplates.size} قالب",
                        style = MaterialTheme.typography.labelMedium,
                        color = CinemaAmber
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن قالب: عطر، ريلز، اقتباس، عرض...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("library_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricTeal,
                        unfocusedBorderColor = StudioOutline,
                        focusedContainerColor = StudioSurface,
                        unfocusedContainerColor = StudioSurface
                    )
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TemplateCategory.entries, key = { it.id }) { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelAr) },
                            modifier = Modifier.testTag("library_cat_${cat.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricTealContainer,
                                selectedLabelColor = ElectricTeal,
                                containerColor = StudioSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = StudioOutline,
                                selectedBorderColor = ElectricTeal
                            )
                        )
                    }
                }
            }
        }

        // 2-Column Template Grid
        items(templateRows) { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { template ->
                    LibraryTemplateCard(
                        template = template,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTemplate(template) }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        if (filteredTemplates.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "لا توجد قوالب مطابقة للبحث",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "جرّب كلمة أخرى أو اختر تصنيف «الكل»",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroFeaturePill(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        color = StudioBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun StudioQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent))
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryTemplateCard(
    template: LibraryTemplate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        template.forVideo -> CinemaAmber
        template.forDesigner -> ElectricTeal
        else -> ReelMagenta
    }
    Box(
        modifier = modifier
            .height(190.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, StudioOutline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("template_${template.id}")
    ) {
        Image(
            painter = painterResource(id = template.imageRes),
            contentDescription = template.titleAr,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            StudioBg.copy(alpha = 0.45f),
                            StudioBg.copy(alpha = 0.94f)
                        )
                    )
                )
        )
        Surface(
            color = badgeColor.copy(alpha = 0.92f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = when {
                        template.forVideo -> Icons.Default.Videocam
                        template.forDesigner -> Icons.Default.Brush
                        else -> Icons.Default.AutoAwesome
                    },
                    contentDescription = null,
                    tint = StudioBg,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = template.badgeAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioBg,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = template.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.subtitleAr,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentCreationChip(
    item: CreationItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(108.dp)
            .aspectRatio(0.84f)
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurface)
            .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = File(item.thumbnailPath),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "تشغيل الفيديو",
                    tint = ElectricTeal,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
