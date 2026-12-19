package com.fahrnerlabs.nomadtrack.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class StaysViewModelTest {

    private val context = RuntimeEnvironment.getApplication()
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-16T12:00:00Z")
    }
    private lateinit var database: InMemoryDatabase
    private lateinit var stays: SqlDelightCountryStayRepository
    private lateinit var pings: SqlDelightLocationPingRepository
    private lateinit var evidence: SqlDelightEvidenceRepository
    private var viewModel: StaysViewModel? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = InMemoryDatabase(context)
        val db = database.database
        val crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, clock)
        pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        evidence = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        viewModel?.let { runBlocking { it.viewModelScope.coroutineContext[Job]?.cancelAndJoin() } }
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun `stays without pings or evidence land in Needs attention with their weak days`() = runBlocking {
        val stayId = stays.insertClosedStay(
            countryCode = "PT",
            entryAt = Instant.parse("2026-12-05T12:00:00Z"),
            exitAt = Instant.parse("2026-12-07T12:00:00Z"),
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.LOW,
            source = StaySource.MANUAL,
        )
        val model = StaysViewModel(
            stayRepository = stays,
            addManualStayUseCase = AddManualStayUseCase(stays),
            pingRepository = pings,
            evidenceRepository = evidence,
            clock = clock,
        ).also { viewModel = it }

        val state = withTimeout(5_000) {
            model.state.first { !it.isLoading && it.stays.isNotEmpty() }
        }

        assertFalse(state.isLoading)
        assertEquals(listOf(stayId), state.stays.map { it.id })
        val weak = state.weakDaysByStay.getValue(stayId)
        assertEquals(3, weak.count)
        assertEquals(kotlinx.datetime.LocalDate(2026, 12, 5), weak.firstDate)
        assertEquals(kotlinx.datetime.LocalDate(2026, 12, 7), weak.lastDate)
    }

    @Test
    fun `initial state is the loading skeleton`() = runBlocking {
        val model = StaysViewModel(
            stayRepository = stays,
            addManualStayUseCase = AddManualStayUseCase(stays),
            pingRepository = pings,
            evidenceRepository = evidence,
            clock = clock,
        ).also { viewModel = it }
        assertTrue(model.state.value.isLoading)
    }
}
