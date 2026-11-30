package com.example.animap.ui.report.flow

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.ConnectivityObserver
import com.example.animap.data.outbox.Factor
import com.example.animap.data.outbox.PendingReport
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.data.outbox.Severity
import com.example.animap.data.outbox.SyncState
import com.example.animap.data.outbox.suggestSeverity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class FlowStep { PHOTO, LOCATION, CONDITION, REVIEW }

sealed interface GpsStatus {
    data object Searching : GpsStatus
    data class Locked(val meters: Int) : GpsStatus
    data class Approx(val meters: Int?) : GpsStatus
    data object Unavailable : GpsStatus
}

data class ReportPhoto(val file: File, val bytes: Long)

data class ReportFlowState(
    val step: FlowStep = FlowStep.PHOTO,
    val photo: ReportPhoto? = null,
    val photoBusy: Boolean = false,
    val photoError: String? = null,
    val pin: GeoPoint = DEFAULT_PIN,
    val pinMoved: Boolean = false,
    val device: GeoPoint? = null,
    val gps: GpsStatus = GpsStatus.Searching,
    val addressNote: String = "",
    val addressEdited: Boolean = false,
    val recenterTick: Int = 0,
    val animal: AnimalKind = AnimalKind.DOG,
    val condition: Condition = Condition.INJURED,
    val factors: Set<Factor> = emptySet(),
    val severityOverride: Severity? = null,
    val description: String = "",
    val shareFirstName: Boolean = false,
    val online: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
    val submittedId: String? = null,
) {
    val suggestion get() = suggestSeverity(condition, factors)
    val severity get() = severityOverride ?: suggestion.severity
    val hasLocation get() = device != null || pinMoved
    val hasUnsavedInput get() = photo != null || pinMoved || factors.isNotEmpty() || description.isNotBlank() || addressEdited

    companion object { val DEFAULT_PIN = GeoPoint(13.9414, 121.6234) }
}

class ReportFlowViewModel(
    app: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(app) {

    private val outbox = ReportOutbox.get(app)
    private val location = LocationHelper(app)
    private val connectivity = ConnectivityObserver(app)

    private var draftId: String
        get() = savedState[KEY_DRAFT_ID] ?: UUID.randomUUID().toString().also { savedState[KEY_DRAFT_ID] = it }
        set(value) { savedState[KEY_DRAFT_ID] = value }

    private val _state = MutableStateFlow(restoreState(connectivity.isOnlineNow()))
    val state: StateFlow<ReportFlowState> = _state.asStateFlow()

    private var geocodeJob: Job? = null

    init {
        // Ensure draftId is persisted immediately
        draftId
        viewModelScope.launch { connectivity.isOnline.collect { on -> updateState { it.copy(online = on) } } }
        fetchLocation()
    }

    private fun restoreState(isOnline: Boolean): ReportFlowState {
        val restoredPhoto = savedState.get<String>(KEY_PHOTO_PATH)
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
            ?.let { ReportPhoto(it, it.length()) }

        val pinLat = savedState.get<Double>(KEY_PIN_LAT)
        val pinLng = savedState.get<Double>(KEY_PIN_LNG)
        val restoredPin = if (pinLat != null && pinLng != null) GeoPoint(pinLat, pinLng) else ReportFlowState.DEFAULT_PIN

        val restoredStep = savedState.get<String>(KEY_STEP)
            ?.let { runCatching { FlowStep.valueOf(it) }.getOrNull() }
            ?: FlowStep.PHOTO

        val restoredAnimal = savedState.get<String>(KEY_ANIMAL)
            ?.let { runCatching { AnimalKind.valueOf(it) }.getOrNull() }
            ?: AnimalKind.DOG

        val restoredCondition = savedState.get<String>(KEY_CONDITION)
            ?.let { runCatching { Condition.valueOf(it) }.getOrNull() }
            ?: Condition.INJURED

        val restoredFactors = savedState.get<ArrayList<String>>(KEY_FACTORS)
            ?.mapNotNull { runCatching { Factor.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: emptySet()

        val restoredSeverity = savedState.get<String>(KEY_SEVERITY_OVERRIDE)
            ?.let { runCatching { Severity.valueOf(it) }.getOrNull() }

        return ReportFlowState(
            step = restoredStep,
            photo = restoredPhoto,
            pin = restoredPin,
            pinMoved = savedState[KEY_PIN_MOVED] ?: false,
            addressNote = savedState[KEY_ADDRESS_NOTE] ?: "",
            addressEdited = savedState[KEY_ADDRESS_EDITED] ?: false,
            animal = restoredAnimal,
            condition = restoredCondition,
            factors = restoredFactors,
            severityOverride = restoredSeverity,
            description = savedState[KEY_DESCRIPTION] ?: "",
            shareFirstName = savedState[KEY_SHARE_NAME] ?: false,
            online = isOnline,
            submittedId = savedState[KEY_SUBMITTED_ID],
        )
    }

    private inline fun updateState(transform: (ReportFlowState) -> ReportFlowState) {
        _state.update { prev ->
            val next = transform(prev)
            savedState[KEY_STEP] = next.step.name
            savedState[KEY_PHOTO_PATH] = next.photo?.file?.absolutePath
            savedState[KEY_PIN_LAT] = next.pin.latitude
            savedState[KEY_PIN_LNG] = next.pin.longitude
            savedState[KEY_PIN_MOVED] = next.pinMoved
            savedState[KEY_ADDRESS_NOTE] = next.addressNote
            savedState[KEY_ADDRESS_EDITED] = next.addressEdited
            savedState[KEY_ANIMAL] = next.animal.name
            savedState[KEY_CONDITION] = next.condition.name
            savedState[KEY_FACTORS] = ArrayList(next.factors.map { it.name })
            savedState[KEY_SEVERITY_OVERRIDE] = next.severityOverride?.name
            savedState[KEY_DESCRIPTION] = next.description
            savedState[KEY_SHARE_NAME] = next.shareFirstName
            savedState[KEY_SUBMITTED_ID] = next.submittedId
            next
        }
    }

    // ---------- location ----------
    fun fetchLocation() {
        viewModelScope.launch {
            updateState { it.copy(gps = GpsStatus.Searching) }
            val loc = location.currentFix()
            if (loc == null) {
                updateState { it.copy(gps = GpsStatus.Unavailable) }
                return@launch
            }
            val point = GeoPoint(loc.latitude, loc.longitude)
            val meters = if (loc.hasAccuracy()) loc.accuracy.roundToInt() else null
            val status = if (meters != null && meters <= 100) {
                GpsStatus.Locked(meters)
            } else {
                GpsStatus.Approx(meters)
            }
            updateState { s ->
                s.copy(
                    device = point,
                    gps = status,
                    pin = if (s.pinMoved) s.pin else point,
                    recenterTick = if (s.pinMoved) s.recenterTick else s.recenterTick + 1,
                )
            }
            refreshAddress()
        }
    }

    fun onPinMoved(point: GeoPoint) {
        updateState { it.copy(pin = point, pinMoved = true) }
        refreshAddress()
    }

    fun recenterOnDevice() {
        val d = _state.value.device
        if (d == null) { fetchLocation(); return }
        updateState { it.copy(pin = d, pinMoved = false, recenterTick = it.recenterTick + 1) }
        refreshAddress()
    }

    fun onAddressChanged(text: String) = updateState { it.copy(addressNote = text.take(120), addressEdited = true) }

    private fun refreshAddress() {
        if (_state.value.addressEdited) return
        geocodeJob?.cancel()
        geocodeJob = viewModelScope.launch {
            delay(500)
            val s = _state.value
            val text = if (s.online) location.addressFor(s.pin.latitude, s.pin.longitude) else null
            updateState { cur -> if (cur.addressEdited) cur else cur.copy(addressNote = text ?: coordinateLabel(cur.pin)) }
        }
    }

    private fun coordinateLabel(p: GeoPoint) = String.format(Locale.US, "Pinned at %.4f, %.4f", p.latitude, p.longitude)

    // ---------- photo ----------
    fun addPhoto(source: Uri, tempToDelete: File? = null) {
        viewModelScope.launch {
            updateState { it.copy(photoBusy = true, photoError = null) }
            val out = outbox.newPhotoFile(draftId)
            try {
                val bytes = ImageCompressor.compress(getApplication(), source, out)
                _state.value.photo?.file?.delete()
                updateState { it.copy(photo = ReportPhoto(out, bytes), photoBusy = false) }
            } catch (e: CancellationException) {
                out.delete(); throw e
            } catch (e: Exception) {
                out.delete()
                updateState { it.copy(photoBusy = false, photoError = "Couldn't use that photo. Try another one.") }
            } finally {
                tempToDelete?.delete()
            }
        }
    }

    fun removePhoto() {
        _state.value.photo?.file?.delete()
        updateState { it.copy(photo = null, photoError = null) }
    }

    // ---------- condition ----------
    fun setAnimal(a: AnimalKind) = updateState { it.copy(animal = a) }
    fun setCondition(c: Condition) = updateState { it.copy(condition = c) }
    fun toggleFactor(f: Factor) = updateState { it.copy(factors = if (f in it.factors) it.factors - f else it.factors + f) }
    fun setSeverity(sev: Severity?) = updateState { s ->
        s.copy(severityOverride = if (sev == null || sev == s.suggestion.severity) null else sev)
    }

    // ---------- review ----------
    fun setDescription(text: String) = updateState { it.copy(description = text.take(MAX_DESCRIPTION)) }
    fun setShareFirstName(on: Boolean) = updateState { it.copy(shareFirstName = on) }

    // ---------- navigation ----------
    fun next() {
        val s = _state.value
        val target = when (s.step) {
            FlowStep.PHOTO -> FlowStep.LOCATION
            FlowStep.LOCATION -> if (s.hasLocation) FlowStep.CONDITION else return
            FlowStep.CONDITION -> FlowStep.REVIEW
            FlowStep.REVIEW -> return
        }
        updateState { it.copy(step = target, error = null) }
    }

    fun back() {
        val target = when (_state.value.step) {
            FlowStep.PHOTO -> return
            FlowStep.LOCATION -> FlowStep.PHOTO
            FlowStep.CONDITION -> FlowStep.LOCATION
            FlowStep.REVIEW -> FlowStep.CONDITION
        }
        updateState { it.copy(step = target, error = null) }
    }

    fun goTo(step: FlowStep) = updateState { it.copy(step = step) }

    // ---------- submit ----------
    fun submit() {
        val s = _state.value
        if (s.submitting || !s.hasLocation) return
        updateState { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            try {
                val user = FirebaseAuth.getInstance().currentUser
                val report = PendingReport(
                    id = draftId,
                    createdAt = System.currentTimeMillis(),
                    reporterUid = user?.uid,
                    reporterFirstName = user?.displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() },
                    animal = s.animal,
                    condition = s.condition,
                    factors = s.factors,
                    severity = s.severity,
                    suggestedSeverity = s.suggestion.severity,
                    description = s.description.trim(),
                    lat = s.pin.latitude,
                    lng = s.pin.longitude,
                    accuracyM = (s.gps as? GpsStatus.Locked)?.meters?.toFloat(),
                    addressNote = s.addressNote.trim().ifBlank { coordinateLabel(s.pin) },
                    shareFirstName = s.shareFirstName,
                    photoFileName = s.photo?.file?.name,
                    photoBytes = s.photo?.bytes ?: 0L,
                    photoUrl = null,
                    state = SyncState.PENDING,
                    attempts = 0,
                    lastError = null,
                    syncedAt = null,
                )
                outbox.enqueue(report)
                updateState { it.copy(submitting = false, submittedId = report.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState { it.copy(submitting = false, error = "Couldn't save the report on this phone. Check your storage and try again.") }
            }
        }
    }

    // ---------- outbox access ----------
    fun observeReport(id: String): Flow<PendingReport?> = outbox.observe(id)
    fun photoOf(report: PendingReport): File? = outbox.photoFile(report)
    fun syncNow() = outbox.syncNow()
    fun retry(id: String) { viewModelScope.launch { outbox.retry(id) } }

    fun discard() {
        _state.value.photo?.file?.delete()
        startNew()
    }

    fun startNew() {
        geocodeJob?.cancel()
        draftId = UUID.randomUUID().toString()
        val old = _state.value
        updateState {
            ReportFlowState(
                online = old.online,
                device = old.device,
                gps = old.gps,
                pin = old.device ?: ReportFlowState.DEFAULT_PIN,
                recenterTick = old.recenterTick + 1,
            )
        }
        if (old.device == null) fetchLocation() else refreshAddress()
    }

    private companion object {
        const val MAX_DESCRIPTION = 300
        const val KEY_DRAFT_ID = "draft_id"
        const val KEY_STEP = "step"
        const val KEY_PHOTO_PATH = "photo_path"
        const val KEY_PIN_LAT = "pin_lat"
        const val KEY_PIN_LNG = "pin_lng"
        const val KEY_PIN_MOVED = "pin_moved"
        const val KEY_ADDRESS_NOTE = "address_note"
        const val KEY_ADDRESS_EDITED = "address_edited"
        const val KEY_ANIMAL = "animal"
        const val KEY_CONDITION = "condition"
        const val KEY_FACTORS = "factors"
        const val KEY_SEVERITY_OVERRIDE = "severity_override"
        const val KEY_DESCRIPTION = "description"
        const val KEY_SHARE_NAME = "share_name"
        const val KEY_SUBMITTED_ID = "submitted_id"
    }
}