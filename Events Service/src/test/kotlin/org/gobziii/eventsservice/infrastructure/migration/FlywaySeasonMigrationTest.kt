package org.gobziii.eventsservice.infrastructure.migration

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.DriverManager
import java.sql.SQLException

class FlywaySeasonMigrationTest {

    @Test
    fun `v2 migration creates season tables for a pre-existing schema`() {
        val jdbcUrl = "jdbc:h2:mem:events_flyway_baseline;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
        val user = "sa"
        val password = ""

        DriverManager.getConnection(jdbcUrl, user, password).use { connection ->
            connection.createStatement().use { statement ->
                statement.execute("CREATE TABLE dummy_existing_marker (id INT PRIMARY KEY)")

                val script = checkNotNull(javaClass.classLoader.getResource("db/migration/V2__ensure_season_tables_exist.sql")) {
                    "V2 migration must be available on the test classpath"
                }.readText()
                    .replace("TIMESTAMPTZ", "TIMESTAMP WITH TIME ZONE")

                script
                    .split(Regex(";\\s*(?:\\r?\\n|$)"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { sql ->
                        try {
                            statement.execute(sql)
                        } catch (ex: SQLException) {
                            // H2 may reject PostgreSQL partial index syntax used for one-active-season guard.
                            if (!sql.contains("uidx_season_one_active", ignoreCase = true)) {
                                throw ex
                            }
                        }
                    }
            }

            connection.metaData.getTables(null, null, "season", null).use { seasonTables ->
                assertTrue(seasonTables.next(), "season table should exist after migration")
            }
            connection.metaData.getTables(null, null, "player_season_stats", null).use { statsTables ->
                assertTrue(statsTables.next(), "player_season_stats table should exist after migration")
            }
        }
    }
}
