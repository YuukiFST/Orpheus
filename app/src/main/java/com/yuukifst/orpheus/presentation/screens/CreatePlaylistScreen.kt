@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
package com.yuukifst.orpheus.presentation.screens

import androidx.activity.result.ActivityResultLauncher
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.core.net.toUri
import com.yuukifst.orpheus.presentation.components.StorageFilterConfirmBar
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import coil.ImageLoader
import coil.request.ImageRequest
import com.yuukifst.orpheus.data.model.PlaylistShapeType
import com.yuukifst.orpheus.data.model.SmartPlaylistRule
import com.yuukifst.orpheus.presentation.components.ImageCropView
import com.yuukifst.orpheus.presentation.components.SongPickerSelectionPane
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.LocalOrpheusShapes
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.utils.resolvePlaylistCoverContentColor
import java.util.Locale

import kotlinx.coroutines.launch

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
private class PlaylistFormState(
    defaultColor: Int,
    name: String = "",
    imageUri: String? = null,
    color: Int? = null,
    iconName: String? = null,
    shapeType: PlaylistShapeType? = null,
    shapeDetail1: Float? = null,
    shapeDetail2: Float? = null,
    shapeDetail3: Float? = null,
    shapeDetail4: Float? = null
) {
    var playlistName by mutableStateOf(name)
    var selectedTab by mutableIntStateOf(
        when {
            imageUri != null -> 1
            color != null || iconName != null -> 2
            else -> 0
        }
    )
    var creationMode by mutableStateOf(PlaylistCreationMode.MANUAL)
    var selectedSmartRule by mutableStateOf(SmartPlaylistRule.TOP_PLAYED)
    var selectedImageUri by mutableStateOf(imageUri?.toUri())
        private set
    var imageBitmap by mutableStateOf<ImageBitmap?>(null)
    var showCropUi by mutableStateOf(false)
    var cropScale by mutableFloatStateOf(1f)
    var cropOffset by mutableStateOf(Offset.Zero)
    var selectedColor by mutableIntStateOf(color ?: defaultColor)
    var selectedIconName by mutableStateOf(iconName ?: "MusicNote")
    var selectedShapeType by mutableStateOf(shapeType ?: PlaylistShapeType.Circle)
    var smoothRectCornerRadius by mutableFloatStateOf(shapeDetail1 ?: 20f)
    var smoothRectSmoothness by mutableFloatStateOf(shapeDetail2 ?: 60f)
    var starCurve by mutableDoubleStateOf(shapeDetail1?.toDouble() ?: 0.15)
    var starRotation by mutableFloatStateOf(shapeDetail2 ?: 0f)
    var starScale by mutableFloatStateOf(shapeDetail3 ?: 1f)
    var starSides by mutableIntStateOf(shapeDetail4?.toInt() ?: 5)

    fun selectImage(uri: Uri?) {
        if (uri != selectedImageUri) imageBitmap = null
        selectedImageUri = uri
        cropScale = 1f
        cropOffset = Offset.Zero
    }

    fun withCover(
        save: (
            imageUri: String?, color: Int?, icon: String?,
            scale: Float, panX: Float, panY: Float,
            shape: String?, d1: Float?, d2: Float?, d3: Float?, d4: Float?
        ) -> Unit
    ) {
        val hasImage = selectedTab == 1
        val hasIcon = selectedTab == 2
        val shapeDetails = when {
            !hasIcon -> listOf(null, null, null, null)
            selectedShapeType == PlaylistShapeType.SmoothRect ->
                listOf(smoothRectCornerRadius, smoothRectSmoothness, 0f, 0f)
            selectedShapeType == PlaylistShapeType.Star ->
                listOf(starCurve.toFloat(), starRotation, starScale, starSides.toFloat())
            else -> listOf(0f, 0f, 0f, 0f)
        }
        save(
            if (hasImage) selectedImageUri?.toString() else null,
            if (hasIcon) selectedColor else null,
            if (hasIcon) selectedIconName else null,
            if (hasImage) cropScale else 1f,
            if (hasImage) cropOffset.x else 0f,
            if (hasImage) cropOffset.y else 0f,
            if (hasIcon) selectedShapeType.name else null,
            shapeDetails[0], shapeDetails[1], shapeDetails[2], shapeDetails[3]
        )
    }
}

@Composable
private fun rememberPlaylistFormState(
    create: (defaultColor: Int) -> PlaylistFormState = { PlaylistFormState(it) }
): PlaylistFormState {
    val defaultColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
    return remember { create(defaultColor) }
}

@Composable
private fun rememberCoverImagePicker(form: PlaylistFormState): ActivityResultLauncher<String> {
    val context = LocalContext.current
    LaunchedEffect(form.selectedImageUri) {
        val uri = form.selectedImageUri ?: return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(uri)
            .allowHardware(false)
            .build()
        val drawable = ImageLoader(context).execute(request).drawable
        if (drawable is BitmapDrawable) {
            form.imageBitmap = drawable.bitmap.asImageBitmap()
        }
    }
    return rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            form.selectImage(uri)
            form.showCropUi = true
            form.selectedTab = 1
        }
    }
}

@Composable
private fun smartPlaylistRuleTitle(rule: SmartPlaylistRule): String =
    stringResource(
        when (rule) {
            SmartPlaylistRule.TOP_PLAYED -> R.string.presentation_batch_f_smart_rule_top_played_title
            SmartPlaylistRule.RECENTLY_PLAYED -> R.string.presentation_batch_f_smart_rule_recently_played_title
            SmartPlaylistRule.FORGOTTEN_FAVORITES -> R.string.presentation_batch_f_smart_rule_forgotten_favorites_title
            SmartPlaylistRule.NEW_GEMS -> R.string.presentation_batch_f_smart_rule_new_gems_title
        }
    )

@Composable
private fun smartPlaylistRuleSubtitle(rule: SmartPlaylistRule): String =
    stringResource(
        when (rule) {
            SmartPlaylistRule.TOP_PLAYED -> R.string.presentation_batch_f_smart_rule_top_played_subtitle
            SmartPlaylistRule.RECENTLY_PLAYED -> R.string.presentation_batch_f_smart_rule_recently_played_subtitle
            SmartPlaylistRule.FORGOTTEN_FAVORITES -> R.string.presentation_batch_f_smart_rule_forgotten_favorites_subtitle
            SmartPlaylistRule.NEW_GEMS -> R.string.presentation_batch_f_smart_rule_new_gems_subtitle
        }
    )

private enum class PlaylistCreationMode {
    MANUAL,
    SMART
}

@Composable
fun CreatePlaylistDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String?, Int?, String?, List<String>, Float, Float, Float, String?, Float?, Float?, Float?, Float?, String?) -> Unit
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(OrpheusMotion.openTween()),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(OrpheusMotion.closeTween()),
                label = "create_playlist_dialog"
            ) {
                CreatePlaylistContent(
                    onDismiss = onDismiss,
                    onCreate = onCreate
                )
            }
        }
    }
}

@Composable
fun EditPlaylistDialog(
    visible: Boolean,
    currentName: String,
    currentImageUri: String?,
    currentColor: Int?,
    currentIconName: String?,
    currentShapeType: PlaylistShapeType?,
    currentShapeDetail1: Float?,
    currentShapeDetail2: Float?,
    currentShapeDetail3: Float?,
    currentShapeDetail4: Float?,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int?, String?, Float, Float, Float, String?, Float?, Float?, Float?, Float?) -> Unit
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(OrpheusMotion.openTween()),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(OrpheusMotion.closeTween()),
                label = "edit_playlist_dialog"
            ) {
                 EditPlaylistContent(
                    initialName = currentName,
                    initialImageUri = currentImageUri,
                    initialColor = currentColor,
                    initialIconName = currentIconName,
                    initialShapeType = currentShapeType,
                    initialShapeDetail1 = currentShapeDetail1,
                    initialShapeDetail2 = currentShapeDetail2,
                    initialShapeDetail3 = currentShapeDetail3,
                    initialShapeDetail4 = currentShapeDetail4,
                    onDismiss = onDismiss,
                    onSave = onSave
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CreatePlaylistContent(
    onDismiss: () -> Unit,
    onCreate: (String, String?, Int?, String?, List<String>, Float, Float, Float, String?, Float?, Float?, Float?, Float?, String?) -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val form = rememberPlaylistFormState()
    var currentStep by remember { mutableStateOf(0) }
    val selectedSongIds = remember { mutableStateMapOf<String, Boolean>() }
    
    val imagePickerLauncher = rememberCoverImagePicker(form)

    fun submit(songIds: List<String>, smartRule: String?) = form.withCover { imageUri, color, icon, scale, panX, panY, shape, d1, d2, d3, d4 ->
        onCreate(form.playlistName, imageUri, color, icon, songIds, scale, panX, panY, shape, d1, d2, d3, d4, smartRule)
    }

    BackHandler(enabled = form.showCropUi || (currentStep == 1 && form.creationMode == PlaylistCreationMode.MANUAL)) {
        when {
            form.showCropUi -> form.showCropUi = false
            currentStep == 1 -> currentStep = 0
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    AnimatedContent(targetState = if (form.showCropUi) 2 else currentStep, label = "Title Animation") { displayStep ->
                        Text(
                            when (displayStep) {
                                2 -> stringResource(R.string.presentation_batch_f_edit_cover_title)
                                0 -> {
                                    if (form.creationMode == PlaylistCreationMode.SMART) {
                                        stringResource(R.string.presentation_batch_f_new_smart_playlist)
                                    } else {
                                        stringResource(R.string.presentation_batch_f_new_playlist)
                                    }
                                }
                                else -> stringResource(R.string.presentation_batch_f_add_songs)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 24.sp,
                                textGeometricTransform = TextGeometricTransform(scaleX = 1.2f),
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    OrpheusFilledIconButton(
                        modifier = Modifier.padding(start = 6.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        onClick = {
                            when {
                                form.showCropUi -> form.showCropUi = false
                                currentStep == 1 && form.creationMode == PlaylistCreationMode.MANUAL -> currentStep = 0
                                else -> onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            if (form.showCropUi || (currentStep == 1 && form.creationMode == PlaylistCreationMode.MANUAL)) {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            } else {
                                Icons.Rounded.Close
                            },
                            contentDescription = stringResource(R.string.presentation_batch_f_cd_back_or_cancel)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            if (!form.showCropUi && !(currentStep == 1 && form.creationMode == PlaylistCreationMode.MANUAL)) {
                MediumExtendedFloatingActionButton(
                    text = {
                        Text(
                            if (currentStep == 0 && form.creationMode == PlaylistCreationMode.MANUAL) {
                                stringResource(R.string.presentation_batch_f_next)
                            } else {
                                stringResource(R.string.presentation_batch_f_create)
                            }
                        )
                    },
                    icon = { 
                        Icon(
                            if (currentStep == 0 && form.creationMode == PlaylistCreationMode.MANUAL) {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            } else {
                                Icons.Rounded.Check
                            }, 
                            contentDescription = null
                        ) 
                    },
                    onClick = {
                        if (currentStep == 0) {
                            if (form.playlistName.isNotBlank()) {
                                if (form.creationMode == PlaylistCreationMode.MANUAL) {
                                    currentStep = 1
                                } else {
                                    submit(emptyList(), form.selectedSmartRule.storageKey)
                                }
                            }
                        } else {
                            submit(selectedSongIds.filterValues { it }.keys.toList(), null)
                        }
                    },
                    expanded = true,
                    shape = TerminalCornerShape,
                    modifier = Modifier
                        .padding(bottom = 8.dp, end = 8.dp)
                        .height(56.dp),
                    containerColor = if (currentStep == 0 && form.playlistName.isBlank()) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (currentStep == 0 && form.playlistName.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        },
        bottomBar = {
            if (currentStep == 1 && form.creationMode == PlaylistCreationMode.MANUAL) {
                val storageFilter by playerViewModel.playlistPickerStorageFilter.collectAsStateWithLifecycle()
                StorageFilterConfirmBar(
                    storageFilter = storageFilter,
                    onFilterChange = playerViewModel::setPlaylistPickerStorageFilter,
                    onConfirm = { submit(selectedSongIds.filterValues { it }.keys.toList(), null) },
                    confirmDescription = stringResource(R.string.presentation_batch_f_create)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                if (targetState > initialState) {
                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> -width } + fadeOut()
                } else {
                    slideInHorizontally { width -> -width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> width } + fadeOut()
                }
            },
            modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
            label = "Step Transition"
        ) { step ->
            if (step == 0) {
                 PlaylistFormContent(form = form, imagePickerLauncher = imagePickerLauncher)
            } else {
                SongPickerSelectionPane(
                    selectedSongIds = selectedSongIds,
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = 120.dp, top = 8.dp),
                    playerViewModel = playerViewModel
                )
            }
        }
    }
}

@Composable
fun EditPlaylistContent(
    initialName: String,
    initialImageUri: String?,
    initialColor: Int?,
    initialIconName: String?,
    initialShapeType: PlaylistShapeType?,
    initialShapeDetail1: Float?,
    initialShapeDetail2: Float?,
    initialShapeDetail3: Float?,
    initialShapeDetail4: Float?,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int?, String?, Float, Float, Float, String?, Float?, Float?, Float?, Float?) -> Unit
) {
    val form = rememberPlaylistFormState {
        PlaylistFormState(
            defaultColor = it,
            name = initialName,
            imageUri = initialImageUri,
            color = initialColor,
            iconName = initialIconName,
            shapeType = initialShapeType,
            shapeDetail1 = initialShapeDetail1,
            shapeDetail2 = initialShapeDetail2,
            shapeDetail3 = initialShapeDetail3,
            shapeDetail4 = initialShapeDetail4
        )
    }
    val imagePickerLauncher = rememberCoverImagePicker(form)

    BackHandler(enabled = form.showCropUi) {
        form.showCropUi = false
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.presentation_batch_f_edit_playlist),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 24.sp,
                            textGeometricTransform = TextGeometricTransform(scaleX = 1.2f),
                        ),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    OrpheusFilledIconButton(
                        modifier = Modifier.padding(start = 6.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        onClick = {
                            if (form.showCropUi) form.showCropUi = false else onDismiss()
                        }
                    ) {
                        Icon(
                            if (form.showCropUi) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = stringResource(if (form.showCropUi) R.string.presentation_batch_f_cd_back_or_cancel else R.string.presentation_batch_f_cd_close)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            if (!form.showCropUi) {
                MediumExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.presentation_batch_f_save)) },
                    icon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                    onClick = {
                        form.withCover { imageUri, color, icon, scale, panX, panY, shape, d1, d2, d3, d4 ->
                            onSave(form.playlistName, imageUri, color, icon, scale, panX, panY, shape, d1, d2, d3, d4)
                        }
                    },
                    expanded = true,
                    shape = TerminalCornerShape,
                    modifier = Modifier
                        .padding(bottom = 8.dp, end = 8.dp)
                        .height(56.dp),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        PlaylistFormContent(
            modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
            form = form,
            imagePickerLauncher = imagePickerLauncher,
            showCreationModeSelector = false
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlaylistFormContent(
    form: PlaylistFormState,
    imagePickerLauncher: ActivityResultLauncher<String>,
    modifier: Modifier = Modifier,
    showCreationModeSelector: Boolean = true
) {
    val imageBitmap = form.imageBitmap
    if (form.showCropUi) {
         Box(
             modifier = modifier
                 .fillMaxSize()
                 .padding(16.dp)
                 .clip(TerminalCornerShape)
                 .background(MaterialTheme.colorScheme.surface)
         ) {
             if (imageBitmap != null) {
                 Column(
                     modifier = Modifier.fillMaxSize(),
                     horizontalAlignment = Alignment.CenterHorizontally
                 ) {
                     Spacer(Modifier.height(32.dp))
                     Text(
                         text = stringResource(R.string.presentation_batch_f_adjust_cover_title),
                         style = MaterialTheme.typography.headlineSmall,
                         textAlign = TextAlign.Center,
                         modifier = Modifier.padding(horizontal = 24.dp)
                     )
                     Spacer(Modifier.height(8.dp))
                     Text(
                         text = stringResource(R.string.presentation_batch_f_adjust_cover_hint),
                         style = MaterialTheme.typography.bodySmall,
                         color = MaterialTheme.colorScheme.onSurfaceVariant,
                         textAlign = TextAlign.Center,
                         modifier = Modifier.padding(horizontal = 32.dp)
                     )
                     Spacer(Modifier.weight(1f))
                     Box(
                         modifier = Modifier
                             .fillMaxWidth()
                             .aspectRatio(1f)
                             .padding(16.dp)
                             .clip(TerminalCornerShape)
                     ) {
                         ImageCropView(
                             imageBitmap = imageBitmap,
                             modifier = Modifier.fillMaxSize(),
                             scale = form.cropScale,
                             pan = form.cropOffset,
                             enabled = true,
                             onCrop = { scale, pan -> 
                                 form.cropScale = scale
                                 form.cropOffset = pan
                             }
                         )
                     }
                     Spacer(Modifier.weight(1f))
                     OrpheusButton(
                        onClick = { form.showCropUi = false },
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(24.dp)
                            .height(56.dp),
                        shape = TerminalCornerShape
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.presentation_batch_f_done))
                    }
                 }
             } else {
                 ContainedLoadingIndicator(modifier = Modifier.align(Alignment.Center))
             }
         }
         return
    }

    Column(modifier = modifier
        .fillMaxSize()
        .imePadding()) {
        
        AnimatedContent(
             targetState = form.selectedTab,
             transitionSpec = {
                 fadeIn(OrpheusMotion.openTween()) togetherWith fadeOut(OrpheusMotion.closeTween())
             },
             label = "preview_transition",
             modifier = Modifier
                 .fillMaxWidth()
                 .padding(top = 8.dp, bottom = 4.dp)
        ) { targetTab ->
             Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                contentAlignment = Alignment.Center
            ) {
                when (targetTab) {
                    0 -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(TerminalCornerShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                 Icon(
                                    Icons.Rounded.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(80.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                stringResource(R.string.presentation_batch_f_auto_generated_collage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    1 -> {
                         if (imageBitmap != null) {
                             Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                 Box(
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(TerminalCornerShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                 ) {
                                     ImageCropView(
                                         imageBitmap = imageBitmap,
                                         modifier = Modifier.fillMaxSize(),
                                         scale = form.cropScale,
                                         pan = form.cropOffset,
                                         enabled = false,
                                         onCrop = { _, _ -> }
                                     )
                                 }
                                 Spacer(Modifier.height(12.dp))
                                 Row(
                                     horizontalArrangement = Arrangement.spacedBy(8.dp),
                                     modifier = Modifier.padding(horizontal = 16.dp)
                                 ) {
                                     OrpheusFilledTonalButton(
                                         onClick = { imagePickerLauncher.launch("image/*") },
                                         contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                         modifier = Modifier.height(40.dp).weight(1f)
                                     ) {
                                         Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                         Spacer(Modifier.width(8.dp))
                                         Text(stringResource(R.string.presentation_batch_f_change), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                     }
                                     OrpheusButton(
                                         onClick = { form.selectImage(null) },
                                         contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                         modifier = Modifier.height(40.dp).weight(1f),
                                         colors = ButtonDefaults.buttonColors(
                                             containerColor = MaterialTheme.colorScheme.error,
                                             contentColor = MaterialTheme.colorScheme.onError
                                         )
                                     ) {
                                         Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                         Spacer(Modifier.width(8.dp))
                                         Text(stringResource(R.string.presentation_batch_f_remove), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                     }
                                 }
                             }
                         } else {
                             Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(TerminalCornerShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable { imagePickerLauncher.launch("image/*") },
                                contentAlignment = Alignment.Center
                             ) {
                                 Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                     Icon(
                                         Icons.Rounded.AddPhotoAlternate,
                                         contentDescription = stringResource(R.string.presentation_batch_f_cd_add_photo),
                                         modifier = Modifier.size(56.dp),
                                         tint = MaterialTheme.colorScheme.primary
                                     )
                                     Spacer(Modifier.height(12.dp))
                                     Text(stringResource(R.string.presentation_batch_f_pick_image), style = MaterialTheme.typography.titleSmall)
                                 }
                             }
                         }
                    }
                    2 -> {
                         AnimatedContent(
                             targetState = form.selectedShapeType,
                             transitionSpec = {
                                 fadeIn(animationSpec = OrpheusMotion.openTween()) + scaleIn(
                                     initialScale = OrpheusMotion.ContentSwapScale,
                                     animationSpec = OrpheusMotion.openTween(),
                                 ) togetherWith
                                 fadeOut(animationSpec = OrpheusMotion.closeTween()) + scaleOut(
                                     targetScale = OrpheusMotion.ContentSwapScale,
                                     animationSpec = OrpheusMotion.closeTween(),
                                 )
                             },
                             label = "shape_transition"
                         ) { currentShapeType ->
                             val currentShape: Shape = when(currentShapeType) {
                                 PlaylistShapeType.Circle -> TerminalCornerShape
                                 PlaylistShapeType.SmoothRect -> TerminalCornerShape
                                 PlaylistShapeType.RotatedPill -> TerminalCornerShape
                                 PlaylistShapeType.Star -> TerminalCornerShape
                             }
                             
                             val shapeMod = if(currentShapeType == PlaylistShapeType.RotatedPill) Modifier.graphicsLayer(rotationZ = 45f) else Modifier
                             val iconMod = if(currentShapeType == PlaylistShapeType.RotatedPill) Modifier.graphicsLayer(rotationZ = -45f) else Modifier
                             val scaleMod = if(currentShapeType == PlaylistShapeType.Star) Modifier.graphicsLayer(scaleX = form.starScale, scaleY = form.starScale) else Modifier

                             Box(
                                 modifier = Modifier
                                     .size(180.dp)
                                     .then(scaleMod)
                                     .then(shapeMod)
                                     .clip(currentShape)
                                     .background(form.selectedColor?.let { Color(it) }
                                         ?: MaterialTheme.colorScheme.primaryContainer),
                                 contentAlignment = Alignment.Center
                             ) {
                                 if (form.selectedIconName != null) {
                                     val icon = getIconByName(form.selectedIconName) ?: Icons.Rounded.MusicNote
                                     Icon(
                                         imageVector = icon,
                                         contentDescription = null,
                                         modifier = Modifier
                                             .size(80.dp)
                                             .then(iconMod),
                                         tint = form.selectedColor?.let { getThemeContentColor(it, MaterialTheme.colorScheme) } 
                                               ?: MaterialTheme.colorScheme.onPrimaryContainer
                                     )
                                 }
                             }
                         }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            
            OutlinedTextField(
                value = form.playlistName,
                onValueChange = { form.playlistName = it },
                label = { Text(stringResource(R.string.presentation_batch_f_playlist_name_label)) },
                placeholder = { Text(stringResource(R.string.presentation_batch_f_playlist_name_placeholder)) },
                shape = TerminalCornerShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            
            Spacer(modifier = Modifier.height(8.dp))

            if (showCreationModeSelector) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    SegmentedButton(
                        selected = form.creationMode == PlaylistCreationMode.MANUAL,
                        onClick = { form.creationMode = PlaylistCreationMode.MANUAL },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.presentation_batch_f_creation_mode_manual))
                    }
                    SegmentedButton(
                        selected = form.creationMode == PlaylistCreationMode.SMART,
                        onClick = { form.creationMode = PlaylistCreationMode.SMART },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.presentation_batch_f_creation_mode_smart))
                    }
                }
            }

            AnimatedVisibility(visible = form.creationMode == PlaylistCreationMode.SMART) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.presentation_batch_f_smart_rule),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmartPlaylistRule.entries.forEach { rule ->
                            FilterChip(
                                selected = form.selectedSmartRule == rule,
                                onClick = { form.selectedSmartRule = rule },
                                label = { Text(smartPlaylistRuleTitle(rule)) },
                                shape = TerminalCornerShape
                            )
                        }
                    }

                    Text(
                        text = smartPlaylistRuleSubtitle(form.selectedSmartRule),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val tabs = persistentListOf(
                stringResource(R.string.presentation_batch_f_tab_default),
                stringResource(R.string.presentation_batch_f_tab_image),
                stringResource(R.string.presentation_batch_f_tab_icon)
            )
            ExpressiveButtonGroup(
                items = tabs,
                selectedIndex = form.selectedTab,
                onItemClick = { form.selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            )
        
            AnimatedVisibility(visible = form.selectedTab == 2) {
                 Column(
                     modifier = Modifier.padding(top = 14.dp),
                     verticalArrangement = Arrangement.spacedBy(16.dp)
                 ) {
                     Text(
                         modifier = Modifier.padding(start = 22.dp),
                         text = stringResource(R.string.presentation_batch_f_background_color),
                         style = MaterialTheme.typography.titleSmall,
                         color = MaterialTheme.colorScheme.onSurfaceVariant
                     )
                     
                     val colors = listOf( 
                         MaterialTheme.colorScheme.primary.toArgb(),
                         MaterialTheme.colorScheme.primaryContainer.toArgb(),
                         MaterialTheme.colorScheme.secondary.toArgb(),
                         MaterialTheme.colorScheme.secondaryContainer.toArgb(),
                         MaterialTheme.colorScheme.tertiary.toArgb(),
                         MaterialTheme.colorScheme.tertiaryContainer.toArgb(),
                         MaterialTheme.colorScheme.error.toArgb(),
                         MaterialTheme.colorScheme.errorContainer.toArgb(),
                         MaterialTheme.colorScheme.surfaceContainerHigh.toArgb(),
                         MaterialTheme.colorScheme.inverseSurface.toArgb()
                     ).distinct()
                     val selectedSwatchBorder = MaterialTheme.colorScheme.onSurface
                     val swatchInnerShape = LocalOrpheusShapes.current.smooth8
                     
                     FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                     ) {
                         colors.forEach { color ->
                             val isSelected = form.selectedColor == color
                             
                             Box(
                                 modifier = Modifier
                                     .size(52.dp)
                                    .clip(TerminalCornerShape)
                                    .border(
                                        width = 2.dp,
                                        color = if (isSelected) selectedSwatchBorder else Color.Transparent,
                                        shape = TerminalCornerShape
                                    ),
                                 contentAlignment = Alignment.Center
                             ) {
                                  Box(
                                     modifier = Modifier
                                         .size(if (isSelected) 42.dp else 48.dp)
                                        .clip(swatchInnerShape)
                                        .background(Color(color))
                                         .clickable { form.selectedColor = color }
                                  )
                             }
                         }
                     }
                     
                     Spacer(Modifier.height(8.dp))

                     Text(
                         modifier = Modifier.padding(start = 22.dp),
                         text = stringResource(R.string.presentation_batch_f_icon_symbol),
                         style = MaterialTheme.typography.titleSmall,
                         color = MaterialTheme.colorScheme.onSurfaceVariant
                     )

                     val icons = listOf(
                        "MusicNote", "Headphones", "Album", "Mic", "Speaker", "Favorite", "Piano", "Queue"
                     )
                     
                     FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                     ) {
                         icons.forEach { iconName ->
                             val isSelected = form.selectedIconName == iconName

                             Box(
                                 modifier = Modifier
                                     .size(52.dp)
                                     .clip(TerminalCornerShape)
                                     .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                     .clickable { form.selectedIconName = iconName },
                                 contentAlignment = Alignment.Center
                             ) {
                                 Icon(
                                     imageVector = getIconByName(iconName) ?: Icons.Rounded.MusicNote,
                                     contentDescription = null,
                                     tint = if(isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                 )
                             }
                         }
                     }

                     Spacer(Modifier.height(16.dp))

                     Text(
                         modifier = Modifier.padding(start = 22.dp),
                         text = stringResource(R.string.presentation_batch_f_shape_style),
                         style = MaterialTheme.typography.titleSmall,
                         color = MaterialTheme.colorScheme.onSurfaceVariant
                     )

                     LazyRow(
                         modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                         horizontalArrangement = Arrangement.spacedBy(2.dp),
                         contentPadding = PaddingValues(horizontal = 16.dp)
                     ) {
                         item {
                             PlaylistShapeType.entries.forEach { shapeType ->
                                 val isSelected = form.selectedShapeType == shapeType
                                 val previewShape = when(shapeType) {
                                     PlaylistShapeType.Circle -> TerminalCornerShape
                                     PlaylistShapeType.SmoothRect -> TerminalCornerShape
                                     PlaylistShapeType.RotatedPill -> TerminalCornerShape
                                     PlaylistShapeType.Star -> TerminalCornerShape
                                 }

                                 val rotationM = if(shapeType == PlaylistShapeType.RotatedPill) Modifier.graphicsLayer(rotationZ = 45f) else Modifier

                                 Row(modifier = Modifier.padding(2.dp)) {
                                     Spacer(Modifier.width(2.dp))
                                     Column(
                                         horizontalAlignment = Alignment.CenterHorizontally,
                                         modifier = Modifier
                                             .clip(TerminalCornerShape)
                                             .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                             .clickable { form.selectedShapeType = shapeType }
                                             .padding(12.dp)
                                     ) {
                                         Box(
                                             modifier = Modifier
                                                 .size(50.dp)
                                                 .then(rotationM)
                                                 .clip(previewShape)
                                                 .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant),
                                             contentAlignment = Alignment.Center
                                         ) {}
                                     }
                                     Spacer(Modifier.width(2.dp))
                                 }
                             }
                         }
                     }
                     
                     AnimatedVisibility(visible = form.selectedShapeType == PlaylistShapeType.SmoothRect) {
                         Column(
                             modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                             verticalArrangement = Arrangement.spacedBy(16.dp)
                         ) {
                             Text(stringResource(R.string.presentation_batch_f_shape_parameters), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_corner_radius), form.smoothRectCornerRadius, 0f..50f, { form.smoothRectCornerRadius = it }, { it.toInt().toString() })
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_smoothness), form.smoothRectSmoothness, 0f..100f, { form.smoothRectSmoothness = it }, { "${it.toInt()}%" })
                         }
                     }
                     
                     AnimatedVisibility(visible = form.selectedShapeType == PlaylistShapeType.Star) {
                         Column(
                             modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                             verticalArrangement = Arrangement.spacedBy(16.dp)
                         ) {
                             Text(stringResource(R.string.presentation_batch_f_shape_parameters), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_sides), form.starSides.toFloat(), 3f..20f, { form.starSides = it.toInt() }, { it.toInt().toString() }, steps = 17)
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_curve), form.starCurve.toFloat(), 0f..0.5f, { form.starCurve = it.toDouble() }, { String.format(Locale.US, "%.2f", it) })
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_rotation), form.starRotation, 0f..360f, { form.starRotation = it }, { "${it.toInt()}°" })
                             ShapeParameterCard(stringResource(R.string.presentation_batch_f_scale), form.starScale, 0.5f..1.5f, { form.starScale = it }, { String.format(Locale.US, "%.1fx", it) })
                         }
                     }
                 }
            }
            Spacer(Modifier.height(100.dp))
        }
    }
}

fun getIconByName(name: String?): ImageVector? {
    return when (name) {
        "MusicNote" -> Icons.Rounded.MusicNote
        "Headphones" -> Icons.Rounded.Headphones
        "Album" -> Icons.Rounded.Album
        "Mic" -> Icons.Rounded.MicExternalOn 
        "Speaker" -> Icons.Rounded.Speaker
        "Favorite" -> Icons.Rounded.Favorite
        "Piano" -> Icons.Rounded.Piano
        "Queue" -> Icons.AutoMirrored.Rounded.QueueMusic
        else -> null
    }
}

@Composable
fun ExpressiveButtonGroup(
    items: ImmutableList<String>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(TerminalCornerShape)
            .background(Color.Transparent, TerminalCornerShape),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { index, title ->
            val isSelected = selectedIndex == index
            val shape = if (isSelected) TerminalCornerShape else TerminalCornerShape
            val containerColor by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "ButtonColor"
            )
            val contentColor by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                label = "ContentColor"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .background(containerColor)
                    .clickable { onItemClick(index) },
                contentAlignment = Alignment.Center
            ) {
                 Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                     AnimatedVisibility(visible = isSelected) {
                         Icon(
                             Icons.Rounded.Check, 
                             contentDescription = null, 
                             modifier = Modifier.padding(end = 8.dp).size(18.dp),
                             tint = contentColor
                         )
                     }
                     Text(
                         text = title,
                         style = MaterialTheme.typography.labelLarge,
                         color = contentColor,
                         fontWeight = if(isSelected) FontWeight.Bold else FontWeight.Medium
                     )
                 }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShapeParameterCard(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueDisplay: (Float) -> String,
    steps: Int = 0
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = TerminalCornerShape
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                     text = title,
                     style = MaterialTheme.typography.labelMedium,
                     color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                     text = valueDisplay(value),
                     style = MaterialTheme.typography.labelLarge,
                     color = MaterialTheme.colorScheme.onSurface,
                     fontWeight = FontWeight.Bold
                )
            }
            
            ThickSlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps
            )
        }
    }
}

@Composable
fun ThickSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
             thumbColor = MaterialTheme.colorScheme.primary,
             activeTrackColor = MaterialTheme.colorScheme.primary,
             inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        thumb = {
             Box(
                 modifier = Modifier
                    .size(width = 6.dp, height = 18.dp)
                    .background(MaterialTheme.colorScheme.primary, TerminalCornerShape)
             )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(8.dp),
                thumbTrackGapSize = 0.dp,
                trackInsideCornerSize = 4.dp,
                drawStopIndicator = null
            )
        }
    )
}

fun getThemeContentColor(colorArgb: Int, scheme: androidx.compose.material3.ColorScheme): Color {
    return resolvePlaylistCoverContentColor(colorArgb, scheme)
}

