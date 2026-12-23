package com.yuukifst.orpheus.data.repository

import com.yuukifst.orpheus.data.model.TransitionResolution
import com.yuukifst.orpheus.data.model.TransitionRule
import com.yuukifst.orpheus.data.model.TransitionSettings
import kotlinx.coroutines.flow.Flow

interface TransitionRepository {
    fun resolveTransitionSettings(
        playlistId: String,
        fromTrackId: String,
        toTrackId: String
    ): Flow<TransitionResolution>

    fun getAllRulesForPlaylist(playlistId: String): Flow<List<TransitionRule>>

    fun getPlaylistDefaultRule(playlistId: String): Flow<TransitionRule?>

    suspend fun saveRule(rule: TransitionRule)

    suspend fun deleteRule(ruleId: Long)

    suspend fun deletePlaylistDefaultRule(playlistId: String)

    fun getGlobalSettings(): Flow<TransitionSettings>

    suspend fun saveGlobalSettings(settings: TransitionSettings)
}
