package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HookCategory
import com.example.data.TutorialAction
import com.example.data.TutorialCategory
import com.example.data.TutorialLesson
import com.example.data.ViralHook
import com.example.data.oneHundredHooks
import com.example.data.studioTutorialLessons
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.OnCinemaAmber
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.ReelMagenta
import com.example.ui.theme.ReelMagentaContainer
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.SuccessMint
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnAndHooksScreen(
    openHooksSignal: Int,
    onTutorialAction: (TutorialAction) -> Unit,
    onMakeVideoFromTutorial: (TutorialLesson) -> Unit,
    onUseHookForVideo: (ViralHook) -> Unit,
    onUseHookForDesigner: (ViralHook) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showHooksTab by remember { mutableStateOf(false) }
    var selectedTutorialCategory by remember { mutableStateOf(TutorialCategory.ALL) }
    var selectedHookCategory by remember { mutableStateOf(HookCategory.ALL) }
    var hookSearchQuery by remember { mutableStateOf("") }
    var activeLesson by remember { mutableStateOf<TutorialLesson?>(null) }
    var randomHighlightHookId by remember { mutableStateOf<Int?>(null) }
    var speakingKey by remember { mutableStateOf<String?>(null) }
    val completedLessonIds = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(openHooksSignal) {
        if (openHooksSignal > 0) {
            showHooksTab = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopSpeech()
        }
    }

    val filteredLessons by remember(selectedTutorialCategory) {
        derivedStateOf {
            studioTutorialLessons.filter {
                selectedTutorialCategory == TutorialCategory.ALL || it.category == selectedTutorialCategory
            }
        }
    }

    val filteredHooks by remember(selectedHookCategory, hookSearchQuery) {
        derivedStateOf {
            val q = hookSearchQuery.trim()
            oneHundredHooks.filter { hook ->
                val matchesCat = selectedHookCategory == HookCategory.ALL || hook.category == selectedHookCategory
                val matchesQuery = q.isEmpty() ||
                    hook.textAr.contains(q, ignoreCase = true) ||
                    hook.bestForAr.contains(q, ignoreCase = true) ||
                    hook.ctaAr.contains(q, ignoreCase = true) ||
                    hook.category.labelAr.contains(q, ignoreCase = true) ||
                    hook.id.toString() == q
                matchesCat && matchesQuery
            }
        }
    }

    val copyHookToClipboard: (ViralHook) -> Unit = { hook ->
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("هوك إبداع #${hook.id}", hook.textAr))
        onShowMessage("تم نسخ الهوك #${hook.id}")
    }

    val toggleSpeak: (String, String) -> Unit = { key, text ->
        if (speakingKey == key) {
            onStopSpeech()
            speakingKey = null
        } else {
            speakingKey = key
            onSpeakText(text)
        }
    }

    val completedCount = completedLessonIds.values.count { it }
    val progressFraction = if (studioTutorialLessons.isEmpty()) 0f
    else completedCount.toFloat() / studioTutorialLessons.size.toFloat()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(StudioBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "الشروحات و100 هوك",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "دليل كامل لكل ميزات التطبيق + 100 بداية خطّافة جاهزة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = ElectricTealContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, ElectricTeal.copy(alpha = 0.45f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = "${studioTutorialLessons.size} دروس • ${oneHundredHooks.size} هوك",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricTeal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Top Segmented Switcher
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioOutline, RoundedCornerShape(18.dp))
                    .padding(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LearnTabPill(
                        label = "مقاطع الشرح (${studioTutorialLessons.size})",
                        icon = Icons.Default.School,
                        selected = !showHooksTab,
                        activeColor = ElectricTeal,
                        activeContentColor = OnElectricTeal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_tab_tutorials"),
                        onClick = { showHooksTab = false }
                    )
                    LearnTabPill(
                        label = "مكتبة 100 هوك",
                        icon = Icons.Default.Bolt,
                        selected = showHooksTab,
                        activeColor = CinemaAmber,
                        activeContentColor = OnCinemaAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_tab_hooks"),
                        onClick = { showHooksTab = true }
                    )
                }
            }
        }

        if (!showHooksTab) {
            // Academy Progress Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioSurfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(ElectricTeal.copy(alpha = 0.5f), CinemaAmber.copy(alpha = 0.45f))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ElectricTeal.copy(alpha = 0.14f),
                                        Color.Transparent,
                                        CinemaAmber.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ElectricTeal.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = ElectricTeal,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "تعلّم كل أسرار الاستوديو",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "اضغط أي درس لقراءة الخطوات أو الاستماع أو تحويله لفيديو",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "تقدّمك التعليمي",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "$completedCount / ${studioTutorialLessons.size} دروس مكتملة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = ElectricTeal,
                                trackColor = StudioOutline
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = CinemaAmberContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showHooksTab = true }
                                    .border(1.dp, CinemaAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "افتح 100 هوك جاهز",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CinemaAmber,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tutorial Category Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TutorialCategory.entries, key = { it.id }) { cat ->
                        val selected = cat == selectedTutorialCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTutorialCategory = cat },
                            label = { Text(cat.labelAr) },
                            modifier = Modifier.testTag("tutorial_cat_${cat.id}"),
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

            // Tutorial Lesson Cards
            items(filteredLessons, key = { it.id }) { lesson ->
                val isCompleted = completedLessonIds[lesson.id] == true
                val isSpeaking = speakingKey == "lesson_${lesson.id}"
                TutorialLessonCard(
                    lesson = lesson,
                    isCompleted = isCompleted,
                    isSpeaking = isSpeaking,
                    onOpen = { activeLesson = lesson },
                    onToggleSpeak = { toggleSpeak("lesson_${lesson.id}", lesson.voiceSummaryAr) },
                    onMakeVideo = { onMakeVideoFromTutorial(lesson) }
                )
            }
        } else {
            // Hooks Library Controls
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CinemaAmber.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "100 هوك خطّاف لريلز وتيك توك",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "يظهر ${filteredHooks.size} من أصل ${oneHundredHooks.size} هوك جاهز للنسخ أو التحويل لفيديو",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = CinemaAmber,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val source = if (filteredHooks.isNotEmpty()) filteredHooks else oneHundredHooks
                                        val picked = source[Random.nextInt(source.size)]
                                        randomHighlightHookId = picked.id
                                        val targetIdx = filteredHooks.indexOfFirst { it.id == picked.id }
                                        if (targetIdx >= 0) {
                                            scope.launch {
                                                listState.animateScrollToItem(index = (targetIdx + 4).coerceAtLeast(0))
                                            }
                                        }
                                        onShowMessage("هوك عشوائي #${picked.id}: ${picked.textAr.take(40)}...")
                                    }
                                    .testTag("hooks_random_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = "هوك عشوائي", tint = OnCinemaAmber, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "عشوائي",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnCinemaAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = hookSearchQuery,
                            onValueChange = { hookSearchQuery = it },
                            placeholder = { Text("ابحث داخل 100 هوك (مثال: مبيعات، أخطاء، سر، تصميم)") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            trailingIcon = {
                                if (hookSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { hookSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hooks_search_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaAmber,
                                unfocusedBorderColor = StudioOutline,
                                focusedContainerColor = StudioSurface,
                                unfocusedContainerColor = StudioSurface
                            )
                        )
                    }
                }
            }

            // Hook Category Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HookCategory.entries, key = { it.id }) { cat ->
                        val selected = cat == selectedHookCategory
                        val count = if (cat == HookCategory.ALL) oneHundredHooks.size
                        else oneHundredHooks.count { it.category == cat }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedHookCategory = cat
                                randomHighlightHookId = null
                            },
                            label = { Text("${cat.labelAr} ($count)") },
                            modifier = Modifier.testTag("hook_cat_${cat.id}"),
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

            // Hooks List
            items(filteredHooks, key = { it.id }) { hook ->
                val isHighlighted = randomHighlightHookId == hook.id
                val isSpeaking = speakingKey == "hook_${hook.id}"
                HookCard(
                    hook = hook,
                    highlighted = isHighlighted,
                    isSpeaking = isSpeaking,
                    onCopy = { copyHookToClipboard(hook) },
                    onUseForVideo = { onUseHookForVideo(hook) },
                    onUseForDesigner = { onUseHookForDesigner(hook) },
                    onToggleSpeak = { toggleSpeak("hook_${hook.id}", hook.textAr) }
                )
            }

            if (filteredHooks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "لا توجد هوكات مطابقة للبحث",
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

    // Interactive Tutorial Lesson Detail Bottom Sheet
    activeLesson?.let { lesson ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isCompleted = completedLessonIds[lesson.id] == true
        val isSpeaking = speakingKey == "sheet_${lesson.id}"
        val accent = lessonAccent(lesson.category)

        ModalBottomSheet(
            onDismissRequest = {
                onStopSpeech()
                speakingKey = null
                activeLesson = null
            },
            sheetState = sheetState,
            containerColor = StudioSurface,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "درس ${lesson.numberLabel} • ${lesson.category.labelAr} • ${lesson.durationLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = if (isCompleted) SuccessMint.copy(alpha = 0.18f) else StudioSurfaceHigh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { completedLessonIds[lesson.id] = !isCompleted }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = "تمييز الدرس كمكتمل",
                                tint = if (isCompleted) SuccessMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isCompleted) "مكتمل" else "تحديد كمكتمل",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCompleted) SuccessMint else Color.White
                            )
                        }
                    }
                }

                Text(
                    text = lesson.titleAr,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = lesson.subtitleAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Voice Guide Playback Button
                OutlinedButton(
                    onClick = { toggleSpeak("sheet_${lesson.id}", lesson.voiceSummaryAr) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (isSpeaking) ReelMagenta else ElectricTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSpeaking) "إيقاف الشرح الصوتي" else "استمع لملخص الشرح بصوت عربي مجاني",
                        color = if (isSpeaking) ReelMagenta else ElectricTeal,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Steps List
                lesson.steps.forEachIndexed { idx, step ->
                    Surface(
                        color = StudioSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = step.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = step.bodyAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            if (step.tipAr.isNotBlank()) {
                                Surface(
                                    color = CinemaAmberContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TipsAndUpdates,
                                            contentDescription = null,
                                            tint = CinemaAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "نصيحة: ${step.tipAr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Make Video From This Lesson
                OutlinedButton(
                    onClick = {
                        completedLessonIds[lesson.id] = true
                        onStopSpeech()
                        speakingKey = null
                        activeLesson = null
                        onMakeVideoFromTutorial(lesson)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("حوّل هذا الشرح إلى فيديو MP4 مجاني", color = CinemaAmber, fontWeight = FontWeight.Bold)
                }

                // Direct Tool Action CTA
                Button(
                    onClick = {
                        completedLessonIds[lesson.id] = true
                        onStopSpeech()
                        speakingKey = null
                        activeLesson = null
                        if (lesson.targetAction == TutorialAction.OPEN_HOOKS) {
                            showHooksTab = true
                        } else {
                            onTutorialAction(lesson.targetAction)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricTeal,
                        contentColor = OnElectricTeal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(lesson.ctaLabelAr, fontWeight = FontWeight.ExtraBold)
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun LearnTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    activeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) activeColor else Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TutorialLessonCard(
    lesson: TutorialLesson,
    isCompleted: Boolean,
    isSpeaking: Boolean,
    onOpen: () -> Unit,
    onToggleSpeak: () -> Unit,
    onMakeVideo: () -> Unit
) {
    val accent = lessonAccent(lesson.category)
    val icon = lessonIcon(lesson.category)

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                1.dp,
                if (isCompleted) SuccessMint.copy(alpha = 0.5f) else accent.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onOpen)
            .testTag("tutorial_card_${lesson.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.08f), Color.Transparent)))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "درس ${lesson.numberLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• ${lesson.levelLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = SuccessMint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = lesson.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lesson.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(lesson.durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "${lesson.steps.size} خطوات",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onToggleSpeak) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "استماع لملخص الدرس",
                            tint = if (isSpeaking) ReelMagenta else ElectricTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onMakeVideo)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text(
                                text = "حوّله لفيديو",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HookCard(
    hook: ViralHook,
    highlighted: Boolean,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onUseForVideo: () -> Unit,
    onUseForDesigner: () -> Unit,
    onToggleSpeak: () -> Unit
) {
    val accent = hookAccent(hook.category)
    Surface(
        color = if (highlighted) StudioSurfaceHigh else StudioSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) CinemaAmber else StudioOutline,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("hook_card_${hook.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "#${hook.id.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = StudioSurfaceHigh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = hook.category.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = hook.bestForAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = hook.textAr,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            AnimatedVisibility(visible = hook.ctaAr.isNotBlank(), enter = fadeIn(), exit = fadeOut()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "خاتمة مقترحة: ${hook.ctaAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HookActionButton(
                    label = "نسخ",
                    icon = Icons.Default.ContentCopy,
                    tint = Color.White,
                    bg = StudioSurfaceHigh,
                    modifier = Modifier.weight(1f),
                    onClick = onCopy
                )
                HookActionButton(
                    label = "لفيديو",
                    icon = Icons.Default.MovieCreation,
                    tint = OnCinemaAmber,
                    bg = CinemaAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onUseForVideo
                )
                HookActionButton(
                    label = "لتصميم",
                    icon = Icons.Default.Brush,
                    tint = OnElectricTeal,
                    bg = ElectricTeal,
                    modifier = Modifier.weight(1f),
                    onClick = onUseForDesigner
                )
                IconButton(onClick = onToggleSpeak) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "استماع للهوك",
                        tint = if (isSpeaking) ReelMagenta else ElectricTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HookActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun lessonAccent(category: TutorialCategory): Color = when (category) {
    TutorialCategory.BASICS -> ElectricTeal
    TutorialCategory.VIDEO -> CinemaAmber
    TutorialCategory.VOICE -> ReelMagenta
    TutorialCategory.DESIGN -> ElectricTeal
    TutorialCategory.HOOKS -> CinemaAmber
    TutorialCategory.AI -> ReelMagenta
    TutorialCategory.ALL -> ElectricTeal
}

private fun lessonIcon(category: TutorialCategory): ImageVector = when (category) {
    TutorialCategory.BASICS -> Icons.Default.MenuBook
    TutorialCategory.VIDEO -> Icons.Default.MovieCreation
    TutorialCategory.VOICE -> Icons.Default.RecordVoiceOver
    TutorialCategory.DESIGN -> Icons.Default.Brush
    TutorialCategory.HOOKS -> Icons.Default.Bolt
    TutorialCategory.AI -> Icons.Default.AutoAwesome
    TutorialCategory.ALL -> Icons.Default.School
}

private fun hookAccent(category: HookCategory): Color = when (category) {
    HookCategory.CURIOSITY -> ElectricTeal
    HookCategory.PROBLEM -> CinemaAmber
    HookCategory.SECRET -> ReelMagenta
    HookCategory.NUMBERS -> ElectricTeal
    HookCategory.MISTAKES -> ReelMagenta
    HookCategory.ADS -> CinemaAmber
    HookCategory.MOTIVATION -> SuccessMint
    HookCategory.STORY -> ElectricTeal
    HookCategory.TECH_EDU -> CinemaAmber
    HookCategory.URGENCY -> ReelMagenta
    HookCategory.ALL -> ElectricTeal
}
