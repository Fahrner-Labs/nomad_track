package com.fahrnerlabs.nomadtrack.viewmodel

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class OnboardingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `presence query failure assumes existing data so the onboarding does not look empty`() = runTest(dispatcher) {
        val vm = OnboardingViewModel(
            context = RuntimeEnvironment.getApplication(),
            reverseGeocoder = object : ReverseGeocoder {
                override suspend fun resolveCountryCode(latitude: Double, longitude: Double): String? = null
            },
            crossingsRepository = UnusedCrossingRepository,
            userDataPresence = UserDataPresence { throw IllegalStateException("database is locked") },
        )

        assertTrue(vm.hasExistingData.value)
    }

    @Test
    fun `manual country selection resolves a starting country without location`() {
        val vm = OnboardingViewModel(
            context = RuntimeEnvironment.getApplication(),
            reverseGeocoder = object : ReverseGeocoder {
                override suspend fun resolveCountryCode(latitude: Double, longitude: Double): String? = null
            },
            crossingsRepository = UnusedCrossingRepository,
            userDataPresence = UserDataPresence { false },
        )

        vm.selectCountry("DE")

        val state = vm.state.value as BaselineResolveState.Resolved
        org.junit.Assert.assertEquals("DE", state.countryCode)
        org.junit.Assert.assertEquals("Germany", state.countryName)
    }

    private object UnusedCrossingRepository : BorderCrossingRepository {
        override fun observeAll(): Flow<List<BorderCrossing>> = emptyFlow()
        override suspend fun getAll(): List<BorderCrossing> = error("unused")
        override suspend fun getById(id: Long): BorderCrossing? = error("unused")
        override suspend fun insert(
            departureAt: Instant,
            arrivalAt: Instant,
            fromCountryCode: String?,
            toCountryCode: String?,
            notes: String?,
            source: CrossingSource,
            createdAt: Instant,
            tz: String?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long,
            departureAt: Instant,
            arrivalAt: Instant,
            fromCountryCode: String?,
            toCountryCode: String?,
            notes: String?,
            source: CrossingSource,
        ) = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun deleteAll() = error("unused")
        override suspend fun count(): Long = error("unused")
    }
}
