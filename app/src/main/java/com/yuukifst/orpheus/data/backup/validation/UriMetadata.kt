package com.yuukifst.orpheus.data.backup.validation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

internal data class UriMetadata(val name: String?, val size: Long)

internal fun Context.queryUriMetadata(uri: Uri): UriMetadata = runCatching {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            UriMetadata(
                name = cursor.getString(0),
                size = if (cursor.isNull(1)) 0L else cursor.getLong(1),
            )
        }
}.getOrNull() ?: UriMetadata(name = null, size = 0L)
