package com.yuukifst.orpheus.data.model

enum class LyricsSourcePreference(val displayName: String) {
    API_FIRST("Online First"),
    
    EMBEDDED_FIRST("Embedded First"),
    
    LOCAL_FIRST("Local First");
    
    companion object {
        
        fun fromName(name: String?): LyricsSourcePreference {
            return values().find { it.name == name } ?: EMBEDDED_FIRST
        }
    }
}
