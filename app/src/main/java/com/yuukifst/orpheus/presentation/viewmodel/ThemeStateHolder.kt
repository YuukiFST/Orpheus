package com.yuukifst.orpheus.presentation.viewmodel

import android.net.Uri
import android.content.ComponentCallbacks2
import com.yuukifst.orpheus.data.preferences.AlbumArtColorAccuracy
import com.yuukifst.orpheus.data.preferences.AlbumArtPaletteStyle
import com.yuukifst.orpheus.data.preferences.ThemePreferencesRepository
import com.yuukifst.orpheus.ui.theme.clearExtractedColorCache
import com.yuukifst.orpheus.utils.traceAsyncSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeStateHolder @Inject constructor(
    private val colorSchemeProcessor: ColorSchemeProcessor,
    private val themePreferencesRepository: ThemePreferencesRepository
) {
    private var scope: CoroutineScope? = null
    @Volatile
    private var currentPaletteStyle: AlbumArtPaletteStyle = AlbumArtPaletteStyle.default
    @Volatile
    private var currentPaletteAccuracy: Int = AlbumArtColorAccuracy.DEFAULT

    private val _currentAlbumArtColorSchemePair = MutableStateFlow<ColorSchemePair?>(null)
    val currentAlbumArtColorSchemePair: StateFlow<ColorSchemePair?> = _currentAlbumArtColorSchemePair.asStateFlow()
    private val _currentAlbumArtUri = MutableStateFlow<String?>(null)
    val currentAlbumArtUri: StateFlow<String?> = _currentAlbumArtUri.asStateFlow()

    private val playerThemePreference = themePreferencesRepository.playerThemePreferenceFlow

    private val _activePlayerColorSchemePair = MutableStateFlow<ColorSchemePair?>(null)
    val activePlayerColorSchemePair: StateFlow<ColorSchemePair?> = _activePlayerColorSchemePair.asStateFlow()

    fun initialize(scope: CoroutineScope) {
        this.scope = scope

        scope.launch {
            combine(playerThemePreference, _currentAlbumArtColorSchemePair) { playerPref, albumScheme ->
                when (playerPref) {
                    com.yuukifst.orpheus.data.preferences.ThemePreference.ALBUM_ART -> albumScheme
                    else -> null
                }
            }.collect { _activePlayerColorSchemePair.value = it }
        }

        scope.launch {
            combine(
                themePreferencesRepository.albumArtPaletteStyleFlow,
                themePreferencesRepository.albumArtColorAccuracyFlow
            ) { style, accuracy -> style to accuracy }
                .collect { (style, accuracy) ->
                    val paletteChanged =
                        currentPaletteStyle != style || currentPaletteAccuracy != accuracy
                    currentPaletteStyle = style
                    currentPaletteAccuracy = accuracy

                    if (!paletteChanged) return@collect

                    val uri = _currentAlbumArtUri.value ?: return@collect
                    val refreshedScheme = colorSchemeProcessor.getOrGenerateColorScheme(
                        albumArtUri = uri,
                        paletteStyle = style,
                        colorAccuracyLevel = accuracy
                    )
                    _currentAlbumArtColorSchemePair.value = refreshedScheme
                    individualAlbumColorSchemes[uri]?.value = refreshedScheme
                }
        }
    }

    suspend fun extractAndGenerateColorScheme(
        albumArtUriAsUri: Uri?,
        currentSongUriString: String?
    ): Unit = traceAsyncSection("ThemeStateHolder.extractAndGenerateColorScheme") {
        try {
            if (albumArtUriAsUri == null) {
                if (currentSongUriString == null) {
                    _currentAlbumArtColorSchemePair.value = null
                    _currentAlbumArtUri.value = null
                }
                return@traceAsyncSection
            }

            val uriString = albumArtUriAsUri.toString()
            val schemePair = colorSchemeProcessor.getOrGenerateColorScheme(
                albumArtUri = uriString,
                paletteStyle = currentPaletteStyle,
                colorAccuracyLevel = currentPaletteAccuracy
            )

            if (currentSongUriString == uriString) {
                _currentAlbumArtColorSchemePair.value = schemePair
                _currentAlbumArtUri.value = uriString
            }
        } catch (e: Exception) {
            if (albumArtUriAsUri != null && currentSongUriString == albumArtUriAsUri.toString()) {
                _currentAlbumArtColorSchemePair.value = null
                _currentAlbumArtUri.value = null
            }
        }
    }

    private val individualAlbumColorSchemes = object : LinkedHashMap<String, MutableStateFlow<ColorSchemePair?>>(
        32, 0.75f, true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MutableStateFlow<ColorSchemePair?>>?): Boolean {
            return size > 96
        }
    }

    private val emptyAlbumColorScheme = MutableStateFlow<ColorSchemePair?>(null).asStateFlow()
    private val pendingAlbumColorSchemeLock = Any()
    private val pendingAlbumColorSchemeTargets = mutableMapOf<String, MutableSet<MutableStateFlow<ColorSchemePair?>>>()
    // Album lists request one scheme per visible cover; unbounded, a cold fling runs dozens of extractions against the UI thread.
    private val albumColorSchemeGenerationPermits = Semaphore(2)

    private fun requestAlbumColorSchemeGeneration(
        uriString: String,
        targetFlow: MutableStateFlow<ColorSchemePair?>
    ) {
        if (uriString.isBlank()) return

        val shouldStartRequest = synchronized(pendingAlbumColorSchemeLock) {
            val existingTargets = pendingAlbumColorSchemeTargets[uriString]
            if (existingTargets != null) {
                existingTargets.add(targetFlow)
                false
            } else {
                pendingAlbumColorSchemeTargets[uriString] = mutableSetOf(targetFlow)
                true
            }
        }

        if (!shouldStartRequest) return

        val requestScope = scope
        if (requestScope == null) {
            synchronized(pendingAlbumColorSchemeLock) {
                pendingAlbumColorSchemeTargets.remove(uriString)
            }
            return
        }

        requestScope.launch(Dispatchers.IO) {
            var scheme: ColorSchemePair? = null
            try {
                scheme = albumColorSchemeGenerationPermits.withPermit {
                    colorSchemeProcessor.getOrGenerateColorScheme(
                        albumArtUri = uriString,
                        paletteStyle = currentPaletteStyle,
                        colorAccuracyLevel = currentPaletteAccuracy
                    )
                }
            } catch (_: Exception) {
            } finally {
                val targets = synchronized(pendingAlbumColorSchemeLock) {
                    pendingAlbumColorSchemeTargets.remove(uriString)?.toList().orEmpty()
                }
                targets.forEach { it.value = scheme }
            }
        }
    }

    fun getAlbumColorSchemeFlow(
        uriString: String,
        eager: Boolean = true
    ): StateFlow<ColorSchemePair?> {
        if (uriString.isBlank()) return emptyAlbumColorScheme

        val existingFlow = individualAlbumColorSchemes[uriString]
        if (existingFlow != null) {
            if (eager && existingFlow.value == null) {
                requestAlbumColorSchemeGeneration(uriString, existingFlow)
            }
            return existingFlow.asStateFlow()
        }

        val newFlow = MutableStateFlow<ColorSchemePair?>(null)
        individualAlbumColorSchemes[uriString] = newFlow

        if (eager) {
            requestAlbumColorSchemeGeneration(uriString, newFlow)
        }

        return newFlow.asStateFlow()
    }

    fun ensureAlbumColorScheme(uriString: String) {
        if (uriString.isBlank()) return

        val targetFlow = individualAlbumColorSchemes[uriString]
            ?: MutableStateFlow<ColorSchemePair?>(null).also { individualAlbumColorSchemes[uriString] = it }

        if (targetFlow.value != null) return
        requestAlbumColorSchemeGeneration(uriString, targetFlow)
    }

    suspend fun getOrGenerateColorScheme(uriString: String): ColorSchemePair? {
         return colorSchemeProcessor.getOrGenerateColorScheme(
             albumArtUri = uriString,
             paletteStyle = currentPaletteStyle,
             colorAccuracyLevel = currentPaletteAccuracy
         )
    }

    suspend fun forceRegenerateColorScheme(
        uriString: String?,
        regenerateAllStyles: Boolean = false
    ) {
         if (uriString == null) {
             _currentAlbumArtColorSchemePair.value = null
             _currentAlbumArtUri.value = null
             return
         }

         Timber.tag("ThemeStateHolder").d("forceRegenerateColorScheme called for: $uriString")
         Timber.tag("ThemeStateHolder").d("Current tracked global URI: ${_currentAlbumArtUri.value}")

         colorSchemeProcessor.invalidateScheme(uriString)

         val newScheme = if (regenerateAllStyles) {
             var selectedStyleScheme: ColorSchemePair? = null
             AlbumArtPaletteStyle.entries.forEach { style ->
                 val generated = colorSchemeProcessor.getOrGenerateColorScheme(
                     albumArtUri = uriString,
                     paletteStyle = style,
                     colorAccuracyLevel = currentPaletteAccuracy,
                     forceRefresh = true
                 )
                 if (style == currentPaletteStyle) {
                     selectedStyleScheme = generated
                 }
             }
             selectedStyleScheme
         } else {
             colorSchemeProcessor.getOrGenerateColorScheme(
                 albumArtUri = uriString,
                 paletteStyle = currentPaletteStyle,
                 colorAccuracyLevel = currentPaletteAccuracy,
                 forceRefresh = true
             )
         }

         val activeFlow = individualAlbumColorSchemes[uriString]
         if (activeFlow != null) {
             activeFlow.value = newScheme
         }

         if (_currentAlbumArtUri.value == uriString) {
             Timber.tag("ThemeStateHolder").d("Updating global color scheme flow directly.")
             _currentAlbumArtColorSchemePair.value = newScheme
         } else {
             Timber.tag("ThemeStateHolder").d("Global URI did not match. Skipping global update.")
         }
    }

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        colorSchemeProcessor.clearMemoryCache()
        clearExtractedColorCache()

        if (
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            individualAlbumColorSchemes.clear()
        }

        if (
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        ) {
            synchronized(pendingAlbumColorSchemeLock) {
                pendingAlbumColorSchemeTargets.clear()
            }
        }
    }

    fun onCleared() {
        scope = null
    }
}
