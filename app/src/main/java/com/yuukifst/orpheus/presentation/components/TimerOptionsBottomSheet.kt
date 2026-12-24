package com.yuukifst.orpheus.presentation.components

import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import android.text.format.DateFormat
import java.util.Date
import kotlin.math.roundToInt
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.yuukifst.orpheus.R
import androidx.compose.ui.text.style.TextOverflow

val predefinedTimes = listOf(0, 5, 10, 15, 20, 30, 45, 60)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TimerOptionsBottomSheet(
    onPlayCounter: (count: Int) -> Unit,
    activeTimerValueDisplay: String?,
    activeTimerDurationMinutes: Int?,
    playCount: Float,
    isEndOfTrackTimerActive: Boolean,
    onDismiss: () -> Unit,
    onCancelCountedPlay: () -> Unit,
    onSetPredefinedTimer: (minutes: Int) -> Unit,
    onSetEndOfTrackTimer: (enable: Boolean) -> Unit,
    onCancelTimer: () -> Unit
) {
    var showCustomTimePicker by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var timerSliderPosition by remember { mutableStateOf(0f) }
    val sheetState = rememberModalSheetState()

    val isSwitchEnabled = isEndOfTrackTimerActive

    var counterSliderPosition by remember { mutableStateOf(1f) }
    var isTimerMode by remember { mutableStateOf(true) }

    LaunchedEffect(activeTimerDurationMinutes, activeTimerValueDisplay, playCount) {
        timerSliderPosition = when {
            activeTimerDurationMinutes != null -> {
                val index = predefinedTimes.indexOf(activeTimerDurationMinutes)
                if (index != -1) index.toFloat() else 0f
            }
            activeTimerValueDisplay == null -> 0f
            activeTimerValueDisplay.startsWith("Custom:") -> 0f
            else -> 0f
        }
        counterSliderPosition = playCount
        if (playCount > 1f) {
            isTimerMode = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = OrpheusButtonShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = OrpheusSpacing.md)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_ui_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (activeTimerValueDisplay != null) {
                    Text(
                        text = activeTimerValueDisplay,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(OrpheusSpacing.md))

            val currentIndex =
                timerSliderPosition.roundToInt().coerceIn(0, predefinedTimes.size - 1)
            val currentMinutes = predefinedTimes[currentIndex]
            val timerDisplayText = if (currentMinutes == 0) {
                stringResource(R.string.sleep_timer_ui_slider_label_timer)
            } else {
                stringResource(R.string.sleep_timer_n_minutes_format, currentMinutes)
            }
            TimerSliderLabel(
                text = timerDisplayText,
                detail = if (currentMinutes > 0) {
                    DateFormat.getTimeFormat(context)
                        .format(Date(System.currentTimeMillis() + currentMinutes * 60_000L))
                } else null
            )
            Slider(
                value = timerSliderPosition,
                onValueChange = {
                    timerSliderPosition = it
                    isTimerMode = true
                },
                valueRange = 0f..(predefinedTimes.size - 1).toFloat(),
                steps = predefinedTimes.size - 2,
                enabled = isTimerMode || counterSliderPosition == 1f,
                onValueChangeFinished = {
                    val selectedIndexOnFinish = timerSliderPosition.roundToInt()
                        .coerceIn(0, predefinedTimes.size - 1)
                    val selectedMinutesOnFinish = predefinedTimes[selectedIndexOnFinish]
                    if (selectedMinutesOnFinish == 0) {
                        if (activeTimerDurationMinutes != null) {
                            onCancelTimer()
                        }
                    } else {
                        onSetPredefinedTimer(selectedMinutesOnFinish)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md)
                    .semantics { stateDescription = timerDisplayText }
            )
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))

            val currentPlayCount = counterSliderPosition.toInt()
            val timesPart = if (currentPlayCount == 1) {
                stringResource(R.string.sleep_timer_ui_play_count_one_time)
            } else {
                pluralStringResource(
                    R.plurals.sleep_timer_play_count_times,
                    currentPlayCount,
                    currentPlayCount
                )
            }
            val counterDisplayText = stringResource(R.string.sleep_timer_ui_play_count_label, timesPart)
            TimerSliderLabel(text = counterDisplayText, detail = null)
            Slider(
                value = counterSliderPosition,
                onValueChange = {
                    counterSliderPosition = it
                    isTimerMode = false
                },
                valueRange = 1f..10f,
                steps = 8,
                enabled = !isTimerMode || timerSliderPosition == 0f,
                onValueChangeFinished = {
                    onCancelTimer()
                    onSetEndOfTrackTimer(false)
                    onPlayCounter(counterSliderPosition.toInt())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md)
                    .semantics { stateDescription = counterDisplayText }
            )
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))

            val endOfTrackEnabled = isTimerMode || counterSliderPosition == 1f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        enabled = endOfTrackEnabled,
                        onClick = {
                            onSetEndOfTrackTimer(!isSwitchEnabled)
                        }
                    )
                    .padding(horizontal = OrpheusSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_ui_end_of_current_track),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = OrpheusSpacing.xs),
                    color = MaterialTheme.colorScheme.onSurface
                )
                OrpheusSwitch(
                    checked = isSwitchEnabled,
                    enabled = endOfTrackEnabled,
                    onCheckedChange = {
                        onSetEndOfTrackTimer(it)
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrpheusTextButton(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                        onCancelCountedPlay()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    enabled = activeTimerValueDisplay != null || counterSliderPosition != 1f,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.sleep_timer_ui_cancel_timer), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OrpheusButton(
                    enabled = counterSliderPosition == 1f,
                    onClick = {
                        showCustomTimePicker = true
                    },
                    elevation = null,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.sleep_timer_ui_custom_time), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    if (showCustomTimePicker) {
        val initialHour = 0
        val initialMinute = 15

        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = {
                showCustomTimePicker = false
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = OrpheusButtonShape,
            title = {
                Text(
                    stringResource(R.string.sleep_timer_ui_set_custom_duration),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                OrpheusTextButton(
                    onClick = {
                        val hour = timePickerState.hour
                        val minute = timePickerState.minute
                        val totalMinutes = hour * 60 + minute

                        if (totalMinutes > 0) {
                            onSetPredefinedTimer(totalMinutes)
                        }
                        showCustomTimePicker = false
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                OrpheusTextButton(
                    onClick = {
                        showCustomTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }
}

@Composable
private fun TimerSliderLabel(text: String, detail: String?) {
    Row(
        modifier = Modifier.padding(horizontal = OrpheusSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
