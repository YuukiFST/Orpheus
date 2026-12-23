package com.yuukifst.orpheus.data.library

fun mergeLikedManualOrder(
    favoriteMediaIds: Collection<String>,
    orderedMediaIds: List<String>,
    dateLikedById: Map<String, Long>,
): List<String> {
    if (favoriteMediaIds.isEmpty()) return emptyList()

    val favorites = favoriteMediaIds.toSet()
    val result = LinkedHashSet<String>()
    orderedMediaIds.forEach { mediaId ->
        if (mediaId in favorites) {
            result.add(mediaId)
        }
    }

    val missing = favorites - result
    if (missing.isNotEmpty()) {
        missing.sortedWith(
            compareByDescending<String> { dateLikedById[it] ?: 0L }
                .thenBy { it },
        ).forEach { result.add(it) }
    }

    return result.toList()
}
