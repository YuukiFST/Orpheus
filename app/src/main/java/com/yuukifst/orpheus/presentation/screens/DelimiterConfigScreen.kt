package com.yuukifst.orpheus.presentation.screens

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.text.TextStyle
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import android.widget.Toast
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.viewmodel.ArtistSettingsViewModel
import androidx.compose.ui.text.style.TextOverflow
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton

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
        helpText = UserPreferencesRepository.DEFAULT_ARTIST_DELIMITERS.joinToString("  •  ") { "\"$it\"" },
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
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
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

    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction
    
    var showResetDialog by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(top = currentTopBarHeightDp + 8.dp, start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = TerminalCornerShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(text.sectionTitle),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(text.sectionSubtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        chips()
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = TerminalCornerShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(text.addTitle),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextField(
                                value = newDelimiter,
                                onValueChange = { newDelimiter = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(text.hint),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { submit() }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                shape = TerminalCornerShape,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            OrpheusFilledIconButton(
                                onClick = submit,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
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
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                    shape = TerminalCornerShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(text.helpTitle),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = helpText,
                            style = helpStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(text.screenTitle),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = { navController.popBackStack() },
            actions = {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(end = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OrpheusFilledIconButton(
                        onClick = { showResetDialog = true },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .width(52.dp)
                            .height(36.dp),
                        shape = TerminalCornerShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset_defaults),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        if (showResetDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = {
                    Text(
                        text = stringResource(text.resetTitle),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(text.resetMessage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                confirmButton = {
                    OrpheusButton(
                        onClick = {
                            onReset()
                            context.shortToast(text.resetDone)
                            showResetDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.action_reset))
                    }
                },
                dismissButton = {
                    OrpheusTextButton(
                        onClick = { showResetDialog = false }
                    ) {
                        Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = TerminalCornerShape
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        delimiters.forEach { delimiter ->
            InputChip(
                selected = true,
                onClick = { onRemove(delimiter) },
                label = {
                    Text(
                        text = label(delimiter),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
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
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = null
            )
        }
    }
}
