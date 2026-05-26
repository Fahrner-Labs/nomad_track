package com.fahrnerlabs.nomadtrack.data.database

import app.cash.sqldelight.db.SqlDriver

interface DatabaseDriverFactory {
    fun create(): SqlDriver
}

fun createDatabase(driverFactory: DatabaseDriverFactory): NomadTrackDatabase =
    NomadTrackDatabase(driverFactory.create())
