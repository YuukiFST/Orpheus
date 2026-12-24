package com.yuukifst.orpheus.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object EotStateHolder {
    private val _eotTargetSongId = MutableStateFlow<String?>(null)
    val eotTargetSongId: StateFlow<String?> = _eotTargetSongId.asStateFlow()

    fun setEotTargetSong(songId: String?) {
        _eotTargetSongId.value = songId
    }
}
