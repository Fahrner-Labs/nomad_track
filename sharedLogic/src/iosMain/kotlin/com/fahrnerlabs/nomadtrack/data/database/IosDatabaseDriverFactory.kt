package com.fahrnerlabs.nomadtrack.data.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun create(): SqlDriver = NativeSqliteDriver(
        schema = NomadTrackDatabase.Schema,
        name = DATABASE_NAME,
        onConfiguration = { config ->
            // Connection-level PRAGMA: unlike Android's onOpen hook this also applies
            // while migrations run. No shipped iOS build exists yet, so no device will
            // ever replay migrations 1-11 here; revisit if that changes.
            config.copy(
                extendedConfig = config.extendedConfig.copy(foreignKeyConstraints = true),
            )
        },
    )

    private companion object {
        const val DATABASE_NAME = "nomadtrack.db"
    }
}
