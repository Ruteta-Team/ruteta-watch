package cat.ruteta.watch.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RouteDatabaseMigrationTest {
    @get:Rule val migration = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), RouteDatabase::class.java
    )

    @Test fun versionTwoRecordingsSurviveAndCleanupDefaultsToFalse() {
        val name = "route-migration-test"
        migration.createDatabase(name, 2).apply {
            execSQL("""
                INSERT INTO activities
                (id,source,activityType,startedAt,endedAt,activeDurationMillis,activeDistanceMeters,
                 recordingStatus,transferStatus,bootCount,bootEpochMillis,lastUpdateElapsedMillis,updatedAt,interruptionReason)
                VALUES ('migration-id','WEAR','CARRERA',1000,2000,NULL,NULL,'COMPLETED','PENDING',1,0,2000,2000,NULL)
            """.trimIndent())
            close()
        }
        migration.runMigrationsAndValidate(name, 3, true).apply {
            query("SELECT transferStatus, transferCleanupPending FROM activities WHERE id = 'migration-id'").use {
                assertTrue(it.moveToFirst())
                assertEquals("PENDING", it.getString(0))
                assertEquals(0, it.getInt(1))
            }
            close()
        }
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(name)
    }
}
