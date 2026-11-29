package edu.ku.kupd.dailylog.data

import edu.ku.kupd.dailylog.model.ContrabandCheckState
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.OfficerSavedProfile
import edu.ku.kupd.dailylog.model.PersistedAppState
import edu.ku.kupd.dailylog.model.VehicleInspectionState
import edu.ku.kupd.dailylog.model.VehicleSavedProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class LogRepository(private val filesDir: File) {
    private val stateFile = File(filesDir, "kupd_app_state.json")
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Synchronized
    fun load(): PersistedAppState {
        if (!stateFile.exists()) return PersistedAppState()
        return runCatching {
            val raw = stateFile.readText(Charsets.UTF_8)
            json.decodeFromString<PersistedAppState>(raw)
        }.getOrDefault(PersistedAppState())
    }

    @Synchronized
    fun save(state: PersistedAppState) {
        if (!filesDir.exists()) filesDir.mkdirs()
        val tmp = File(filesDir, "kupd_app_state.json.tmp")
        tmp.writeText(json.encodeToString(state), Charsets.UTF_8)
        if (!tmp.renameTo(stateFile)) {
            stateFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun updateCurrentLog(
        state: PersistedAppState,
        newLog: DailyLogDocument
    ): PersistedAppState {
        val stamped = newLog.copy(updatedAtEpochMs = System.currentTimeMillis())

        val oldOfficer = state.officerProfile
        val updatedOfficer = oldOfficer.copy(
            officerName = stamped.officerName.ifBlank { oldOfficer.officerName },
            esn = stamped.esn.ifBlank { oldOfficer.esn },
            defaultDistrict = stamped.district.ifBlank { oldOfficer.defaultDistrict },
            defaultShift = stamped.shift.ifBlank { oldOfficer.defaultShift },
            officerSignature = stamped.officerSignature.ifBlank { oldOfficer.officerSignature },
            savedLocations = mergeLocations(oldOfficer.savedLocations, stamped.calls.map { it.location })
        )

        val vehKey = normalizeVehicleKey(stamped.vehicleNumber)
        val updatedVehicles = state.savedVehicles.toMutableMap()
        if (vehKey.isNotEmpty()) {
            val existing = updatedVehicles[vehKey]
            val bestMileage = stamped.endingMileage.trim()
                .ifBlank { stamped.beginningMileage.trim() }
                .ifBlank { existing?.lastMileage.orEmpty() }
            updatedVehicles[vehKey] = VehicleSavedProfile(
                vehicleNumber = stamped.vehicleNumber.trim(),
                lastMileage = bestMileage,
                inspectionState = stamped.inspection,
                lastUsedEpochMs = System.currentTimeMillis()
            )
        }

        val updated = state.copy(
            officerProfile = updatedOfficer,
            savedVehicles = updatedVehicles,
            currentLog = stamped
        )
        save(updated)
        return updated
    }

    fun selectVehicle(
        state: PersistedAppState,
        vehicleNumber: String
    ): PersistedAppState {
        val trimmed = vehicleNumber.trim()
        val key = normalizeVehicleKey(trimmed)
        val previousKey = normalizeVehicleKey(state.currentLog.vehicleNumber)
        val previousSavedMileage = state.savedVehicles[previousKey]?.lastMileage

        val profile = state.savedVehicles[key]
        val currentBeg = state.currentLog.beginningMileage
        val shouldReplaceMileage = currentBeg.isBlank() ||
            (previousSavedMileage != null && currentBeg == previousSavedMileage)

        val nextBeginningMileage = if (profile != null && profile.lastMileage.isNotBlank() && shouldReplaceMileage) {
            profile.lastMileage
        } else if (profile != null && profile.lastMileage.isNotBlank() && key != previousKey) {
            profile.lastMileage
        } else {
            currentBeg
        }

        val nextInspection: VehicleInspectionState = profile?.inspectionState ?: state.currentLog.inspection
        val updatedLog = state.currentLog.copy(
            vehicleNumber = trimmed,
            beginningMileage = nextBeginningMileage,
            endingMileage = if (key != previousKey) "" else state.currentLog.endingMileage,
            inspection = nextInspection
        )
        return updateCurrentLog(state, updatedLog)
    }

    fun updateOfficerPreferences(
        state: PersistedAppState,
        transform: (OfficerSavedProfile) -> OfficerSavedProfile
    ): PersistedAppState {
        val updated = state.copy(officerProfile = transform(state.officerProfile))
        save(updated)
        return updated
    }

    fun startNewShift(state: PersistedAppState): PersistedAppState {
        val old = state.currentLog
        val hasContent = old.calls.isNotEmpty() ||
            old.endingMileage.isNotBlank() ||
            old.beginningMileage.isNotBlank() ||
            old.vehicleNumber.isNotBlank()

        val archived = if (hasContent) {
            (listOf(old) + state.archivedLogs).distinctBy { it.id }.take(90)
        } else {
            state.archivedLogs
        }

        val vehKey = normalizeVehicleKey(old.vehicleNumber)
        val savedVehicle = state.savedVehicles[vehKey]
        val nextBeginningMileage = old.endingMileage.trim()
            .ifBlank { savedVehicle?.lastMileage.orEmpty() }
            .ifBlank { old.beginningMileage.trim() }

        val nextInspection = savedVehicle?.inspectionState ?: old.inspection

        val freshLog = DailyLogDocument(
            id = UUID.randomUUID().toString(),
            date = DailyLogDocument.todayFormatted(),
            vehicleNumber = old.vehicleNumber.ifBlank { savedVehicle?.vehicleNumber.orEmpty() },
            district = old.district.ifBlank { state.officerProfile.defaultDistrict },
            shift = old.shift.ifBlank { state.officerProfile.defaultShift },
            officerName = old.officerName.ifBlank { state.officerProfile.officerName },
            esn = old.esn.ifBlank { state.officerProfile.esn },
            beginningMileage = nextBeginningMileage,
            endingMileage = "",
            inspection = nextInspection,
            contraband = ContrabandCheckState(),
            calls = emptyList(),
            manualCountOverrides = emptyMap(),
            officerSignature = old.officerSignature.ifBlank { state.officerProfile.officerSignature }.ifBlank { state.officerProfile.officerName },
            officerSignatureEsn = old.officerSignatureEsn.ifBlank { state.officerProfile.esn },
            sergeantSignature = "",
            sergeantEsn = "",
            commanderSignature = "",
            commanderEsn = ""
        )

        val updated = state.copy(
            currentLog = freshLog,
            archivedLogs = archived
        )
        save(updated)
        return updated
    }

    fun loadArchivedShiftIntoCurrent(
        state: PersistedAppState,
        archivedId: String
    ): PersistedAppState {
        val target = state.archivedLogs.firstOrNull { it.id == archivedId } ?: return state
        val remaining = state.archivedLogs.filterNot { it.id == archivedId }
        val updatedArchive = (listOf(state.currentLog) + remaining).distinctBy { it.id }.take(90)
        val updated = state.copy(
            currentLog = target.copy(updatedAtEpochMs = System.currentTimeMillis()),
            archivedLogs = updatedArchive
        )
        save(updated)
        return updated
    }

    private fun mergeLocations(existing: List<String>, newLocations: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        newLocations.map { it.trim() }.filter { it.isNotEmpty() }.forEach { seen.add(it) }
        existing.map { it.trim() }.filter { it.isNotEmpty() }.forEach { seen.add(it) }
        return seen.take(40)
    }

    companion object {
        fun normalizeVehicleKey(vehicleNumber: String): String =
            vehicleNumber.trim().uppercase()
    }
}
