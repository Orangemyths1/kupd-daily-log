package edu.ku.kupd.dailylog

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import edu.ku.kupd.dailylog.export.ExportShareHelper
import edu.ku.kupd.dailylog.ui.DailyLogViewModel
import edu.ku.kupd.dailylog.ui.UiEvent
import edu.ku.kupd.dailylog.ui.components.TactileIconButton
import edu.ku.kupd.dailylog.ui.components.VoiceListeningBanner
import edu.ku.kupd.dailylog.ui.components.premiumTactilePress
import edu.ku.kupd.dailylog.ui.screens.CallEditorPanel
import edu.ku.kupd.dailylog.ui.screens.CallsScreen
import edu.ku.kupd.dailylog.ui.screens.InspectionScreen
import edu.ku.kupd.dailylog.ui.screens.ShiftSetupScreen
import edu.ku.kupd.dailylog.ui.screens.SubmitScreen
import edu.ku.kupd.dailylog.ui.theme.KupdTheme
import edu.ku.kupd.dailylog.ui.theme.LocalPoliceTheme
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: DailyLogViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Both palettes (Light = former dark palette, Dark = Police theme) use dark
        // backgrounds, so system bar icons must always be light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val appState by viewModel.appState.collectAsState()
            val voiceState by viewModel.voiceState.collectAsState()
            val editingCall by viewModel.editingCall.collectAsState()
            val context = LocalContext.current

            var selectedTab by remember { mutableIntStateOf(0) }
            var previewPdfFile by remember { mutableStateOf<File?>(null) }
            var pendingVoiceAction by remember { mutableStateOf<(() -> Unit)?>(null) }
            var fallbackTargetField by remember { mutableStateOf<VoiceFieldId?>(null) }

            val snackbarHostState = remember { SnackbarHostState() }

            val focusRequesters = remember {
                VoiceFieldId.entries.associateWith { FocusRequester() }
            }
            val bringIntoViewRequesters = remember {
                VoiceFieldId.entries.associateWith { BringIntoViewRequester() }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    pendingVoiceAction?.invoke()
                } else {
                    viewModel.stopVoice()
                }
                pendingVoiceAction = null
            }

            val speechIntentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val text = result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                        .orEmpty()
                    val target = fallbackTargetField
                    if (target != null && text.isNotBlank()) {
                        viewModel.handleFallbackSpeechResult(target, text)
                    }
                }
                fallbackTargetField = null
            }

            fun runWithMicPermission(action: () -> Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    action()
                } else {
                    pendingVoiceAction = action
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.events.collect { ev ->
                    when (ev) {
                        is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(ev.message)
                        is UiEvent.LaunchSpeechIntent -> {
                            fallbackTargetField = ev.fieldId
                            speechIntentLauncher.launch(ev.intent)
                        }
                        is UiEvent.LaunchChooserIntent -> {
                            runCatching {
                                ExportShareHelper.launchSafely(this@MainActivity, ev.intent)
                            }.onFailure {
                                snackbarHostState.showSnackbar("Unable to open app: ${it.message}")
                            }
                        }
                        is UiEvent.FocusField -> {
                            runCatching {
                                bringIntoViewRequesters[ev.fieldId]?.bringIntoView()
                                focusRequesters[ev.fieldId]?.requestFocus()
                            }
                        }
                        is UiEvent.OpenPdfPreview -> previewPdfFile = ev.pdfFile
                    }
                }
            }

            KupdTheme(darkModeOverride = appState.officerProfile.darkModePreference) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                val veh = appState.currentLog.vehicleNumber.ifBlank { "--" }
                                Text(
                                    text = "KUPD Log • Veh #$veh",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = if (LocalPoliceTheme.current) {
                                // Police theme: black bar with bright-blue lettering for night use
                                TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    titleContentColor = MaterialTheme.colorScheme.primary,
                                    actionIconContentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            },
                            actions = {
                                TactileIconButton(onClick = { viewModel.toggleDarkMode() }) {
                                    Icon(Icons.Default.DarkMode, contentDescription = "Toggle Dark Mode")
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (editingCall == null) {
                            NavigationBar {
                                TactileNavItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                                    label = { Text("Shift") }
                                )
                                TactileNavItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                                    label = { Text("Inspect") }
                                )
                                TactileNavItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null) },
                                    label = { Text("Calls (${appState.currentLog.calls.size})") }
                                )
                                TactileNavItem(
                                    selected = selectedTab == 3,
                                    onClick = { selectedTab = 3 },
                                    icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                                    label = { Text("Submit") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        val activeCall = editingCall
                        if (activeCall != null) {
                            CallEditorPanel(
                                call = activeCall,
                                savedLocations = appState.officerProfile.savedLocations,
                                voiceState = voiceState,
                                focusRequesters = focusRequesters,
                                bringIntoViewRequesters = bringIntoViewRequesters,
                                onUpdate = viewModel::updateEditingCall,
                                onSave = viewModel::saveEditingCall,
                                onDismiss = viewModel::dismissCallEditor,
                                onMicClick = { id, lbl ->
                                    runWithMicPermission { viewModel.startVoiceForField(id, lbl) }
                                },
                                onNextBlank = viewModel::focusNextBlankAfter,
                                onToggleAutoAdvance = viewModel::setVoiceAutoAdvance,
                                onSkipVoiceField = viewModel::skipCurrentVoiceField,
                                onStopVoice = viewModel::stopVoice
                            )
                        } else {
                            VoiceListeningBanner(
                                voiceState = voiceState,
                                onToggleAutoAdvance = viewModel::setVoiceAutoAdvance,
                                onSkipField = viewModel::skipCurrentVoiceField,
                                onStop = viewModel::stopVoice
                            )

                            when (selectedTab) {
                            0 -> ShiftSetupScreen(
                                appState = appState,
                                voiceState = voiceState,
                                focusRequesters = focusRequesters,
                                bringIntoViewRequesters = bringIntoViewRequesters,
                                onUpdateLog = viewModel::updateLog,
                                onSelectVehicle = viewModel::selectVehicle,
                                onVoiceFillBlanks = {
                                    runWithMicPermission { viewModel.startVoiceFillBlankShiftFields() }
                                },
                                onMicClick = { id, lbl ->
                                    runWithMicPermission { viewModel.startVoiceForField(id, lbl) }
                                },
                                onNextBlank = viewModel::focusNextBlankAfter,
                                onStartNewShift = viewModel::startNewShift
                            )

                            1 -> InspectionScreen(
                                log = appState.currentLog,
                                voiceState = voiceState,
                                focusRequesters = focusRequesters,
                                bringIntoViewRequesters = bringIntoViewRequesters,
                                onUpdateInspection = viewModel::updateInspection,
                                onUpdateContraband = viewModel::updateContraband,
                                onMicClick = { id, lbl ->
                                    runWithMicPermission { viewModel.startVoiceForField(id, lbl) }
                                }
                            )

                            2 -> CallsScreen(
                                log = appState.currentLog,
                                savedLocations = appState.officerProfile.savedLocations,
                                editingCall = editingCall,
                                voiceState = voiceState,
                                focusRequesters = focusRequesters,
                                bringIntoViewRequesters = bringIntoViewRequesters,
                                onAddCall = { autoVoice ->
                                    if (autoVoice) {
                                        runWithMicPermission { viewModel.openNewCall(autoStartVoice = true) }
                                    } else {
                                        viewModel.openNewCall(autoStartVoice = false)
                                    }
                                },
                                onEditCall = viewModel::openEditCall,
                                onDeleteCall = viewModel::deleteCall,
                                onClearCallNow = viewModel::clearCallNow,
                                onAdjustCount = viewModel::adjustManualCount,
                                onUpdateEditingCall = viewModel::updateEditingCall,
                                onSaveEditingCall = viewModel::saveEditingCall,
                                onDismissEditingCall = viewModel::dismissCallEditor,
                                onMicClick = { id, lbl ->
                                    runWithMicPermission { viewModel.startVoiceForField(id, lbl) }
                                },
                                onNextBlank = viewModel::focusNextBlankAfter,
                                onToggleAutoAdvance = viewModel::setVoiceAutoAdvance,
                                onSkipVoiceField = viewModel::skipCurrentVoiceField,
                                onStopVoice = viewModel::stopVoice,
                                onStartNewShift = viewModel::startNewShift
                            )

                            3 -> SubmitScreen(
                                appState = appState,
                                previewPdfFile = previewPdfFile,
                                onDismissPreview = { previewPdfFile = null },
                                onSetRecipientEmail = viewModel::setDefaultRecipientEmail,
                                onUpdateLog = viewModel::updateLog,
                                onEmailBoth = viewModel::emailBoth,
                                onUploadBoth = viewModel::uploadBoth,
                                onPreviewPdf = viewModel::previewPdf,
                                onSaveToDownloads = viewModel::saveBothToDownloads,
                                onLoadArchivedShift = { id ->
                                    viewModel.loadArchivedShift(id)
                                    selectedTab = 0
                                }
                            )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom navigation tab with tactile feedback: the tab keeps Material3's own selection
 * indicator and bounded ripple, and [premiumTactilePress] adds compression, the contact-point
 * light burst and a haptic tick.
 */
@Composable
private fun RowScope.TactileNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        modifier = Modifier.premiumTactilePress(interactionSource = source),
        interactionSource = source
    )
}
