package com.example

import android.app.Application
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.firebase.appCheckDebugToken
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.CloudProjectRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromGoogle
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeStudioScreen
import com.example.ui.screens.ImageCreatorScreen
import com.example.ui.screens.LearnAndHooksScreen
import com.example.ui.screens.MediaPreviewScreen
import com.example.ui.screens.VideoCreatorScreen
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.EbdaaStudioTheme
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioSurface
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
                AppEntryPoint()
                AppCheckTokenDialog()
                UpdateDialog()
            }
        }
    }
}

@Composable
private fun AppCheckTokenDialog() {
    if (!BuildConfig.DEBUG) return
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("studio_setup", android.content.Context.MODE_PRIVATE) }
    val token = remember { appCheckDebugToken(context) } ?: return
    var visible by remember { mutableStateOf(!prefs.getBoolean("token_registered", false)) }
    if (!visible) return
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = { visible = false },
        title = { Text("تفعيل الذكاء الاصطناعي") },
        text = { Text("انسخ الرمز دا وسجّله في Firebase ثم App Check ثم Manage debug tokens:\n\n$token") },
        confirmButton = {
            TextButton(onClick = { clipboard.setText(AnnotatedString(token)) }) { Text("نسخ الرمز") }
        },
        dismissButton = {
            TextButton(onClick = {
                prefs.edit().putBoolean("token_registered", true).apply()
                visible = false
            }) { Text("سجّلته") }
        }
    )
}

@Composable
private fun AppEntryPoint() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val firebaseReady = remember(context) {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    if (!firebaseReady) {
        val vm: StudioViewModel = viewModel(
            key = "offline_local",
            factory = StudioViewModel.provideFactory(application, cloudRepository = null)
        )
        EbdaaStudioApp(
            viewModel = vm,
            isFirebaseConfigured = false,
            userEmail = null,
            onSignInSuccess = {},
            onSignOut = {}
        )
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto sign-in for returning users without blocking studio creation.
    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val signedInUser = currentUser
    val sessionKey = signedInUser?.uid ?: "guest_local"

    // Firestore repository & listeners are ONLY instantiated when signed in with a non-blank UID.
    key(sessionKey) {
        val cloudRepo = remember(sessionKey) {
            if (signedInUser != null && signedInUser.uid.isNotBlank()) {
                CloudProjectRepository.createOrNull(application)
            } else {
                null
            }
        }
        val vm: StudioViewModel = viewModel(
            key = sessionKey,
            factory = StudioViewModel.provideFactory(application, cloudRepo)
        )
        EbdaaStudioApp(
            viewModel = vm,
            isFirebaseConfigured = true,
            userEmail = signedInUser?.email,
            onSignInSuccess = { currentUser = Firebase.auth.currentUser },
            onSignOut = {
                signOutFromGoogle(credentialManager, scope) {
                    currentUser = null
                }
            }
        )
    }
}

@Composable
fun EbdaaStudioApp(
    viewModel: StudioViewModel,
    isFirebaseConfigured: Boolean,
    userEmail: String?,
    onSignInSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()
    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    val creations by viewModel.creations.collectAsStateWithLifecycle()
    val cloudState by viewModel.cloudProjectsState.collectAsStateWithLifecycle()
    val galleryFilter by viewModel.galleryFilter.collectAsStateWithLifecycle()
    val previewItem by viewModel.previewItem.collectAsStateWithLifecycle()
    val openHooksSignal by viewModel.openHooksSignal.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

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
                                onOpenFreeDesigner = viewModel::openFreeDesigner,
                                onOpenAiImageCreator = viewModel::openAiImageCreator,
                                onOpenVideoCreator = { viewModel.selectTab(StudioTab.VIDEO) },
                                onPickPhotosForVideo = viewModel::addPhotosToVideo,
                                onSelectTemplate = viewModel::applyLibraryTemplate,
                                onOpenPreview = viewModel::openPreview,
                                onOpenGallery = { viewModel.selectTab(StudioTab.GALLERY) },
                                onOpenLearnAndHooks = { hooksFirst -> viewModel.openLearn(hooksFirst) }
                            )

                            StudioTab.IMAGE -> ImageCreatorScreen(
                                state = imageState,
                                onSelectMode = viewModel::setImageCreatorMode,
                                onDesignerHeadlineChange = viewModel::updateDesignerHeadline,
                                onDesignerSubtitleChange = viewModel::updateDesignerSubtitle,
                                onDesignerBadgeChange = viewModel::updateDesignerBadge,
                                onSelectDesignerTheme = viewModel::selectDesignerTheme,
                                onSelectDesignerFrame = viewModel::selectDesignerFrame,
                                onToggleDesignerAlignCenter = viewModel::setDesignerAlignCenter,
                                onPickDesignerBgUri = viewModel::setDesignerBackgroundFromUri,
                                onClearDesignerBg = viewModel::clearDesignerBackground,
                                onExportFreeDesign = viewModel::exportFreeDesign,
                                onPromptChange = viewModel::updateImagePrompt,
                                onSelectStyle = viewModel::selectImageStyle,
                                onSelectRatio = viewModel::selectImageRatio,
                                onPickReferenceUri = viewModel::setReferenceImageFromUri,
                                onClearReference = viewModel::clearReferenceImage,
                                onEnhancePrompt = viewModel::enhanceImagePrompt,
                                onGenerate = viewModel::generateImage,
                                onCancelGenerate = viewModel::cancelImageGeneration,
                                onSaveToPhone = viewModel::exportItemToPhoneGallery,
                                onEditCurrent = viewModel::startEditingCurrentImage,
                                onSendToVideo = viewModel::sendImageToVideo,
                                onOpenPhotoToVideo = viewModel::openPhotoToVideoMode
                            )

                            StudioTab.VIDEO -> VideoCreatorScreen(
                                state = videoState,
                                onSelectMode = viewModel::setVideoMode,
                                onStoryIdeaChange = viewModel::updateStoryIdea,
                                onSceneCountChange = viewModel::setSceneCount,
                                onGenerateStoryboard = viewModel::generateStoryboard,
                                onCreateFreeAiVideo = viewModel::createFreeAiVideo,
                                onFillFreeSlides = viewModel::fillMissingScenesWithFreeSlides,
                                onGenerateAllScenes = viewModel::generateAllMissingSceneImages,
                                onGenerateSingleScene = viewModel::generateImageForScene,
                                onAddPhotos = viewModel::addPhotosToVideo,
                                onReplaceScenePhoto = viewModel::replaceSceneImageFromUri,
                                onUpdateCaption = viewModel::updateSceneCaption,
                                onUpdateVoiceover = viewModel::updateSceneVoiceover,
                                onPreviewVoiceover = viewModel::previewSceneVoiceover,
                                onUpdateDuration = viewModel::updateSceneDuration,
                                onUpdateMotion = viewModel::updateSceneMotion,
                                onMoveScene = viewModel::moveScene,
                                onRemoveScene = viewModel::removeScene,
                                onSelectRatio = viewModel::setVideoAspectRatio,
                                onSelectTransition = viewModel::setVideoTransition,
                                onSelectFilter = viewModel::setVideoFilter,
                                onSelectQuality = viewModel::setVideoQuality,
                                onToggleVoiceover = viewModel::setEnableVoiceover,
                                onSelectVoiceStyle = viewModel::setVoiceStyle,
                                onSelectVoicePitch = viewModel::setVoicePitch,
                                onRenderVideo = viewModel::renderVideo,
                                onCancelRender = viewModel::cancelRender,
                                onClearDraft = viewModel::clearVideoDraft,
                                onOpenRenderedPreview = viewModel::openPreview,
                                onOpenHooks = { viewModel.openLearn(showHooksFirst = true) }
                            )

                            StudioTab.LEARN -> LearnAndHooksScreen(
                                openHooksSignal = openHooksSignal,
                                onTutorialAction = viewModel::handleTutorialAction,
                                onMakeVideoFromTutorial = viewModel::createVideoDraftFromTutorial,
                                onUseHookForVideo = viewModel::useHookForVideo,
                                onUseHookForDesigner = viewModel::useHookForDesigner,
                                onSpeakText = viewModel::speakGuideText,
                                onStopSpeech = viewModel::stopGuideSpeech,
                                onShowMessage = viewModel::showMessage
                            )

                            StudioTab.GALLERY -> GalleryScreen(
                                creations = creations,
                                cloudState = cloudState,
                                isFirebaseConfigured = isFirebaseConfigured,
                                userEmail = userEmail,
                                filter = galleryFilter,
                                onSelectFilter = viewModel::setGalleryFilter,
                                onOpenPreview = viewModel::openPreview,
                                onCreateImage = { viewModel.selectTab(StudioTab.IMAGE) },
                                onCreateVideo = { viewModel.selectTab(StudioTab.VIDEO) },
                                onReuseCloudProject = viewModel::reuseCloudProject,
                                onDeleteCloudProject = viewModel::deleteCloudProject,
                                onSignInSuccess = onSignInSuccess,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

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
                StudioTab.LEARN -> if (selected) Icons.Filled.School else Icons.Outlined.School
                StudioTab.GALLERY -> if (selected) Icons.Filled.Collections else Icons.Outlined.Collections
            }
            val activeTint = when (tab) {
                StudioTab.VIDEO, StudioTab.LEARN -> ElectricTeal
                else -> CinemaAmber
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = tab.labelAr) },
                label = { Text(text = tab.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = activeTint,
                    selectedTextColor = activeTint,
                    indicatorColor = if (tab == StudioTab.VIDEO || tab == StudioTab.LEARN) ElectricTeal.copy(alpha = 0.16f) else CinemaAmberContainer,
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
                StudioTab.LEARN -> if (selected) Icons.Filled.School else Icons.Outlined.School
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
