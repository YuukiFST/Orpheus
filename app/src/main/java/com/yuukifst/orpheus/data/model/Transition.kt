package com.yuukifst.orpheus.data.model

import androidx.room.Embedded

enum class TransitionMode {
    NONE,
    FADE_IN_OUT,
    OVERLAP,
    SMOOTH
}

enum class Curve {
    LINEAR,
    EXP,
    LOG,
    S_CURVE
}

enum class TransitionSource {
    GLOBAL_DEFAULT,

    PLAYLIST_DEFAULT,

    PLAYLIST_SPECIFIC,
}

data class TransitionSettings(
    val mode: TransitionMode = TransitionMode.OVERLAP,
    val durationMs: Int = 2000,
    val curveIn: Curve = Curve.S_CURVE,
    val curveOut: Curve = Curve.S_CURVE,
)

data class TransitionResolution(
    val settings: TransitionSettings,
    val source: TransitionSource,
)

data class TransitionRule(
    val id: Long = 0,
    val playlistId: String,
    val fromTrackId: String? = null,
    val toTrackId: String? = null,
    @Embedded val settings: TransitionSettings,
)
