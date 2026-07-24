package com.fahrnerlabs.nomadtrack.data.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class AndroidDatabaseDriverFactory(
    private val context: Context
) : DatabaseDriverFactory {
    override fun create(): SqlDriver = AndroidSqliteDriver(
        schema = NomadTrackDatabase.Schema,
        context = context,
        name = DATABASE_NAME,
        callback = object : AndroidSqliteDriver.Callback(NomadTrackDatabase.Schema) {
            // onOpen (not onConfigure): runs after onCreate/onUpgrade, so migrations
            // still execute with FKs off — migration 8 drops and recreates
            // border_crossings, which with enforcement on would cascade-delete the
            // evidence rows that reference it.
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.setForeignKeyConstraintsEnabled(true)
            }
        },
    )

    private companion object {
        const val DATABASE_NAME = "nomadtrack.db"
    }
}
