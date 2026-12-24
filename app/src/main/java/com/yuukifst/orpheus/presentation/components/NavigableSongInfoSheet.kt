package com.yuukifst.orpheus.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.navigation.navigateSafelyReplacing
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.SongInfoBottomSheetViewModel
import java.net.URLEncoder

@Composable
fun NavigableSongInfoSheet(
    song: Song,
    isFavorite: Boolean,
    navController: NavController,
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlaySong: () -> Unit = { playerViewModel.showAndPlaySong(song) },
    showQueueToasts: Boolean = true,
    removeFromListTrigger: () -> Unit = {},
    showRemoveFromPlaylist: Boolean = false,
    songInfoViewModel: SongInfoBottomSheetViewModel = hiltViewModel()
) {
    val addedToQueueMessage = stringResource(R.string.toast_added_to_queue)
    val playingNextMessage = stringResource(R.string.toast_playing_next)

    fun openReplacing(route: String, patternToPop: String) {
        navController.navigateSafelyReplacing(route = route, patternToPop = patternToPop)
        onDismiss()
    }

    fun openArtist(artistId: Long) =
        openReplacing(Screen.ArtistDetail.createRoute(artistId), Screen.ArtistDetail.route)

    SongInfoBottomSheet(
        song = song,
        isFavorite = isFavorite,
        onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(song) },
        onDismiss = onDismiss,
        onPlaySong = {
            onPlaySong()
            onDismiss()
        },
        onAddToQueue = {
            playerViewModel.addSongToQueue(song)
            onDismiss()
            if (showQueueToasts) playerViewModel.sendToast(addedToQueueMessage)
        },
        onAddNextToQueue = {
            playerViewModel.addSongNextToQueue(song)
            onDismiss()
            if (showQueueToasts) playerViewModel.sendToast(playingNextMessage)
        },
        onAddToPlayList = onAddToPlaylist,
        onDeleteFromDevice = playerViewModel::deleteFromDevice,
        onNavigateToAlbum = {
            openReplacing(Screen.AlbumDetail.createRoute(song.albumId), Screen.AlbumDetail.route)
        },
        onNavigateToArtist = { openArtist(song.artistId) },
        onNavigateToArtistById = ::openArtist,
        onNavigateToGenre = {
            val genre = song.genre
            if (genre == null) {
                onDismiss()
            } else {
                openReplacing(
                    Screen.GenreDetail.createRoute(URLEncoder.encode(genre, "UTF-8")),
                    Screen.GenreDetail.route
                )
            }
        },
        onEditSong = { title, artist, album, albumArtist, composer, genre, lyrics, trackNumber, discNumber, trackGain, albumGain, coverArt ->
            playerViewModel.editSongMetadata(
                song, title, artist, album, albumArtist, composer, genre, lyrics,
                trackNumber, discNumber, trackGain, albumGain, coverArt
            )
        },
        removeFromListTrigger = removeFromListTrigger,
        showRemoveFromPlaylist = showRemoveFromPlaylist,
        songInfoViewModel = songInfoViewModel
    )
}
