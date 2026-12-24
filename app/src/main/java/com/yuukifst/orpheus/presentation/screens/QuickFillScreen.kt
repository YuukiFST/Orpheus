@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
package com.yuukifst.orpheus.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SongPickerList
import com.yuukifst.orpheus.presentation.utils.GenreIconProvider
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
fun QuickFillDialog(
    visible: Boolean,
    songs: ImmutableList<Song>,
    customGenres: Set<String>,
    customGenreIcons: Map<String, Int>,
    onDismiss: () -> Unit,
    onApply: (List<Song>, String) -> Unit,
    onAddCustomGenre: (String, Int) -> Unit
) {
    if (visible) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            QuickFillContent(
                songs = songs,
                customGenres = customGenres,
                customGenreIcons = customGenreIcons,
                onDismiss = onDismiss,
                onApply = onApply,
                onAddCustomGenre = onAddCustomGenre
            )
        }
    }
}

@Composable
fun QuickFillContent(
    songs: ImmutableList<Song>,
    customGenres: Set<String>,
    customGenreIcons: Map<String, Int>,
    onDismiss: () -> Unit,
    onApply: (List<Song>, String) -> Unit,
    onAddCustomGenre: (String, Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val selectedSongIds = remember { mutableStateMapOf<String, Boolean>() }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler {
        if (step > 0) step-- else onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = {
                    AnimatedContent(targetState = step, label = "Title") { s ->
                        Text(
                            if (s == 0) stringResource(R.string.presentation_batch_b_quick_fill_select_songs)
                            else stringResource(R.string.presentation_batch_b_quick_fill_choose_genre),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        modifier = Modifier.padding(start = OrpheusSpacing.xxs),
                        onClick = { if (step > 0) step-- else onDismiss() }
                    ) {
                        Icon(
                            if (step > 0) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.auth_cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                    } else {
                        slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                    }
                },
                modifier = Modifier.weight(1f)
            ) { s ->
                if (s == 0) {
                    val keyboardController = LocalSoftwareKeyboardController.current
                    Column(modifier = Modifier.fillMaxSize()) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
                            placeholder = { Text(stringResource(R.string.presentation_batch_b_search_songs_label)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.cd_clear_search)) } }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            shape = OrpheusSearchBarShape,
                            colors = plainFieldColors()
                        )

                        val filteredSongs = remember(songs, searchQuery) {
                            if (searchQuery.isBlank()) songs
                            else songs.filter { it.title.contains(searchQuery, true) || it.artist.contains(searchQuery, true) }.toImmutableList()
                        }

                        SongPickerList(
                            filteredSongs = filteredSongs,
                            isLoading = false,
                            selectedSongIds = selectedSongIds,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 100.dp)
                        )
                    }
                } else {
                    GenreValidatorContent(
                        selectedGenre = selectedGenre,
                        customGenres = customGenres,
                        customGenreIcons = customGenreIcons,
                        onGenreSelected = { selectedGenre = it },
                        onAddCustomGenre = onAddCustomGenre,
                        contentPadding = PaddingValues(bottom = 100.dp)
                    )
                }
            }
        }

        val isNextEnabled = if (step == 0) selectedSongIds.containsValue(true) else selectedGenre != null

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
        ) {
            if (step == 0) {
                OrpheusTextButton(
                    onClick = { songs.forEach { selectedSongIds[it.id] = true } },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.presentation_batch_b_select_all), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OrpheusTextButton(
                    onClick = { selectedSongIds.clear() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.presentation_batch_b_clear), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.weight(1f))
            } else {
                Text(
                    text = run {
                        val genre = selectedGenre
                        if (genre != null) {
                            stringResource(R.string.presentation_batch_b_genre_label_format, genre)
                        } else {
                            stringResource(R.string.presentation_batch_b_select_a_genre)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            OrpheusButton(
                onClick = {
                    if (step == 0) {
                        step = 1
                    } else {
                        val songsToUpdate = songs.filter { selectedSongIds[it.id] == true }
                        if (songsToUpdate.isNotEmpty() && selectedGenre != null) {
                            onApply(songsToUpdate, selectedGenre!!)
                        }
                    }
                },
                enabled = isNextEnabled,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (step == 0) stringResource(R.string.cd_next_step)
                    else stringResource(R.string.presentation_batch_b_quick_fill),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.width(OrpheusSpacing.xs))
                Icon(
                    if (step == 0) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun plainFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

@Composable
fun GenreValidatorContent(
    selectedGenre: String?,
    customGenres: Set<String>,
    customGenreIcons: Map<String, Int>,
    onGenreSelected: (String) -> Unit,
    onAddCustomGenre: (String, Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    val addCustomCd = stringResource(R.string.presentation_batch_b_add_custom_genre)
    val newGenreLabel = stringResource(R.string.presentation_batch_b_new_genre)
    val addCustomGenreTitle = stringResource(R.string.presentation_batch_b_add_custom_genre_title)
    val genreNameLabel = stringResource(R.string.presentation_batch_b_genre_name_label)
    val selectIconLabel = stringResource(R.string.presentation_batch_b_select_icon)
    val addLabel = stringResource(R.string.presentation_batch_b_add)

    val allGenres = remember(customGenres) {
        (GenreIconProvider.DEFAULT_GENRES + customGenres.toList()).sorted()
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                onClick = { showCustomDialog = true },
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = OrpheusButtonShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.height(56.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = OrpheusSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, addCustomCd, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(OrpheusSpacing.xs))
                    Text(newGenreLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        items(allGenres, key = { it }) { genre ->
            val isSelected = selectedGenre == genre
            val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
            val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

            Surface(
                onClick = { onGenreSelected(genre) },
                selected = isSelected,
                color = containerColor,
                contentColor = contentColor,
                shape = OrpheusButtonShape,
                modifier = Modifier.height(56.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = OrpheusSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmartImage(
                        model = GenreIconProvider.getGenreImageResource(genre, customGenreIcons),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        colorFilter = ColorFilter.tint(contentColor)
                    )
                    Spacer(Modifier.width(OrpheusSpacing.xs))
                    Text(
                        text = genre,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        var newGenreName by remember { mutableStateOf("") }
        var selectedIcon by remember { mutableIntStateOf(GenreIconProvider.SELECTABLE_ICONS.first()) }

        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(addCustomGenreTitle) },
            text = {
                Column {
                    TextField(
                        value = newGenreName,
                        onValueChange = { newGenreName = it },
                        placeholder = { Text(genreNameLabel) },
                        singleLine = true,
                        shape = OrpheusSearchBarShape,
                        colors = plainFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        selectIconLabel,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(200.dp)
                    ) {
                        items(GenreIconProvider.SELECTABLE_ICONS, key = { it }) { iconRes ->
                            val isSelected = selectedIcon == iconRes
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(OrpheusButtonShape)
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .selectable(selected = isSelected, role = Role.RadioButton) { selectedIcon = iconRes }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(id = iconRes),
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            confirmButton = {
                OrpheusButton(
                    enabled = newGenreName.isNotBlank(),
                    onClick = {
                        if (newGenreName.isNotBlank()) {
                            onAddCustomGenre(newGenreName, selectedIcon)
                            onGenreSelected(newGenreName)
                            showCustomDialog = false
                        }
                    }
                ) { Text(addLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                OrpheusTextButton(onClick = { showCustomDialog = false }) { Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        )
    }
}
