package com.fahrnerlabs.nomadtrack.screenshot

import android.util.Base64
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.screens.ProfileScreenActions
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentFormFields
import com.fahrnerlabs.nomadtrack.viewmodel.VisaFormFields
import kotlin.time.Instant

internal object RecordSampleData {
    private const val MS_PER_DAY = 86_400_000L
    val now: Instant = OverviewSampleData.now
    val createdAt: Instant = daysFromNow(-10)

    private fun daysFromNow(days: Long): Instant =
        Instant.fromEpochMilliseconds(now.toEpochMilliseconds() + days * MS_PER_DAY)

    fun visa(validDays: Long = 41): Visa = Visa(
        id = 1,
        countryCode = "TH",
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = "V1234567",
        issuedAt = daysFromNow(-275),
        validFrom = daysFromNow(-20),
        validUntil = daysFromNow(validDays),
        maxStayDays = 60,
        multiEntry = false,
        notes = "Extension possible once for 30 days at the immigration office.",
        createdAt = now,
    )

    fun longVisa(): Visa = visa(validDays = 1200).copy(
        countryCode = "AE",
        type = VisaType.RESIDENCE,
        maxStayDays = null,
        notes = "Long-stay residence permit issued in Dubai; renewal appointment already booked for next year.",
    )

    fun visaEvidence(): List<VisaEvidence> = listOf(
        VisaEvidence(
            id = 1,
            visaId = 1,
            type = VisaEvidenceType.E_VISA,
            filePath = "visa_evidence/1/sample-visa.pdf",
            createdAt = createdAt,
        ),
        VisaEvidence(
            id = 2,
            visaId = 1,
            type = VisaEvidenceType.VISA_PAGE,
            filePath = "visa_evidence/1/sample-page.jpg",
            createdAt = createdAt,
        ),
    )

    fun document(validDays: Long? = 900): PersonalDocument = PersonalDocument(
        id = 1,
        type = PersonalDocumentType.PASSPORT,
        countryCode = "DE",
        documentNumber = "P1234567",
        fullName = "Sample Holder",
        nationality = "DE",
        issuedAt = daysFromNow(-200),
        validUntil = validDays?.let(::daysFromNow),
        notes = "Renewed at the consulate.",
        createdAt = now,
    )

    fun longDocument(): PersonalDocument = document(validDays = 1200).copy(
        type = PersonalDocumentType.RESIDENCE_PERMIT,
        countryCode = "AE",
        fullName = "Sample Holder With A Longer Name",
        nationality = "DE",
        notes = "Residence permit card with a longer note about the issuing authority and renewal window.",
    )

    fun documentEvidence(): List<PersonalDocumentEvidence> = listOf(
        PersonalDocumentEvidence(
            id = 1,
            documentId = 1,
            type = PersonalDocumentEvidenceType.E_DOCUMENT,
            filePath = "personal_document_evidence/1/sample-document.pdf",
            createdAt = createdAt,
        ),
        PersonalDocumentEvidence(
            id = 2,
            documentId = 1,
            type = PersonalDocumentEvidenceType.PHOTO_PAGE,
            filePath = "personal_document_evidence/1/sample-page.jpg",
            createdAt = createdAt,
        ),
    )

    val visaAddFields = VisaFormFields.empty()

    val visaEditFields = VisaFormFields(
        countryCode = "TH",
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = "V1234567",
        issuedAtEpochMs = daysFromNow(-275).toEpochMilliseconds(),
        validFromEpochMs = daysFromNow(-20).toEpochMilliseconds(),
        validUntilEpochMs = daysFromNow(41).toEpochMilliseconds(),
        maxStayDays = "60",
        multiEntry = false,
        notes = "Extension possible once for 30 days at the immigration office.",
    )

    val documentAddFields = PersonalDocumentFormFields.empty()

    val documentEditFields = PersonalDocumentFormFields(
        type = PersonalDocumentType.PASSPORT,
        countryCode = "DE",
        documentNumber = "P1234567",
        fullName = "Sample Holder",
        nationality = "DE",
        issuedAtEpochMs = daysFromNow(-200).toEpochMilliseconds(),
        validUntilEpochMs = daysFromNow(900).toEpochMilliseconds(),
        notes = "Renewed at the consulate.",
    )

    val profileActions = ProfileScreenActions(
        onDocumentClick = {},
        onAddDocumentClick = {},
        onStatsClick = {},
        onSettingsClick = {},
        onBack = {},
    )

    private val onePixelPng = Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
        Base64.DEFAULT,
    )

    fun seedEvidenceFiles(fileStore: EvidenceFileStore) {
        listOf(
            "visa_evidence/1/sample-visa.pdf",
            "visa_evidence/1/sample-page.jpg",
            "personal_document_evidence/1/sample-document.pdf",
            "personal_document_evidence/1/sample-page.jpg",
        ).forEach { relative ->
            val file = fileStore.fileFor(relative)
            file.parentFile?.mkdirs()
            if (relative.endsWith(".pdf")) {
                file.writeBytes("%PDF-1.4\n".toByteArray())
            } else {
                file.writeBytes(onePixelPng)
            }
        }
    }
}
