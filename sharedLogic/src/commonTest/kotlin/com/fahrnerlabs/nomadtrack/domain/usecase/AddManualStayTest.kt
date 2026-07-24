package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class AddManualStayTest {

    private val entry = Instant.parse("2026-03-10T12:00:00Z")
    private val exit = Instant.parse("2026-03-20T12:00:00Z")

    @Test
    fun rejectsExitBeforeEntry() = runTest {
        val repo = RecordingRepo(openStay = null)
        val result = AddManualStayUseCase(repo)("DE", exit, entry, notes = null)
        assertTrue(result.isFailure)
        assertEquals(emptyList(), repo.calls)
    }

    @Test
    fun closedStayInsertsWithNotes() = runTest {
        val repo = RecordingRepo(openStay = null)
        val result = AddManualStayUseCase(repo)("DE", entry, exit, notes = "visa run")
        assertTrue(result.isSuccess)
        assertEquals(listOf("insertClosedStay(DE, notes=visa run)"), repo.calls)
    }

    @Test
    fun openStayInsertsWhenNothingIsOpen() = runTest {
        val repo = RecordingRepo(openStay = null)
        AddManualStayUseCase(repo)("TH", entry, exitAt = null, notes = null)
        assertEquals(listOf("getCurrent", "insertOpenStay(TH, notes=null)"), repo.calls)
    }

    @Test
    fun sameCountryEarlierEntryExtendsTheOpenStay() = runTest {
        val open = stay("TH", entryAt = exit)
        val repo = RecordingRepo(openStay = open)
        AddManualStayUseCase(repo)("TH", entry, exitAt = null, notes = "beach")
        assertEquals(listOf("getCurrent", "updateStay(1, TH, notes=beach)"), repo.calls)
    }

    @Test
    fun sameCountryLaterEntryIsANoOp() = runTest {
        val open = stay("TH", entryAt = entry)
        val repo = RecordingRepo(openStay = open)
        val result = AddManualStayUseCase(repo)("TH", exit, exitAt = null, notes = null)
        assertTrue(result.isSuccess)
        assertEquals(listOf("getCurrent"), repo.calls, "the open stay already covers it")
    }

    @Test
    fun differentCountryOpenStayIsRefused() = runTest {
        // This is exactly the guard the Overview gap-fill path was missing —
        // it created a second parallel open stay (review §4.3).
        val open = stay("TH", entryAt = entry)
        val repo = RecordingRepo(openStay = open)
        val result = AddManualStayUseCase(repo)("DE", exit, exitAt = null, notes = null)
        assertTrue(result.isFailure)
        assertEquals(listOf("getCurrent"), repo.calls, "no insert may happen")
    }

    private fun stay(country: String, entryAt: Instant): CountryStay = CountryStay(
        id = 1,
        countryCode = country,
        entryAt = entryAt,
        exitAt = null,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.MEDIUM,
        notes = null,
        source = StaySource.AUTO,
    )

    private class RecordingRepo(private val openStay: CountryStay?) : CountryStayRepository {
        val calls = mutableListOf<String>()

        override suspend fun getCurrent(): CountryStay? {
            calls += "getCurrent"
            return openStay
        }

        override suspend fun insertOpenStay(
            countryCode: String,
            entryAt: Instant,
            entryLat: Double?,
            entryLng: Double?,
            confidence: StayConfidence,
            source: StaySource,
            notes: String?,
        ): Long {
            calls += "insertOpenStay($countryCode, notes=$notes)"
            return 42
        }

        @Suppress("LongParameterList")
        override suspend fun insertClosedStay(
            countryCode: String,
            entryAt: Instant,
            exitAt: Instant,
            entryLat: Double?,
            entryLng: Double?,
            exitLat: Double?,
            exitLng: Double?,
            confidence: StayConfidence,
            source: StaySource,
            notes: String?,
        ): Long {
            calls += "insertClosedStay($countryCode, notes=$notes)"
            return 43
        }

        override suspend fun updateStay(
            id: Long,
            countryCode: String,
            entryAt: Instant,
            exitAt: Instant?,
            confidence: StayConfidence,
            notes: String?,
        ) {
            calls += "updateStay($id, $countryCode, notes=$notes)"
        }

        override fun observeAll(): Flow<List<CountryStay>> = flowOf(emptyList())
        override fun observeCurrent(): Flow<CountryStay?> = flowOf(null)
        override suspend fun getAll(): List<CountryStay> = emptyList()
        override suspend fun getById(id: Long): CountryStay? = null
        override suspend fun count(): Long = 0
        override suspend fun deleteAll() = error("not used")
        override suspend fun deleteById(id: Long) = error("not used")
        override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) =
            error("not used")
        override suspend fun splitStay(id: Long, atInstant: Instant): Long = error("not used")
        override suspend fun mergeStays(firstId: Long, secondId: Long): Long = error("not used")
    }
}
