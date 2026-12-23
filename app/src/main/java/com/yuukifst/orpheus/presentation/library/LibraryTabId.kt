package com.yuukifst.orpheus.presentation.library


enum class LibraryTabId(
    val stableKey: String,
    val label: String
) {
    Liked(
        stableKey = "LIKED",
        label = "LIKED"
    ),
    Songs(
        stableKey = "SONGS",
        label = "OFFLINE"
    ),
    Albums(
        stableKey = "ALBUMS",
        label = "ALBUMS"
    ),
    Artists(
        stableKey = "ARTIST",
        label = "ARTIST"
    ),
    Playlists(
        stableKey = "PLAYLISTS",
        label = "PLAYLISTS"
    ),
    Folders(
        stableKey = "FOLDERS",
        label = "FOLDERS"
    );

    companion object {

        fun fromStableKey(key: String): LibraryTabId? = entries.firstOrNull { it.stableKey == key }
    }
}

