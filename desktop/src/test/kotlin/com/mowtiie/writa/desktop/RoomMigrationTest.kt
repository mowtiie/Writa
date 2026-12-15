package com.mowtiie.writa.desktop

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.mowtiie.writa.core.database.AppDatabase
import com.mowtiie.writa.core.database.AppDatabaseConstructor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Path
import kotlin.io.path.Path

/** Upgrades a version 1 database with real rows to the current one, against the schemas Room exported. */
class RoomMigrationTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val driver = BundledSQLiteDriver()

    private fun helper(): MigrationTestHelper {
        val schemas: Path = Path(System.getProperty("user.dir")).resolveSibling("shared/schemas")
        return MigrationTestHelper(
            schemaDirectoryPath = schemas,
            databasePath = folder.root.toPath().resolve("migration.db"),
            driver = driver,
            databaseClass = AppDatabase::class,
            databaseFactory = { AppDatabaseConstructor.initialize() },
        )
    }

    @Test
    fun notesSurviveTheUpgradeToTwoWithNoNotebook() =
        runBlocking {
            val helper = helper()
            helper.createDatabase(1).use { connection ->
                connection.execSQL(
                    "INSERT INTO notes (id, position, created_at, updated_at, deleted_at, pinned, archived, " +
                        "payload, dirty_mask, pending_delete, sync_failed, base_updated_at, client_id, version) " +
                        "VALUES (7, 0, '2026-11-01T10:00:00+00:00', NULL, NULL, 1, 0, 'sealed', 2, 0, 0, NULL, " +
                        "'c-1', 3)",
                )
            }
            val connection = helper.runMigrationsAndValidate(2, listOf(AppDatabase.MIGRATIONS.single()))
            connection
                .prepare("SELECT id, pinned, payload, dirty_mask, version, client_id, notebook_id FROM notes")
                .use { row ->
                    assertEquals(true, row.step())
                    assertEquals(7L, row.getLong(0))
                    assertEquals(1L, row.getLong(1))
                    assertEquals("sealed", row.getText(2))
                    assertEquals(2L, row.getLong(3))
                    assertEquals(3L, row.getLong(4))
                    assertEquals("c-1", row.getText(5))
                    assertEquals(true, row.isNull(6))
                    assertEquals(false, row.step())
                }
            connection.prepare("SELECT COUNT(*) FROM notebooks").use {
                it.step()
                assertEquals(0L, it.getLong(0))
            }
            connection.prepare("SELECT COUNT(*) FROM tags").use {
                it.step()
                assertEquals(0L, it.getLong(0))
            }
            connection.close()
        }
}
