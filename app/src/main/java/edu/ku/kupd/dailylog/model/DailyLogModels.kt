package edu.ku.kupd.dailylog.model

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Serializable
enum class PassFailChoice { UNSET, PASS, FAIL }

@Serializable
enum class YesNoChoice { UNSET, YES, NO }

@Serializable
enum class CleanDirtyChoice { UNSET, CLEAN, DIRTY }

@Serializable
enum class ConditionChoice { UNSET, OK, DAMAGED }

enum class CallTypeOption(val code: String, val label: String) {
    AA("AA", "Administrative Activity"),
    AC("AC", "Area Check"),
    CFS("CFS", "Call for Service"),
    INV("INV", "Investigation"),
    SA("SA", "Special Assignment"),
    TS("TS", "Traffic Stop"),
    PC("PC", "Pedestrian Check"),
    TRNG("TRNG", "Training");

    companion object {
        fun fromCode(code: String): CallTypeOption? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

enum class DispositionOption(val code: String, val label: String) {
    AQ("AQ", "Assisted / Answered Query"),
    CNCL("CNCL", "Canceled"),
    CIT("CIT", "Citation"),
    CTW("CTW", "Criminal Trespass Warning"),
    FIF("FIF", "Field Interview Form"),
    GOA("GOA", "Gone on Arrival"),
    HBO("HBO", "Handled by Officer"),
    HE("HE", "Handled by EMS / Other"),
    INTV("INTV", "Intervention"),
    RPT("RPT", "Report Taken"),
    SC("SC", "Security Check"),
    SDBY("SDBY", "Standby"),
    SE("SE", "Special Enforcement"),
    TOTA("TOTA", "Turned Over to Another Agency"),
    UE("UE", "Unfounded / Error"),
    WRN("WRN", "Warning");

    companion object {
        fun fromCode(code: String): DispositionOption? =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

@Serializable
data class VehicleInspectionState(
    // Table 4: Vehicle Condition
    val headlights: PassFailChoice = PassFailChoice.UNSET,
    val brakeLights: PassFailChoice = PassFailChoice.UNSET,
    val spotlight: PassFailChoice = PassFailChoice.UNSET,
    val emergencyLights: PassFailChoice = PassFailChoice.UNSET,
    val taillights: PassFailChoice = PassFailChoice.UNSET,
    val turnSignals: PassFailChoice = PassFailChoice.UNSET,
    val sirensHorn: PassFailChoice = PassFailChoice.UNSET,
    val inCarCamera: PassFailChoice = PassFailChoice.UNSET,
    val exteriorChecked: Boolean = false,
    val exteriorCleanliness: CleanDirtyChoice = CleanDirtyChoice.UNSET,
    val exteriorNewDamage: YesNoChoice = YesNoChoice.UNSET,
    val interiorChecked: Boolean = false,
    val interiorCleanliness: CleanDirtyChoice = CleanDirtyChoice.UNSET,
    val interiorNewDamage: YesNoChoice = YesNoChoice.UNSET,
    val repairRequest: Boolean = false,
    val describeNewDamage: String = "",
    val bwcVehicleInspection: Boolean = false,

    // Table 5: Weapons & Tactical
    val patrolRifle: YesNoChoice = YesNoChoice.UNSET,
    val doorRifleMag: YesNoChoice = YesNoChoice.UNSET,
    val goBag: YesNoChoice = YesNoChoice.UNSET,

    // Table 6: Equipment
    val fuelmanCard: YesNoChoice = YesNoChoice.UNSET,
    val flashlightCharger: YesNoChoice = YesNoChoice.UNSET,
    val snowBrushScraper: YesNoChoice = YesNoChoice.UNSET,
    val fireExtinguisher: YesNoChoice = YesNoChoice.UNSET,
    val summonsBook: YesNoChoice = YesNoChoice.UNSET,
    val ezCutters: YesNoChoice = YesNoChoice.UNSET,
    val roadCones: YesNoChoice = YesNoChoice.UNSET,
    val roadConesCount: String = "",
    val blankFormsBinder: YesNoChoice = YesNoChoice.UNSET,
    val measurement: YesNoChoice = YesNoChoice.UNSET,
    val aed: YesNoChoice = YesNoChoice.UNSET,
    val barrierTape: YesNoChoice = YesNoChoice.UNSET,
    val glassBreaker: YesNoChoice = YesNoChoice.UNSET,
    val firstAidKit: YesNoChoice = YesNoChoice.UNSET,
    val latentPrintKit: YesNoChoice = YesNoChoice.UNSET,
    val mdcNumber: String = "",
    val mdcPresent: YesNoChoice = YesNoChoice.UNSET,
    val mdcCondition: ConditionChoice = ConditionChoice.UNSET,

    // Table 7: Radar
    val radarUnit: YesNoChoice = YesNoChoice.UNSET,
    val radarCondition: ConditionChoice = ConditionChoice.UNSET,
    val radarForks: YesNoChoice = YesNoChoice.UNSET,
    val radarFunctionCheck: YesNoChoice = YesNoChoice.UNSET
) {
    fun standardAllPass(): VehicleInspectionState = copy(
        headlights = PassFailChoice.PASS,
        brakeLights = PassFailChoice.PASS,
        spotlight = PassFailChoice.PASS,
        emergencyLights = PassFailChoice.PASS,
        taillights = PassFailChoice.PASS,
        turnSignals = PassFailChoice.PASS,
        sirensHorn = PassFailChoice.PASS,
        inCarCamera = PassFailChoice.PASS,
        exteriorChecked = true,
        exteriorCleanliness = CleanDirtyChoice.CLEAN,
        exteriorNewDamage = YesNoChoice.NO,
        interiorChecked = true,
        interiorCleanliness = CleanDirtyChoice.CLEAN,
        interiorNewDamage = YesNoChoice.NO,
        repairRequest = false,
        patrolRifle = YesNoChoice.YES,
        doorRifleMag = YesNoChoice.YES,
        goBag = YesNoChoice.YES,
        fuelmanCard = YesNoChoice.YES,
        flashlightCharger = YesNoChoice.YES,
        snowBrushScraper = YesNoChoice.YES,
        fireExtinguisher = YesNoChoice.YES,
        summonsBook = YesNoChoice.YES,
        ezCutters = YesNoChoice.YES,
        roadCones = YesNoChoice.YES,
        blankFormsBinder = YesNoChoice.YES,
        measurement = YesNoChoice.YES,
        aed = YesNoChoice.YES,
        barrierTape = YesNoChoice.YES,
        glassBreaker = YesNoChoice.YES,
        firstAidKit = YesNoChoice.YES,
        latentPrintKit = YesNoChoice.YES,
        mdcPresent = YesNoChoice.YES,
        mdcCondition = ConditionChoice.OK,
        radarUnit = YesNoChoice.YES,
        radarCondition = ConditionChoice.OK,
        radarForks = YesNoChoice.YES,
        radarFunctionCheck = YesNoChoice.YES
    )
}

@Serializable
data class ContrabandCheckState(
    val beginningShift: YesNoChoice = YesNoChoice.UNSET,
    val beforeTransport1: YesNoChoice = YesNoChoice.UNSET,
    val afterTransport1: YesNoChoice = YesNoChoice.UNSET,
    val beforeTransport2: YesNoChoice = YesNoChoice.UNSET,
    val afterTransport2: YesNoChoice = YesNoChoice.UNSET,
    val endingShift: YesNoChoice = YesNoChoice.UNSET
)

@Serializable
data class CallEntry(
    val id: String = UUID.randomUUID().toString(),
    val timeIn: String = "",
    val timeOut: String = "",
    val callType: String = "",
    val calledOutAs: String = "",
    val location: String = "",
    val person: String = "",
    val description: String = "",
    val dispositionCode: String = "",
    val howHandled: String = ""
) {
    fun formattedActivityDescription(): String {
        val headerParts = listOfNotNull(
            location.trim().takeIf { it.isNotEmpty() },
            calledOutAs.trim().takeIf { it.isNotEmpty() }
        )
        val header = headerParts.joinToString(" — ")
        val tailParts = mutableListOf<String>()
        if (header.isNotEmpty()) tailParts.add(header)
        person.trim().takeIf { it.isNotEmpty() }?.let { tailParts.add("Person: $it") }
        description.trim().takeIf { it.isNotEmpty() }?.let { tailParts.add(it) }
        howHandled.trim().takeIf { it.isNotEmpty() }?.let { tailParts.add("Handled: $it") }
        return tailParts.joinToString(" | ")
    }
}

@Serializable
data class ActivitySummaryCounts(
    val cfs: Int = 0,
    val rpt: Int = 0,
    val tsPed: Int = 0,
    val brt: Int = 0,
    val aa: Int = 0,
    val ar: Int = 0,
    val ctw: Int = 0,
    val elopement: Int = 0,
    val ac: Int = 0
) {
    companion object {
        const val KEY_CFS = "cfs"
        const val KEY_RPT = "rpt"
        const val KEY_TS_PED = "tsPed"
        const val KEY_BRT = "brt"
        const val KEY_AA = "aa"
        const val KEY_AR = "ar"
        const val KEY_CTW = "ctw"
        const val KEY_ELOPEMENT = "elopement"
        const val KEY_AC = "ac"

        fun compute(calls: List<CallEntry>, overrides: Map<String, Int>): ActivitySummaryCounts {
            val autoCfs = calls.count { it.callType.equals("CFS", ignoreCase = true) }
            val autoRpt = calls.count { it.dispositionCode.equals("RPT", ignoreCase = true) }
            val autoTsPed = calls.count {
                it.callType.equals("TS", ignoreCase = true) ||
                    it.callType.equals("PC", ignoreCase = true)
            }
            val autoAa = calls.count { it.callType.equals("AA", ignoreCase = true) }
            val autoCtw = calls.count { it.dispositionCode.equals("CTW", ignoreCase = true) }
            val autoAc = calls.count { it.callType.equals("AC", ignoreCase = true) }

            return ActivitySummaryCounts(
                cfs = (autoCfs + (overrides[KEY_CFS] ?: 0)).coerceAtLeast(0),
                rpt = (autoRpt + (overrides[KEY_RPT] ?: 0)).coerceAtLeast(0),
                tsPed = (autoTsPed + (overrides[KEY_TS_PED] ?: 0)).coerceAtLeast(0),
                brt = (overrides[KEY_BRT] ?: 0).coerceAtLeast(0),
                aa = (autoAa + (overrides[KEY_AA] ?: 0)).coerceAtLeast(0),
                ar = (overrides[KEY_AR] ?: 0).coerceAtLeast(0),
                ctw = (autoCtw + (overrides[KEY_CTW] ?: 0)).coerceAtLeast(0),
                elopement = (overrides[KEY_ELOPEMENT] ?: 0).coerceAtLeast(0),
                ac = (autoAc + (overrides[KEY_AC] ?: 0)).coerceAtLeast(0)
            )
        }
    }
}

@Serializable
data class VehicleSavedProfile(
    val vehicleNumber: String,
    val lastMileage: String = "",
    val inspectionState: VehicleInspectionState = VehicleInspectionState(),
    val lastUsedEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class OfficerSavedProfile(
    val officerName: String = "",
    val esn: String = "",
    val defaultDistrict: String = "",
    val defaultShift: String = "",
    val officerSignature: String = "",
    val defaultRecipientEmail: String = "",
    val savedLocations: List<String> = emptyList(),
    val darkModePreference: Boolean? = null
)

@Serializable
data class DailyLogDocument(
    val id: String = UUID.randomUUID().toString(),
    val date: String = todayFormatted(),
    val vehicleNumber: String = "",
    val district: String = "",
    val shift: String = "",
    val officerName: String = "",
    val esn: String = "",
    val beginningMileage: String = "",
    val endingMileage: String = "",
    val inspection: VehicleInspectionState = VehicleInspectionState(),
    val contraband: ContrabandCheckState = ContrabandCheckState(),
    val calls: List<CallEntry> = emptyList(),
    val manualCountOverrides: Map<String, Int> = emptyMap(),
    val officerSignature: String = "",
    val officerSignatureEsn: String = "",
    val sergeantSignature: String = "",
    val sergeantEsn: String = "",
    val commanderSignature: String = "",
    val commanderEsn: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun computedCounts(): ActivitySummaryCounts =
        ActivitySummaryCounts.compute(calls, manualCountOverrides)

    companion object {
        fun todayFormatted(): String =
            SimpleDateFormat("MM/dd/yyyy", Locale.US).format(Date())

        fun nowMilitary(): String =
            SimpleDateFormat("HHmm", Locale.US).format(Date())
    }
}

@Serializable
data class PersistedAppState(
    val officerProfile: OfficerSavedProfile = OfficerSavedProfile(),
    val savedVehicles: Map<String, VehicleSavedProfile> = emptyMap(),
    val currentLog: DailyLogDocument = DailyLogDocument(),
    val archivedLogs: List<DailyLogDocument> = emptyList()
)
