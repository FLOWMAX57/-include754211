package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeStudioScreen
import com.example.ui.screens.ImageCreatorScreen
import com.example.ui.screens.MediaPreviewScreen
import com.example.ui.screens.VideoCreatorScreen
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.EbdaaStudioTheme
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioSurface
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE setContent, ViewModels, or any Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            EbdaaStudioTheme {
                EbdaaStudioApp()
            }
        }
    }
}

@Composable
fun EbdaaStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()
    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    val creations by viewModel.creations.collectAsStateWithLifecycle()
    val galleryFilter by viewModel.galleryFilter.collectAsStateWithLifecycle()
    val previewItem by viewModel.previewItem.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button returns from secondary tabs to Home
    BackHandler(enabled = currentTab != StudioTab.HOME && previewItem == null) {
        viewModel.selectTab(StudioTab.HOME)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = StudioBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        StudioBottomNav(
                            currentTab = currentTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        StudioNavRail(
                            currentTab = currentTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "studioTabSwitch",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            StudioTab.HOME -> HomeStudioScreen(
                                recentCreations = creations,
                                onOpenImageCreator = { viewModel.selectTab(StudioTab.IMAGE) },
                                onOpenVideoCreator = { viewModel.selectTab(StudioTab.VIDEO) },
                                onPickPhotosForVideo = viewModel::addPhotosToVideo,
                                onSelectTemplate = viewModel::applyTemplate,
                                onOpenPreview = viewModel::openPreview,
                                onOpenGallery = { viewModel.selectTab(StudioTab.GALLERY) }
                            )

                            StudioTab.IMAGE -> ImageCreatorScreen(
                                state = imageState,
                                onPromptChange = viewModel::updateImagePrompt,
                                onSelectStyle = viewModel::selectImageStyle,
                                onSelectRatio = viewModel::selectImageRatio,
                                onPickReferenceUri = viewModel::setReferenceImageFromUri,
                                onClearReference = viewModel::clearReferenceImage,
                                onEnhancePrompt = viewModel::enhanceImagePrompt,
                                onGenerate = viewModel::generateImage,
                                onSaveToPhone = viewModel::exportItemToPhoneGallery,
                                onEditCurrent = viewModel::startEditingCurrentImage,
                                onSendToVideo = viewModel::sendImageToVideo
                            )

                            StudioTab.VIDEO -> VideoCreatorScreen(
                                state = videoState,
                                onSelectMode = viewModel::setVideoMode,
                                onStoryIdeaChange = viewModel::updateStoryIdea,
                                onSceneCountChange = viewModel::setSceneCount,
                                onGenerateStoryboard = viewModel::generateStoryboard,
                                onGenerateAllScenes = viewModel::generateAllMissingSceneImages,
                                onGenerateSingleScene = viewModel::generateImageForScene,
                                onAddPhotos = viewModel::addPhotosToVideo,
                                onReplaceScenePhoto = viewModel::replaceSceneImageFromUri,
                                onUpdateCaption = viewModel::updateSceneCaption,
                                onUpdateDuration = viewModel::updateSceneDuration,
                                onUpdateMotion = viewModel::updateSceneMotion,
                                onMoveScene = viewModel::moveScene,
                                onRemoveScene = viewModel::removeScene,
                                onSelectRatio = viewModel::setVideoAspectRatio,
                                onSelectTransition = viewModel::setVideoTransition,
                                onSelectFilter = viewModel::setVideoFilter,
                                onRenderVideo = viewModel::renderVideo,
                                onCancelRender = viewModel::cancelRender,
                                onClearDraft = viewModel::clearVideoDraft,
                                onOpenRenderedPreview = viewModel::openPreview
                            )

                            StudioTab.GALLERY -> GalleryScreen(
                                creations = creations,
                                filter = galleryFilter,
                                onSelectFilter = viewModel::setGalleryFilter,
                                onOpenPreview = viewModel::openPreview,
                                onCreateImage = { viewModel.selectTab(StudioTab.IMAGE) },
                                onCreateVideo = { viewModel.selectTab(StudioTab.VIDEO) }
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen Media Preview / MP4 Player overlay
        previewItem?.let { item ->
            MediaPreviewScreen(
                item = item,
                onClose = viewModel::closePreview,
                onSaveToPhone = viewModel::exportItemToPhoneGallery,
                onDelete = viewModel::deleteCreation,
                onSendImageToVideo = viewModel::sendImageToVideo,
                onCopiedToast = {
                    scope.launch { snackbarHostState.showSnackbar("تم نسخ الوصف") }
                }
            )
        }
    }
}

@Composable
private fun StudioBottomNav(
    currentTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    NavigationBar(
        containerColor = StudioSurface,
        contentColor = Color.White,
        windowInsets = WindowInsets.navigationBars
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val icon = when (tab) {
                StudioTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                StudioTab.IMAGE -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                StudioTab.VIDEO -> if (selected) Icons.Filled.MovieCreation else Icons.Outlined.MovieCreation
                StudioTab.GALLERY -> if (selected) Icons.Filled.Collections else Icons.Outlined.Collections
            }
            val activeTint = if (tab == StudioTab.VIDEO) ElectricTeal else CinemaAmber
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = tab.labelAr) },
                label = { Text(text = tab.labelAr, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = activeTint,
                    selectedTextColor = activeTint,
                    indicatorColor = if (tab == StudioTab.VIDEO) ElectricTeal.copy(alpha = 0.16f) else CinemaAmberContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun StudioNavRail(
    currentTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    NavigationRail(
        containerColor = StudioSurface,
        contentColor = Color.White,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val icon = when (tab) {
                StudioTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                StudioTab.IMAGE -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                StudioTab.VIDEO -> if (selected) Icons.Filled.MovieCreation else Icons.Outlined.MovieCreation
                StudioTab.GALLERY -> if (selected) Icons.Filled.Collections else Icons.Outlined.Collections
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = tab.labelAr) },
                label = { Text(text = tab.labelAr, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}
