package edu.ku.kupd.dailylog

import edu.ku.kupd.dailylog.data.LogRepository
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.PersistedAppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class LogRepositoryTest {
    @Test
    fun remembersOfficerVehicleMileageAndCheckboxesAcrossShifts() {
        val tempDir = Files.createTempDirectory("kupd_repo_test").toFile()
        try {
            val repo = LogRepository(tempDir)
            var state = PersistedAppState()

            state = repo.updateCurrentLog(
                state,
                state.currentLog.copy(
                    officerName = "Officer J. Doe",
                    esn = "5678",
                    vehicleNumber = "42",
                    beginningMileage = "50000",
                    endingMileage = "50120",
                    inspection = state.currentLog.inspection.copy(
                        headlights = PassFailChoice.PASS,
                        bwcVehicleInspection = true
                    )
                )
            )

            // Switch to vehicle 18, then back to 42 -> restores 42's mileage and checkboxes
            state = repo.selectVehicle(state, "18")
            state = repo.updateCurrentLog(
                state,
                state.currentLog.copy(
                    endingMileage = "88210",
                    inspection = state.currentLog.inspection.copy(headlights = PassFailChoice.FAIL)
                )
            )

            state = repo.selectVehicle(state, "42")
            assertEquals("50120", state.currentLog.beginningMileage)
            assertEquals(PassFailChoice.PASS, state.currentLog.inspection.headlights)
            assertTrue(state.currentLog.inspection.bwcVehicleInspection)

            // Reload from disk and start new shift
            val reloaded = repo.load()
            assertEquals("Officer J. Doe", reloaded.officerProfile.officerName)
            assertEquals("5678", reloaded.officerProfile.esn)

            val newShift = repo.startNewShift(reloaded)
            assertEquals("Officer J. Doe", newShift.currentLog.officerName)
            assertEquals("5678", newShift.currentLog.esn)
            assertEquals("42", newShift.currentLog.vehicleNumber)
            assertEquals("50120", newShift.currentLog.beginningMileage)
            assertEquals(PassFailChoice.PASS, newShift.currentLog.inspection.headlights)
            assertEquals(1, newShift.archivedLogs.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
