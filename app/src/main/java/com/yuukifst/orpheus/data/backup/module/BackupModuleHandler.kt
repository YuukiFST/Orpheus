package com.yuukifst.orpheus.data.backup.module

import com.yuukifst.orpheus.data.backup.model.BackupSection

interface BackupModuleHandler {
    val section: BackupSection

    suspend fun export(): String

    suspend fun countEntries(): Int

    suspend fun snapshot(): String

    suspend fun restore(payload: String)

    suspend fun rollback(snapshot: String)
}
