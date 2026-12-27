package com.paper.thaleia.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.paper.thaleia.data.SecurePrefs
import net.zetetic.database.sqlcipher.SQLiteDatabase as SqlCipherDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.IOException

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_logs` ADD COLUMN `flowLevel` TEXT")
    }
}

private data class MigratedDayEntry(
    val date: Long,
    val isPeriodDay: Boolean,
    val flowLevel: String?,
    val symptoms: String,
    val note: String?,
)

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `day_entries` (
                `date` INTEGER NOT NULL,
                `isPeriodDay` INTEGER NOT NULL,
                `flowLevel` TEXT,
                `symptoms` TEXT NOT NULL,
                `note` TEXT,
                PRIMARY KEY(`date`)
            )
            """.trimIndent(),
        )

        val entries = linkedMapOf<Long, MigratedDayEntry>()

        db.query("SELECT `startDate`, `endDate` FROM `cycles`").use { cursor ->
            val startIndex = cursor.getColumnIndexOrThrow("startDate")
            val endIndex = cursor.getColumnIndexOrThrow("endDate")
            while (cursor.moveToNext()) {
                val start = cursor.getLong(startIndex)
                val end = if (cursor.isNull(endIndex)) start else cursor.getLong(endIndex)
                var day = start
                while (day <= end) {
                    entries[day] = MigratedDayEntry(
                        date = day,
                        isPeriodDay = true,
                        flowLevel = "medium",
                        symptoms = "",
                        note = null,
                    )
                    day += 1
                }
            }
        }

        db.query("SELECT `date`, `symptoms`, `note`, `flowLevel` FROM `day_logs`").use { cursor ->
            val dateIndex = cursor.getColumnIndexOrThrow("date")
            val symptomsIndex = cursor.getColumnIndexOrThrow("symptoms")
            val noteIndex = cursor.getColumnIndexOrThrow("note")
            val flowIndex = cursor.getColumnIndexOrThrow("flowLevel")
            while (cursor.moveToNext()) {
                val date = cursor.getLong(dateIndex)
                val existing = entries[date]
                val symptoms = if (cursor.isNull(symptomsIndex)) {
                    existing?.symptoms.orEmpty()
                } else {
                    cursor.getString(symptomsIndex)
                }
                val note = if (cursor.isNull(noteIndex)) {
                    existing?.note
                } else {
                    cursor.getString(noteIndex)
                }
                val flowLevel = if (cursor.isNull(flowIndex)) {
                    existing?.flowLevel
                } else {
                    cursor.getString(flowIndex)
                }
                entries[date] = MigratedDayEntry(
                    date = date,
                    isPeriodDay = existing?.isPeriodDay ?: false,
                    flowLevel = flowLevel,
                    symptoms = symptoms,
                    note = note,
                )
            }
        }

        entries.values.forEach { entry ->
            db.execSQL(
                """
                INSERT OR REPLACE INTO `day_entries`
                    (`date`, `isPeriodDay`, `flowLevel`, `symptoms`, `note`)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>(
                    entry.date,
                    if (entry.isPeriodDay) 1 else 0,
                    entry.flowLevel,
                    entry.symptoms,
                    entry.note,
                ),
            )
        }
    }
}

// Per-day entries hold all data, so the old tables can be dropped.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `cycles`")
        db.execSQL("DROP TABLE IF EXISTS `day_logs`")
    }
}

// Labels and weight are new day details; old symptom keys stay valid label keys.
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_entries` ADD COLUMN `weightKg` REAL")
    }
}

// User labels are stored by id, next to the built-in label keys.
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_entries` ADD COLUMN `customLabels` TEXT NOT NULL DEFAULT ''")
    }
}

// A day can be marked as a pregnancy day in addition to a period day.
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_entries` ADD COLUMN `isPregnancyDay` INTEGER NOT NULL DEFAULT 0")
    }
}

// Each profile keeps its own day entries. Existing rows belong to the default profile.
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `day_entries_new` (
                `profileId` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `isPeriodDay` INTEGER NOT NULL,
                `isPregnancyDay` INTEGER NOT NULL,
                `flowLevel` TEXT,
                `symptoms` TEXT NOT NULL,
                `note` TEXT,
                `weightKg` REAL,
                `customLabels` TEXT NOT NULL,
                PRIMARY KEY(`profileId`, `date`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `day_entries_new`
                (`profileId`, `date`, `isPeriodDay`, `isPregnancyDay`, `flowLevel`, `symptoms`, `note`, `weightKg`, `customLabels`)
            SELECT 'p1', `date`, `isPeriodDay`, `isPregnancyDay`, `flowLevel`, `symptoms`, `note`, `weightKg`, `customLabels`
            FROM `day_entries`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `day_entries`")
        db.execSQL("ALTER TABLE `day_entries_new` RENAME TO `day_entries`")
    }
}

@Database(
    entities = [DayEntry::class],
    version = 8,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ThaleiaDatabase : RoomDatabase() {
    abstract fun dayEntryDao(): DayEntryDao

    companion object {
        private const val DATABASE_NAME = "thaleia.db"

        @Volatile
        private var instance: ThaleiaDatabase? = null

        fun getInstance(context: Context): ThaleiaDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(context: Context): ThaleiaDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = SecurePrefs.databasePassphrase(context)
            migratePlaintextDatabaseIfNeeded(context, passphrase)
            repairMissingUserVersionIfNeeded(context, passphrase)
            return Room.databaseBuilder(
                context,
                ThaleiaDatabase::class.java,
                DATABASE_NAME,
            )
                .openHelperFactory(SupportOpenHelperFactory(passphrase.toByteArray(Charsets.UTF_8)))
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                )
                .build()
        }

        /**
         * Earlier versions stored a plaintext SQLite file. Export it into a new
         * SQLCipher file, then replace the old file and its journal files.
         */
        private fun migratePlaintextDatabaseIfNeeded(context: Context, passphrase: String) {
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            if (!dbFile.exists() || !isPlaintextSqlite(dbFile)) return
            // Keep journal files: recent rows can still be in the WAL until it is checkpointed.
            val encryptedFile = File(dbFile.parentFile, "$DATABASE_NAME.encrypted")
            deleteDatabaseFiles(encryptedFile)
            if (!encryptedFile.createNewFile()) {
                throw IOException("Could not create encrypted database file")
            }
            val database = try {
                SqlCipherDatabase.openDatabase(
                    dbFile.path,
                    "",
                    null,
                    SqlCipherDatabase.OPEN_READWRITE,
                    null,
                ) ?: throw IOException("Could not open plaintext database")
            } catch (e: Exception) {
                throw IOException("Could not open plaintext database for encryption", e)
            }
            try {
                database.rawExecSQL("PRAGMA wal_checkpoint(TRUNCATE);")
                val schemaVersion = readUserVersion(database)
                val escapedPath = encryptedFile.path.replace("'", "''")
                val escapedPassphrase = passphrase.replace("'", "''")
                database.rawExecSQL(
                    "ATTACH DATABASE '$escapedPath' AS encrypted KEY '$escapedPassphrase';",
                )
                database.rawExecSQL("SELECT sqlcipher_export('encrypted');")
                // sqlcipher_export does not copy PRAGMA user_version; Room needs it to migrate.
                if (schemaVersion > 0) {
                    database.rawExecSQL("PRAGMA encrypted.user_version = $schemaVersion;")
                }
                database.rawExecSQL("DETACH DATABASE encrypted;")
            } finally {
                database.close()
            }
            deleteSidecarFiles(encryptedFile)
            if (!encryptedFile.exists() || encryptedFile.length() <= 0L) {
                deleteDatabaseFiles(encryptedFile)
                throw IOException("Could not encrypt the database")
            }
            if (!encryptedFile.renameTo(dbFile)) {
                deleteDatabaseFiles(encryptedFile)
                throw IOException("Could not replace plaintext database")
            }
            deleteSidecarFiles(dbFile)
        }

        /**
         * Version 0.3.0 exported old databases without their user_version, so Room could
         * not open them. Restore the version from the tables that are present.
         */
        private fun repairMissingUserVersionIfNeeded(context: Context, passphrase: String) {
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            if (!dbFile.exists() || isPlaintextSqlite(dbFile)) return
            try {
                val database = SqlCipherDatabase.openDatabase(
                    dbFile.path,
                    passphrase,
                    null,
                    SqlCipherDatabase.OPEN_READWRITE,
                    null,
                ) ?: return
                try {
                    if (readUserVersion(database) != 0) return
                    val schemaVersion = inferSchemaVersion(database)
                    if (schemaVersion > 0) {
                        database.rawExecSQL("PRAGMA user_version = $schemaVersion;")
                    }
                } finally {
                    database.close()
                }
            } catch (_: Exception) {
                // Let Room report any remaining open error.
            }
        }

        private fun readUserVersion(database: SqlCipherDatabase): Int =
            database.rawQuery("PRAGMA user_version", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

        private fun inferSchemaVersion(database: SqlCipherDatabase): Int {
            if (hasColumn(database, "day_entries", "profileId")) return 8
            if (hasColumn(database, "day_entries", "isPregnancyDay")) return 7
            if (hasColumn(database, "day_entries", "customLabels")) return 6
            if (hasColumn(database, "day_entries", "weightKg")) return 5
            if (tableExists(database, "day_entries")) {
                return if (tableExists(database, "cycles") || tableExists(database, "day_logs")) 3 else 4
            }
            if (tableExists(database, "day_logs")) {
                return if (hasColumn(database, "day_logs", "flowLevel")) 2 else 1
            }
            return 0
        }

        private fun tableExists(database: SqlCipherDatabase, name: String): Boolean =
            database.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
                arrayOf(name),
            ).use { cursor -> cursor.moveToFirst() }

        private fun hasColumn(database: SqlCipherDatabase, table: String, column: String): Boolean =
            database.rawQuery("PRAGMA table_info(`$table`)", null).use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex < 0) return@use false
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == column) return@use true
                }
                false
            }

        private fun isPlaintextSqlite(file: File): Boolean {
            val header = ByteArray(16)
            val read = try {
                file.inputStream().use { it.read(header) }
            } catch (_: IOException) {
                return false
            }
            if (read != 16) return false
            val signature = "SQLite format 3".toByteArray(Charsets.US_ASCII)
            return header.copyOfRange(0, signature.size).contentEquals(signature) && header[15] == 0.toByte()
        }

        private fun deleteSidecarFiles(file: File) {
            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                File(file.path + suffix).delete()
            }
        }

        private fun deleteDatabaseFiles(file: File) {
            deleteSidecarFiles(file)
            file.delete()
        }
    }
}
