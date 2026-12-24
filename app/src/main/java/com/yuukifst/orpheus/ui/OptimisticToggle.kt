package com.yuukifst.orpheus.ui

internal fun mergeFavoriteOverrides(
    dbFavoriteIds: Set<String>,
    overrides: Map<String, Boolean>,
): Set<String> {
    if (overrides.isEmpty()) return dbFavoriteIds
    val result = dbFavoriteIds.toMutableSet()
    for ((id, favorite) in overrides) {
        if (favorite) result.add(id) else result.remove(id)
    }
    return result
}

internal fun pruneAgreedFavoriteOverrides(
    dbFavoriteIds: Set<String>,
    overrides: Map<String, Boolean>,
): Map<String, Boolean> =
    overrides.filter { (id, favorite) -> dbFavoriteIds.contains(id) != favorite }
