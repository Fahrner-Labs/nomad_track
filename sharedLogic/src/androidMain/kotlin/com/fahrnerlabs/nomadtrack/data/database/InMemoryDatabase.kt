package com.fahrnerlabs.nomadtrack.data.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * A throwaway in-memory database for dry-run work (backup inspection). FK
 * enforcement matches production so a dry-run restore fails exactly where a
 * real one would. Close it when done.
 */
class InMemoryDatabase(context: Context) : AutoCloseable {
    private val driver: SqlDriver = AndroidSqliteDriver(
        schema = NomadTrackDatabase.Schema,
        context = context,
        name = null, // in-memory
        callback = object : AndroidSqliteDriver.Callback(NomadTrackDatabase.Schema) {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys=ON")
            }
        },
    )

    val database: NomadTrackDatabase = NomadTrackDatabase(driver)

    override fun close() = driver.close()
}
