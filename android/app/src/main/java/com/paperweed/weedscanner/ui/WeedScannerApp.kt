package com.paperweed.weedscanner.ui

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.AnalysisState
import com.paperweed.weedscanner.CameraStatus
import com.paperweed.weedscanner.CoarseLocationPermission
import com.paperweed.weedscanner.FineLocationPermission
import com.paperweed.weedscanner.PostNotificationsPermission
import com.paperweed.weedscanner.ReadExternalStoragePermission
import com.paperweed.weedscanner.ReadMediaVideoPermission
import com.paperweed.weedscanner.ResultNavigationRequest
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.capture.*
import com.paperweed.weedscanner.capture.GpsRefreshResult
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.GrowerContext
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface

internal enum class AppTab {
    Setup,
    MountingSetup,
    CameraSettings,
    Scan,
    History,
    ScanSetup,
    PaperReference,
    UnderVineLines,
    ScanningVideo,
    Analysis,
    AnalysisResult,
    GrowerQuestions,
    FieldGuidance,
}

internal enum class ScanMode {
    Record,
}

private val LocationPermissions = arrayOf(
    FineLocationPermission,
    CoarseLocationPermission,
)

private fun videoReadPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(ReadMediaVideoPermission)
    } else {
        arrayOf(ReadExternalStoragePermission)
    }
}

private fun phoneCameraReturnPermissions(): Array<String> {
    return LocationPermissions +
        videoReadPermissions() +
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(PostNotificationsPermission)
        } else {
            emptyArray()
        }
}

private fun hasVideoReadPermission(context: android.content.Context): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ReadMediaVideoPermission
    } else {
        ReadExternalStoragePermission
    }
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun hasNotificationAccess(context: android.content.Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, PostNotificationsPermission) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun WeedScannerApp(
    cameraStatus: CameraStatus,
    rowMetadata: RowMetadata,
    savedVideos: List<SavedRowVideo>,
    savedAnalyses: List<SavedAnalysisRecord>,
    analysisState: AnalysisState,
    historyNavigationRequest: Long,
    resultNavigationRequest: ResultNavigationRequest? = null,
    onRowMetadataChange: (RowMetadata) -> Unit,
    onCheckPhoneCamera: (RowMetadata, (RowMetadata) -> Unit) -> Unit,
    onRefreshGps: ((GpsRefreshResult) -> Unit) -> Unit,
    onOpenPhoneCamera: () -> Unit,
    onOpenVideo: (SavedRowVideo) -> Unit,
    onShareVideo: (SavedRowVideo) -> Unit,
    onOpenDetectedVideo: (String) -> Unit,
    onShareDetectedVideo: (String) -> Unit,
    onDeleteDetectedVideo: (String) -> Unit,
    onOpenAnalysisRecord: (SavedAnalysisRecord) -> Unit,
    onDeleteAnalysisRecord: (SavedAnalysisRecord) -> Unit,
    onAnalyzeVideo: (SavedRowVideo, ScanQuality) -> Unit,
    onStopAnalysis: () -> Unit = {},
    onSaveVideoSetup: (SavedRowVideo) -> Unit,
    onDeleteVideo: (SavedRowVideo) -> Unit,
    onImportVideo: (Uri) -> Unit,
    onSaveGrowerContext: (SavedAnalysisRecord, GrowerContext) -> Boolean = { _, _ -> false },
    onSaveCoverTarget: (SavedAnalysisRecord, Double?) -> Boolean = { _, _ -> false },
    onUnderVineZoneChange: (com.paperweed.weedscanner.measure.UnderVineZone?) -> Unit = {},
) {
    val context = LocalContext.current
    // Page state is saveable: when Android closes ViWeed in the background, it reopens on the same page.
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Setup) }
    var selectedAnalysisVideo by remember { mutableStateOf<SavedRowVideo?>(null) }
    var editingVideoSetup by remember { mutableStateOf<SavedRowVideo?>(null) }
    // Where Edit setup returns to for a saved video (Detection setup, or the paper page that opened it).
    var videoSetupReturnTab by rememberSaveable { mutableStateOf(AppTab.ScanSetup) }
    var setupScrollToPhoneModel by rememberSaveable { mutableStateOf(false) }
    var selectedScanQuality by rememberSaveable { mutableStateOf(ScanQuality.Standard) }
    var growerContextRecordId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Videos and results are kept by id and found again in the saved lists after a restart.
    var selectedVideoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingVideoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedAnalysisId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(selectedAnalysisVideo) { selectedAnalysisVideo?.let { selectedVideoId = it.id } }
    LaunchedEffect(editingVideoSetup) { editingVideoSetup?.let { editingVideoId = it.id } }
    LaunchedEffect(analysisState.selectedAnalysisId) { analysisState.selectedAnalysisId?.let { openedAnalysisId = it } }
    LaunchedEffect(savedVideos, savedAnalyses) {
        if (selectedAnalysisVideo == null) selectedAnalysisVideo = selectedVideoId?.let { id -> findVideo(id, savedVideos, savedAnalyses) }
        if (editingVideoSetup == null) editingVideoSetup = editingVideoId?.let { id -> savedVideos.firstOrNull { it.id == id } }
        // A fresh start shows no result; reopen the one that was on screen (unedited answers are not kept).
        if (analysisState == AnalysisState()) {
            savedAnalyses.firstOrNull { it.id == openedAnalysisId }?.let(onOpenAnalysisRecord)
        }
    }
    val currentAnalysisRecord = savedAnalyses.firstOrNull { it.id == analysisState.selectedAnalysisId }
        ?.takeIf { it.sourceVideoId == selectedAnalysisVideo?.id }
    var activeScanMode by rememberSaveable { mutableStateOf<ScanMode?>(null) }
    var pendingGpsRefresh by remember { mutableStateOf<((GpsRefreshResult) -> Unit)?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, FineLocationPermission) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, CoarseLocationPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasVideoLibraryPermission by remember { mutableStateOf(hasVideoReadPermission(context)) }
    var hasNotificationPermission by remember { mutableStateOf(hasNotificationAccess(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[FineLocationPermission] == true ||
            grants[CoarseLocationPermission] == true ||
            ContextCompat.checkSelfPermission(context, FineLocationPermission) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, CoarseLocationPermission) == PackageManager.PERMISSION_GRANTED
        hasVideoLibraryPermission = grants[ReadMediaVideoPermission] == true ||
            grants[ReadExternalStoragePermission] == true ||
            hasVideoReadPermission(context)
        hasNotificationPermission = grants[PostNotificationsPermission] == true ||
            hasNotificationAccess(context)

        pendingGpsRefresh?.let { completion ->
            val preciseLocation = ContextCompat.checkSelfPermission(context, FineLocationPermission) == PackageManager.PERMISSION_GRANTED
            if (preciseLocation && hasVideoLibraryPermission && hasNotificationPermission) {
                onRefreshGps(completion)
            } else {
                val missing = buildList {
                    if (!preciseLocation) add("precise location")
                    if (!hasVideoLibraryPermission) add("video access")
                    if (!hasNotificationPermission) add("notifications")
                }.joinToString(", ")
                completion(GpsRefreshResult.Error("Allow $missing in app settings, then try again.", needsAppSettings = true))
            }
        }
        pendingGpsRefresh = null
    }
    val importVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onImportVideo(uri)
            selectedTab = AppTab.History
        }
    }
    // Tapped "Detection finished": open that result once it is in the saved list.
    var handledResultRequest by rememberSaveable { mutableStateOf(0L) }
    LaunchedEffect(resultNavigationRequest, savedAnalyses) {
        val request = resultNavigationRequest ?: return@LaunchedEffect
        if (request.requestedAtMillis == handledResultRequest) return@LaunchedEffect
        val record = savedAnalyses.firstOrNull { it.id == request.analysisId } ?: return@LaunchedEffect
        handledResultRequest = request.requestedAtMillis
        editingVideoSetup = null
        editingVideoId = null
        selectedAnalysisVideo = record.sourceVideo()
        onOpenAnalysisRecord(record)
        selectedTab = AppTab.AnalysisResult
    }
    LaunchedEffect(historyNavigationRequest) {
        if (historyNavigationRequest > 0L) {
            selectedTab = AppTab.History
            activeScanMode = null
        }
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WeedBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.Setup -> SetupScreen(
                        onOpenMountingSetup = {
                            editingVideoSetup = null
                            editingVideoId = null
                            selectedTab = AppTab.MountingSetup
                        },
                    )

                    AppTab.MountingSetup -> MountingSetupScreen(
                        rowMetadata = editingVideoSetup?.metadata ?: rowMetadata,
                        onRowMetadataChange = { metadata ->
                            val video = editingVideoSetup
                            if (video == null) onRowMetadataChange(metadata)
                            else editingVideoSetup = video.copy(metadata = metadata)
                        },
                        onBackToSetup = {
                            selectedTab = if (editingVideoSetup == null) AppTab.Setup else videoSetupReturnTab
                            editingVideoSetup = null
                            editingVideoId = null
                        },
                        onOpenCameraSettings = {
                            val video = editingVideoSetup
                            if (video == null) {
                                selectedTab = AppTab.CameraSettings
                            } else {
                                onSaveVideoSetup(video)
                                selectedAnalysisVideo = video
                                editingVideoSetup = null
                                editingVideoId = null
                                selectedTab = videoSetupReturnTab
                            }
                        },
                        continueLabel = if (editingVideoSetup == null) "Next: Camera settings" else "Save setup",
                        videoName = editingVideoSetup?.fileName,
                        videoPath = editingVideoSetup?.filePath,
                        scrollToPhoneModel = editingVideoSetup != null && setupScrollToPhoneModel,
                        editingCameraStatus = cameraStatus,
                        onCheckEditingCamera = {
                            val video = editingVideoSetup
                            if (video != null) onCheckPhoneCamera(video.metadata) { checked ->
                                editingVideoSetup = video.copy(metadata = checked)
                            }
                        },
                    )

                    AppTab.CameraSettings -> CameraSettingsScreen(
                        cameraStatus = cameraStatus,
                        rowMetadata = rowMetadata,
                        onRowMetadataChange = onRowMetadataChange,
                        onCheckPhoneCamera = { onCheckPhoneCamera(rowMetadata, onRowMetadataChange) },
                        onBackToSetup = { selectedTab = AppTab.Setup },
                        onGoToCapture = { selectedTab = AppTab.Scan },
                    )

                    AppTab.Scan -> ScanScreen(
                        rowMetadata = rowMetadata,
                        activeScanMode = activeScanMode,
                        onRecordRow = {
                            activeScanMode = ScanMode.Record
                        },
                        onImportVideo = { importVideoLauncher.launch("video/*") },
                        onRefreshGps = { completion ->
                            // Recheck after a user changes permissions in Android settings.
                            hasLocationPermission = ContextCompat.checkSelfPermission(context, FineLocationPermission) == PackageManager.PERMISSION_GRANTED
                            hasVideoLibraryPermission = hasVideoReadPermission(context)
                            hasNotificationPermission = hasNotificationAccess(context)
                            if (hasLocationPermission && hasVideoLibraryPermission && hasNotificationPermission) {
                                onRefreshGps(completion)
                            } else {
                                pendingGpsRefresh = completion
                                permissionLauncher.launch(phoneCameraReturnPermissions())
                            }
                        },
                        onBackToMethods = { activeScanMode = null },
                        onOpenPhoneCamera = onOpenPhoneCamera,
                    )

                    AppTab.History -> HistoryScreen(
                        savedVideos = savedVideos,
                        onOpenVideo = onOpenVideo,
                        onShareVideo = onShareVideo,
                        onDeleteVideo = onDeleteVideo,
                        onAnalyzeVideo = { video ->
                            selectedAnalysisVideo = video
                            selectedScanQuality = ScanQuality.Standard
                            selectedTab = AppTab.ScanSetup
                        },
                    )

                    AppTab.ScanSetup -> ScanSetupScreen(
                        video = selectedAnalysisVideo,
                        selectedQuality = selectedScanQuality,
                        onQualityChange = { selectedScanQuality = it },
                        onBackToHistory = { selectedTab = AppTab.History },
                        onEditSetup = { video ->
                            editingVideoSetup = video
                            videoSetupReturnTab = AppTab.ScanSetup
                            setupScrollToPhoneModel = false
                            selectedTab = AppTab.MountingSetup
                        },
                        onOpenPaperReference = { selectedTab = AppTab.PaperReference },
                        onOpenUnderVineLines = { selectedTab = AppTab.UnderVineLines },
                        onRunAnalysis = { video ->
                            onAnalyzeVideo(video, selectedScanQuality)
                            selectedTab = AppTab.ScanningVideo
                        },
                    )

                    AppTab.UnderVineLines -> UnderVineLinesScreen(
                        video = selectedAnalysisVideo,
                        onBack = { selectedTab = AppTab.ScanSetup },
                        onSave = { video, zone ->
                            val updated = video.copy(metadata = video.metadata.copy(underVineZone = zone?.encode().orEmpty()))
                            onSaveVideoSetup(updated)
                            selectedAnalysisVideo = updated
                            // The mount's lines: new videos start with them (whole picture clears them too).
                            onUnderVineZoneChange(zone)
                            selectedTab = AppTab.ScanSetup
                        },
                    )

                    AppTab.PaperReference -> PaperReferenceScreen(
                        video = selectedAnalysisVideo,
                        onBack = { selectedTab = AppTab.ScanSetup },
                        onSave = { updated ->
                            onSaveVideoSetup(updated)
                            selectedAnalysisVideo = updated
                            selectedTab = AppTab.ScanSetup
                        },
                        onEditSetup = { video ->
                            editingVideoSetup = video
                            videoSetupReturnTab = AppTab.PaperReference
                            setupScrollToPhoneModel = true
                            selectedTab = AppTab.MountingSetup
                        },
                    )

                    AppTab.ScanningVideo -> ScanningVideoScreen(
                        video = selectedAnalysisVideo,
                        analysisState = analysisState,
                        onBackToSetup = { selectedTab = AppTab.ScanSetup },
                        onContinueToAnalysis = { selectedTab = AppTab.AnalysisResult },
                        onStopAnalysis = onStopAnalysis,
                    )

                    AppTab.Analysis -> AnalysisScreen(
                        savedAnalyses = savedAnalyses,
                        onOpenAnalysisRecord = { record ->
                            selectedAnalysisVideo = record.sourceVideo()
                            onOpenAnalysisRecord(record)
                            selectedTab = AppTab.AnalysisResult
                        },
                        onDeleteAnalysisRecord = onDeleteAnalysisRecord,
                    )

                    AppTab.AnalysisResult -> AnalysisResultScreen(
                        video = selectedAnalysisVideo,
                        analysisState = analysisState,
                        onBackToAnalysis = { selectedTab = AppTab.Analysis },
                        onOpenDetectedVideo = onOpenDetectedVideo,
                        onShareDetectedVideo = onShareDetectedVideo,
                        onDeleteDetectedVideo = onDeleteDetectedVideo,
                        onDetailedGuidance = currentAnalysisRecord?.let { record ->
                            {
                                growerContextRecordId = record.id
                                selectedTab = if (record.growerContext == null) AppTab.GrowerQuestions else AppTab.FieldGuidance
                            }
                        },
                        hasSavedGrowerContext = currentAnalysisRecord?.growerContext != null,
                        growerContext = currentAnalysisRecord?.growerContext,
                        personalCoverTargetPercent = currentAnalysisRecord?.personalCoverTargetPercent,
                        onSaveCoverTarget = currentAnalysisRecord?.let { record -> { target -> onSaveCoverTarget(record, target) } },
                    )

                    AppTab.GrowerQuestions -> GrowerQuestionsScreen(
                        record = savedAnalyses.firstOrNull { it.id == growerContextRecordId },
                        previousAnswers = savedAnalyses.filter { it.id != growerContextRecordId }
                            .mapNotNull { it.growerContext }.maxByOrNull { it.answeredAtMillis },
                        onBack = { selectedTab = AppTab.AnalysisResult },
                        onSave = { record, answers ->
                            val saved = onSaveGrowerContext(record, answers)
                            if (saved) selectedTab = AppTab.FieldGuidance
                            saved
                        },
                    )

                    AppTab.FieldGuidance -> FieldGuidanceScreen(
                        record = savedAnalyses.firstOrNull { it.id == growerContextRecordId },
                        onBack = { selectedTab = AppTab.AnalysisResult },
                        onEdit = { selectedTab = AppTab.GrowerQuestions },
                    )
                }
            }
            BottomTabs(
                selectedTab = selectedTab,
                onSelect = { tab ->
                    editingVideoSetup = null
                    editingVideoId = null
                    selectedTab = tab
                    if (tab == AppTab.Scan) activeScanMode = null
                },
            )
        }
    }
}

@Composable
internal fun BottomTabs(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(WeedSurface)
            .navigationBarsPadding()
            .padding(horizontal = AppSpace.Xs, vertical = AppSpace.S),
    ) {
        val tabs = listOf("Setup" to AppTab.Setup, "Capture" to AppTab.Scan,
            "Video" to AppTab.History, "Analysis" to AppTab.Analysis)
        val activeTab = when (selectedTab) {
            AppTab.MountingSetup, AppTab.CameraSettings -> AppTab.Setup
            AppTab.AnalysisResult, AppTab.GrowerQuestions, AppTab.FieldGuidance -> AppTab.Analysis
            // Detection setup and its sub-pages start from a saved video, so they belong to the Video tab.
            AppTab.ScanSetup, AppTab.PaperReference, AppTab.UnderVineLines, AppTab.ScanningVideo -> AppTab.History
            else -> selectedTab
        }
        val rows = if (maxWidth < 360.dp && LocalDensity.current.fontScale > 1.15f) tabs.chunked(2)
        else listOf(tabs)
        Column {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                    row.forEach { (label, tab) ->
                        TabButton(label, activeTab == tab, Modifier.weight(1f)) { onSelect(tab) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    TextButton(
        modifier = modifier.heightIn(min = AppSpace.MinTouch)
            .semantics { this.selected = selected; role = Role.Tab },
        onClick = onClick,
        shape = RoundedCornerShape(AppSpace.CardRadius),
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (selected) WeedSelectedContainer else Color.Transparent,
            contentColor = if (selected) WeedPrimary else AppMuted,
        ),
        contentPadding = PaddingValues(vertical = AppSpace.M),
    ) {
        Text(text = label, style = AppText.button, maxLines = 1, softWrap = false)
    }
}

/** The video of a saved analysis, as the result pages show it (the video file itself may have been deleted). */
private fun SavedAnalysisRecord.sourceVideo() = SavedRowVideo(
    id = sourceVideoId,
    filePath = sourceVideoPath,
    metadata = metadata,
    durationSeconds = sourceVideoDurationSeconds,
)

private fun findVideo(id: Long, videos: List<SavedRowVideo>, analyses: List<SavedAnalysisRecord>): SavedRowVideo? =
    videos.firstOrNull { it.id == id } ?: analyses.firstOrNull { it.sourceVideoId == id }?.sourceVideo()
