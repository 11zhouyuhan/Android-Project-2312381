package ie.griffith.marioplan.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import ie.griffith.marioplan.R
import ie.griffith.marioplan.model.DayKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.model.currentDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

// Turns a calendar day into the text saved in the database.
fun DayKey.dateKey(): String = "$year-$month-$day"
// SQLite database that stores the quest list, so tasks survive closing the app.
class TaskDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    // Called once, the first time the database file is created: make the table and add the starter quests (on today).
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                    "id INTEGER PRIMARY KEY, " +
                    "title TEXT NOT NULL, " +
                    "time TEXT NOT NULL, " +
                    "monster TEXT NOT NULL, " +
                    "afternoon INTEGER NOT NULL, " +
                    "done INTEGER NOT NULL, " +
                    "image TEXT NOT NULL, " +
                    "date TEXT NOT NULL, " +
                    "hits INTEGER NOT NULL DEFAULT 0)"
        )
        val today = currentDay().dateKey()
        defaultQuests.forEach { db.insert(TABLE, null, toValues(it.copy(date = today))) }
    }

    // Called when DB_VERSION goes up: keep the saved tasks and only add what is new.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN hits INTEGER NOT NULL DEFAULT 0")
        }
    }

    // Reads every saved quest in the background, then hands the list
    // to onLoaded on the main thread.
    fun loadAll(onLoaded: (List<Quest>) -> Unit) {
        scope.launch {
            val list = queryAll()
            withContext(Dispatchers.Main) { onLoaded(list) }
        }
    }

    // The actual query. It must only be called on the database thread.
    private fun queryAll(): List<Quest> {
        val list = mutableListOf<Quest>()
        readableDatabase.query(TABLE, null, null, null, null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    Quest(
                        id = c.getInt(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        time = c.getString(c.getColumnIndexOrThrow("time")),
                        monster = c.getString(c.getColumnIndexOrThrow("monster")),
                        afternoon = c.getInt(c.getColumnIndexOrThrow("afternoon")) == 1,
                        done = c.getInt(c.getColumnIndexOrThrow("done")) == 1,
                        image = imageRes(c.getString(c.getColumnIndexOrThrow("image"))),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        hits = c.getInt(c.getColumnIndexOrThrow("hits"))
                    )
                )
            }
        }
        return list
    }

    // Saves a new quest.
    fun insert(quest: Quest) {
        scope.launch { writableDatabase.insert(TABLE, null, toValues(quest)) }
    }
    // Updates only the done flag of one quest.
    fun updateDone(id: Int, done: Boolean) {
        scope.launch {
            val values = ContentValues().apply { put("done", if (done) 1 else 0) }
            writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
        }
    }
    // Updates only the number of hits the monster of one quest has taken.
    fun updateHits(id: Int, hits: Int) {
        scope.launch {
            val values = ContentValues().apply { put("hits", hits) }
            writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
        }
    }

    // Turns a Quest into database columns.
    private fun toValues(q: Quest) = ContentValues().apply {
        put("id", q.id)
        put("title", q.title)
        put("time", q.time)
        put("monster", q.monster)
        put("afternoon", if (q.afternoon) 1 else 0)
        put("done", if (q.done) 1 else 0)
        put("image", imageName(q.image))
        put("date", q.date)
        put("hits", q.hits)
    }

    companion object {
        private const val DB_NAME = "marioplan.db"
        private const val DB_VERSION = 4
        private const val TABLE = "quests"
        // One background thread for all database work: operations run one after
        // another, in order, and are not canceled when a screen closes.
        private val scope = CoroutineScope(
            SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        )

        // Drawable ids can change between builds, so the database stores a name instead.
        private val images = mapOf(
            "monster_slime" to R.drawable.monster_slime,
            "monster_bat" to R.drawable.monster_bat,
            "monster_crab" to R.drawable.monster_crab,
            "monster_ghost" to R.drawable.monster_ghost,
            "monster_blob" to R.drawable.monster_blob,
            "monster_sprite" to R.drawable.monster_sprite
        )

        private fun imageName(res: Int) =
            images.entries.firstOrNull { it.value == res }?.key ?: "monster_sprite"

        private fun imageRes(name: String) =
            images[name] ?: R.drawable.monster_sprite

        // The five starter quests, inserted only when the database is first created.
        val defaultQuests = listOf(
            Quest(1, "Read 10 pages", "08:00", "Moss slime",
                afternoon = false, done = true, image = R.drawable.monster_slime),
            Quest(2, "Review lecture notes", "09:30", "Cloud bat",
                afternoon = false, done = true, image = R.drawable.monster_bat),
            Quest(3, "Drink 2L of water", "11:00", "Coral crab",
                afternoon = false, done = true, image = R.drawable.monster_crab),
            Quest(4, "Finish app wireframes", "14:00", "Mist ghost",
                afternoon = true, done = false, image = R.drawable.monster_ghost),
            Quest(5, "Walk for 20 minutes", "16:30", "Amber blob",
                afternoon = true, done = false, image = R.drawable.monster_blob)
        )
    }
}