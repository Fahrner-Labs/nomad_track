package com.fahrnerlabs.nomadtrack.viewmodel

import android.app.Application
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.backup.BackupGateway
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.backup.RestoreResult
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureAction
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureKind
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import java.io.FileNotFoundException
import java.io.IOException
import java.util.zip.ZipException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class RestoreViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val uri: Uri = Uri.parse("content://test/nomadtrack-backup-2026-12-15.zip")
    private val fileName = "nomadtrack-backup-2026-12-15.zip"
    private val exportedAt = Instant.parse("2026-12-15T10:00:00Z")
    private val firstCrossingAt = Instant.parse("2026-09-19T00:00:00Z")
    private val lastCrossingAt = Instant.parse("2026-12-03T00:00:00Z")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun inspection(): BackupInspection = BackupInspection(
        formatVersion = 9,
        supported = true,
        exportedAt = exportedAt,
        crossings = 17,
        staysDerived = 12,
        pings = 0,
        evidenceRows = 0,
        evidenceFilesPresent = 0,
        evidenceFilesMissing = 0,
        visas = 0,
        personalDocuments = 2,
        plannedTrips = 1,
        chainDays = 0,
        settingsIncluded = true,
        chain = null,
        firstCrossingAt = firstCrossingAt,
        lastCrossingAt = lastCrossingAt,
    )

    private fun result(
        stays: Int = 12,
        crossings: Int = 17,
        documents: Int = 2,
        trips: Int = 1,
    ) = RestoreResult(
        staysRestored = stays,
        evidenceRestored = 0,
        pingsRestored = 0,
        visasRestored = 0,
        visaEvidenceRestored = 0,
        personalDocumentsRestored = documents,
        personalDocumentEvidenceRestored = 0,
        crossingsRestored = crossings,
        plannedTripsRestored = trips,
    )

    private class FakeGateway(
        var inspectResult: Result<BackupInspection>,
        var importResult: Result<RestoreResult>,
    ) : BackupGateway {
        var inspectCalls = 0
        var importCalls = 0
        val inspectedUris = mutableListOf<Uri>()
        val importedUris = mutableListOf<Uri>()

        override suspend fun inspect(uri: Uri): Result<BackupInspection> {
            inspectCalls++
            inspectedUris += uri
            return inspectResult
        }

        override suspend fun import(uri: Uri): Result<RestoreResult> {
            importCalls++
            importedUris += uri
            return importResult
        }
    }

    private fun viewModel(
        gateway: FakeGateway,
        hasExistingData: Boolean = false,
    ) = RestoreViewModel(
        backup = gateway,
        userDataPresence = UserDataPresence { hasExistingData },
        fileNameOf = { fileName },
    )

    @Test
    fun `invalid backup lands on the invalid failure with the real error as technical details`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.failure(ZipException("zip END header not found")),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.INVALID, state.failure.kind)
        assertEquals(RestoreFailureAction.CHOOSE_ANOTHER_FILE, state.failure.action)
        assertEquals("java.util.zip.ZipException: zip END header not found", state.failure.technicalDetails)
        assertEquals(fileName, state.fileName)
        assertEquals(0, gateway.importCalls)
    }

    @Test
    fun `empty file is classified separately from an invalid archive`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.failure(ZipException("zip file is empty")),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.EMPTY_FILE, state.failure.kind)
        assertEquals(RestoreFailureAction.CHOOSE_ANOTHER_FILE, state.failure.action)
        assertTrue(state.failure.technicalDetails!!.contains("zip file is empty"))
    }

    @Test
    fun `unreadable file is classified as access and asks for the file again`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.failure(
                FileNotFoundException("content://test/backup.zip: open failed: ENOENT"),
            ),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.ACCESS, state.failure.kind)
        assertEquals(RestoreFailureAction.CHOOSE_FILE_AGAIN, state.failure.action)
        assertTrue(state.failure.technicalDetails!!.contains("FileNotFoundException"))
    }

    @Test
    fun `newer format lands on the newer failure with both format versions`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(
                inspection().copy(
                    formatVersion = 99,
                    supported = false,
                    failure = BackupFailure.UnsupportedFormat(
                        version = 99,
                        supportedVersion = 9,
                        technicalDetail = "Format v99 is newer than this app understands (up to v9)",
                    ),
                ),
            ),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.NEWER_FORMAT, state.failure.kind)
        assertEquals(99, state.failure.backupFormatVersion)
        assertEquals("Format v99 is newer than this app understands (up to v9)", state.failure.technicalDetails)
        assertEquals(RestoreFailureAction.CHOOSE_ANOTHER_FILE, state.failure.action)
    }

    @Test
    fun `backup with no records lands on no-data and has no technical details`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(
                inspection().copy(
                    staysDerived = 0,
                    crossings = 0,
                    pings = 0,
                    visas = 0,
                    personalDocuments = 0,
                    plannedTrips = 0,
                    evidenceRows = 0,
                    firstCrossingAt = null,
                    lastCrossingAt = null,
                ),
            ),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.NO_DATA, state.failure.kind)
        assertNull(state.failure.technicalDetails)
        assertEquals(RestoreFailureAction.CHOOSE_ANOTHER_FILE, state.failure.action)
    }

    @Test
    fun `summary follows the inspection and shows an empty database`() = runTest(dispatcher) {
        val inspected = inspection().copy(formatVersion = 8, settingsIncluded = false)
        val gateway = FakeGateway(
            inspectResult = Result.success(inspected),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway, hasExistingData = false)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Summary
        assertEquals(fileName, state.fileName)
        assertEquals(inspected, state.inspection)
        assertEquals(false, state.databaseNotEmpty)
        assertEquals(false, state.inspection.settingsIncluded)
        assertEquals(listOf(uri), gateway.inspectedUris)
    }

    @Test
    fun `non-empty database marks the summary for the stronger warning`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(inspection().copy(formatVersion = 9, settingsIncluded = true)),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway, hasExistingData = true)

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Summary
        assertEquals(true, state.databaseNotEmpty)
        assertEquals(true, state.inspection.settingsIncluded)
    }

    @Test
    fun `presence query failure assumes existing data so the destructive warning stays`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(inspection()),
            importResult = Result.success(result()),
        )
        val vm = RestoreViewModel(
            backup = gateway,
            userDataPresence = UserDataPresence { throw IllegalStateException("database is locked") },
            fileNameOf = { fileName },
        )

        vm.inspect(uri)

        val state = vm.state.value as RestoreUiState.Summary
        assertEquals(true, state.databaseNotEmpty)
    }

    @Test
    fun `cancellation while checking presence is not swallowed as an empty database`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(inspection()),
            importResult = Result.success(result()),
        )
        val vm = RestoreViewModel(
            backup = gateway,
            userDataPresence = UserDataPresence { throw CancellationException("cancelled") },
            fileNameOf = { fileName },
        )

        vm.inspect(uri)

        assertEquals(RestoreUiState.Checking(fileName), vm.state.value)
        assertEquals(0, gateway.inspectCalls)
    }

    @Test
    fun `confirm shows progress and done with the restored counts`() = runTest(dispatcher) {
        val inspected = inspection().copy(formatVersion = 9, settingsIncluded = true)
        val gateway = FakeGateway(
            inspectResult = Result.success(inspected),
            importResult = Result.success(result(stays = 12, crossings = 17, documents = 2, trips = 1)),
        )
        val vm = viewModel(gateway, hasExistingData = true)

        vm.inspect(uri)
        vm.confirm()

        val state = vm.state.value as RestoreUiState.Done
        assertEquals(fileName, state.fileName)
        assertEquals(inspected, state.inspection)
        assertEquals(12, state.counts.stays)
        assertEquals(17, state.counts.crossings)
        assertEquals(2, state.counts.documents)
        assertEquals(1, state.counts.trips)
        assertEquals(1, gateway.importCalls)
        assertEquals(listOf(uri), gateway.importedUris)
    }

    @Test
    fun `both entry conditions run the same inspect confirm restore flow`() = runTest(dispatcher) {
        fun runFlow(hasExistingData: Boolean): Pair<RestoreUiState, RestoreUiState> {
            val gateway = FakeGateway(
                inspectResult = Result.success(inspection()),
                importResult = Result.success(result()),
            )
            val vm = viewModel(gateway, hasExistingData = hasExistingData)
            vm.inspect(uri)
            val summary = vm.state.value
            vm.confirm()
            return summary to vm.state.value
        }

        val onboarding = runFlow(hasExistingData = false)
        val settings = runFlow(hasExistingData = true)

        assertTrue(onboarding.first is RestoreUiState.Summary)
        assertTrue(settings.first is RestoreUiState.Summary)
        assertEquals(
            (onboarding.first as RestoreUiState.Summary).inspection,
            (settings.first as RestoreUiState.Summary).inspection,
        )
        assertTrue(onboarding.second is RestoreUiState.Done)
        assertTrue(settings.second is RestoreUiState.Done)
    }

    @Test
    fun `the same instance restores the same uri on retry after a storage failure`() = runTest(dispatcher) {
        val inspected = inspection()
        val gateway = FakeGateway(
            inspectResult = Result.success(inspected),
            importResult = Result.failure(IOException("No space left on device (ENOSPC)")),
        )
        val vm = viewModel(gateway, hasExistingData = true)

        vm.inspect(uri)
        vm.confirm()

        val failed = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.STORAGE, failed.failure.kind)
        assertEquals(RestoreFailureAction.RETRY, failed.failure.action)
        assertEquals(true, failed.databaseNotEmpty)
        assertEquals("java.io.IOException: No space left on device (ENOSPC)", failed.failure.technicalDetails)

        gateway.importResult = Result.success(result())
        vm.retry()

        assertTrue(vm.state.value is RestoreUiState.Done)
        assertEquals(2, gateway.importCalls)
        assertEquals(1, gateway.inspectCalls)
    }

    @Test
    fun `unknown import failure is retryable and distinguishes from the other failures`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.success(inspection()),
            importResult = Result.failure(IllegalStateException("stay 14 references unknown crossing 31")),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)
        vm.confirm()

        val failed = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.UNKNOWN, failed.failure.kind)
        assertEquals(RestoreFailureAction.RETRY, failed.failure.action)
        assertEquals(
            "java.lang.IllegalStateException: stay 14 references unknown crossing 31",
            failed.failure.technicalDetails,
        )
    }

    @Test
    fun `storage failure during inspection can be retried on the same file`() = runTest(dispatcher) {
        val gateway = FakeGateway(
            inspectResult = Result.failure(IOException("No space left on device")),
            importResult = Result.success(result()),
        )
        val vm = viewModel(gateway)

        vm.inspect(uri)
        val failed = vm.state.value as RestoreUiState.Failed
        assertEquals(RestoreFailureKind.STORAGE, failed.failure.kind)

        gateway.inspectResult = Result.success(inspection())
        vm.retry()

        assertTrue(vm.state.value is RestoreUiState.Summary)
        assertEquals(2, gateway.inspectCalls)
        assertEquals(0, gateway.importCalls)
    }
}
