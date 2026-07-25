package com.fahrnerlabs.nomadtrack.domain.export

/**
 * Language the PDF report is rendered in — chosen at export time, independent
 * of the app's UI locale. A German tax office gets a German document; an
 * international bank gets English. The [languageTag] drives an Android
 * per-export localized resource context in the exporter.
 */
enum class PdfExportLanguage(val languageTag: String) {
    ENGLISH("en"),
    GERMAN("de"),
}
