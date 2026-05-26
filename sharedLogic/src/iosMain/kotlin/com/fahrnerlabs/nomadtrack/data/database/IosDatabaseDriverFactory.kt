package com.fahrnerlabs.nomadtrack.data.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun create(): SqlDriver = NativeSqliteDriver(
        schema = NomadTrackDatabase.Schema,
        name = DATABASE_NAME
    )

    private companion object {
        const val DATABASE_NAME = "nomadtrack.db"
    }
}
