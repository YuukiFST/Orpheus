package com.yuukifst.orpheus.presentation.screens

import android.text.format.Formatter
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.viewmodel.AudioCapabilities
import com.yuukifst.orpheus.presentation.viewmodel.AudioOutputCategory
import com.yuukifst.orpheus.presentation.viewmodel.DeviceCapabilitiesState
import com.yuukifst.orpheus.presentation.viewmodel.DeviceCapabilitiesViewModel
import com.yuukifst.orpheus.presentation.viewmodel.ExoPlayerInfo
import com.yuukifst.orpheus.presentation.viewmodel.FormatSupportInfo
import com.yuukifst.orpheus.presentation.viewmodel.LocalMusicStorageSummary
import com.yuukifst.orpheus.presentation.viewmodel.MemorySummary
import com.yuukifst.orpheus.presentation.viewmodel.PlaybackCompatibilitySummary
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun DeviceCapabilitiesScreen(
    navController: NavController,
    viewModel: DeviceCapabilitiesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 188.dp)
    val collapseFraction by header::collapseFraction

    Box(
        modifier = Modifier
            .nestedScroll(header.nestedScrollConnection)
            .fillMaxSize()
    ) {
        val currentTopBarHeightDp = header.height

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = currentTopBarHeightDp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            DeviceCapabilitiesContent(
                state = state,
                lazyListState = lazyListState,
                topPadding = currentTopBarHeightDp,
                modifier = Modifier.fillMaxSize()
            )
        }

        CollapsibleCommonTopBar(
            title = stringResource(R.string.settings_category_device_capabilities_title),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = { navController.popBackStack() },
            expandedTitleStartPadding = 20.dp,
            collapsedTitleStartPadding = 68.dp,
            maxLines = 2
        )
    }
}

@Composable
private fun DeviceCapabilitiesContent(
    state: DeviceCapabilitiesState,
    lazyListState: LazyListState,
    topPadding: Dp,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = lazyListState,
        contentPadding = PaddingValues(
            top = topPadding,
            start = OrpheusSpacing.md,
            end = OrpheusSpacing.md,
            bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
        ),
        modifier = modifier
    ) {
        item(key = "readiness") {
            PlaybackReadiness(
                audioCapabilities = state.audioCapabilities,
                storageSummary = state.storageSummary,
                playbackCompatibility = state.playbackCompatibility
            )
        }

        state.storageSummary?.let { storage ->
            item(key = "storage") {
                LocalMusicStorageSection(storageSummary = storage)
            }
        }

        state.audioCapabilities?.let { audio ->
            item(key = "playback_path") {
                PlaybackPathSection(
                    audioCapabilities = audio,
                    memorySummary = state.memorySummary,
                    exoPlayerInfo = state.exoPlayerInfo
                )
            }
        }

        if (state.formatSupport.isNotEmpty()) {
            item(key = "formats_heading") {
                SectionHeading(stringResource(R.string.device_capabilities_formats_title))
            }
            items(state.formatSupport.size, key = { "format_${state.formatSupport[it].label}_$it" }) { index ->
                FormatSupportRow(format = state.formatSupport[index])
            }
            state.playbackCompatibility?.let { compatibility ->
                item(key = "formats_summary") {
                    val supported = stringResource(
                        R.string.device_capabilities_formats_supported_count,
                        compatibility.supportedLibrarySongCount
                    )
                    val unknown = if (compatibility.unknownFormatSongCount > 0) {
                        stringResource(R.string.device_capabilities_formats_unknown_count, compatibility.unknownFormatSongCount)
                    } else {
                        null
                    }
                    Text(
                        text = listOfNotNull(supported, unknown).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = OrpheusSpacing.xs)
                    )
                }
            }
        }

        state.playbackCompatibility?.let { compatibility ->
            item(key = "findings") {
                PlaybackFindingsSection(compatibility = compatibility)
            }
        }

        item(key = "device_info") {
            DeviceInfoSection(deviceInfo = state.deviceInfo)
        }
    }
}

/** The verdict in the theme's voice and three counts under it, on the page. */
@Composable
private fun PlaybackReadiness(
    audioCapabilities: AudioCapabilities?,
    storageSummary: LocalMusicStorageSummary?,
    playbackCompatibility: PlaybackCompatibilitySummary?
) {
    val needsReview = playbackCompatibility?.let {
        it.unsupportedLibrarySongCount > 0 || it.resampledLocalSongCount > 0
    } ?: false
    val unknown = stringResource(R.string.device_capabilities_unknown_short)

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (needsReview) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (needsReview) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (needsReview) {
                    stringResource(R.string.device_capabilities_review_title)
                } else {
                    stringResource(R.string.device_capabilities_ready_title)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Metric(
                label = stringResource(R.string.device_capabilities_metric_formats),
                value = audioCapabilities?.supportedCodecs
                    ?.flatMap { it.supportedTypes }
                    ?.distinct()
                    ?.size
                    ?.toString()
                    ?: unknown,
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = stringResource(R.string.device_capabilities_metric_hw_decoders),
                value = audioCapabilities?.supportedCodecs
                    ?.count { it.isHardwareAccelerated }
                    ?.toString()
                    ?: unknown,
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = stringResource(R.string.device_capabilities_metric_local_music),
                value = storageSummary?.localSongCount?.toString() ?: unknown,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(end = OrpheusSpacing.sm), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LocalMusicStorageSection(
    storageSummary: LocalMusicStorageSummary
) {
    val context = LocalContext.current
    val musicSize = remember(storageSummary.localMusicBytes) {
        Formatter.formatShortFileSize(context, storageSummary.localMusicBytes)
    }
    val availableSize = remember(storageSummary.deviceAvailableBytes) {
        Formatter.formatShortFileSize(context, storageSummary.deviceAvailableBytes)
    }
    val totalSize = remember(storageSummary.deviceTotalBytes) {
        Formatter.formatShortFileSize(context, storageSummary.deviceTotalBytes)
    }

    Column {
        SectionHeading(stringResource(R.string.device_capabilities_storage_title))
        ReadoutRow(
            label = stringResource(R.string.device_capabilities_storage_music_size),
            value = musicSize,
            supporting = stringResource(R.string.device_capabilities_storage_music_count, storageSummary.localSongCount)
        )
        ReadoutRow(
            label = stringResource(R.string.device_capabilities_storage_available),
            value = availableSize,
            supporting = stringResource(R.string.device_capabilities_storage_total, totalSize)
        )
        ProgressReadout(
            label = stringResource(R.string.device_capabilities_storage_music_footprint),
            value = storagePercentLabel(storageSummary.localMusicStorageFraction),
            progress = storageSummary.localMusicStorageFraction
        )
        ProgressReadout(
            label = stringResource(R.string.device_capabilities_storage_device_used),
            value = storagePercentLabel(storageSummary.deviceUsedFraction),
            progress = storageSummary.deviceUsedFraction,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (storageSummary.cloudSongCount > 0) {
            NoteLine(
                text = stringResource(R.string.device_capabilities_storage_cloud_count, storageSummary.cloudSongCount)
            )
        }
        if (storageSummary.unavailableLocalFileCount > 0) {
            NoteLine(
                text = stringResource(
                    R.string.device_capabilities_storage_unavailable_count,
                    storageSummary.unavailableLocalFileCount
                ),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun PlaybackPathSection(
    audioCapabilities: AudioCapabilities,
    memorySummary: MemorySummary?,
    exoPlayerInfo: ExoPlayerInfo?
) {
    val context = LocalContext.current
    val unknown = stringResource(R.string.device_capabilities_unknown_short)
    val availableRam = memorySummary?.availableRamBytes?.let { Formatter.formatShortFileSize(context, it) } ?: unknown
    val totalRam = memorySummary?.totalRamBytes?.let { Formatter.formatShortFileSize(context, it) } ?: unknown

    Column {
        SectionHeading(stringResource(R.string.device_capabilities_playback_path_title))
        ReadoutRow(
            label = stringResource(R.string.presentation_batch_g_device_label_sample_rate),
            value = stringResource(R.string.presentation_batch_g_device_value_hz, audioCapabilities.outputSampleRate),
            supporting = stringResource(R.string.device_capabilities_buffer_frames, audioCapabilities.outputFramesPerBuffer)
        )
        ReadoutRow(
            label = stringResource(R.string.device_capabilities_hifi_pcm_float),
            value = yesNo(audioCapabilities.isPcmFloatSupported),
            supporting = stringResource(R.string.device_capabilities_hifi_pcm_float_supporting)
        )
        ReadoutRow(
            label = stringResource(R.string.presentation_batch_g_device_label_low_latency),
            value = yesNo(audioCapabilities.isLowLatencySupported),
            supporting = stringResource(R.string.presentation_batch_g_device_label_pro_audio) +
                ": " + yesNo(audioCapabilities.isProAudioSupported)
        )
        ReadoutRow(
            label = stringResource(R.string.device_capabilities_memory_title),
            value = availableRam,
            supporting = stringResource(R.string.device_capabilities_memory_available_of, totalRam)
        )

        val offload = audioCapabilities.offloadSupportedFormats
        ReadoutRow(
            label = stringResource(R.string.device_capabilities_offload_title),
            value = "",
            supporting = if (offload.isEmpty()) {
                stringResource(R.string.device_capabilities_offload_empty)
            } else {
                val shown = offload.take(3).joinToString(" · ")
                if (offload.size > 3) {
                    shown + " · " + stringResource(R.string.device_capabilities_more_count, offload.size - 3)
                } else {
                    shown
                }
            }
        )

        exoPlayerInfo?.let { exo ->
            ReadoutRow(
                label = stringResource(R.string.presentation_batch_g_device_section_exoplayer),
                value = exo.version,
                supporting = stringResource(R.string.device_capabilities_renderers_count, exo.renderers)
            )
        }

        SectionHeading(stringResource(R.string.device_capabilities_outputs_title))
        if (audioCapabilities.outputRoutes.isEmpty()) {
            NoteLine(text = stringResource(R.string.device_capabilities_outputs_empty))
        } else {
            audioCapabilities.outputRoutes.take(5).forEach { route ->
                IconRow(
                    icon = if (route.category == AudioOutputCategory.BuiltIn) Icons.Rounded.Speaker else Icons.Rounded.Headphones,
                    title = route.name,
                    body = audioOutputCategoryLabel(route.category)
                )
            }
        }
    }
}

@Composable
private fun FormatSupportRow(format: FormatSupportInfo) {
    val status = when {
        !format.isDecoderAvailable -> stringResource(R.string.device_capabilities_format_unsupported)
        format.isHardwareAccelerated -> stringResource(R.string.device_capabilities_format_hardware)
        else -> stringResource(R.string.device_capabilities_format_software)
    }
    val details = listOfNotNull(
        status,
        if (format.isOffloadSupported) stringResource(R.string.device_capabilities_format_offload) else null,
        if (format.librarySongCount > 0) {
            stringResource(R.string.device_capabilities_format_library_count, format.librarySongCount)
        } else {
            null
        }
    ).joinToString(" · ")

    IconRow(
        icon = if (format.isDecoderAvailable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
        title = format.label,
        body = details,
        tint = if (format.isDecoderAvailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
    )
}

@Composable
private fun PlaybackFindingsSection(
    compatibility: PlaybackCompatibilitySummary
) {
    val hasFindings = compatibility.unsupportedLibrarySongCount > 0 ||
        compatibility.unknownFormatSongCount > 0 ||
        compatibility.resampledLocalSongCount > 0

    Column {
        SectionHeading(stringResource(R.string.device_capabilities_findings_title))
        if (!hasFindings) {
            IconRow(
                icon = Icons.Rounded.CheckCircle,
                title = stringResource(R.string.device_capabilities_finding_clear_title),
                body = stringResource(R.string.device_capabilities_finding_clear_body)
            )
            return@Column
        }

        if (compatibility.unsupportedLibrarySongCount > 0) {
            IconRow(
                icon = Icons.Rounded.ErrorOutline,
                title = stringResource(
                    R.string.device_capabilities_finding_unsupported_title,
                    compatibility.unsupportedLibrarySongCount
                ),
                body = stringResource(
                    R.string.device_capabilities_finding_unsupported_body,
                    compatibility.unsupportedFormats.take(4).joinToString(", ")
                ),
                tint = MaterialTheme.colorScheme.error
            )
        }

        if (compatibility.resampledLocalSongCount > 0) {
            IconRow(
                icon = Icons.Rounded.Warning,
                title = stringResource(
                    R.string.device_capabilities_finding_resample_title,
                    compatibility.resampledLocalSongCount
                ),
                body = stringResource(
                    R.string.device_capabilities_finding_resample_body,
                    compatibility.maxLocalSampleRate ?: 0
                )
            )
        }

        if (compatibility.unknownFormatSongCount > 0) {
            IconRow(
                icon = Icons.Rounded.Info,
                title = stringResource(
                    R.string.device_capabilities_finding_unknown_title,
                    compatibility.unknownFormatSongCount
                ),
                body = stringResource(R.string.device_capabilities_finding_unknown_body)
            )
        }
    }
}

@Composable
private fun DeviceInfoSection(
    deviceInfo: Map<String, String>
) {
    val orderedEntries = remember(deviceInfo) { orderedDeviceInfoEntries(deviceInfo) }
    val localized = localizedDeviceInfoEntries(orderedEntries)

    Column {
        SectionHeading(stringResource(R.string.presentation_batch_g_device_info_title))
        localized.forEach { (label, value) ->
            ReadoutRow(label = label, value = value)
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    SettingsGroupHeading(title = text, modifier = Modifier.semantics { heading() })
}

/** A measured value: what it is on the left, the reading on the right, one quiet line of context under it. */
@Composable
private fun ReadoutRow(
    label: String,
    value: String,
    supporting: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            supporting?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.8f, fill = false)
            )
        }
    }
}

@Composable
private fun IconRow(
    icon: ImageVector,
    title: String,
    body: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = OrpheusSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoteLine(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = Modifier.padding(vertical = OrpheusSpacing.xs)
    )
}

@Composable
private fun ProgressReadout(
    label: String,
    value: String,
    progress: Float,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Column(modifier = Modifier.padding(vertical = OrpheusSpacing.sm)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(OrpheusSpacing.sm))
        LinearProgressIndicator(
            progress = { progress.visibleProgress() },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun storagePercentLabel(fraction: Float): String {
    val percent = fraction * 100f
    return when {
        fraction <= 0f -> stringResource(R.string.device_capabilities_storage_percent, 0)
        percent < 1f -> stringResource(R.string.device_capabilities_storage_less_than_one_percent)
        else -> stringResource(R.string.device_capabilities_storage_percent, percent.roundToInt())
    }
}

private fun Float.visibleProgress(): Float {
    val clamped = coerceIn(0f, 1f)
    return if (clamped > 0f && clamped < 0.01f) 0.01f else clamped
}

@Composable
private fun yesNo(value: Boolean): String {
    return if (value) {
        stringResource(R.string.presentation_batch_g_yes)
    } else {
        stringResource(R.string.presentation_batch_g_no)
    }
}

@Composable
private fun audioOutputCategoryLabel(category: AudioOutputCategory): String {
    return when (category) {
        AudioOutputCategory.BuiltIn -> stringResource(R.string.device_capabilities_output_builtin)
        AudioOutputCategory.Bluetooth -> stringResource(R.string.device_capabilities_output_bluetooth)
        AudioOutputCategory.Usb -> stringResource(R.string.device_capabilities_output_usb)
        AudioOutputCategory.Wired -> stringResource(R.string.device_capabilities_output_wired)
        AudioOutputCategory.Digital -> stringResource(R.string.device_capabilities_output_digital)
        AudioOutputCategory.Other -> stringResource(R.string.device_capabilities_output_other)
    }
}

@Composable
private fun localizedDeviceInfoEntries(entries: List<Pair<String, String>>): List<Pair<String, String>> {
    val lManufacturer = stringResource(R.string.presentation_batch_g_device_key_manufacturer)
    val lModel = stringResource(R.string.presentation_batch_g_device_key_model)
    val lBrand = stringResource(R.string.presentation_batch_g_device_key_brand)
    val lDevice = stringResource(R.string.presentation_batch_g_device_key_device)
    val lAndroid = stringResource(R.string.presentation_batch_g_device_key_android_version)
    val lSdk = stringResource(R.string.presentation_batch_g_device_key_sdk_version)
    val lHardware = stringResource(R.string.presentation_batch_g_device_key_hardware)

    return entries.map { (key, value) ->
        val label = when (key) {
            "Manufacturer" -> lManufacturer
            "Model" -> lModel
            "Brand" -> lBrand
            "Device" -> lDevice
            "Android Version" -> lAndroid
            "SDK Version" -> lSdk
            "Hardware" -> lHardware
            else -> key
        }
        label to value
    }
}

private fun orderedDeviceInfoEntries(deviceInfo: Map<String, String>): List<Pair<String, String>> {
    val preferredOrder = listOf(
        "Manufacturer",
        "Model",
        "Brand",
        "Device",
        "Android Version",
        "SDK Version",
        "Hardware"
    )
    val orderedEntries = mutableListOf<Pair<String, String>>()
    val seenKeys = mutableSetOf<String>()

    preferredOrder.forEach { key ->
        deviceInfo[key]?.let { value ->
            orderedEntries += key to value
            seenKeys += key
        }
    }

    deviceInfo.forEach { (key, value) ->
        if (key !in seenKeys) {
            orderedEntries += key to value
        }
    }
    return orderedEntries
}
