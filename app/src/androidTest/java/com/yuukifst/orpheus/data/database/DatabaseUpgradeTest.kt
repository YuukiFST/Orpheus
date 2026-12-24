package com.yuukifst.orpheus.data.database

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.yuukifst.orpheus.di.AppModule
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Opens a database left by each older app version the way the app itself opens it. A debug build silently
 * recreates the database when a migration is missing, so a forgotten one shows up here as lost rows.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseUpgradeTest {
    private val directory =
        File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "database-upgrade-test")
    private val context = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
        override fun getApplicationContext(): Context = this
        override fun getDatabasePath(name: String): File = File(directory, name)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun everyOlderDatabaseKeepsItsRows() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val folder = OrpheusDatabase::class.java.name
        val schemas = assets.list(folder).orEmpty()
            .map { name -> JSONObject(assets.open("$folder/$name").bufferedReader().readText()).getJSONObject("database") }
            .sortedBy { it.getInt("version") }
        val older = schemas.dropLast(1)
        assertThat(older).isNotEmpty()
        val current = schemas.last().plainTables().associate { table ->
            table.getString("tableName") to table.columns().map { it.name }.toSet()
        }

        older.forEach { schema ->
            directory.deleteRecursively()
            directory.mkdirs()
            createOldDatabase(schema)
            assertRowsSurviveUpgrade(schema, current)
        }
    }

    private fun createOldDatabase(schema: JSONObject) {
        val file = context.getDatabasePath(DATABASE_NAME)
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getJSONArray("entities").objects().forEach { entity ->
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").forTable(table))
                entity.optJSONArray("indices")?.objects()?.forEach { index ->
                    db.execSQL(index.getString("createSql").forTable(table))
                }
            }
            schema.getJSONArray("setupQueries").let { queries ->
                repeat(queries.length()) { db.execSQL(queries.getString(it)) }
            }
            schema.plainTables().forEach { entity ->
                val columns = entity.columns()
                db.execSQL(
                    "INSERT INTO `${entity.getString("tableName")}` (${columns.joinToString { "`${it.name}`" }}) " +
                        "VALUES (${columns.joinToString { "?" }})",
                    columns.map { it.value }.toTypedArray(),
                )
            }
            db.version = schema.getInt("version")
        }
    }

    /** Checks what the current app still stores; tables of removed features are dropped on purpose. */
    private fun assertRowsSurviveUpgrade(schema: JSONObject, current: Map<String, Set<String>>) {
        val database = AppModule.provideOrpheusDatabase(context)
        try {
            schema.plainTables().forEach { entity ->
                val table = entity.getString("tableName")
                val currentColumns = current[table] ?: return@forEach
                val columns = entity.columns().filter { it.name in currentColumns }
                val rows = database.openHelper.writableDatabase
                    .query("SELECT ${columns.joinToString { "`${it.name}`" }} FROM `$table`")
                    .use { cursor ->
                        buildList {
                            while (cursor.moveToNext()) add(columns.indices.map(cursor::getString))
                        }
                    }
                assertWithMessage("rows of %s after upgrading from version %s", table, schema.getInt("version"))
                    .that(rows)
                    .isEqualTo(listOf(columns.map { it.value.toString() }))
            }
        } finally {
            database.close()
        }
    }

    private class Column(val name: String, val value: Any)

    // Every integer is 1, so the foreign keys between the seeded rows hold.
    private fun JSONObject.columns(): List<Column> = getJSONArray("fields").objects().map { field ->
        val name = field.getString("columnName")
        Column(name, if (field.getString("affinity") == "TEXT") "old $name" else 1)
    }

    private fun JSONObject.plainTables(): List<JSONObject> =
        getJSONArray("entities").objects().filterNot { it.has("ftsVersion") }

    private fun JSONArray.objects(): List<JSONObject> = List(length(), ::getJSONObject)

    private fun String.forTable(table: String): String = replace("\${TABLE_NAME}", table)

    private companion object {
        const val DATABASE_NAME = "orpheus_database"
    }
}
