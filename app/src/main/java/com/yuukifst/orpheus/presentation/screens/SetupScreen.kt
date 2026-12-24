package com.yuukifst.orpheus.presentation.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.backup.model.BackupSection
import com.yuukifst.orpheus.presentation.components.BackupModuleSelectionDialog
import com.yuukifst.orpheus.presentation.components.FileExplorerDialog
import com.yuukifst.orpheus.presentation.components.PlaylistConflictResolveDialog
import com.yuukifst.orpheus.presentation.viewmodel.DirectoryEntry
import com.yuukifst.orpheus.presentation.viewmodel.SetupEvent
import com.yuukifst.orpheus.presentation.viewmodel.SetupUiState
import com.yuukifst.orpheus.presentation.viewmodel.SetupViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonDefaults
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import com.yuukifst.orpheus.utils.StorageInfo
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.cos
import kotlin.math.exp

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SetupScreen(
    setupViewModel: SetupViewModel = hiltViewModel(),
    onSetupComplete: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by setupViewModel.uiState.collectAsStateWithLifecycle()
    val currentPath by setupViewModel.currentPath.collectAsStateWithLifecycle()
    val directoryChildren by setupViewModel.currentDirectoryChildren.collectAsStateWithLifecycle()
    val availableStorages by setupViewModel.availableStorages.collectAsStateWithLifecycle()
    val selectedStorageIndex by setupViewModel.selectedStorageIndex.collectAsStateWithLifecycle()
    val isExplorerPriming by setupViewModel.isExplorerPriming.collectAsStateWithLifecycle()
    val isExplorerReady by setupViewModel.isExplorerReady.collectAsStateWithLifecycle()
    val isCurrentDirectoryResolved by setupViewModel.isCurrentDirectoryResolved.collectAsStateWithLifecycle()
    var selectedBackupUri by remember { mutableStateOf<Uri?>(null) }
    var showPlaylistConflictDialog by remember { mutableStateOf(false) }

    val backupPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedBackupUri = uri
        if (uri != null) {
            setupViewModel.inspectBackupFile(uri)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                setupViewModel.checkPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val pages = remember { buildSetupPages() }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val currentPage = pages[pagerState.currentPage]
    val isNextButtonEnabled = isPermissionGateSatisfied(context, currentPage)
    var previousPageIndex by remember { mutableStateOf(0) }
    val navigateToPage: (Int) -> Unit = { targetPage ->
        scope.launch {
            val boundedPage = targetPage.coerceIn(0, pages.lastIndex)
            if (boundedPage != pagerState.currentPage) {
                pagerState.animateScrollToPage(boundedPage)
            }
        }
    }

    val directorySelectionPageIndex = remember(pages) { pages.indexOf(SetupPage.DirectorySelection) }
    val finishPageIndex = remember(pages) { pages.indexOf(SetupPage.Finish) }

    LaunchedEffect(setupViewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            setupViewModel.events.collectLatest { event ->
                when (event) {
                    is SetupEvent.Message -> {
                        Toast.makeText(context, event.value, Toast.LENGTH_LONG).show()
                    }
                    is SetupEvent.RestoreCompleted -> {
                        Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                        val targetPageIndex = finishPageIndex.takeIf { it >= 0 }

                        if (targetPageIndex != null) {
                            pagerState.animateScrollToPage(targetPageIndex)
                        } else {
                            onSetupComplete()
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage > previousPageIndex) {
            val blockedPageIndex = firstBlockedForwardPageIndex(
                pages = pages,
                fromPageIndex = previousPageIndex,
                toPageIndex = pagerState.currentPage,
                context = context
            )
            if (blockedPageIndex != null) {
                setupViewModel.checkPermissions(context)
                pagerState.scrollToPage(blockedPageIndex)
                previousPageIndex = blockedPageIndex
                Toast.makeText(context, context.getString(R.string.toast_grant_permission_first), Toast.LENGTH_SHORT).show()
                return@LaunchedEffect
            }
        }
        previousPageIndex = pagerState.currentPage

        if (pagerState.currentPage == directorySelectionPageIndex) {
            setupViewModel.loadMusicDirectories()
        }
    }
    BackHandler {
        if (pagerState.currentPage > 0) {
            navigateToPage(pagerState.currentPage - 1)
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            SetupBottomBar(
                pagerState = pagerState,
                isNextButtonEnabled = isNextButtonEnabled,
                isFinishButtonEnabled = uiState.allPermissionsGranted,
                onBackClicked = {
                    if (pagerState.currentPage > 0) {
                        navigateToPage(pagerState.currentPage - 1)
                    }
                },
                onNextClicked = {
                    val page = pages[pagerState.currentPage]
                    if (isPermissionGateSatisfied(context, page)) {
                        navigateToPage(pagerState.currentPage + 1)
                    } else {
                        setupViewModel.checkPermissions(context)
                        Toast.makeText(context, context.getString(R.string.toast_grant_permission_first), Toast.LENGTH_SHORT).show()
                    }
                },
                onFinishClicked = {
                    if (allRequiredPermissionsGrantedNow(context)) {
                        setupViewModel.setSetupComplete()
                        onSetupComplete()
                    } else {
                        setupViewModel.checkPermissions(context)
                        Toast.makeText(context, context.getString(R.string.toast_grant_all_permissions), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) { pageIndex ->
            val page = pages[pageIndex]

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = pagerState.currentPageOffsetFraction
                        alpha = 1f - pageOffset.coerceIn(0f, 1f)
                        translationX = size.width * pageOffset
                    }
            ) {
                when (page) {
                    SetupPage.Welcome -> WelcomePage(isCurrent = pagerState.currentPage == pageIndex)
                    SetupPage.Permissions -> PermissionsPage(
                        uiState = uiState,
                        onPermissionStateUpdated = { setupViewModel.checkPermissions(context) }
                    )
                    SetupPage.BackupRestore -> BackupRestorePage(
                        uiState = uiState,
                        onImportClicked = { backupPickerLauncher.launch("*/*") },
                        onSkip = {
                            setupViewModel.clearRestorePlan()
                            selectedBackupUri = null
                            navigateToPage(pagerState.currentPage + 1)
                        }
                    )
                    SetupPage.DirectorySelection -> DirectorySelectionPage(
                        uiState = uiState,
                        currentPath = currentPath,
                        directoryChildren = directoryChildren,
                        availableStorages = availableStorages,
                        selectedStorageIndex = selectedStorageIndex,
                        isExplorerPriming = isExplorerPriming,
                        isExplorerReady = isExplorerReady,
                        isCurrentDirectoryResolved = isCurrentDirectoryResolved,
                        isAtRoot = setupViewModel.isAtRoot(),
                        explorerRoot = setupViewModel.explorerRoot(),
                        onOpenExplorer = setupViewModel::openExplorer,
                        onNavigateTo = setupViewModel::loadDirectory,
                        onNavigateUp = setupViewModel::navigateUp,
                        onRefresh = setupViewModel::refreshCurrentDirectory,
                        onPrimeExplorer = setupViewModel::primeExplorer,
                        onSkip = {
                            navigateToPage(pagerState.currentPage + 1)
                        },
                        onToggleAllowed = setupViewModel::toggleDirectoryAllowed,
                        onSelectionFinished = setupViewModel::applyPendingDirectoryRuleChanges,
                        onStorageSelected = setupViewModel::selectStorage
                    )
                    SetupPage.ThemeSelection -> ThemeSelectionPage(
                        uiState = uiState,
                        onModeSelected = setupViewModel::setAppThemeMode
                    )
                    SetupPage.ExternalServices -> ExternalServicesPage(
                        uiState = uiState,
                        onExternalLyricsChanged = setupViewModel::setExternalLyricsEnabled,
                        onExternalArtistImagesChanged = setupViewModel::setExternalArtistImagesEnabled
                    )
                    SetupPage.Finish -> FinishPage(isCurrent = pagerState.currentPage == pageIndex)
                    SetupPage.LibraryLayout -> LibraryLayoutPage(
                        uiState = uiState,
                        onModeSelected = setupViewModel::setLibraryNavigationMode
                    )
                    SetupPage.NavBarLayout -> NavBarLayoutPage(
                        uiState = uiState,
                        onModeSelected = setupViewModel::setNavBarStyle
                    )
                }
            }
        }
    }

    val restorePlan = uiState.restorePlan
    if (showPlaylistConflictDialog && restorePlan != null && selectedBackupUri != null) {
        PlaylistConflictResolveDialog(
            conflicts = restorePlan.playlistConflicts,
            inProgress = uiState.isRestoringBackup,
            onDismiss = {
                showPlaylistConflictDialog = false
                setupViewModel.clearRestorePlan()
                selectedBackupUri = null
            },
            onBack = {
                showPlaylistConflictDialog = false
            },
            onConfirm = { decisions ->
                val uri = selectedBackupUri ?: return@PlaylistConflictResolveDialog
                selectedBackupUri = null
                showPlaylistConflictDialog = false
                setupViewModel.restoreFromPlan(uri, decisions)
            }
        )
    } else if (restorePlan != null && selectedBackupUri != null) {
        BackupModuleSelectionDialog(
            plan = restorePlan,
            inProgress = uiState.isRestoringBackup,
            onDismiss = {
                setupViewModel.clearRestorePlan()
                selectedBackupUri = null
            },
            onBack = {
                setupViewModel.clearRestorePlan()
                selectedBackupUri = null
            },
            onSelectionChanged = setupViewModel::updateRestorePlanSelection,
            onConfirm = {
                val needsConflictStep =
                    BackupSection.PLAYLISTS in restorePlan.selectedModules &&
                        restorePlan.playlistConflicts.isNotEmpty()
                if (needsConflictStep) {
                    showPlaylistConflictDialog = true
                } else {
                    val uri = selectedBackupUri ?: return@BackupModuleSelectionDialog
                    selectedBackupUri = null
                    setupViewModel.restoreFromPlan(uri)
                }
            }
        )
    }
}

sealed class SetupPage {
    object Welcome : SetupPage()
    object Permissions : SetupPage()
    object BackupRestore : SetupPage()
    object DirectorySelection : SetupPage()
    object ExternalServices : SetupPage()
    object ThemeSelection : SetupPage()
    object LibraryLayout : SetupPage()
    object NavBarLayout : SetupPage()
    object Finish : SetupPage()
}

private fun buildSetupPages(): List<SetupPage> = listOf(
    SetupPage.Welcome,
    SetupPage.Permissions,
    SetupPage.BackupRestore,
    SetupPage.DirectorySelection,
    SetupPage.ExternalServices,
    SetupPage.ThemeSelection,
    SetupPage.LibraryLayout,
    SetupPage.NavBarLayout,
    SetupPage.Finish
)

private fun firstBlockedForwardPageIndex(
    pages: List<SetupPage>,
    fromPageIndex: Int,
    toPageIndex: Int,
    context: Context
): Int? {
    if (toPageIndex <= fromPageIndex) return null
    return (fromPageIndex until toPageIndex).firstOrNull { pageIndex ->
        !isPermissionGateSatisfied(context, pages[pageIndex])
    }
}

private fun isPermissionGateSatisfied(
    context: Context,
    page: SetupPage
): Boolean {
    return when (page) {
        SetupPage.Permissions -> allRequiredPermissionsGrantedNow(context)
        else -> true
    }
}

private fun allRequiredPermissionsGrantedNow(context: Context): Boolean {
    val mediaGranted = hasMediaPermissionNow(context)
    val notificationsGranted =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    return mediaGranted && notificationsGranted
}

private fun hasMediaPermissionNow(context: Context): Boolean {
    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, mediaPermission) == PackageManager.PERMISSION_GRANTED
}

/**
 * One idea per page: a large heading in the theme's voice at the left edge, one quiet line, then the
 * controls. [scrollable] lets a long page scroll under large system text instead of clipping.
 */
@Composable
private fun SetupPageLayout(
    title: String,
    line: String,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = OrpheusSpacing.md)
            .padding(top = OrpheusSpacing.lg, bottom = OrpheusSpacing.md)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
        Text(
            text = line,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(OrpheusSpacing.lg))
        content()
    }
}

@Composable
private fun SetupFooter(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = OrpheusSpacing.md)
    )
}

/**
 * The mark of Orpheus: seven strings of a lyre, shortest to longest. They are plucked once when
 * [pluck] turns true and then rest, so the page costs no frames after the first second.
 */
@Composable
private fun LyreStrings(pluck: Boolean, modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    val time = remember { Animatable(1f) }
    LaunchedEffect(pluck) {
        if (!pluck || reduceMotion) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(1f, tween(LyrePluckMs, easing = LinearEasing))
    }
    val accent = MaterialTheme.colorScheme.primary
    val string = MaterialTheme.colorScheme.onSurfaceVariant
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val t = time.value
        val gap = 22.dp.toPx()
        val stroke = 1.5.dp.toPx()
        repeat(LyreStringCount) { index ->
            val x = gap / 2f + index * gap
            val length = size.height * (0.56f + 0.44f * index / (LyreStringCount - 1))
            val top = size.height - length
            // Strummed from the first string to the last, each one dying out on its own.
            val local = ((t * LyrePluckMs - index * LyreStrumStepMs) / 1000f).coerceAtLeast(0f)
            val started = t * LyrePluckMs >= index * LyreStrumStepMs
            val swing = if (started && t < 1f) exp(-local * 4.5f) * cos(local * (34f - index * 2f)) else 0f
            val reach = 6.dp.toPx() * swing
            path.rewind()
            path.moveTo(x, top)
            path.quadraticTo(x + reach * 2f, top + length / 2f, x, size.height)
            drawPath(
                path = path,
                color = if (index == LyreStringCount / 2) accent else string,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

private const val LyreStringCount = 7
private const val LyrePluckMs = 1_600
private const val LyreStrumStepMs = 70

@Composable
fun WelcomePage(isCurrent: Boolean = true) {
    SetupPageLayout(
        title = stringResource(R.string.app_name),
        line = stringResource(R.string.setup_intro_body),
        scrollable = false
    ) {
        LyreStrings(
            pluck = isCurrent,
            modifier = Modifier
                .weight(1f)
                .width(22.dp * LyreStringCount)
                .padding(bottom = OrpheusSpacing.lg)
        )
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionsPage(
    uiState: SetupUiState,
    onPermissionStateUpdated: () -> Unit
) {
    val context = LocalContext.current
    val mediaPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    val mediaPermissionState = rememberMultiplePermissionsState(permissions = mediaPermissions)
    val notificationsPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(Manifest.permission.POST_NOTIFICATIONS)
    )

    val mediaGranted = uiState.mediaPermissionGranted || mediaPermissionState.allPermissionsGranted
    val notificationsGranted = uiState.notificationsPermissionGranted ||
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        notificationsPermissionState.allPermissionsGranted
    val alarmsGranted = uiState.alarmsPermissionGranted

    LaunchedEffect(mediaPermissionState.allPermissionsGranted, notificationsPermissionState.allPermissionsGranted) {
        onPermissionStateUpdated()
    }

    val batchRuntimePermissions = buildList {
        addAll(mediaPermissions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val batchPermissionState = rememberMultiplePermissionsState(permissions = batchRuntimePermissions)
    val hasPendingRuntimePermissions = !mediaGranted ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted)

    SetupPageLayout(
        title = stringResource(R.string.setup_permissions_title),
        line = stringResource(R.string.setup_permissions_subtitle)
    ) {
        PermissionRow(
            title = stringResource(R.string.setup_permission_media_title),
            description = stringResource(R.string.setup_permission_media_description),
            required = true,
            granted = mediaGranted,
            iconRes = R.drawable.rounded_library_music_24,
            grantLabel = stringResource(R.string.setup_grant_media_permission),
            onGrantClicked = {
                if (!mediaGranted) {
                    mediaPermissionState.launchMultiplePermissionRequest()
                }
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionRow(
                title = stringResource(R.string.setup_permission_notifications_title),
                description = stringResource(R.string.setup_permission_notifications_description),
                required = true,
                granted = notificationsGranted,
                iconRes = R.drawable.rounded_circle_notifications_24,
                grantLabel = stringResource(R.string.setup_enable_notifications),
                onGrantClicked = {
                    if (!notificationsGranted) {
                        notificationsPermissionState.launchMultiplePermissionRequest()
                    }
                }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PermissionRow(
                title = stringResource(R.string.setup_permission_alarms_title),
                description = stringResource(R.string.setup_permission_alarms_description),
                required = false,
                granted = alarmsGranted,
                iconRes = R.drawable.rounded_alarm_24,
                grantLabel = stringResource(R.string.setup_grant_permission_generic),
                onGrantClicked = {
                    if (!alarmsGranted) {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        intent.data = "package:${context.packageName}".toUri()
                        context.startActivity(intent)
                    }
                }
            )
        }

        if (hasPendingRuntimePermissions) {
            Spacer(modifier = Modifier.height(OrpheusSpacing.md))
            OrpheusButton(onClick = { batchPermissionState.launchMultiplePermissionRequest() }) {
                Text(stringResource(R.string.setup_grant_all_required_permissions))
            }
        }
    }
}

/** A permission as a plain row: what it is, whether it is needed, and either a check or a button. */
@Composable
private fun PermissionRow(
    title: String,
    description: String,
    required: Boolean,
    granted: Boolean,
    iconRes: Int,
    grantLabel: String,
    onGrantClicked: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = OrpheusSpacing.sm)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(24.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    if (required) R.string.setup_permission_required else R.string.setup_permission_optional
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.setup_permission_granted),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
        } else {
            OrpheusFilledTonalButton(onClick = onGrantClicked) {
                Text(grantLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun BackupRestorePage(
    uiState: SetupUiState,
    onImportClicked: () -> Unit,
    onSkip: () -> Unit
) {
    val isBusy = uiState.isInspectingBackup || uiState.isRestoringBackup
    val progress = uiState.backupTransferProgress

    SetupPageLayout(
        title = stringResource(R.string.setup_backup_have_title),
        line = stringResource(R.string.setup_backup_have_description)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrpheusButton(onClick = onImportClicked, enabled = !isBusy) {
                Text(
                    text = when {
                        uiState.isInspectingBackup -> stringResource(R.string.setup_inspecting_backup)
                        uiState.isRestoringBackup -> stringResource(R.string.setup_restoring_backup)
                        else -> stringResource(R.string.setup_import_backup)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OrpheusTextButton(onClick = onSkip, enabled = !uiState.isRestoringBackup) {
                Text(stringResource(R.string.skip_not_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        AnimatedVisibility(visible = uiState.isInspectingBackup || progress != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
            ) {
                if (progress != null) {
                    Text(
                        text = progress.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = progress.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { progress.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                } else {
                    Text(
                        text = stringResource(R.string.setup_checking_backup),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }
    }
}

@Composable
fun DirectorySelectionPage(
    uiState: SetupUiState,
    currentPath: File,
    directoryChildren: ImmutableList<DirectoryEntry>,
    availableStorages: ImmutableList<StorageInfo>,
    selectedStorageIndex: Int,
    isExplorerPriming: Boolean,
    isExplorerReady: Boolean,
    isCurrentDirectoryResolved: Boolean,
    isAtRoot: Boolean,
    explorerRoot: File,
    onOpenExplorer: () -> Unit,
    onNavigateTo: (File) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onPrimeExplorer: () -> Unit,
    onSkip: () -> Unit,
    onToggleAllowed: (File) -> Unit,
    onSelectionFinished: () -> Unit,
    onStorageSelected: (Int) -> Unit
) {
    var showDirectoryPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val canOpenDirectoryPicker = uiState.mediaPermissionGranted

    LaunchedEffect(canOpenDirectoryPicker) {
        if (canOpenDirectoryPicker) {
            onPrimeExplorer()
        }
    }

    SetupPageLayout(
        title = stringResource(R.string.setup_excluded_folders_title),
        line = stringResource(R.string.setup_excluded_folders_description)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrpheusButton(
                onClick = {
                    if (canOpenDirectoryPicker) {
                        showDirectoryPicker = true
                        onOpenExplorer()
                    } else {
                        Toast.makeText(context, context.getString(R.string.toast_grant_storage_first), Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = canOpenDirectoryPicker
            ) {
                Text(stringResource(R.string.setup_choose_folders_ignore), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OrpheusTextButton(onClick = onSkip) {
                Text(stringResource(R.string.skip_for_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    FileExplorerDialog(
        visible = showDirectoryPicker,
        currentPath = currentPath,
        directoryChildren = directoryChildren,
        availableStorages = availableStorages,
        selectedStorageIndex = selectedStorageIndex,
        isLoading = uiState.isLoadingDirectories,
        isPriming = isExplorerPriming,
        isReady = isExplorerReady,
        isCurrentDirectoryResolved = isCurrentDirectoryResolved,
        isAtRoot = isAtRoot,
        rootDirectory = explorerRoot,
        onNavigateTo = onNavigateTo,
        onNavigateUp = onNavigateUp,
        onNavigateHome = { onNavigateTo(explorerRoot) },
        onToggleAllowed = onToggleAllowed,
        onRefresh = onRefresh,
        onStorageSelected = onStorageSelected,
        onDone = {
            onSelectionFinished()
            showDirectoryPicker = false
        },
        onDismiss = {
            onSelectionFinished()
            showDirectoryPicker = false
        }
    )
}

@Composable
fun ExternalServicesPage(
    uiState: SetupUiState,
    onExternalLyricsChanged: (Boolean) -> Unit,
    onExternalArtistImagesChanged: (Boolean) -> Unit
) {
    SetupPageLayout(
        title = stringResource(R.string.setup_external_services_title),
        line = stringResource(R.string.setup_external_services_subtitle)
    ) {
        SwitchSettingItem(
            title = stringResource(R.string.setup_external_lyrics_title),
            subtitle = stringResource(R.string.setup_external_lyrics_description),
            checked = uiState.externalLyricsEnabled,
            onCheckedChange = onExternalLyricsChanged,
            leadingIcon = { Icon(painterResource(R.drawable.rounded_lyrics_24), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
        SwitchSettingItem(
            title = stringResource(R.string.setup_external_artist_images_title),
            subtitle = stringResource(R.string.setup_external_artist_images_description),
            checked = uiState.externalArtistImagesEnabled,
            onCheckedChange = onExternalArtistImagesChanged,
            leadingIcon = { Icon(painterResource(R.drawable.rounded_artist_24), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
        SetupFooter(stringResource(R.string.setup_external_services_footer))
    }
}

@Composable
fun ThemeSelectionPage(
    uiState: SetupUiState,
    onModeSelected: (String) -> Unit
) {
    SetupPageLayout(
        title = stringResource(R.string.setup_theme_title),
        line = stringResource(R.string.setup_theme_subtitle)
    ) {
        ThemeTileGrid(selectedMode = uiState.appThemeMode, onSelect = onModeSelected)
        SetupFooter(stringResource(R.string.setup_theme_footer))
    }
}

@Composable
fun LibraryLayoutPage(
    uiState: SetupUiState,
    onModeSelected: (String) -> Unit
) {
    val isCompact = uiState.libraryNavigationMode == "compact_pill"

    SetupPageLayout(
        title = stringResource(R.string.setup_library_layout_title),
        line = stringResource(R.string.setup_library_layout_subtitle)
    ) {
        LibraryHeaderPreview(isCompact = isCompact)
        Spacer(modifier = Modifier.height(OrpheusSpacing.sm))
        SwitchSettingItem(
            title = stringResource(R.string.setup_compact_mode),
            subtitle = if (isCompact) stringResource(R.string.setup_compact_mode_pill_hint) else stringResource(R.string.setup_compact_mode_tab_hint),
            checked = isCompact,
            onCheckedChange = { checked -> onModeSelected(if (checked) "compact_pill" else "tab_row") }
        )
        SetupFooter(stringResource(R.string.setup_library_layout_footer))
    }
}

/** A still sketch of the library header in the chosen layout, drawn with the screen's own type. */
@Composable
fun LibraryHeaderPreview(isCompact: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(TerminalCornerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(OrpheusSpacing.md)
    ) {
        AnimatedContent(
            targetState = isCompact,
            transitionSpec = { fadeIn(OrpheusMotion.openTween()) togetherWith fadeOut(OrpheusMotion.closeTween()) },
            label = "HeaderPreviewAnim"
        ) { compact ->
            if (compact) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs),
                    modifier = Modifier
                        .clip(TerminalCornerShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = OrpheusSpacing.sm, vertical = OrpheusSpacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.setup_preview_songs_label),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
                    Text(
                        text = stringResource(R.string.tab_library),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)) {
                        PreviewTab(stringResource(R.string.tab_songs), selected = true)
                        PreviewTab(stringResource(R.string.tab_albums), selected = false)
                        PreviewTab(stringResource(R.string.tab_artists), selected = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTab(label: String, selected: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
        )
    }
}

@Composable
fun NavBarLayoutPage(
    uiState: SetupUiState,
    onModeSelected: (String) -> Unit
) {
    val isDefault = uiState.navBarStyle != "full_width"

    SetupPageLayout(
        title = stringResource(R.string.setup_app_navigation_title),
        line = stringResource(R.string.setup_app_navigation_subtitle)
    ) {
        NavBarPreview(isDefault = isDefault)
        Spacer(modifier = Modifier.height(OrpheusSpacing.sm))
        SwitchSettingItem(
            title = stringResource(R.string.setup_navbar_default_style),
            subtitle = if (isDefault) stringResource(R.string.setup_nav_floating_pill_description) else stringResource(R.string.setup_nav_full_width_description),
            checked = isDefault,
            onCheckedChange = { checked -> onModeSelected(if (checked) "default" else "full_width") }
        )
        SetupFooter(stringResource(R.string.setup_navbar_footer))
    }
}

/** A still sketch of a page with the dock, floating or full width. */
@Composable
fun NavBarPreview(isDefault: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(TerminalCornerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(OrpheusSpacing.md),
            verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (it == 1) 0.7f else 1f)
                        .height(8.dp)
                        .clip(TerminalCornerShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }
        }
        AnimatedContent(
            targetState = isDefault,
            transitionSpec = { fadeIn(OrpheusMotion.openTween()) togetherWith fadeOut(OrpheusMotion.closeTween()) },
            modifier = Modifier.align(Alignment.BottomCenter),
            label = "NavbarPreviewAnim"
        ) { floating ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (floating) Modifier.padding(OrpheusSpacing.sm).clip(TerminalCornerShape) else Modifier)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.rounded_home_24), null, tint = MaterialTheme.colorScheme.primary)
                Icon(painterResource(R.drawable.rounded_search_24), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(painterResource(R.drawable.rounded_library_music_24), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun FinishPage(isCurrent: Boolean = true) {
    SetupPageLayout(
        title = stringResource(R.string.setup_all_set_title),
        line = stringResource(R.string.setup_all_set_body),
        scrollable = false
    ) {
        LyreStrings(
            pluck = isCurrent,
            modifier = Modifier
                .weight(1f)
                .width(22.dp * LyreStringCount)
                .padding(bottom = OrpheusSpacing.lg)
        )
    }
}

/** Back, where you are, and the one way forward; flat on the page. */
@Composable
fun SetupBottomBar(
    pagerState: PagerState,
    onBackClicked: () -> Unit = {},
    onNextClicked: () -> Unit,
    onFinishClicked: () -> Unit,
    isNextButtonEnabled: Boolean,
    isFinishButtonEnabled: Boolean
) {
    val currentPage = pagerState.currentPage
    val lastPage = pagerState.pageCount - 1
    val isLastPage = currentPage == lastPage
    val isPrimaryButtonEnabled = if (isLastPage) isFinishButtonEnabled else isNextButtonEnabled

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .heightIn(min = 64.dp)
            .padding(horizontal = OrpheusSpacing.xs, vertical = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currentPage > 0) {
            IconButton(onClick = onBackClicked) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_previous_step),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = OrpheusSpacing.xs)) {
            Text(
                text = if (currentPage == 0) {
                    stringResource(R.string.setup_lets_go)
                } else {
                    stringResource(R.string.setup_step_format, currentPage, lastPage)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (currentPage > 0) {
                Spacer(modifier = Modifier.height(OrpheusSpacing.xxs))
                SetupStepLine(step = currentPage, steps = lastPage)
            }
        }

        OrpheusFilledIconButton(
            onClick = if (isLastPage) onFinishClicked else onNextClicked,
            enabled = isPrimaryButtonEnabled,
            colors = OrpheusButtonDefaults.filledIconColors(),
            modifier = Modifier.padding(end = OrpheusSpacing.xs)
        ) {
            when {
                !isLastPage -> Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = stringResource(R.string.cd_next_step))
                isFinishButtonEnabled -> Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.cd_finish))
                else -> Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
            }
        }
    }
}

/** How far through setup: the done part of a short line in the accent, the rest a hairline. */
@Composable
private fun SetupStepLine(step: Int, steps: Int) {
    val done = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier = Modifier.width(96.dp).height(4.dp)) {
        val y = size.height / 2f
        val head = size.width * (step.toFloat() / steps.coerceAtLeast(1)).coerceIn(0f, 1f)
        val stroke = 2.dp.toPx()
        drawLine(rest, Offset(head, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(done, Offset(0f, y), Offset(head, y), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
