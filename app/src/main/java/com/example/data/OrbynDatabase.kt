package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

/**
 * Local SQLite database storing all user-authored ORBYN metadata:
 * Spaces, non-destructive Space file links, Space notes, Bookmarks,
 * mounted SAF folder URIs, chronological Activity log, and preferences.
 */
class OrbynDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE spaces (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                short_name TEXT NOT NULL,
                accent_kind TEXT NOT NULL,
                icon_key TEXT NOT NULL,
                tags_csv TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE space_links (
                space_id TEXT NOT NULL,
                item_id TEXT NOT NULL,
                linked_at INTEGER NOT NULL,
                PRIMARY KEY (space_id, item_id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE space_notes (
                id TEXT PRIMARY KEY,
                space_id TEXT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE bookmarks (
                item_id TEXT PRIMARY KEY,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE mounted_saf (
                uri_string TEXT PRIMARY KEY,
                display_name TEXT NOT NULL,
                added_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE activities (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                detail TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL,
                category TEXT NOT NULL,
                related_item_id TEXT,
                related_space_id TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE preferences (
                pref_key TEXT PRIMARY KEY,
                pref_value TEXT NOT NULL
            )
            """.trimIndent()
        )
        seedDefaultSpacesIfEmpty(db)
    }

    private fun seedDefaultSpacesIfEmpty(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            Triple("space_personal", "Personal", AccentKind.CYAN to "folder_shared"),
            Triple("space_projects", "Projects", AccentKind.VIOLET to "workspaces"),
            Triple("space_study", "Study Notes", AccentKind.COBALT to "school"),
        )
        defaults.forEachIndexed { idx, (id, name, style) ->
            val cv = ContentValues().apply {
                put("id", id)
                put("name", name)
                put("short_name", name)
                put("accent_kind", style.first.name)
                put("icon_key", style.second)
                put("tags_csv", when (id) {
                    "space_projects" -> "code,android,docs"
                    "space_study" -> "notes,pdf,research"
                    else -> "documents,offline"
                })
                put("created_at", now - idx * 1000L)
            }
            db.insert("spaces", null, cv)
        }
        val act = ContentValues().apply {
            put("id", newId("act"))
            put("title", "Initialized local ORBYN storage")
            put("detail", "SQLite index and scoped filesystem ready")
            put("timestamp_ms", now)
            put("category", ActivityCategory.INDEX.name)
        }
        db.insert("activities", null, act)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // Preferences
    fun getPref(key: String, default: String): String {
        readableDatabase.rawQuery(
            "SELECT pref_value FROM preferences WHERE pref_key = ?",
            arrayOf(key),
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else default
        }
    }

    fun setPref(key: String, value: String) {
        val cv = ContentValues().apply {
            put("pref_key", key)
            put("pref_value", value)
        }
        writableDatabase.insertWithOnConflict("preferences", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // Bookmarks
    fun loadBookmarks(): Set<String> {
        val out = mutableSetOf<String>()
        readableDatabase.rawQuery("SELECT item_id FROM bookmarks", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    fun toggleBookmark(itemId: String): Boolean {
        val currently = loadBookmarks().contains(itemId)
        if (currently) {
            writableDatabase.delete("bookmarks", "item_id = ?", arrayOf(itemId))
        } else {
            val cv = ContentValues().apply {
                put("item_id", itemId)
                put("created_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict("bookmarks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        return !currently
    }

    fun migrateItemId(oldId: String, newId: String) {
        if (oldId == newId) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE OR IGNORE space_links SET item_id = ? WHERE item_id = ?", arrayOf(newId, oldId))
            db.delete("space_links", "item_id = ?", arrayOf(oldId))
            db.execSQL("UPDATE OR IGNORE bookmarks SET item_id = ? WHERE item_id = ?", arrayOf(newId, oldId))
            db.delete("bookmarks", "item_id = ?", arrayOf(oldId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteItemReferences(itemId: String) {
        val db = writableDatabase
        db.delete("space_links", "item_id = ?", arrayOf(itemId))
        db.delete("bookmarks", "item_id = ?", arrayOf(itemId))
    }

    // Spaces
    fun loadSpaces(): List<OrbynSpace> {
        val linksBySpace = mutableMapOf<String, MutableList<String>>()
        readableDatabase.rawQuery("SELECT space_id, item_id FROM space_links ORDER BY linked_at DESC", null).use { c ->
            while (c.moveToNext()) {
                linksBySpace.getOrPut(c.getString(0)) { mutableListOf() }.add(c.getString(1))
            }
        }
        val notesBySpace = mutableMapOf<String, MutableList<SpaceNote>>()
        readableDatabase.rawQuery(
            "SELECT id, space_id, title, content, updated_at FROM space_notes ORDER BY updated_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val ts = c.getLong(4)
                val note = SpaceNote(
                    id = c.getString(0),
                    spaceId = c.getString(1),
                    title = c.getString(2),
                    content = c.getString(3),
                    updatedAtMillis = ts,
                    updatedLabel = OrbynFileEngine.formatRelativeTime(ts),
                )
                notesBySpace.getOrPut(note.spaceId) { mutableListOf() }.add(note)
            }
        }
        val out = mutableListOf<OrbynSpace>()
        readableDatabase.rawQuery(
            "SELECT id, name, short_name, accent_kind, icon_key, tags_csv FROM spaces ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val accent = runCatching { AccentKind.valueOf(c.getString(3)) }.getOrDefault(AccentKind.VIOLET)
                val tags = c.getString(5).split(",").map { it.trim() }.filter { it.isNotEmpty() }
                out.add(
                    OrbynSpace(
                        id = id,
                        name = c.getString(1),
                        shortName = c.getString(2),
                        accentKind = accent,
                        iconKey = c.getString(4),
                        tags = tags,
                        linkedItemIds = linksBySpace[id].orEmpty(),
                        notes = notesBySpace[id].orEmpty(),
                    )
                )
            }
        }
        return out
    }

    fun insertSpace(name: String, tags: List<String>, accent: AccentKind, iconKey: String = "workspaces"): String {
        val id = newId("space")
        val shortName = name.split(" ").take(2).joinToString(" ")
        val cv = ContentValues().apply {
            put("id", id)
            put("name", name)
            put("short_name", shortName)
            put("accent_kind", accent.name)
            put("icon_key", iconKey)
            put("tags_csv", tags.joinToString(","))
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("spaces", null, cv)
        return id
    }

    fun deleteSpace(spaceId: String) {
        val db = writableDatabase
        db.delete("space_links", "space_id = ?", arrayOf(spaceId))
        db.delete("space_notes", "space_id = ?", arrayOf(spaceId))
        db.delete("spaces", "id = ?", arrayOf(spaceId))
    }

    fun linkItemToSpace(spaceId: String, itemId: String) {
        val cv = ContentValues().apply {
            put("space_id", spaceId)
            put("item_id", itemId)
            put("linked_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("space_links", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun unlinkItemFromSpace(spaceId: String, itemId: String) {
        writableDatabase.delete("space_links", "space_id = ? AND item_id = ?", arrayOf(spaceId, itemId))
    }

    fun insertNote(spaceId: String, title: String, content: String): String {
        val id = newId("note")
        val cv = ContentValues().apply {
            put("id", id)
            put("space_id", spaceId)
            put("title", title)
            put("content", content)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insert("space_notes", null, cv)
        return id
    }

    fun deleteNote(noteId: String) {
        writableDatabase.delete("space_notes", "id = ?", arrayOf(noteId))
    }

    // SAF Mounted Folders
    fun loadMountedSaf(): List<MountedSafFolder> {
        val out = mutableListOf<MountedSafFolder>()
        readableDatabase.rawQuery(
            "SELECT uri_string, display_name, added_at FROM mounted_saf ORDER BY added_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out.add(MountedSafFolder(c.getString(0), c.getString(1), c.getLong(2)))
            }
        }
        return out
    }

    fun addMountedSaf(uriString: String, displayName: String) {
        val cv = ContentValues().apply {
            put("uri_string", uriString)
            put("display_name", displayName)
            put("added_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("mounted_saf", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removeMountedSaf(uriString: String) {
        writableDatabase.delete("mounted_saf", "uri_string = ?", arrayOf(uriString))
    }

    // Activities
    fun logActivity(
        title: String,
        detail: String,
        category: ActivityCategory,
        relatedItemId: String? = null,
        relatedSpaceId: String? = null,
    ) {
        val cv = ContentValues().apply {
            put("id", newId("act"))
            put("title", title)
            put("detail", detail)
            put("timestamp_ms", System.currentTimeMillis())
            put("category", category.name)
            if (relatedItemId != null) put("related_item_id", relatedItemId)
            if (relatedSpaceId != null) put("related_space_id", relatedSpaceId)
        }
        writableDatabase.insert("activities", null, cv)
        // Trim to last 150 events to keep DB compact
        writableDatabase.execSQL(
            "DELETE FROM activities WHERE id NOT IN (SELECT id FROM activities ORDER BY timestamp_ms DESC LIMIT 150)"
        )
    }

    fun loadActivities(): List<ActivityEntry> {
        val out = mutableListOf<ActivityEntry>()
        readableDatabase.rawQuery(
            "SELECT id, title, detail, timestamp_ms, category, related_item_id, related_space_id FROM activities ORDER BY timestamp_ms DESC LIMIT 100",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val ts = c.getLong(3)
                val cat = runCatching { ActivityCategory.valueOf(c.getString(4)) }.getOrDefault(ActivityCategory.EDITS)
                out.add(
                    ActivityEntry(
                        id = c.getString(0),
                        title = c.getString(1),
                        detail = c.getString(2),
                        timestampMillis = ts,
                        timestampLabel = OrbynFileEngine.formatRelativeTime(ts),
                        category = cat,
                        relatedItemId = if (c.isNull(5)) null else c.getString(5),
                        relatedSpaceId = if (c.isNull(6)) null else c.getString(6),
                    )
                )
            }
        }
        return out
    }

    fun clearActivities() {
        writableDatabase.delete("activities", null, null)
    }

    companion object {
        private const val DB_NAME = "orbyn_workspace.db"
        private const val DB_VERSION = 1
        const val PREF_DARK_THEME = "dark_theme"
        const val PREF_USER_NAME = "user_name"
        const val PREF_SHOW_HIDDEN = "show_hidden"

        fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }
}
