package com.example.animap.data.outbox

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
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
    private val stateLock = Mutex()
    private val uploadLock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _items = MutableStateFlow<List<PendingReport>>(load())

    val items: StateFlow<List<PendingReport>> = _items.asStateFlow()

    val pendingCount: Flow<Int> = items
        .map { list -> list.count { it.state != SyncState.SYNCED } }
        .distinctUntilChanged()

    init {
        registerValidatedNetworkCallback()
        if (_items.value.any { it.state == SyncState.PENDING }) {
            triggerImmediateAndBackgroundSync()
        }
    }

    fun newPhotoFile(draftId: String) = File(dir, "${draftId}_${System.currentTimeMillis()}.jpg")

    fun photoFile(report: PendingReport): File? =
        report.photoFileName?.let { File(dir, it) }?.takeIf { it.exists() && it.length() > 0L }

    fun observe(id: String): Flow<PendingReport?> =
        items.map { list -> list.firstOrNull { it.id == id } }.distinctUntilChanged()

    suspend fun enqueue(report: PendingReport) {
        withContext(NonCancellable) {
            stateLock.withLock {
                withContext(Dispatchers.IO) { write(report) }
                _items.value = _items.value.filterNot { it.id == report.id } + report
            }
        }
        triggerImmediateAndBackgroundSync()
    }

    suspend fun update(id: String, change: (PendingReport) -> PendingReport) {
        withContext(NonCancellable) {
            stateLock.withLock {
                val current = _items.value.firstOrNull { it.id == id } ?: return@withLock
                val next = change(current)
                withContext(Dispatchers.IO) { write(next) }
                _items.value = _items.value.map { if (it.id == id) next else it }
            }
        }
    }

    fun nextPending(skip: Set<String>, now: Long = System.currentTimeMillis()): PendingReport? =
        _items.value
            .filter { r ->
                r.id !in skip && (
                        r.state == SyncState.PENDING ||
                                (r.state == SyncState.SYNCING && (now - (r.syncingStartedAt ?: 0L)) > LEASE_TIMEOUT_MS)
                        )
            }
            .minByOrNull { it.createdAt }

    suspend fun retry(id: String) {
        update(id) {
            it.copy(
                state = SyncState.PENDING,
                attempts = 0,
                lastError = null,
                syncingStartedAt = null,
            )
        }
        triggerImmediateAndBackgroundSync()
    }

    suspend fun discard(id: String) {
        withContext(NonCancellable) {
            stateLock.withLock {
                val target = _items.value.firstOrNull { it.id == id }
                withContext(Dispatchers.IO) {
                    jsonFile(id).delete()
                    target?.photoFileName?.let { File(dir, it).delete() }
                }
                _items.value = _items.value.filterNot { it.id == id }
            }
        }
    }

    fun syncNow() {
        scope.launch {
            val now = System.currentTimeMillis()
            stateLock.withLock {
                val current = _items.value
                val reset = current.map { r ->
                    val staleSyncing = r.state == SyncState.SYNCING && (now - (r.syncingStartedAt ?: 0L)) > LEASE_TIMEOUT_MS
                    if (r.state == SyncState.FAILED || staleSyncing || (r.state == SyncState.PENDING && r.lastError != null)) {
                        r.copy(state = SyncState.PENDING, attempts = 0, lastError = null, syncingStartedAt = null)
                    } else {
                        r
                    }
                }
                reset.filter { it.state == SyncState.PENDING }.forEach { write(it) }
                _items.value = reset
            }
            triggerImmediateAndBackgroundSync()
        }
    }

    fun triggerImmediateAndBackgroundSync() {
        scheduleSync(replace = false)
        scope.launch {
            drainPendingQueue()
        }
    }

    suspend fun drainPendingQueue(): Boolean = uploadLock.withLock {
        SyncReportsWorker.processOutbox(appContext, this)
    }

    fun scheduleSync(replace: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<SyncReportsWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    private fun registerValidatedNetworkCallback() {
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                .build()
            cm.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (_items.value.any { it.state == SyncState.PENDING || it.state == SyncState.FAILED }) {
                        syncNow()
                    }
                }
            })
        }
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
        }.map {
            if (it.state == SyncState.SYNCING) it.copy(state = SyncState.PENDING, syncingStartedAt = null) else it
        }

        val keep = mutableListOf<PendingReport>()
        for (r in loaded) {
            val expired = r.state == SyncState.SYNCED && now - (r.syncedAt ?: r.createdAt) > RETENTION_MS
            if (expired) {
                jsonFile(r.id).delete()
                r.photoFileName?.let { File(dir, it).delete() }
            } else {
                keep += r
            }
        }
        val referenced = keep.mapNotNull { it.photoFileName }.toSet()
        dir.listFiles { f -> f.extension == "jpg" }.orEmpty().forEach { f ->
            if (f.name !in referenced && now - f.lastModified() > ORPHAN_MS) f.delete()
        }
        return keep.sortedBy { it.createdAt }
    }

    companion object {
        private const val UNIQUE_WORK = "sync_reports"
        private const val LEASE_TIMEOUT_MS = 60_000L
        private const val RETENTION_MS = 7L * 24 * 60 * 60 * 1000
        private const val ORPHAN_MS = 24L * 60 * 60 * 1000

        @Volatile private var instance: ReportOutbox? = null

        fun get(context: Context): ReportOutbox =
            instance ?: synchronized(this) {
                instance ?: ReportOutbox(context.applicationContext).also { instance = it }
            }
    }
}