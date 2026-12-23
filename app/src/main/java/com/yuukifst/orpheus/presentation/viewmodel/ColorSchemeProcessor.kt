package com.yuukifst.orpheus.presentation.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.yuukifst.orpheus.data.preferences.AlbumArtColorAccuracy
import com.yuukifst.orpheus.data.preferences.AlbumArtPaletteStyle
import com.yuukifst.orpheus.data.database.AlbumArtThemeDao
import com.yuukifst.orpheus.data.database.AlbumArtThemeEntity
import com.yuukifst.orpheus.data.database.StoredColorSchemeValues
import com.yuukifst.orpheus.data.database.toComposeColor
import com.yuukifst.orpheus.utils.LocalArtworkUri
import com.yuukifst.orpheus.utils.traceAsyncSection
import com.yuukifst.orpheus.ui.theme.clearExtractedColorCache
import com.yuukifst.orpheus.ui.theme.extractSeedColor
import com.yuukifst.orpheus.ui.theme.generateColorSchemeFromSeed
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ColorSchemeProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val albumArtThemeDao: AlbumArtThemeDao
) {
    private val memoryCache = LruCache<String, ColorSchemePair>(20)

    suspend fun getOrGenerateColorScheme(
        albumArtUri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int = AlbumArtColorAccuracy.DEFAULT,
        forceRefresh: Boolean = false
    ): ColorSchemePair? = traceAsyncSection("ColorSchemeProcessor.getOrGenerate") {
        val resolvedAccuracyLevel = AlbumArtColorAccuracy.clamp(colorAccuracyLevel)
        if (!forceRefresh) {
            loadCachedColorScheme(
                albumArtUri = albumArtUri,
                paletteStyle = paletteStyle,
                colorAccuracyLevel = resolvedAccuracyLevel
            )?.let { schemePair ->
                return@traceAsyncSection schemePair
            }
        }

        generateAndCacheColorScheme(
            albumArtUri = albumArtUri,
            paletteStyle = paletteStyle,
            colorAccuracyLevel = resolvedAccuracyLevel,
            forceRefresh = forceRefresh
        )
    }

    suspend fun getPreviewColorScheme(
        albumArtUri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int = AlbumArtColorAccuracy.DEFAULT
    ): ColorSchemePair? {
        val resolvedAccuracyLevel = AlbumArtColorAccuracy.clamp(colorAccuracyLevel)
        return loadCachedColorScheme(
            albumArtUri = albumArtUri,
            paletteStyle = paletteStyle,
            colorAccuracyLevel = resolvedAccuracyLevel
        ) ?: generateAndCacheColorScheme(
            albumArtUri = albumArtUri,
            paletteStyle = paletteStyle,
            colorAccuracyLevel = resolvedAccuracyLevel,
            persistToDatabase = false
        )
    }

    private suspend fun generateAndCacheColorScheme(
        albumArtUri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int,
        persistToDatabase: Boolean = true,
        forceRefresh: Boolean = false
    ): ColorSchemePair? = traceAsyncSection("ColorSchemeProcessor.generate") {
        try {
            val cacheKey = buildCacheKey(albumArtUri, paletteStyle, colorAccuracyLevel)
            val bitmap = withContext(Dispatchers.IO) {
                loadBitmapForColorExtraction(albumArtUri, forceRefresh)
            } ?: return@traceAsyncSection null

            val schemePair = withContext(Dispatchers.Default) {
                val seed = extractSeedColor(
                    bitmap = bitmap,
                    config = com.yuukifst.orpheus.ui.theme.ColorExtractionConfig(
                        accuracyLevel = colorAccuracyLevel
                    )
                )
                bitmap.recycle()
                generateColorSchemeFromSeed(
                    seedColor = seed,
                    paletteStyle = paletteStyle
                )
            }

            memoryCache.put(cacheKey, schemePair)

            if (persistToDatabase) {
                withContext(Dispatchers.IO) {
                    albumArtThemeDao.insertTheme(
                        mapColorSchemePairToEntity(
                            uri = albumArtUri,
                            paletteStyle = paletteStyle,
                            colorAccuracyLevel = colorAccuracyLevel,
                            pair = schemePair
                        )
                    )
                }
            }

            schemePair
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun loadBitmapForColorExtraction(uri: String, skipCache: Boolean): Bitmap? {
        return try {
            val cachePolicy = if (skipCache) CachePolicy.DISABLED else CachePolicy.ENABLED
            val diskCachePolicy = if (LocalArtworkUri.isLocalArtworkUri(uri)) CachePolicy.DISABLED else cachePolicy
            
            val request = ImageRequest.Builder(context)
                .data(uri)
                .allowHardware(false)
                .size(Size(128, 128))
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .memoryCachePolicy(cachePolicy)
                .diskCachePolicy(diskCachePolicy)
                .build()
            
            val drawable = context.imageLoader.execute(request).drawable ?: return null
            
            createBitmap(
                drawable.intrinsicWidth.coerceAtLeast(1),
                drawable.intrinsicHeight.coerceAtLeast(1)
            ).also { bmp ->
                Canvas(bmp).let { canvas ->
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun clearMemoryCache() {
        memoryCache.evictAll()
    }

    suspend fun invalidateScheme(uri: String) {
        clearExtractedColorCache()
        removeUriFromMemoryCache(uri)
        withContext(Dispatchers.IO) {
            albumArtThemeDao.deleteThemesByUris(listOf(uri))
        }
    }

    private fun removeUriFromMemoryCache(uri: String) {
        val prefix = "$uri$CACHE_KEY_SEPARATOR"
        memoryCache.snapshot().keys
            .filter { key -> key == uri || key.startsWith(prefix) }
            .forEach { key -> memoryCache.remove(key) }
    }

    private fun mapColorSchemePairToEntity(
        uri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int,
        pair: ColorSchemePair
    ): AlbumArtThemeEntity {
        fun mapScheme(cs: ColorScheme) = StoredColorSchemeValues(
            primary = cs.primary.toHexString(),
            onPrimary = cs.onPrimary.toHexString(),
            primaryContainer = cs.primaryContainer.toHexString(),
            onPrimaryContainer = cs.onPrimaryContainer.toHexString(),
            secondary = cs.secondary.toHexString(),
            onSecondary = cs.onSecondary.toHexString(),
            secondaryContainer = cs.secondaryContainer.toHexString(),
            onSecondaryContainer = cs.onSecondaryContainer.toHexString(),
            tertiary = cs.tertiary.toHexString(),
            onTertiary = cs.onTertiary.toHexString(),
            tertiaryContainer = cs.tertiaryContainer.toHexString(),
            onTertiaryContainer = cs.onTertiaryContainer.toHexString(),
            background = cs.background.toHexString(),
            onBackground = cs.onBackground.toHexString(),
            surface = cs.surface.toHexString(),
            onSurface = cs.onSurface.toHexString(),
            surfaceVariant = cs.surfaceVariant.toHexString(),
            onSurfaceVariant = cs.onSurfaceVariant.toHexString(),
            error = cs.error.toHexString(),
            onError = cs.onError.toHexString(),
            outline = cs.outline.toHexString(),
            errorContainer = cs.errorContainer.toHexString(),
            onErrorContainer = cs.onErrorContainer.toHexString(),
            inversePrimary = cs.inversePrimary.toHexString(),
            inverseSurface = cs.inverseSurface.toHexString(),
            inverseOnSurface = cs.inverseOnSurface.toHexString(),
            surfaceTint = cs.surfaceTint.toHexString(),
            outlineVariant = cs.outlineVariant.toHexString(),
            scrim = cs.scrim.toHexString(),
            surfaceBright = cs.surfaceBright.toHexString(),
            surfaceDim = cs.surfaceDim.toHexString(),
            surfaceContainer = cs.surfaceContainer.toHexString(),
            surfaceContainerHigh = cs.surfaceContainerHigh.toHexString(),
            surfaceContainerHighest = cs.surfaceContainerHighest.toHexString(),
            surfaceContainerLow = cs.surfaceContainerLow.toHexString(),
            surfaceContainerLowest = cs.surfaceContainerLowest.toHexString(),
            primaryFixed = cs.primaryFixed.toHexString(),
            primaryFixedDim = cs.primaryFixedDim.toHexString(),
            onPrimaryFixed = cs.onPrimaryFixed.toHexString(),
            onPrimaryFixedVariant = cs.onPrimaryFixedVariant.toHexString(),
            secondaryFixed = cs.secondaryFixed.toHexString(),
            secondaryFixedDim = cs.secondaryFixedDim.toHexString(),
            onSecondaryFixed = cs.onSecondaryFixed.toHexString(),
            onSecondaryFixedVariant = cs.onSecondaryFixedVariant.toHexString(),
            tertiaryFixed = cs.tertiaryFixed.toHexString(),
            tertiaryFixedDim = cs.tertiaryFixedDim.toHexString(),
            onTertiaryFixed = cs.onTertiaryFixed.toHexString(),
            onTertiaryFixedVariant = cs.onTertiaryFixedVariant.toHexString()
        )
        return AlbumArtThemeEntity(
            albumArtUriString = uri,
            paletteStyle = paletteStyleCacheKey(paletteStyle, colorAccuracyLevel),
            lightThemeValues = mapScheme(pair.light),
            darkThemeValues = mapScheme(pair.dark)
        )
    }

    private fun mapEntityToColorSchemePair(entity: AlbumArtThemeEntity): ColorSchemePair {
        fun mapStored(sv: StoredColorSchemeValues) = ColorScheme(
            primary = sv.primary.toComposeColor(),
            onPrimary = sv.onPrimary.toComposeColor(),
            primaryContainer = sv.primaryContainer.toComposeColor(),
            onPrimaryContainer = sv.onPrimaryContainer.toComposeColor(),
            inversePrimary = sv.inversePrimary.toComposeColor(),
            secondary = sv.secondary.toComposeColor(),
            onSecondary = sv.onSecondary.toComposeColor(),
            secondaryContainer = sv.secondaryContainer.toComposeColor(),
            onSecondaryContainer = sv.onSecondaryContainer.toComposeColor(),
            tertiary = sv.tertiary.toComposeColor(),
            onTertiary = sv.onTertiary.toComposeColor(),
            tertiaryContainer = sv.tertiaryContainer.toComposeColor(),
            onTertiaryContainer = sv.onTertiaryContainer.toComposeColor(),
            background = sv.background.toComposeColor(),
            onBackground = sv.onBackground.toComposeColor(),
            surface = sv.surface.toComposeColor(),
            onSurface = sv.onSurface.toComposeColor(),
            surfaceVariant = sv.surfaceVariant.toComposeColor(),
            onSurfaceVariant = sv.onSurfaceVariant.toComposeColor(),
            error = sv.error.toComposeColor(),
            onError = sv.onError.toComposeColor(),
            outline = sv.outline.toComposeColor(),
            errorContainer = sv.errorContainer.toComposeColor(),
            onErrorContainer = sv.onErrorContainer.toComposeColor(),
            inverseSurface = sv.inverseSurface.toComposeColor(),
            inverseOnSurface = sv.inverseOnSurface.toComposeColor(),
            surfaceTint = sv.surfaceTint.toComposeColor(),
            outlineVariant = sv.outlineVariant.toComposeColor(),
            scrim = sv.scrim.toComposeColor(),
            surfaceBright = sv.surfaceBright.toComposeColor(),
            surfaceDim = sv.surfaceDim.toComposeColor(),
            surfaceContainer = sv.surfaceContainer.toComposeColor(),
            surfaceContainerHigh = sv.surfaceContainerHigh.toComposeColor(),
            surfaceContainerHighest = sv.surfaceContainerHighest.toComposeColor(),
            surfaceContainerLow = sv.surfaceContainerLow.toComposeColor(),
            surfaceContainerLowest = sv.surfaceContainerLowest.toComposeColor(),
            primaryFixed = sv.primaryFixed.toComposeColor(),
            primaryFixedDim = sv.primaryFixedDim.toComposeColor(),
            onPrimaryFixed = sv.onPrimaryFixed.toComposeColor(),
            onPrimaryFixedVariant = sv.onPrimaryFixedVariant.toComposeColor(),
            secondaryFixed = sv.secondaryFixed.toComposeColor(),
            secondaryFixedDim = sv.secondaryFixedDim.toComposeColor(),
            onSecondaryFixed = sv.onSecondaryFixed.toComposeColor(),
            onSecondaryFixedVariant = sv.onSecondaryFixedVariant.toComposeColor(),
            tertiaryFixed = sv.tertiaryFixed.toComposeColor(),
            tertiaryFixedDim = sv.tertiaryFixedDim.toComposeColor(),
            onTertiaryFixed = sv.onTertiaryFixed.toComposeColor(),
            onTertiaryFixedVariant = sv.onTertiaryFixedVariant.toComposeColor()
        )
        return ColorSchemePair(
            light = mapStored(entity.lightThemeValues),
            dark = mapStored(entity.darkThemeValues)
        )
    }

    private fun Color.toHexString(): String {
        return String.format("#%08X", toArgb())
    }

    private fun buildCacheKey(
        uri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int
    ): String {
        return "$uri$CACHE_KEY_SEPARATOR${paletteStyleCacheKey(paletteStyle, colorAccuracyLevel)}"
    }

    private fun paletteStyleCacheKey(
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int
    ): String {
        return buildString {
            append(paletteStyle.storageKey)
            append(CACHE_KEY_SEPARATOR)
            append("accuracy_")
            append(AlbumArtColorAccuracy.clamp(colorAccuracyLevel))
            append(CACHE_KEY_SEPARATOR)
            append(CACHE_ALGORITHM_VERSION)
        }
    }

    private suspend fun loadCachedColorScheme(
        albumArtUri: String,
        paletteStyle: AlbumArtPaletteStyle,
        colorAccuracyLevel: Int
    ): ColorSchemePair? {
        val cacheKey = buildCacheKey(albumArtUri, paletteStyle, colorAccuracyLevel)

        memoryCache.get(cacheKey)?.let { return it }

        val cachedEntity = withContext(Dispatchers.IO) {
            albumArtThemeDao.getThemeByUriAndStyle(
                albumArtUri,
                paletteStyleCacheKey(paletteStyle, colorAccuracyLevel)
            )
        }
        if (cachedEntity == null) return null

        return mapEntityToColorSchemePair(cachedEntity).also { schemePair ->
            memoryCache.put(cacheKey, schemePair)
        }
    }

    companion object {
        private const val TAG = "ColorSchemeProcessor"
        private const val CACHE_KEY_SEPARATOR = "|"
        private const val CACHE_ALGORITHM_VERSION = "algo_v7"
    }
}
