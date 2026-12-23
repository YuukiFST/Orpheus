package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.LibraryTabId
import com.yuukifst.orpheus.data.model.StorageFilter
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyState
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

private data class LibraryEmptySpec(
    val iconRes: Int,
    val titleRes: Int,
    val subtitleRes: Int
)

private fun libraryEmptySpec(
    tabId: LibraryTabId,
    storageFilter: StorageFilter
): LibraryEmptySpec {
    return when (tabId) {
        LibraryTabId.SONGS -> when (storageFilter) {
            StorageFilter.ALL -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_music_off_24,
                titleRes = R.string.lib_empty_songs_all_title,
                subtitleRes = R.string.lib_empty_songs_all_subtitle
            )
            StorageFilter.OFFLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_music_off_24,
                titleRes = R.string.lib_empty_songs_offline_title,
                subtitleRes = R.string.lib_empty_songs_offline_subtitle
            )
            StorageFilter.ONLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_music_off_24,
                titleRes = R.string.lib_empty_songs_online_title,
                subtitleRes = R.string.lib_empty_songs_online_subtitle
            )
        }

        LibraryTabId.ALBUMS -> when (storageFilter) {
            StorageFilter.ALL -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_album_24,
                titleRes = R.string.lib_empty_albums_all_title,
                subtitleRes = R.string.lib_empty_albums_all_subtitle
            )
            StorageFilter.OFFLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_album_24,
                titleRes = R.string.lib_empty_albums_offline_title,
                subtitleRes = R.string.lib_empty_albums_offline_subtitle
            )
            StorageFilter.ONLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_album_24,
                titleRes = R.string.lib_empty_albums_online_title,
                subtitleRes = R.string.lib_empty_albums_online_subtitle
            )
        }

        LibraryTabId.ARTISTS -> when (storageFilter) {
            StorageFilter.ALL -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_artist_24,
                titleRes = R.string.lib_empty_artists_all_title,
                subtitleRes = R.string.lib_empty_artists_all_subtitle
            )
            StorageFilter.OFFLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_artist_24,
                titleRes = R.string.lib_empty_artists_offline_title,
                subtitleRes = R.string.lib_empty_artists_offline_subtitle
            )
            StorageFilter.ONLINE -> LibraryEmptySpec(
                iconRes = R.drawable.rounded_artist_24,
                titleRes = R.string.lib_empty_artists_online_title,
                subtitleRes = R.string.lib_empty_artists_online_subtitle
            )
        }

        LibraryTabId.LIKED -> when (storageFilter) {
            StorageFilter.ALL -> LibraryEmptySpec(
                iconRes = R.drawable.round_favorite_24,
                titleRes = R.string.lib_empty_liked_all_title,
                subtitleRes = R.string.lib_empty_liked_all_subtitle
            )
            StorageFilter.OFFLINE -> LibraryEmptySpec(
                iconRes = R.drawable.round_favorite_24,
                titleRes = R.string.lib_empty_liked_offline_title,
                subtitleRes = R.string.lib_empty_liked_offline_subtitle
            )
            StorageFilter.ONLINE -> LibraryEmptySpec(
                iconRes = R.drawable.round_favorite_24,
                titleRes = R.string.lib_empty_liked_online_title,
                subtitleRes = R.string.lib_empty_liked_online_subtitle
            )
        }

        LibraryTabId.FOLDERS -> LibraryEmptySpec(
            iconRes = R.drawable.ic_folder,
            titleRes = R.string.lib_empty_folders_title,
            subtitleRes = R.string.lib_empty_folders_subtitle
        )

        LibraryTabId.PLAYLISTS -> LibraryEmptySpec(
            iconRes = R.drawable.rounded_playlist_play_24,
            titleRes = R.string.lib_empty_playlists_title,
            subtitleRes = R.string.lib_empty_playlists_subtitle
        )
    }
}

@Composable
internal fun LibraryExpressiveEmptyState(
    tabId: LibraryTabId,
    storageFilter: StorageFilter,
    bottomBarHeight: Dp,
    modifier: Modifier = Modifier,
    onShowAll: (() -> Unit)? = null
) {
    val spec = remember(tabId, storageFilter) { libraryEmptySpec(tabId, storageFilter) }
    val canShowAll = storageFilter != StorageFilter.ALL && onShowAll != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = OrpheusSpacing.lg,
                end = OrpheusSpacing.lg,
                bottom = bottomBarHeight + MiniPlayerHeight + OrpheusSpacing.lg
            ),
        contentAlignment = Alignment.Center
    ) {
        OrpheusEmptyState(
            title = stringResource(spec.titleRes),
            body = stringResource(spec.subtitleRes),
            icon = ImageVector.vectorResource(id = spec.iconRes),
            actionLabel = if (canShowAll) stringResource(R.string.ui_polish_1_show_all_sources) else null,
            onAction = if (canShowAll) onShowAll else null
        )
    }
}
