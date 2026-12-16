package com.fahrnerlabs.nomadtrack.domain.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainBreakReason
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.domain.integrity.SealPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.integrity.VerifyPingChainUseCase
import com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * First backup coverage in the codebase (audit gap): full BackupBuilder →
 * BackupRestorer round-trips against REAL SQLDelight repositories on two
 * in-memory databases with FK enforcement on — source DB → manifest →
 * restore into a fresh DB → compare.
 *
 * Guards, in particular:
 *  - v4: border_crossings round-trip verbatim (transit spans, notes,
 *    provenance) and crossing-attached evidence keeps its anchor (§1.7)
 *  - v4: stay notes survive because they ride on entry crossings (§1.6)
 *  - M1 regression: visa/document created_at survives the round-trip
 *  - M5 regression: pre-v3 manifests don't wipe documents/visas
 */
class BackupRoundTripTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(400))
    }

    private class Db {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            it.execute(null, "PRAGMA foreign_keys=ON", 0)
            NomadTrackDatabase.Schema.create(it)
        }
        val database = NomadTrackDatabase(driver)
    }

    private fun repos(db: Db, clock: Clock): Repos {
        val crossings = SqlDelightBorderCrossingRepository(db.database, Dispatchers.Unconfined)
        return Repos(
            database = db.database,
            clock = clock,
            crossings = crossings,
            stays = SqlDelightCountryStayRepository(db.database, crossings, Dispatchers.Unconfined, clock),
            evidence = SqlDelightEvidenceRepository(db.database, Dispatchers.Unconfined),
            pings = SqlDelightLocationPingRepository(db.database, Dispatchers.Unconfined),
            visas = SqlDelightVisaRepository(db.database, Dispatchers.Unconfined, clock),
            visaEvidence = SqlDelightVisaEvidenceRepository(db.database, Dispatchers.Unconfined),
            documents = SqlDelightPersonalDocumentRepository(db.database, Dispatchers.Unconfined, clock),
            documentEvidence = SqlDelightPersonalDocumentEvidenceRepository(db.database, Dispatchers.Unconfined),
            chain = SqlDelightPingChainRepository(db.database, Dispatchers.Unconfined),
            plannedTrips = SqlDelightPlannedTripRepository(db.database, Dispatchers.Unconfined, clock),
        )
    }

    private data class Repos(
        val database: NomadTrackDatabase,
        val clock: Clock,
        val crossings: SqlDelightBorderCrossingRepository,
        val stays: SqlDelightCountryStayRepository,
        val evidence: SqlDelightEvidenceRepository,
        val pings: SqlDelightLocationPingRepository,
        val visas: SqlDelightVisaRepository,
        val visaEvidence: SqlDelightVisaEvidenceRepository,
        val documents: SqlDelightPersonalDocumentRepository,
        val documentEvidence: SqlDelightPersonalDocumentEvidenceRepository,
        val chain: SqlDelightPingChainRepository,
        val plannedTrips: SqlDelightPlannedTripRepository,
    )

    private fun builder(r: Repos) = BackupBuilder(
        stayRepository = r.stays,
        evidenceRepository = r.evidence,
        pingRepository = r.pings,
        visaRepository = r.visas,
        visaEvidenceRepository = r.visaEvidence,
        personalDocumentRepository = r.documents,
        personalDocumentEvidenceRepository = r.documentEvidence,
        crossingsRepository = r.crossings,
        chainRepository = r.chain,
        plannedTripRepository = r.plannedTrips,
        clock = fixedClock,
    )

    private fun restorer(r: Repos) = BackupRestorer(
        SqlDelightBackupRestoreTransaction(r.database, Dispatchers.Unconfined, r.clock),
    )

    private val openDbs = mutableListOf<Db>()
    private fun newDb(): Db = Db().also(openDbs::add)

    @After
    fun teardown() {
        openDbs.forEach { it.driver.close() }
    }

    @Test
    fun `v4 round-trip preserves crossings, transit spans, notes, and evidence anchors`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        // DE stay (with notes) then DE->TH with a 2-day transit span.
        source.crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(1)),
            arrivalAt = Instant.fromEpochMilliseconds(day(1)),
            fromCountryCode = null,
            toCountryCode = "DE",
            notes = "landlord contact: +49...",
            source = CrossingSource.BASELINE,
            createdAt = Instant.fromEpochMilliseconds(day(1)),
        )
        val thEntry = source.crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(10)),
            arrivalAt = Instant.fromEpochMilliseconds(day(12)),
            fromCountryCode = "DE",
            toCountryCode = "TH",
            notes = null,
            source = CrossingSource.MANUAL,
            createdAt = Instant.fromEpochMilliseconds(day(12)),
        )
        source.evidence.insert(
            type = EvidenceType.DAILY_ACTIVITY,
            filePath = "evidence/boarding-pass.jpg",
            createdAt = Instant.fromEpochMilliseconds(day(12)),
            crossingId = thEntry,
        )
        source.pings.insert(
            timestamp = Instant.fromEpochMilliseconds(day(2)),
            latitude = 52.5,
            longitude = 13.4,
            accuracyMeters = 15.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )

        val manifest = builder(source).build()
        assertEquals(BACKUP_FORMAT_VERSION, manifest.formatVersion)
        assertEquals(2, manifest.crossings.size)

        val target = repos(newDb(), fixedClock)
        val result = restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, backup -> backup.filePath },
            visaEvidenceFileResolver = { _, backup -> backup.filePath },
            personalDocumentEvidenceFileResolver = { _, backup -> backup.filePath },
        )

        assertEquals(2, result.crossingsRestored)
        assertEquals(2, result.staysRestored, "stays derive from the restored crossings")

        val restoredCrossings = target.crossings.getAll().sortedBy { it.departureAt }
        val restoredTh = restoredCrossings.last()
        assertEquals(day(10), restoredTh.departureAt.toEpochMilliseconds(), "transit departure survives")
        assertEquals(day(12), restoredTh.arrivalAt.toEpochMilliseconds(), "transit arrival survives")
        assertEquals(CrossingSource.MANUAL, restoredTh.source, "provenance survives")

        val stays = target.stays.getAll().sortedBy { it.entryAt }
        assertEquals("landlord contact: +49...", stays.first().notes, "stay notes survive (§1.6)")

        val evidence = target.evidence.getAll().single()
        assertEquals(restoredTh.id, evidence.crossingId, "crossing evidence keeps its anchor (§1.7)")

        assertEquals(1, target.pings.count().toInt())
    }

    @Test
    fun `v4 round-trip preserves visa and document created_at`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        val originalCreatedAt = Instant.fromEpochMilliseconds(day(5))
        source.visas.insert(
            countryCode = "TH",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = "TH-123",
            issuedAt = null,
            validFrom = Instant.fromEpochMilliseconds(day(10)),
            validUntil = Instant.fromEpochMilliseconds(day(70)),
            maxStayDays = 60,
            multiEntry = false,
            notes = null,
            createdAt = originalCreatedAt,
        )
        source.documents.insert(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = "C01X...",
            fullName = null,
            nationality = "DE",
            issuedAt = null,
            validUntil = Instant.fromEpochMilliseconds(day(3000)),
            notes = null,
            createdAt = originalCreatedAt,
        )

        val target = repos(newDb(), fixedClock)
        restorer(target).restore(
            manifest = builder(source).build(),
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )

        assertEquals(originalCreatedAt, target.visas.getAll().single().createdAt, "M1: visa provenance")
        assertEquals(originalCreatedAt, target.documents.getAll().single().createdAt, "M1: document provenance")
    }

    @Test
    fun `pre-v3 manifest does not wipe documents or their evidence`() = runBlocking {
        val target = repos(newDb(), fixedClock)
        val docId = target.documents.insert(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = null,
            notes = null,
            createdAt = null,
        )

        // Minimal v2 manifest: knows stays/evidence/pings/visas, not documents.
        val v2Manifest = BackupManifest(
            formatVersion = 2,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
        )
        restorer(target).restore(
            manifest = v2Manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )

        assertNotNull(
            target.documents.getAll().firstOrNull { it.id == docId },
            "M5: a backup that predates documents must not delete them",
        )
        Unit
    }

    @Test
    fun `v7 round-trip preserves planned trips and their evidence`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        val tripId = source.plannedTrips.insert(
            countryCode = "ES",
            startDate = kotlinx.datetime.LocalDate(2026, 9, 1),
            endDate = kotlinx.datetime.LocalDate(2026, 9, 21),
            status = com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.BOOKED,
            notes = "3 weeks Barcelona",
            createdAt = Instant.fromEpochMilliseconds(day(5)),
        )
        source.plannedTrips.insertEvidence(
            tripId = tripId,
            type = EvidenceType.LODGING,
            filePath = "planned_trip_evidence/$tripId/booking.pdf",
            createdAt = Instant.fromEpochMilliseconds(day(5)),
        )

        val manifest = builder(source).build()
        assertEquals(BACKUP_FORMAT_VERSION, manifest.formatVersion)
        assertEquals(1, manifest.plannedTrips.size)
        assertEquals(1, manifest.plannedTripEvidence.size)

        val target = repos(newDb(), fixedClock)
        val result = restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
            plannedTripEvidenceFileResolver = { _, b -> b.filePath },
        )

        assertEquals(1, result.plannedTripsRestored)
        assertEquals(1, result.plannedTripEvidenceRestored)

        val restored = target.plannedTrips.getAll().single()
        assertEquals("ES", restored.countryCode)
        assertEquals(kotlinx.datetime.LocalDate(2026, 9, 1), restored.startDate, "start date survives")
        assertEquals(kotlinx.datetime.LocalDate(2026, 9, 21), restored.endDate, "end date survives")
        assertEquals(
            com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.BOOKED,
            restored.status,
            "booked status survives",
        )
        assertEquals("3 weeks Barcelona", restored.notes)
        assertEquals(day(5), restored.createdAt.toEpochMilliseconds(), "created_at provenance survives")

        val ev = target.plannedTrips.getAllEvidence().single()
        assertEquals(restored.id, ev.plannedTripId, "evidence re-anchors to the new trip id")
        assertEquals(EvidenceType.LODGING, ev.type)
    }

    @Test
    fun v8RoundTripPreservesPreviousStayEditDates() = runBlocking {
        val source = repos(newDb(), fixedClock)
        val deEntry = source.crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(1)),
            arrivalAt = Instant.fromEpochMilliseconds(day(1)),
            fromCountryCode = null,
            toCountryCode = "DE",
            notes = null,
            source = CrossingSource.BASELINE,
            createdAt = Instant.fromEpochMilliseconds(day(1)),
        )
        source.crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(10)),
            arrivalAt = Instant.fromEpochMilliseconds(day(10)),
            fromCountryCode = "DE",
            toCountryCode = null,
            notes = null,
            source = CrossingSource.MANUAL,
            createdAt = Instant.fromEpochMilliseconds(day(10)),
        )
        source.stays.updateStay(
            id = deEntry,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(2)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val manifest = builder(source).build()
        assertEquals(9, manifest.formatVersion)
        val edited = manifest.crossings.single { it.toCountryCode == "DE" }
        assertEquals(day(1), edited.previousEntryAtEpochMs)
        assertEquals(day(10), edited.previousExitAtEpochMs)

        val target = repos(newDb(), fixedClock)
        restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )

        val restored = target.stays.getAll().single()
        assertEquals(day(2), restored.entryAt.toEpochMilliseconds())
        assertEquals(day(15), restored.exitAt?.toEpochMilliseconds())
        assertEquals(day(1), restored.previousEntryAt?.toEpochMilliseconds())
        assertEquals(day(10), restored.previousExitAt?.toEpochMilliseconds())
    }

    @Test
    fun v7ManifestRestoresCrossingsWithoutPreviousStayEditDates() = runBlocking {
        val target = repos(newDb(), fixedClock)
        val manifest = BackupManifest(
            formatVersion = 7,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            crossings = listOf(
                BackupCrossing(
                    id = 1,
                    departureAtEpochMs = day(1),
                    arrivalAtEpochMs = day(1),
                    fromCountryCode = null,
                    toCountryCode = "DE",
                    notes = null,
                    source = "baseline",
                    createdAtEpochMs = day(1),
                ),
            ),
        )
        restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )

        val restored = target.stays.getAll().single()
        kotlin.test.assertNull(restored.previousEntryAt)
        kotlin.test.assertNull(restored.previousExitAt)
    }

    @Test
    fun `inspect counts planned trips`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        source.plannedTrips.insert(
            countryCode = "PT",
            startDate = kotlinx.datetime.LocalDate(2026, 11, 1),
            endDate = kotlinx.datetime.LocalDate(2026, 11, 10),
            status = com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.TENTATIVE,
            notes = null,
            createdAt = Instant.fromEpochMilliseconds(day(5)),
        )
        val manifest = builder(source).build()
        val report = inspector.inspect(manifest, newDb().database) { true }
        assertTrue(report.restorable)
        assertEquals(1, report.plannedTrips)
    }

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
    @Test
    fun `ping chain rows survive a backup round trip verbatim`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        source.chain.appendAll(
            listOf(
                com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay(
                    dayEpoch = 20_600,
                    digest = "d1",
                    prevHash = com.fahrnerlabs.nomadtrack.domain.integrity.GENESIS_HASH,
                    chainHash = "c1",
                    pingCount = 3,
                    sealedAt = kotlin.time.Instant.fromEpochMilliseconds(1_000),
                ),
                com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay(
                    dayEpoch = 20_601,
                    digest = "d2",
                    prevHash = "c1",
                    chainHash = "c2",
                    pingCount = 0,
                    sealedAt = kotlin.time.Instant.fromEpochMilliseconds(2_000),
                ),
            ),
        )
        val manifest = builder(source).build()
        assertEquals(2, manifest.pingChain.size)

        val target = repos(newDb(), fixedClock)
        restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, e -> e.filePath },
            visaEvidenceFileResolver = { _, e -> e.filePath },
            personalDocumentEvidenceFileResolver = { _, e -> e.filePath },
        )
        assertEquals(source.chain.getAll(), target.chain.getAll())
    }

    // ---- backup checker (InspectBackup) ----

    private val inspector = InspectBackup(com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher())

    @Test
    fun legacyManifestWithEqualTimestampTiePingsVerifiesAfterRestore() = runBlocking {
        val source = repos(newDb(), fixedClock)
        val tieTimestamp = Instant.fromEpochMilliseconds(day(399) + 1_000)
        source.pings.insert(
            timestamp = tieTimestamp,
            latitude = 48.2,
            longitude = 16.3,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        source.pings.insert(
            timestamp = tieTimestamp,
            latitude = 49.2,
            longitude = 17.3,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        val hasher = MessageDigestHasher()
        SealPingChainUseCase(
            pingRepository = source.pings,
            chainRepository = source.chain,
            hasher = hasher,
            clock = fixedClock,
            minInterval = kotlin.time.Duration.ZERO,
        )()
        val manifest = builder(source).build()
        val legacyManifest = manifest.copy(pings = manifest.pings.reversed())

        val report = inspector.inspect(legacyManifest, newDb().database) { true }
        assertTrue(assertIs<ChainVerification.Segments>(report.chain).allVerified)

        val target = repos(newDb(), fixedClock)
        restorer(target).restore(
            manifest = legacyManifest,
            stayEvidenceFileResolver = { _, e -> e.filePath },
            visaEvidenceFileResolver = { _, e -> e.filePath },
            personalDocumentEvidenceFileResolver = { _, e -> e.filePath },
        )
        val restored = assertIs<ChainVerification.Segments>(
            VerifyPingChainUseCase(target.pings, target.chain, hasher)(),
        )
        assertTrue(restored.allVerified)
    }

    @Test
    fun tamperingOnePingInBackupFlagsOnlyThatDayAsData() = runBlocking {
        val source = repos(newDb(), fixedClock)
        for (dayNumber in listOf(397, 398, 399)) {
            source.pings.insert(
                timestamp = Instant.fromEpochMilliseconds(day(dayNumber) + 1_000),
                latitude = 48.2,
                longitude = 16.3,
                accuracyMeters = 10.0,
                countryCode = "DE",
                source = PingSource.GPS,
            )
        }
        SealPingChainUseCase(
            pingRepository = source.pings,
            chainRepository = source.chain,
            hasher = MessageDigestHasher(),
            clock = fixedClock,
            minInterval = kotlin.time.Duration.ZERO,
        )()
        val manifest = builder(source).build()
        val tampered = manifest.copy(
            pings = manifest.pings.map { ping ->
                if (ping.timestampEpochMs in day(398) until day(399)) {
                    ping.copy(latitude = ping.latitude + 0.01)
                } else {
                    ping
                }
            },
        )

        val report = inspector.inspect(tampered, newDb().database) { true }
        val segments = assertIs<ChainVerification.Segments>(report.chain)
        assertFalse(segments.allVerified)
        val broken = segments.segments.filterIsInstance<ChainSegment.Broken>()
        assertEquals(1, broken.size)
        assertEquals(ChainBreakReason.DATA, broken.single().reason)
        assertEquals(398, broken.single().fromDay.toEpochDays().toInt())
        assertEquals(
            listOf(397, 399),
            segments.segments.filterIsInstance<ChainSegment.Verified>().flatMap { segment ->
                (segment.fromDay.toEpochDays().toInt()..segment.toDay.toEpochDays().toInt()).toList()
            },
        )
    }

    @Test
    fun `inspect reports counts, verifies the chain, and flags missing files`() = runBlocking {
        val source = repos(newDb(), fixedClock)
        source.crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(1)),
            arrivalAt = Instant.fromEpochMilliseconds(day(1)),
            fromCountryCode = null,
            toCountryCode = "DE",
            notes = null,
            source = CrossingSource.BASELINE,
            createdAt = Instant.fromEpochMilliseconds(day(1)),
        )
        source.pings.insert(
            timestamp = Instant.fromEpochMilliseconds(day(2)),
            latitude = 48.2,
            longitude = 16.3,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        source.evidence.insert(
            type = EvidenceType.DAILY_ACTIVITY,
            filePath = "evidence/receipt.jpg",
            createdAt = Instant.fromEpochMilliseconds(day(2)),
            latitude = null,
            longitude = null,
            geotagCountryCode = null,
            startDate = null,
            endDate = null,
            countryCode = "DE",
            crossingId = null,
        )
        com.fahrnerlabs.nomadtrack.domain.integrity.SealPingChainUseCase(
            pingRepository = source.pings,
            chainRepository = source.chain,
            hasher = com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher(),
            clock = fixedClock,
            minInterval = kotlin.time.Duration.ZERO,
        )()
        val manifest = builder(source).build()

        // All files present.
        val ok = inspector.inspect(manifest, newDb().database) { true }
        assertTrue(ok.restorable)
        assertEquals(1, ok.crossings)
        assertEquals(1, ok.pings)
        assertEquals(1, ok.evidenceFilesPresent)
        assertEquals(0, ok.evidenceFilesMissing)
        assertTrue(ok.chainDays > 0)
        assertTrue(assertIs<ChainVerification.Segments>(ok.chain).allVerified)

        // Same archive, files gone: still restorable, but flagged.
        val missing = inspector.inspect(manifest, newDb().database) { false }
        assertTrue(missing.restorable)
        assertEquals(0, missing.evidenceFilesPresent)
        assertEquals(1, missing.evidenceFilesMissing)

        // Tamper with a ping inside the manifest: the chain catches it.
        val tampered = manifest.copy(
            pings = manifest.pings.map { it.copy(countryCode = "AT") },
        )
        val broken = inspector.inspect(tampered, newDb().database) { true }
        val brokenResult = assertIs<ChainVerification.Segments>(broken.chain)
        assertFalse(brokenResult.allVerified)
        assertTrue(brokenResult.segments.any { it is ChainSegment.Broken && it.reason.name == "DATA" })
    }

    @Test
    fun equalTimestampTiePingsKeepRelativeIdOrderThroughBackupAndRestore() = runBlocking {
        val source = repos(newDb(), fixedClock)
        // Same timestamp, same weight, same bucket, different coordinates. The canonical
        // selection tie-breaks by lower id, so reversing relative ids flips the sealed digest.
        source.pings.insert(
            timestamp = Instant.fromEpochMilliseconds(day(399) + 1_000),
            latitude = 48.2,
            longitude = 16.3,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        source.pings.insert(
            timestamp = Instant.fromEpochMilliseconds(day(399) + 1_000),
            latitude = 49.2,
            longitude = 17.3,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        val hasher = MessageDigestHasher()
        SealPingChainUseCase(
            pingRepository = source.pings,
            chainRepository = source.chain,
            hasher = hasher,
            clock = fixedClock,
            minInterval = kotlin.time.Duration.ZERO,
        )()
        assertTrue(assertIs<ChainVerification.Segments>(VerifyPingChainUseCase(source.pings, source.chain, hasher)()).allVerified)

        val manifest = builder(source).build()
        val target = repos(newDb(), fixedClock)
        restorer(target).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, e -> e.filePath },
            visaEvidenceFileResolver = { _, e -> e.filePath },
            personalDocumentEvidenceFileResolver = { _, e -> e.filePath },
        )

        val restored = assertIs<ChainVerification.Segments>(
            VerifyPingChainUseCase(target.pings, target.chain, hasher)(),
        )
        assertTrue(restored.allVerified)
    }

    @Test
    fun `inspect rejects a manifest from a newer app version`() = runBlocking {
        val manifest = builder(repos(newDb(), fixedClock)).build().copy(formatVersion = 99)
        val result = inspector.inspect(manifest, newDb().database) { true }
        assertFalse(result.supported)
        assertFalse(result.restorable)
        Unit
    }

}
