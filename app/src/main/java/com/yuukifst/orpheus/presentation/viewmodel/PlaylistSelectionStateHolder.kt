package com.yuukifst.orpheus.presentation.viewmodel

import com.yuukifst.orpheus.data.model.Playlist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Singleton
class PlaylistSelectionStateHolder @Inject constructor() {
    private val _selectedPlaylists = MutableStateFlow<ImmutableList<Playlist>>(persistentListOf())
    
    val selectedPlaylists: StateFlow<ImmutableList<Playlist>> = _selectedPlaylists.asStateFlow()
    
    private val _selectedPlaylistIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPlaylistIds: StateFlow<Set<String>> = _selectedPlaylistIds.asStateFlow()
    
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()
    

    fun toggleSelection(playlist: Playlist) {
        val currentList = _selectedPlaylists.value.toMutableList()
        val currentIds = _selectedPlaylistIds.value.toMutableSet()
        
        if (currentIds.contains(playlist.id)) {
            currentList.removeAll { it.id == playlist.id }
            currentIds.remove(playlist.id)
        } else {
            currentList.add(playlist)
            currentIds.add(playlist.id)
        }
        
        updateState(currentList, currentIds)
    }

    fun selectAll(playlists: List<Playlist>) {
        val currentIds = _selectedPlaylistIds.value
        val currentList = _selectedPlaylists.value.toMutableList()
        
        playlists.forEach { playlist ->
            if (!currentIds.contains(playlist.id)) {
                currentList.add(playlist)
            }
        }
        
        val newIds = currentList.map { it.id }.toSet()
        updateState(currentList, newIds)
    }

    fun clearSelection() {
        updateState(emptyList(), emptySet())
    }

    private fun updateState(playlists: List<Playlist>, ids: Set<String>) {
        _selectedPlaylists.value = playlists.toImmutableList()
        _selectedPlaylistIds.value = ids
        _isSelectionMode.value = playlists.isNotEmpty()
    }
}
