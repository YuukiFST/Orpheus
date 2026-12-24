package com.yuukifst.orpheus.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AlbumArtThemeEntity::class,
        SearchHistoryEntity::class,
        SongEntity::class,
        SongSearchFtsEntity::class,
        AlbumEntity::class,
        ArtistEntity::class,
        TransitionRuleEntity::class,
        SongArtistCrossRef::class,
        SongEngagementEntity::class,
        FavoritesEntity::class,
        LyricsEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        YouTubeDownloadEntity::class,
        PlaylistYouTubeTrackEntity::class,
        YouTubeCachedTrackEntity::class,
        LikedOrderEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class OrpheusDatabase : RoomDatabase() {
    abstract fun albumArtThemeDao(): AlbumArtThemeDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun musicDao(): MusicDao
    abstract fun transitionDao(): TransitionDao
    abstract fun engagementDao(): EngagementDao
    abstract fun favoritesDao(): FavoritesDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun localPlaylistDao(): LocalPlaylistDao
    abstract fun youTubeDownloadDao(): YouTubeDownloadDao
    abstract fun youTubePlaylistDao(): YouTubePlaylistDao
    abstract fun youTubeCachedTrackDao(): YouTubeCachedTrackDao
    abstract fun likedOrderDao(): LikedOrderDao

    companion object {
        const val SONGS_TITLE_NOCASE_INDEX = "index_songs_title_nocase"

        // Liking a song used to UPDATE songs from these triggers, which made Room re-run every query on songs
        // (library, albums, artists, genres, folders, search) and rewrote the song's FTS row. Likes live in favorites.
        fun dropFavoriteSyncTriggers(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TRIGGER IF EXISTS trg_favorites_insert_sync_song")
            db.execSQL("DROP TRIGGER IF EXISTS trg_favorites_update_sync_song")
            db.execSQL("DROP TRIGGER IF EXISTS trg_favorites_delete_sync_song")
        }

        // Room creates the declared index with the column's BINARY collation; the songs list sorts by
        // title COLLATE NOCASE, so the index is rebuilt with that collation. Room validates only the
        // name, columns and order, which stay as declared on SongEntity.
        fun installSongSortIndexes(db: SupportSQLiteDatabase) {
            db.execSQL("DROP INDEX IF EXISTS `$SONGS_TITLE_NOCASE_INDEX`")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `$SONGS_TITLE_NOCASE_INDEX` ON `songs` " +
                    "(`title` COLLATE NOCASE, `id`, `parent_directory_path`, `source_type`)",
            )
        }

        private fun createSongsSearchVirtualTable(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                    CREATE VIRTUAL TABLE IF NOT EXISTS songs_fts
                    USING fts4(
                        title,
                        artist_name,
                        tokenize=unicode61
                    )
                """.trimIndent(),
            )
        }

        fun installSongsSearchSyncTriggers(db: SupportSQLiteDatabase) {
            createSongsSearchVirtualTable(db)

            db.execSQL("DROP TRIGGER IF EXISTS trg_songs_fts_insert")
            db.execSQL("DROP TRIGGER IF EXISTS trg_songs_fts_update")
            db.execSQL("DROP TRIGGER IF EXISTS trg_songs_fts_delete")

            db.execSQL(
                """
                    CREATE TRIGGER IF NOT EXISTS trg_songs_fts_insert
                    AFTER INSERT ON songs
                    BEGIN
                        INSERT INTO songs_fts(rowid, title, artist_name)
                        VALUES (NEW.id, NEW.title, NEW.artist_name);
                    END
                """.trimIndent(),
            )

            db.execSQL(
                """
                    CREATE TRIGGER IF NOT EXISTS trg_songs_fts_update
                    AFTER UPDATE ON songs
                    BEGIN
                        DELETE FROM songs_fts WHERE rowid = OLD.id;
                        INSERT INTO songs_fts(rowid, title, artist_name)
                        VALUES (NEW.id, NEW.title, NEW.artist_name);
                    END
                """.trimIndent(),
            )

            db.execSQL(
                """
                    CREATE TRIGGER IF NOT EXISTS trg_songs_fts_delete
                    AFTER DELETE ON songs
                    BEGIN
                        DELETE FROM songs_fts WHERE rowid = OLD.id;
                    END
                """.trimIndent(),
            )
        }

        fun createRuntimeArtifactsCallback(): RoomDatabase.Callback {
            return object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    installSongsSearchSyncTriggers(db)
                    installSongSortIndexes(db)
                }
            }
        }
    }
}
