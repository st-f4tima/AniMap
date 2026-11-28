package com.example.animap.data.outbox

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class ReportOutbox private constructor(private val appContext: Context) {

    private val dir = File(appContext.filesDir, "outbox").apply { mkdirs() }
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _items = MutableStateFlow<List<PendingReport>>(emptyList())

    val items: StateFlow<List<PendingReport>> = _items.asStateFlow()

    /** Reports that are not yet on the server. */
    val pendingCount: Flow<Int> = items
        .map { list -> list.count { it.state != SyncState.SYNCED } }
        .distinctUntilChanged()

    init { _items.value = load() }

    fun newPhotoFile(draftId: String) = File(dir, "${draftId}_${System.currentTimeMillis()}.jpg")

    fun photoFile(report: PendingReport): File? =
        report.photoFileName?.let { File(dir, it) }?.takeIf { it.exists() }

    fun observe(id: String): Flow<PendingReport?> =
        items.map { list -> list.firstOrNull { it.id == id } }.distinctUntilChanged()

    suspend fun enqueue(report: PendingReport) {
        lock.withLock {
            withContext(Dispatchers.IO) { write(report) }
            _items.value = _items.value.filterNot { it.id == report.id } + report
        }
        scheduleSync()
    }

    suspend fun update(id: String, change: (PendingReport) -> PendingReport) {
        lock.withLock {
            val current = _items.value.firstOrNull { it.id == id } ?: return
            val next = change(current)
            withContext(Dispatchers.IO) { write(next) }
            _items.value = _items.value.map { if (it.id == id) next else it }
        }
    }

    fun nextPending(skip: Set<String>): PendingReport? =
        _items.value
            .filter { it.state == SyncState.PENDING && it.id !in skip }
            .minByOrNull { it.createdAt }

    /** Manual retry for a single report that gave up. */
    suspend fun retry(id: String) {
        update(id) { it.copy(state = SyncState.PENDING, attempts = 0, lastError = null) }
        scheduleSync(replace = true)
    }

    /** Thread-safe reset of any FAILED items back to PENDING, followed by an immediate WorkManager run. */
    fun syncNow() {
        scope.launch {
            lock.withLock {
                val current = _items.value
                if (current.any { it.state == SyncState.FAILED }) {
                    val reset = current.map {
                        if (it.state == SyncState.FAILED) {
                            it.copy(state = SyncState.PENDING, attempts = 0, lastError = null)
                        } else {
                            it
                        }
                    }
                    reset.filter { it.state == SyncState.PENDING }.forEach { write(it) }
                    _items.value = reset
                }
            }
            scheduleSync(replace = true)
        }
    }

    fun scheduleSync(replace: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<SyncReportsWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 20, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE,
            request,
        )
    }

    private fun jsonFile(id: String) = File(dir, "$id.json")

    private fun write(r: PendingReport) {
        val tmp = File(dir, "${r.id}.json.tmp")
        tmp.writeText(r.toJson().toString())
        if (!tmp.renameTo(jsonFile(r.id))) {
            jsonFile(r.id).writeText(r.toJson().toString())
            tmp.delete()
        }
    }

    private fun load(): List<PendingReport> {
        val now = System.currentTimeMillis()
        val loaded = dir.listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
            runCatching { PendingReport.fromJson(JSONObject(f.readText())) }.getOrNull()
        }.map { if (it.state == SyncState.SYNCING) it.copy(state = SyncState.PENDING) else it }

        val keep = mutableListOf<PendingReport>()
        for (r in loaded) {
            val expired = r.state == SyncState.SYNCED && now - (r.syncedAt ?: r.createdAt) > RETENTION_MS
            if (expired) {
                jsonFile(r.id).delete()
                r.photoFileName?.let { File(dir, it).delete() }
            } else keep += r
        }
        val referenced = keep.mapNotNull { it.photoFileName }.toSet()
        dir.listFiles { f -> f.extension == "jpg" }.orEmpty().forEach { f ->
            if (f.name !in referenced && now - f.lastModified() > ORPHAN_MS) f.delete()
        }
        return keep.sortedBy { it.createdAt }
    }

    companion object {
        private const val UNIQUE_WORK = "sync_reports"
        private const val RETENTION_MS = 7L * 24 * 60 * 60 * 1000
        private const val ORPHAN_MS = 24L * 60 * 60 * 1000

        @Volatile private var instance: ReportOutbox? = null

        fun get(context: Context): ReportOutbox =
            instance ?: synchronized(this) {
                instance ?: ReportOutbox(context.applicationContext).also { instance = it }
            }
    }
}