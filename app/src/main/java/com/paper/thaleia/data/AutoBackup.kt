package com.paper.thaleia.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.encodeDataExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.util.concurrent.TimeUnit

/** How often the app saves an encrypted local backup. Every day by default. */
enum class AutoBackupFrequency(val storageKey: String, val intervalDays: Int) {
    OFF("off", 0),
    DAILY("daily", 1),
    WEEKLY("weekly", 7),
    MONTHLY("monthly", 30);

    companion object {
        val DEFAULT = DAILY

        fun fromKey(key: String?): AutoBackupFrequency =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

/** Result of reading the local automatic backup. */
sealed interface AutoBackupReadResult {
    data object Missing : AutoBackupReadResult
    data object Unreadable : AutoBackupReadResult
    data class Success(val plain: String) : AutoBackupReadResult
}

/**
 * One encrypted backup kept in app-private storage.
 * It uses the same local key as the database, so it never leaves the app.
 */
class AutoBackupStore(private val directory: File) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, DIRECTORY_NAME))

    fun hasBackup(): Boolean = backupFile().isFile

    /** Last save time of the backup file, or null when there is no backup. */
    fun lastSavedAtMillis(): Long? {
        val file = backupFile()
        if (!file.isFile) return null
        return file.lastModified().takeIf { it > 0L }
    }

    fun save(plain: String, passphrase: String) {
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Could not create backup folder")
        }
        val encrypted = BackupCrypto.encrypt(plain, passphrase.toCharArray())
        val target = backupFile()
        val temp = File(directory, "$BACKUP_FILE_NAME.tmp")
        try {
            temp.writeText(encrypted, Charsets.UTF_8)
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            temp.delete()
            throw IOException("Could not save automatic backup", e)
        }
        removeOtherFiles(target)
        notifyChanged()
    }

    fun readLatest(passphrase: String): AutoBackupReadResult {
        val file = backupFile()
        if (!file.isFile) return AutoBackupReadResult.Missing
        val text = try {
            file.readText(Charsets.UTF_8)
        } catch (_: Exception) {
            return AutoBackupReadResult.Unreadable
        }
        return when (val result = BackupCrypto.decrypt(text, passphrase.toCharArray())) {
            is BackupCrypto.DecryptResult.Success -> AutoBackupReadResult.Success(result.plain)
            else -> AutoBackupReadResult.Unreadable
        }
    }

    fun deleteAll() {
        directory.listFiles()?.forEach { it.delete() }
        directory.delete()
        notifyChanged()
    }

    private fun backupFile(): File = File(directory, BACKUP_FILE_NAME)

    /** Removes older backup files and leftover temporary files. */
    private fun removeOtherFiles(current: File) {
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.name != current.name) file.delete()
        }
    }

    companion object {
        private const val DIRECTORY_NAME = "auto_backups"
        private const val BACKUP_FILE_NAME = "thaleia-auto-backup.thaleia"
        private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val changes: SharedFlow<Unit> = _changes.asSharedFlow()

        private fun notifyChanged() {
            _changes.tryEmit(Unit)
        }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val settingsStore = SettingsStore(applicationContext)
        if (settingsStore.loadAutoBackupFrequency() == AutoBackupFrequency.OFF) {
            return Result.success()
        }
        return try {
            val repository = CycleRepository(
                database = ThaleiaDatabase.getInstance(applicationContext),
                settingsStore = settingsStore,
            )
            val export = repository.exportData(Instant.now().toString())
            AutoBackupStore(applicationContext).save(
                plain = encodeDataExport(export),
                passphrase = SecurePrefs.databasePassphrase(applicationContext),
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}

object AutoBackupScheduler {
    const val WORK_NAME = "thaleia_auto_backup"

    /** Applies a new setting. The new delay starts now. */
    suspend fun apply(context: Context, frequency: AutoBackupFrequency) =
        enqueue(context, frequency, ExistingPeriodicWorkPolicy.UPDATE)

    /** Creates the schedule on app start only if it is missing, so the timer is not reset. */
    suspend fun ensureScheduled(context: Context, frequency: AutoBackupFrequency) =
        enqueue(context, frequency, ExistingPeriodicWorkPolicy.KEEP)

    private suspend fun enqueue(
        context: Context,
        frequency: AutoBackupFrequency,
        policy: ExistingPeriodicWorkPolicy,
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        withContext(Dispatchers.IO) {
            try {
                val operation = if (frequency == AutoBackupFrequency.OFF) {
                    workManager.cancelUniqueWork(WORK_NAME)
                } else {
                    val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
                        frequency.intervalDays.toLong(),
                        TimeUnit.DAYS,
                    ).build()
                    workManager.enqueueUniquePeriodicWork(WORK_NAME, policy, request)
                }
                operation.result.get()
            } catch (e: CancellationException) {
                throw e
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (_: Exception) {
            }
        }
    }
}
