package com.yuukifst.orpheus.presentation.screens

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.viewmodel.ArtistSettingsViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton

private class DelimiterEditorText(
    @StringRes val screenTitle: Int,
    @StringRes val sectionTitle: Int,
    @StringRes val sectionSubtitle: Int,
    @StringRes val addTitle: Int,
    @StringRes val hint: Int,
    @StringRes val addDescription: Int,
    @StringRes val helpTitle: Int,
    @StringRes val added: Int,
    @StringRes val invalid: Int,
    @StringRes val resetTitle: Int,
    @StringRes val resetMessage: Int,
    @StringRes val resetDone: Int,
)

private val ArtistDelimiterText = DelimiterEditorText(
    screenTitle = R.string.path_delimiters_toolbar_title,
    sectionTitle = R.string.delimiter_section_title,
    sectionSubtitle = R.string.delimiter_section_subtitle,
    addTitle = R.string.delimiter_add_title,
    hint = R.string.delimiter_hint,
    addDescription = R.string.cd_add_path_delimiter,
    helpTitle = R.string.delimiter_defaults_title,
    added = R.string.delimiter_toast_added,
    invalid = R.string.delimiter_toast_invalid,
    resetTitle = R.string.delimiter_reset_title,
    resetMessage = R.string.delimiter_reset_message,
    resetDone = R.string.delimiter_toast_reset,
)

private val WordDelimiterText = DelimiterEditorText(
    screenTitle = R.string.word_delimiters_screen_title,
    sectionTitle = R.string.word_delimiter_section_title,
    sectionSubtitle = R.string.word_delimiter_section_subtitle,
    addTitle = R.string.word_delimiter_add_title,
    hint = R.string.word_delimiter_hint,
    addDescription = R.string.cd_add_word_delimiter,
    helpTitle = R.string.word_delimiter_help_title,
    added = R.string.word_delimiter_toast_added,
    invalid = R.string.word_delimiter_toast_invalid,
    resetTitle = R.string.word_delimiter_reset_title,
    resetMessage = R.string.word_delimiter_reset_message,
    resetDone = R.string.word_delimiter_toast_reset,
)

@Composable
fun DelimiterConfigScreen(
    navController: NavController,
    viewModel: ArtistSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val delimiters = uiState.artistDelimiters
    DelimiterEditorScreen(
        navController = navController,
        text = ArtistDelimiterText,
        helpText = UserPreferencesRepository.DEFAULT_ARTIST_DELIMITERS.joinToString("  ·  ") { "\"$it\"" },
        helpStyle = MaterialTheme.typography.bodyMedium,
        onAdd = viewModel::addDelimiter,
        onReset = viewModel::resetDelimitersToDefault,
    ) {
        DelimiterChips(
            delimiters = delimiters,
            canRemove = delimiters.size > 1,
            label = { if (it == " ") stringResource(R.string.delimiter_label_space) else "\"$it\"" },
            onRemove = { delimiter ->
                if (delimiters.size > 1) {
                    viewModel.removeDelimiter(delimiter)
                } else {
                    context.shortToast(R.string.delimiter_toast_at_least_one)
                }
            },
        )
    }
}

@Composable
fun WordDelimiterConfigScreen(
    navController: NavController,
    viewModel: ArtistSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DelimiterEditorScreen(
        navController = navController,
        text = WordDelimiterText,
        helpText = stringResource(R.string.word_delimiter_help_body),
        helpStyle = MaterialTheme.typography.bodySmall,
        onAdd = viewModel::addWordDelimiter,
        onReset = viewModel::resetWordDelimitersToDefault,
    ) {
        if (uiState.wordDelimiters.isEmpty()) {
            Text(
                text = stringResource(R.string.word_delimiter_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            DelimiterChips(
                delimiters = uiState.wordDelimiters,
                canRemove = true,
                label = { it },
                onRemove = viewModel::removeWordDelimiter,
            )
        }
    }
}

private fun Context.shortToast(@StringRes message: Int) {
    Toast.makeText(this, getString(message), Toast.LENGTH_SHORT).show()
}

/** Current delimiters, the field to add one (the screen's accent action) and how they work, on the page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DelimiterEditorScreen(
    navController: NavController,
    text: DelimiterEditorText,
    helpText: String,
    helpStyle: TextStyle,
    onAdd: (String) -> Boolean,
    onReset: () -> Unit,
    chips: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var newDelimiter by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction

    val submit = {
        if (newDelimiter.isNotBlank()) {
            if (onAdd(newDelimiter)) {
                newDelimiter = ""
                keyboardController?.hide()
                context.shortToast(text.added)
            } else {
                context.shortToast(text.invalid)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .nestedScroll(header.nestedScrollConnection)
    ) {
        val currentTopBarHeightDp = header.height

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = currentTopBarHeightDp,
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
            )
        ) {
            item(key = "current") {
                Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)) {
                    SettingsGroupHeading(stringResource(text.sectionTitle))
                    Text(
                        text = stringResource(text.sectionSubtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    chips()
                }
            }

            item(key = "add") {
                Column {
                    SettingsGroupHeading(stringResource(text.addTitle))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextField(
                            value = newDelimiter,
                            onValueChange = { newDelimiter = it },
                            placeholder = { Text(stringResource(text.hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            shape = OrpheusSearchBarShape,
                            modifier = Modifier.weight(1f)
                        )
                        OrpheusFilledIconButton(
                            onClick = submit,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(text.addDescription)
                            )
                        }
                    }
                }
            }

            item(key = "help") {
                Column {
                    SettingsGroupHeading(stringResource(text.helpTitle))
                    Text(
                        text = helpText,
                        style = helpStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(text.screenTitle),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = { navController.popBackStack() },
            actions = {
                IconButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.padding(end = OrpheusSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_defaults),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = { Text(stringResource(text.resetTitle)) },
                text = {
                    Text(
                        text = stringResource(text.resetMessage),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    OrpheusTextButton(
                        onClick = {
                            onReset()
                            context.shortToast(text.resetDone)
                            showResetDialog = false
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.action_reset))
                    }
                },
                dismissButton = {
                    OrpheusTextButton(onClick = { showResetDialog = false }) {
                        Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DelimiterChips(
    delimiters: List<String>,
    canRemove: Boolean,
    label: @Composable (String) -> String,
    onRemove: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
    ) {
        delimiters.forEach { delimiter ->
            InputChip(
                selected = false,
                onClick = { onRemove(delimiter) },
                label = {
                    Text(
                        text = label(delimiter),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                trailingIcon = if (canRemove) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_remove),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                colors = InputChipDefaults.inputChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    trailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = null
            )
        }
    }
}
