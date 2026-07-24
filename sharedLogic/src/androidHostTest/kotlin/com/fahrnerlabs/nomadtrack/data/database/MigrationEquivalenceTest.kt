package com.fahrnerlabs.nomadtrack.data.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.Test
import kotlin.test.assertEquals

/**
 * Proves that a database migrated from schema v1 through every .sqm file is
 * structurally identical to a fresh Schema.create() install — the property
 * SQLDelight's verifyMigrations would check if its Gradle worker could load
 * sqlite-jdbc on Windows (sqldelight/sqldelight#5312: the worker JVM's scrubbed
 * environment resolves java.io.tmpdir to the unwritable C:\WINDOWS).
 *
 * Column ORDER is compared, not just presence: SQLDelight maps `SELECT *`
 * cursors by position, so a migrated table whose columns are ordered
 * differently from the .sq declaration silently misreads data.
 *
 * The v1 baseline below is the schema as first shipped (commit 7a7cc78,
 * retrieved via `git show "9d20407^:...":` — the state migration 1.sqm was
 * written against). It must never be edited to match schema changes; new
 * schema state belongs in .sq files plus a new .sqm migration.
 */
class MigrationEquivalenceTest {

    @Test
    fun `migrating v1 through all migrations yields the fresh schema`() {
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val migrated = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            NomadTrackDatabase.Schema.create(fresh)

            V1_SCHEMA.forEach { statement -> migrated.execute(null, statement, 0) }
            NomadTrackDatabase.Schema.migrate(
                driver = migrated,
                oldVersion = 1,
                newVersion = NomadTrackDatabase.Schema.version,
            )

            assertEquals(
                describeSchema(fresh),
                describeSchema(migrated),
                "Migrated schema diverges from fresh Schema.create() — " +
                    "a .sq change is missing its .sqm migration (or vice versa)",
            )
        } finally {
            fresh.close()
            migrated.close()
        }
    }

    /**
     * Renders every table (ordered columns with type/notnull/default/pk),
     * index (uniqueness, columns, partial-index SQL), and foreign key into a
     * canonical multi-line string so a mismatch produces a readable diff.
     */
    private fun describeSchema(driver: JdbcSqliteDriver): String = buildString {
        val tables = driver.queryStrings(
            "SELECT name FROM sqlite_master WHERE type = 'table' " +
                "AND name NOT LIKE 'sqlite_%' ORDER BY name",
        )
        for (table in tables) {
            appendLine("TABLE $table")
            driver.query("PRAGMA table_info($table)") { c ->
                Column(
                    cid = c.getLong(0)!!,
                    name = c.getString(1)!!,
                    type = c.getString(2).orEmpty().uppercase(),
                    notNull = c.getLong(3)!!,
                    default = c.getString(4),
                    pk = c.getLong(5)!!,
                )
            }.sortedBy { it.cid }.forEach { col ->
                appendLine(
                    "  ${col.cid} ${col.name} ${col.type} " +
                        "notnull=${col.notNull} default=${col.default} pk=${col.pk}",
                )
            }
            driver.query("PRAGMA foreign_key_list($table)") { c ->
                "  FK ${c.getString(3)} -> ${c.getString(2)}(${c.getString(4)}) " +
                    "onUpdate=${c.getString(5)} onDelete=${c.getString(6)}"
            }.sorted().forEach(::appendLine)
        }

        // Index definitions via sqlite_master.sql: covers uniqueness, column
        // list, and partial-index WHERE clauses in one normalized string.
        driver.query(
            "SELECT name, tbl_name, sql FROM sqlite_master WHERE type = 'index' " +
                "AND sql IS NOT NULL ORDER BY name",
        ) { c ->
            val normalizedSql = c.getString(2)!!.replace(Regex("\\s+"), " ").trim()
            "INDEX ${c.getString(0)} ON ${c.getString(1)}: $normalizedSql"
        }.forEach(::appendLine)
    }

    private data class Column(
        val cid: Long,
        val name: String,
        val type: String,
        val notNull: Long,
        val default: String?,
        val pk: Long,
    )

    private fun JdbcSqliteDriver.queryStrings(sql: String): List<String> =
        query(sql) { it.getString(0)!! }

    private fun <T> JdbcSqliteDriver.query(sql: String, map: (SqlCursor) -> T): List<T> =
        executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                val rows = mutableListOf<T>()
                while (cursor.next().value) rows += map(cursor)
                QueryResult.Value(rows.toList())
            },
            parameters = 0,
        ).value

    private companion object {
        /** Schema version 1 exactly as first shipped. Do not edit (see class doc). */
        val V1_SCHEMA = listOf(
            """
            CREATE TABLE location_pings (
                id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                accuracy_meters REAL,
                country_code TEXT,
                source TEXT NOT NULL
            )
            """.trimIndent(),
            "CREATE INDEX idx_pings_timestamp ON location_pings(timestamp)",
            "CREATE INDEX idx_pings_country_code ON location_pings(country_code)",
            """
            CREATE TABLE country_stays (
                id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                country_code TEXT NOT NULL,
                entry_timestamp INTEGER NOT NULL,
                exit_timestamp INTEGER,
                entry_lat REAL,
                entry_lng REAL,
                exit_lat REAL,
                exit_lng REAL,
                confidence TEXT NOT NULL,
                notes TEXT
            )
            """.trimIndent(),
            "CREATE INDEX idx_stays_country_entry ON country_stays(country_code, entry_timestamp)",
            "CREATE INDEX idx_stays_open ON country_stays(exit_timestamp) WHERE exit_timestamp IS NULL",
            """
            CREATE TABLE evidence (
                id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                stay_id INTEGER NOT NULL REFERENCES country_stays(id) ON DELETE CASCADE,
                type TEXT NOT NULL,
                file_path TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
            "CREATE INDEX idx_evidence_stay ON evidence(stay_id)",
        )
    }
}
