package com.example.arahin.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** A registered account. [id] is the SQLite row id and the key every other table references. */
data class User(
    val id: Long,
    val name: String,
    val email: String,
    val createdAt: Long,
    /** The vehicle the account predicts fuel for; chosen at registration. */
    val vehicle: String = "",
)

/** One fill-up: what went in, what distance it covered, and the consumption that implies. */
data class FuelLog(
    val id: Long,
    val litres: Double,
    val km: Double,
    val kmPerLitre: Double,
    val createdAt: Long,
)

/** One completed navigation, kept so screen 16 shows trips the user actually made. */
data class Trip(
    val id: Long,
    val origin: String,
    val destination: String,
    val distance: String,
    val duration: String,
    val createdAt: Long,
)

/**
 * Password storage.
 *
 * Passwords are never stored as-is: PBKDF2-HMAC-SHA256 with a per-user random salt and 120k
 * iterations. The stored string carries its own parameters, so the iteration count can be raised
 * later without invalidating existing accounts.
 */
object Passwords {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = derive(password, salt, ITERATIONS)
        return "pbkdf2_sha256$$ITERATIONS$${b64(salt)}$${b64(derived)}"
    }

    /** Constant-time verify; malformed stored values fail closed instead of throwing. */
    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = decode64(parts[2]) ?: return false
        val expected = decode64(parts[3]) ?: return false
        val actual = derive(password, salt, iterations)
        if (actual.size != expected.size) return false
        var diff = 0
        for (i in actual.indices) diff = diff or (actual[i].toInt() xor expected[i].toInt())
        return diff == 0
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun b64(bytes: ByteArray) = encode64(bytes)

    // Standard base64, written out here so it behaves identically on the device and in JVM tests
    // (android.util.Base64 throws "not mocked" off-device).
    private val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    internal fun encode64(bytes: ByteArray): String {
        val sb = StringBuilder((bytes.size + 2) / 3 * 4)
        var i = 0
        while (i + 2 < bytes.size) {
            val n = (bytes[i].toInt() and 0xFF shl 16) or (bytes[i + 1].toInt() and 0xFF shl 8) or
                (bytes[i + 2].toInt() and 0xFF)
            sb.append(ALPHABET[n shr 18 and 63]).append(ALPHABET[n shr 12 and 63])
                .append(ALPHABET[n shr 6 and 63]).append(ALPHABET[n and 63])
            i += 3
        }
        val rest = bytes.size - i
        if (rest == 1) {
            val n = bytes[i].toInt() and 0xFF shl 16
            sb.append(ALPHABET[n shr 18 and 63]).append(ALPHABET[n shr 12 and 63]).append("==")
        } else if (rest == 2) {
            val n = (bytes[i].toInt() and 0xFF shl 16) or (bytes[i + 1].toInt() and 0xFF shl 8)
            sb.append(ALPHABET[n shr 18 and 63]).append(ALPHABET[n shr 12 and 63])
                .append(ALPHABET[n shr 6 and 63]).append("=")
        }
        return sb.toString()
    }

    internal fun decode64(text: String): ByteArray? {
        val clean = text.trim().trimEnd('=')
        if (clean.isEmpty()) return null
        val out = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            val value = ALPHABET.indexOf(ch)
            if (value < 0) return null
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write(buffer shr bits and 0xFF)
            }
        }
        return out.toByteArray()
    }
}

/** Form rules. Pure functions so the validation the UI shows is unit-tested, not hand-checked. */
object Auth {
    fun nameError(name: String): String? = when {
        name.isBlank() -> "Nama wajib diisi"
        name.trim().length < 3 -> "Nama minimal 3 karakter"
        else -> null
    }

    fun emailError(email: String): String? {
        val value = email.trim()
        if (value.isEmpty()) return "Email wajib diisi"
        val at = value.indexOf('@')
        val dot = value.lastIndexOf('.')
        return when {
            at <= 0 || dot <= at + 1 || dot == value.length - 1 -> "Format email tidak valid"
            value.contains(' ') -> "Email tidak boleh ada spasi"
            else -> null
        }
    }

    fun passwordError(password: String): String? = when {
        password.length < 8 -> "Kata sandi minimal 8 karakter"
        password.none { it.isDigit() } -> "Kata sandi harus ada angkanya"
        password.none { it.isLetter() } -> "Kata sandi harus ada hurufnya"
        else -> null
    }

    /** Login only needs shape checks — the database decides whether the account is real. */
    fun loginError(email: String, password: String): String? =
        emailError(email) ?: if (password.isEmpty()) "Kata sandi wajib diisi" else null

    /**
     * The screen the splash should hand over to. This is deliberately *after* the splash: returning
     * "01" here would navigate the splash to itself and the app would never leave it.
     */
    fun startRoute(onboardingDone: Boolean, loggedIn: Boolean): String = when {
        !onboardingDone -> "02A"   // first run: the intro
        !loggedIn -> "03"          // intro already seen, no remembered session
        else -> "04"               // straight into the app
    }
}

/**
 * The app database: accounts, saved places, search history, trips and small app-level state.
 *
 * Plain SQLite through [SQLiteOpenHelper] rather than Room: Room needs KSP codegen and there is no
 * KSP release for Kotlin 2.3.20 yet, so the build would break on a toolchain this new. The schema,
 * constraints and migrations here are ordinary SQL, and every call runs off the main thread.
 */
class ArahinDb(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                home TEXT NOT NULL DEFAULT '',
                office TEXT NOT NULL DEFAULT '',
                vehicle TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE saved_places (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                poi_id TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                UNIQUE (user_id, poi_id)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE search_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                query TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE trips (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                origin TEXT NOT NULL,
                destination TEXT NOT NULL,
                distance TEXT NOT NULL,
                duration TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE TABLE app_state (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        createFuelLogs(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v2 adds the vehicle chosen at registration. Adding a column keeps existing accounts and
        // their saved places intact, so an app update never wipes the user's data.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN vehicle TEXT NOT NULL DEFAULT ''")
        }
        // v3 adds the fill-up log: litres in, kilometres covered, and the consumption that implies.
        // The prediction stops being an assumption once the user has logged a fill-up.
        if (oldVersion < 3) {
            createFuelLogs(db)
        }
    }

    private fun createFuelLogs(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS fuel_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                vehicle TEXT NOT NULL DEFAULT '',
                litres REAL NOT NULL,
                km REAL NOT NULL,
                km_per_litre REAL NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    // ---------------------------------------------------------------- accounts

    /** @return the new row id, or null when the email is already taken. */
    fun createUser(name: String, email: String, password: String, vehicle: String = ""): Long? {
        val values = ContentValues().apply {
            put("name", name.trim())
            put("email", email.trim())
            put("password", Passwords.hash(password))
            put("created_at", System.currentTimeMillis())
            put("vehicle", vehicle.trim())
        }
        return try {
            writableDatabase.insertOrThrow("users", null, values)
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            null
        }
    }

    /** @return the account when the password matches, otherwise null. */
    fun authenticate(email: String, password: String): User? {
        val lookup = readableDatabase.rawQuery(
            "SELECT id, name, email, created_at, password, vehicle FROM users WHERE email = ? LIMIT 1",
            arrayOf(email.trim()),
        )
        lookup.use { cursor ->
            if (!cursor.moveToFirst()) return null
            val stored = cursor.getString(4)
            if (!Passwords.verify(password, stored)) return null
            return User(
                cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3),
                cursor.getString(5) ?: "",
            )
        }
    }

    fun userById(id: Long): User? =
        readableDatabase.rawQuery(
            "SELECT id, name, email, created_at, vehicle FROM users WHERE id = ? LIMIT 1",
            arrayOf(id.toString()),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                User(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3),
                    cursor.getString(4) ?: "",
                )
            } else null
        }

    fun updateUserLabels(userId: Long, home: String? = null, office: String? = null) {
        val values = ContentValues()
        home?.let { values.put("home", it) }
        office?.let { values.put("office", it) }
        if (values.size() > 0) {
            writableDatabase.update("users", values, "id = ?", arrayOf(userId.toString()))
        }
    }

    fun userLabel(userId: Long, column: String): String =
        readableDatabase.rawQuery(
            "SELECT $column FROM users WHERE id = ? LIMIT 1", arrayOf(userId.toString()),
        ).use { c -> if (c.moveToFirst()) c.getString(0) ?: "" else "" }

    // ------------------------------------------------------------ saved places

    fun isSaved(userId: Long?, poiId: String): Boolean {
        if (userId == null) return false
        return readableDatabase.rawQuery(
            "SELECT 1 FROM saved_places WHERE user_id = ? AND poi_id = ? LIMIT 1",
            arrayOf(userId.toString(), poiId),
        ).use { it.moveToFirst() }
    }

    fun savedIds(userId: Long?): Set<String> {
        if (userId == null) return emptySet()
        val ids = mutableSetOf<String>()
        readableDatabase.rawQuery(
            "SELECT poi_id FROM saved_places WHERE user_id = ?", arrayOf(userId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) ids.add(cursor.getString(0))
        }
        return ids
    }

    /** @return true when the place is now saved, false when it was removed. */
    fun toggleSaved(userId: Long, poiId: String): Boolean {
        if (isSaved(userId, poiId)) {
            writableDatabase.delete(
                "saved_places", "user_id = ? AND poi_id = ?", arrayOf(userId.toString(), poiId),
            )
            return false
        }
        writableDatabase.insertWithOnConflict(
            "saved_places", null,
            ContentValues().apply {
                put("user_id", userId)
                put("poi_id", poiId)
                put("created_at", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_IGNORE,
        )
        return true
    }

    // ---------------------------------------------------------- search history

    fun recordSearch(query: String) {
        val value = query.trim()
        if (value.length < 2) return
        writableDatabase.delete("search_history", "query = ?", arrayOf(value))
        writableDatabase.insert(
            "search_history", null,
            ContentValues().apply {
                put("query", value)
                put("created_at", System.currentTimeMillis())
            },
        )
        // keep the table small: recents only ever shows a handful
        writableDatabase.execSQL(
            "DELETE FROM search_history WHERE id NOT IN " +
                "(SELECT id FROM search_history ORDER BY created_at DESC LIMIT 30)",
        )
    }

    fun searchHistory(limit: Int = 8): List<String> {
        val out = ArrayList<String>(limit)
        readableDatabase.rawQuery(
            "SELECT query FROM search_history ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) out.add(cursor.getString(0))
        }
        return out
    }

    fun clearHistory() = writableDatabase.delete("search_history", null, null)

    // -------------------------------------------------------------------- trips

    fun addTrip(userId: Long?, origin: String, destination: String, distance: String, duration: String) {
        if (userId == null) return
        writableDatabase.insert(
            "trips", null,
            ContentValues().apply {
                put("user_id", userId)
                put("origin", origin)
                put("destination", destination)
                put("distance", distance)
                put("duration", duration)
                put("created_at", System.currentTimeMillis())
            },
        )
    }

    fun trips(userId: Long?, limit: Int = 20): List<Trip> {
        if (userId == null) return emptyList()
        val out = ArrayList<Trip>()
        readableDatabase.rawQuery(
            "SELECT id, origin, destination, distance, duration, created_at FROM trips " +
                "WHERE user_id = ? ORDER BY created_at DESC LIMIT ?",
            arrayOf(userId.toString(), limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                out.add(
                    Trip(
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getString(4), cursor.getLong(5),
                    ),
                )
            }
        }
        return out
    }

    fun deleteTrip(userId: Long?, tripId: Long) {
        if (userId == null) return
        writableDatabase.delete("trips", "id = ? AND user_id = ?", arrayOf(tripId.toString(), userId.toString()))
    }

    // --------------------------------------------------------------- fuel log

    /**
     * One fill-up. [km] is the distance ridden since the previous fill-up, so a single entry already
     * yields a consumption figure; impossible values are refused instead of polluting the average.
     *
     * @return the new row id, or null when the numbers are not usable.
     */
    fun addFuelLog(userId: Long, vehicle: String, litres: Double, km: Double): Long? {
        if (userId <= 0) return null
        if (litres <= 0.0 || km <= 0.0 || litres > 50.0 || km > 5000.0) return null
        return writableDatabase.insert(
            "fuel_logs", null,
            ContentValues().apply {
                put("user_id", userId)
                put("vehicle", vehicle)
                put("litres", litres)
                put("km", km)
                put("km_per_litre", km / litres)
                put("created_at", System.currentTimeMillis())
            },
        )
    }

    /** Fill-ups newest first. */
    fun fuelLogs(userId: Long?, limit: Int = 20): List<FuelLog> {
        if (userId == null || userId <= 0) return emptyList()
        val out = ArrayList<FuelLog>()
        readableDatabase.rawQuery(
            "SELECT id, litres, km, km_per_litre, created_at FROM fuel_logs " +
                "WHERE user_id = ? ORDER BY created_at DESC LIMIT ?",
            arrayOf(userId.toString(), limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                out.add(
                    FuelLog(
                        cursor.getLong(0), cursor.getDouble(1), cursor.getDouble(2),
                        cursor.getDouble(3), cursor.getLong(4),
                    ),
                )
            }
        }
        return out
    }

    /**
     * The user's own consumption: total distance over total litres — the way a fill-up calculation
     * actually works (it weights the big fill-ups instead of averaging ratios).
     *
     * @return null until at least one usable fill-up exists.
     */
    fun averageConsumption(userId: Long?): Double? {
        if (userId == null || userId <= 0) return null
        readableDatabase.rawQuery(
            "SELECT SUM(km), SUM(litres) FROM fuel_logs WHERE user_id = ? AND km > 0 AND litres > 0",
            arrayOf(userId.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val km = cursor.getDouble(0)
            val litres = cursor.getDouble(1)
            if (litres <= 0.0 || km <= 0.0) return null
            return km / litres
        }
    }

    fun deleteFuelLog(userId: Long, logId: Long) {
        writableDatabase.delete(
            "fuel_logs", "id = ? AND user_id = ?", arrayOf(logId.toString(), userId.toString()),
        )
    }

    // --------------------------------------------------------------- app state

    fun putState(key: String, value: String) {
        writableDatabase.insertWithOnConflict(
            "app_state", null,
            ContentValues().apply { put("key", key); put("value", value) },
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    fun state(key: String, default: String = ""): String =
        readableDatabase.rawQuery(
            "SELECT value FROM app_state WHERE key = ? LIMIT 1", arrayOf(key),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else default }

    fun count(table: String): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    companion object {
        const val DATABASE = "arahin.db"
        const val VERSION = 3
        const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
