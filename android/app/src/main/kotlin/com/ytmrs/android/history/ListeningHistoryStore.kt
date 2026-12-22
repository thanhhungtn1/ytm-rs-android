package com.ytmrs.android.history

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import uniffi.ytm_android_ffi.FfiTrack
import java.util.TimeZone

data class ListeningHistorySummary(
    val totalPlays: Int,
    val countedPlays: Int,
    val totalHeardMs: Long,
    val uniqueSongs: Int,
)

/**
 * Local SQLite listening history (`history.db`), mirroring upstream `src/history.rs`:
 * records every play, heard duration, and how it ended on-device only.
 */
class ListeningHistoryStore private constructor(context: Context) {

    private val dbLock = Any()
    private val dbHelper = HistoryDbHelper(context.applicationContext)

    @Volatile
    private var crashRecovered = false

    private fun writableDb(): SQLiteDatabase {
        val db = dbHelper.writableDatabase
        if (!crashRecovered) {
            crashRecovered = true
            runCatching { db.execSQL("UPDATE plays SET ended = 'crash' WHERE ended = 'open'") }
        }
        return db
    }

    fun beginPlay(
        track: FfiTrack,
        account: String? = null,
        contextKind: String? = null,
        contextId: String? = null,
    ): Long = synchronized(dbLock) {
        val db = writableDb()
        val lengthMs = track.durationSecs?.let { it.toLong() * 1000L }?.takeIf { it > 0L }
        val startedMs = System.currentTimeMillis()
        val offsetMin = TimeZone.getDefault().getOffset(startedMs) / 60_000
        db.beginTransactionNonExclusive()
        try {
            db.execSQL(
                """
                INSERT INTO songs (id, title, album_id, album, length_ms, art)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    title = excluded.title,
                    album_id = coalesce(excluded.album_id, album_id),
                    album = coalesce(excluded.album, album),
                    length_ms = coalesce(excluded.length_ms, length_ms),
                    art = coalesce(excluded.art, art)
                """.trimIndent(),
                arrayOf<Any?>(
                    track.id,
                    track.title,
                    track.albumId,
                    track.album,
                    lengthMs,
                    track.thumbUrl,
                ),
            )
            val artistPairs = track.artistsDetail
                .map { it.id to it.name }
                .filter { it.second.isNotBlank() }
                .ifEmpty {
                    track.artists.split(",").map { null to it.trim() }.filter { it.second.isNotBlank() }
                }
            if (artistPairs.isNotEmpty()) {
                db.delete("song_artists", "song_id = ?", arrayOf(track.id))
                artistPairs.forEachIndexed { pos, (artistId, artistName) ->
                    val av = ContentValues().apply {
                        put("song_id", track.id)
                        put("pos", pos)
                        put("artist_id", artistId)
                        put("name", artistName)
                    }
                    db.insert("song_artists", null, av)
                }
            }
            val pv = ContentValues().apply {
                put("song_id", track.id)
                put("account", account)
                put("started_ms", startedMs)
                put("utc_offset_min", offsetMin)
                put("heard_ms", 0L)
                if (lengthMs != null) put("length_ms", lengthMs) else putNull("length_ms")
                put("ended", "open")
                put("context", contextKind)
                put("context_id", contextId)
            }
            val rowId = db.insert("plays", null, pv)
            db.setTransactionSuccessful()
            rowId
        } finally {
            db.endTransaction()
        }
    }

    fun updateHeard(rowId: Long, heardMs: Long) = synchronized(dbLock) {
        if (rowId <= 0L) return@synchronized
        val db = writableDb()
        val cv = ContentValues().apply { put("heard_ms", heardMs.coerceAtLeast(0L)) }
        db.update("plays", cv, "id = ?", arrayOf(rowId.toString()))
        Unit
    }

    fun finishPlay(rowId: Long, heardMs: Long, ended: String) = synchronized(dbLock) {
        if (rowId <= 0L) return@synchronized
        val db = writableDb()
        if (heardMs <= 0L) {
            db.delete("plays", "id = ?", arrayOf(rowId.toString()))
            return@synchronized
        }
        val cv = ContentValues().apply {
            put("heard_ms", heardMs.coerceAtLeast(0L))
            put("ended", ended)
            put("ended_ms", System.currentTimeMillis())
        }
        db.update("plays", cv, "id = ?", arrayOf(rowId.toString()))
        Unit
    }

    fun dropPlay(rowId: Long) = synchronized(dbLock) {
        if (rowId <= 0L) return@synchronized
        val db = writableDb()
        db.delete("plays", "id = ?", arrayOf(rowId.toString()))
        Unit
    }

    fun summary(): ListeningHistorySummary = synchronized(dbLock) {
        val db = writableDb()
        var totalPlays = 0
        var countedPlays = 0
        var totalHeard = 0L
        val songIds = hashSetOf<String>()
        db.rawQuery("SELECT song_id, heard_ms, length_ms FROM plays", null).use { c ->
            while (c.moveToNext()) {
                val songId = c.getString(0)
                val heard = c.getLong(1).coerceAtLeast(0L)
                val lengthMs = if (c.isNull(2)) null else c.getLong(2)
                totalPlays++
                totalHeard += heard
                if (countsAsPlay(heard, lengthMs)) countedPlays++
                songIds.add(songId)
            }
        }
        ListeningHistorySummary(
            totalPlays = totalPlays,
            countedPlays = countedPlays,
            totalHeardMs = totalHeard,
            uniqueSongs = songIds.size,
        )
    }

    fun exportJsonLines(): Pair<Int, String> = synchronized(dbLock) {
        val db = writableDb()
        val artistsBySong = hashMapOf<String, MutableList<String>>()
        db.rawQuery("SELECT song_id, name FROM song_artists ORDER BY song_id, pos", null).use { ac ->
            while (ac.moveToNext()) {
                artistsBySong.getOrPut(ac.getString(0)) { mutableListOf() }.add(ac.getString(1))
            }
        }
        val sb = StringBuilder()
        var count = 0
        db.rawQuery(
            """
            SELECT p.started_ms, p.utc_offset_min, p.song_id, s.title, s.album,
                   p.heard_ms, p.length_ms, p.ended, p.context, p.context_id, p.account
            FROM plays p
            JOIN songs s ON s.id = p.song_id
            ORDER BY p.started_ms, p.id
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val songId = c.getString(2)
                val line = formatHistoryJsonLine(
                    startedMs = c.getLong(0),
                    utcOffsetMin = c.getInt(1),
                    videoId = songId,
                    title = c.getString(3),
                    artists = artistsBySong[songId].orEmpty(),
                    album = if (c.isNull(4)) null else c.getString(4),
                    heardMs = c.getLong(5),
                    lengthMs = if (c.isNull(6)) null else c.getLong(6),
                    ended = c.getString(7),
                    context = if (c.isNull(8)) null else c.getString(8),
                    contextId = if (c.isNull(9)) null else c.getString(9),
                    account = if (c.isNull(10)) null else c.getString(10),
                )
                sb.append(line).append('\n')
                count++
            }
        }
        count to sb.toString()
    }

    fun clear() = synchronized(dbLock) {
        val db = writableDb()
        db.beginTransactionNonExclusive()
        try {
            db.delete("plays", null, null)
            db.delete("song_artists", null, null)
            db.delete("songs", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        runCatching { db.execSQL("VACUUM") }
        Unit
    }

    private class HistoryDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, SCHEMA_VERSION) {
        override fun onConfigure(db: SQLiteDatabase) {
            db.enableWriteAheadLogging()
            db.setForeignKeyConstraintsEnabled(true)
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE songs (
                    id TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    album_id TEXT,
                    album TEXT,
                    length_ms INTEGER,
                    art TEXT
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE song_artists (
                    song_id TEXT NOT NULL REFERENCES songs(id) ON DELETE CASCADE,
                    pos INTEGER NOT NULL,
                    artist_id TEXT,
                    name TEXT NOT NULL,
                    PRIMARY KEY (song_id, pos)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE plays (
                    id INTEGER PRIMARY KEY,
                    song_id TEXT NOT NULL REFERENCES songs(id),
                    account TEXT,
                    started_ms INTEGER NOT NULL,
                    utc_offset_min INTEGER NOT NULL,
                    heard_ms INTEGER NOT NULL DEFAULT 0,
                    length_ms INTEGER,
                    ended TEXT NOT NULL DEFAULT 'open',
                    ended_ms INTEGER,
                    context TEXT,
                    context_id TEXT
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX plays_started ON plays(started_ms)")
            db.execSQL("CREATE INDEX plays_song ON plays(song_id)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Schema v1 only.
        }
    }

    companion object {
        private const val DB_NAME = "history.db"
        private const val SCHEMA_VERSION = 1
        private const val MIN_COUNTED_LEN_MS = 30_000L
        private const val ENOUGH_HEARD_MS = 240_000L
        private const val SKIP_THRESHOLD_MS = 30_000L

        @Volatile
        private var instance: ListeningHistoryStore? = null

        fun get(context: Context): ListeningHistoryStore =
            instance ?: synchronized(this) {
                instance ?: ListeningHistoryStore(context.applicationContext).also { instance = it }
            }

        /** Matches upstream `history::counts`: >= 30s song heard half or 4 min (or 4 min if unknown). */
        fun countsAsPlay(heardMs: Long, lengthMs: Long?): Boolean {
            val heard = heardMs.coerceAtLeast(0L)
            val len = lengthMs?.takeIf { it > 0L }
            return if (len != null) {
                len >= MIN_COUNTED_LEN_MS && heard >= minOf(len / 2L, ENOUGH_HEARD_MS)
            } else {
                heard >= ENOUGH_HEARD_MS
            }
        }

        /** Matches upstream `history::skipped`: changed within 30s of start. */
        fun isSkippedPlay(heardMs: Long, ended: String): Boolean =
            ended == "changed" && heardMs < SKIP_THRESHOLD_MS

        fun formatListeningDuration(totalMs: Long): String {
            val mins = (totalMs.coerceAtLeast(0L) / 60_000L).toInt()
            if (mins <= 0) return "< 1 min"
            val hours = mins / 60
            val rem = mins % 60
            return if (hours > 0) "${hours}h ${"%02d".format(rem)}m" else "$mins min"
        }

        private fun jsonQuote(value: String): String = buildString(value.length + 2) {
            append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\b' -> append("\\b")
                    '\u000C' -> append("\\f")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
                }
            }
            append('"')
        }

        private fun jsonNullableString(value: String?): String =
            if (value == null) "null" else jsonQuote(value)

        fun formatHistoryJsonLine(
            startedMs: Long,
            utcOffsetMin: Int,
            videoId: String,
            title: String,
            artists: List<String>,
            album: String?,
            heardMs: Long,
            lengthMs: Long?,
            ended: String,
            context: String? = null,
            contextId: String? = null,
            account: String? = null,
        ): String {
            val counted = countsAsPlay(heardMs, lengthMs)
            val skipped = isSkippedPlay(heardMs, ended)
            val artistsJson = artists.joinToString(prefix = "[", postfix = "]", separator = ",") { jsonQuote(it) }
            return buildString {
                append('{')
                append("\"started_ms\":").append(startedMs).append(',')
                append("\"utc_offset_min\":").append(utcOffsetMin).append(',')
                append("\"video_id\":").append(jsonQuote(videoId)).append(',')
                append("\"title\":").append(jsonQuote(title)).append(',')
                append("\"artists\":").append(artistsJson).append(',')
                append("\"album\":").append(jsonNullableString(album)).append(',')
                append("\"heard_ms\":").append(heardMs).append(',')
                append("\"length_ms\":").append(lengthMs?.toString() ?: "null").append(',')
                append("\"ended\":").append(jsonQuote(ended)).append(',')
                append("\"counted\":").append(counted).append(',')
                append("\"skipped\":").append(skipped).append(',')
                append("\"context\":").append(jsonNullableString(context)).append(',')
                append("\"context_id\":").append(jsonNullableString(contextId)).append(',')
                append("\"account\":").append(jsonNullableString(account))
                append('}')
            }
        }
    }
}
