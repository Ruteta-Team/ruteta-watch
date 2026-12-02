package cat.ruteta.watch.transfer.storage

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cat.ruteta.watch.data.*
import cat.ruteta.watch.transfer.InvalidRouteExportException
import cat.ruteta.watch.transfer.RoutePhoneAcknowledgment
import cat.ruteta.watch.transfer.RouteTransferProtocol
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomRouteTransferStorageTest {
    private lateinit var database: RouteDatabase
    private lateinit var repository: ActivityRepository
    private lateinit var directory: File
    private lateinit var storage: RoomRouteTransferStorage
    private val id = "a83d3703-8cb0-4d27-89ba-3f3ad694ac50"

    @Before fun prepare() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, RouteDatabase::class.java).build()
        repository = ActivityRepository(database)
        directory = File(context.cacheDir, "transfer-test-${System.nanoTime()}")
        storage = RoomRouteTransferStorage(repository, directory)
    }

    @After fun close() {
        database.close()
        directory.deleteRecursively()
    }

    @Test fun exportSpansPagesPreservesContractAndIsByteIdenticalOnRetry() = runBlocking {
        val dao = database.activityDao()
        dao.insertActivity(activity())
        // L'ordre d'inserció no ha de determinar l'ordre exportat.
        dao.insertPoints((0..1002).reversed().map { seq ->
            TrackPointEntity(id, seq, 41.0, 2.0, null, 8f, 1700000000000L + seq,
                seq / 500, seq.toLong(), 0)
        })
        dao.insertHeartRateSamples((0..1002).reversed().map { seq ->
            // Tots els temps empaten: el cursor ha d'incloure també la clau monotònica interna.
            HeartRateSampleEntity(id, seq.toLong(), 1700000000010L, 100.5 + seq / 10000.0, 0)
        })
        val first = storage.openPendingExport(id)!!
        val firstBytes = first.payloadFile.readBytes()
        val json = JSONObject(String(firstBytes, Charsets.UTF_8))
        first.close()
        assertFalse(first.payloadFile.exists())
        assertEquals(id, json.getString("id"))
        assertEquals(1, json.getInt("schemaVersion"))
        assertEquals("WEAR", json.getString("source"))
        assertEquals(1700000000000L, json.getLong("startedAt"))
        assertEquals(1700000600000L, json.getLong("endedAt"))
        assertTrue(json.isNull("activeDurationMillis"))
        assertTrue(json.isNull("activeDistanceMeters"))
        assertEquals(10, json.length())
        val points = json.getJSONArray("trackPoints")
        val heart = json.getJSONArray("heartRateSamples")
        assertEquals(1003, points.length())
        assertEquals(1003, heart.length())
        for (seq in 0..1002) {
            assertEquals(seq, points.getJSONObject(seq).getInt("seq"))
            assertEquals(seq / 500, points.getJSONObject(seq).getInt("segmentIndex"))
            assertEquals(100.5 + seq / 10000.0, heart.getJSONObject(seq).getDouble("bpm"), 0.0)
        }
        assertTrue(points.getJSONObject(0).isNull("altitude"))
        assertEquals(8.0, points.getJSONObject(0).getDouble("accuracy"), 0.0)
        assertFalse(points.getJSONObject(0).has("elapsedRealtimeMillis"))
        assertFalse(heart.getJSONObject(0).has("activeIntervalStart"))
        storage.openPendingExport(id)!!.use { assertArrayEquals(firstBytes, it.payloadFile.readBytes()) }
        assertTrue(storage.isPending(id))
    }

    @Test fun emptyArraysAndKnownZeroTotalsAreValid() = runBlocking {
        database.activityDao().insertActivity(activity().copy(activeDurationMillis = 0, activeDistanceMeters = 0.0))
        storage.openPendingExport(id)!!.use {
            val json = JSONObject(it.payloadFile.readText())
            assertEquals(0, json.getLong("activeDurationMillis"))
            assertEquals(0.0, json.getDouble("activeDistanceMeters"), 0.0)
            assertEquals(0, json.getJSONArray("trackPoints").length())
            assertEquals(0, json.getJSONArray("heartRateSamples").length())
        }
    }

    @Test fun onlyCompletedPendingRowsCanBeExportedOrAcknowledged() = runBlocking {
        val dao = database.activityDao()
        dao.insertActivity(activity().copy(recordingStatus = RecordingStatus.INTERRUPTED))
        assertNull(storage.openPendingExport(id))
        assertFalse(storage.markAcknowledged(RoutePhoneAcknowledgment(id, 1)))
        dao.updateActivity(activity())
        assertFalse(storage.markAcknowledged(RoutePhoneAcknowledgment(id, 2)))
        assertFalse(storage.markAcknowledged(RoutePhoneAcknowledgment("b83d3703-8cb0-4d27-89ba-3f3ad694ac50", 1)))
        assertTrue(storage.isPending(id))
        assertTrue(storage.markAcknowledged(RoutePhoneAcknowledgment(id, 1)))
        assertFalse(storage.isPending(id))
        assertTrue(storage.needsCleanup(id))
        assertEquals(listOf(id), repository.findTransferWorkIds())
        assertNull(storage.openPendingExport(id))
        assertTrue(storage.markAcknowledged(RoutePhoneAcknowledgment(id, 1)))
        storage.markCleaned(id)
        assertTrue(repository.findTransferWorkIds().isEmpty())
    }

    @Test fun oversizeAndInvalidDataReleaseTemporaryFilesAndKeepPending() = runBlocking {
        val dao = database.activityDao()
        dao.insertActivity(activity())
        val limited = RoomRouteTransferStorage(repository, directory, maximumBytes = 32)
        try { limited.openPendingExport(id); fail() } catch (_: InvalidRouteExportException) { }
        assertTrue(directory.listFiles()!!.isEmpty())
        assertTrue(storage.isPending(id))
        dao.updateActivity(activity().copy(endedAt = null))
        try { storage.openPendingExport(id); fail() } catch (_: InvalidRouteExportException) { }
        assertTrue(directory.listFiles()!!.isEmpty())
        assertTrue(storage.isPending(id))
    }

    /** Activitat sintètica de vuit hores, una mostra GPS i una de pols per segon. */
    @Test fun eightHourPayloadStaysWithinTheAgreedLimit() = runBlocking {
        val dao = database.activityDao()
        val start = 1700000000000L
        dao.insertActivity(activity().copy(endedAt = start + 28_800_000L, activeDurationMillis = 28_800_000L))
        for (pageStart in 0 until 28_800 step 500) {
            val sequences = pageStart until minOf(pageStart + 500, 28_800)
            dao.insertPoints(sequences.map { seq ->
                TrackPointEntity(id, seq, 41.000123, 2.000456, 43.5, 8f,
                    start + seq * 1000L, seq / 14_400, seq * 1000L, 0)
            })
            dao.insertHeartRateSamples(sequences.map { seq ->
                HeartRateSampleEntity(id, seq * 1000L, start + seq * 1000L, 138.5, 0)
            })
        }
        storage.openPendingExport(id)!!.use {
            val bytes = it.payloadFile.length()
            assertTrue(bytes in 1..RouteTransferProtocol.MAX_PAYLOAD_BYTES)
            android.util.Log.i("RutetaTransfer", "Prova sintètica 8h: 28800 punts + 28800 mostres, $bytes bytes.")
        }
        assertTrue(directory.listFiles()!!.isEmpty())
    }

    private fun activity() = ActivityEntity(
        id = id, activityType = "CARRERA", startedAt = 1700000000000L, endedAt = 1700000600000L,
        recordingStatus = RecordingStatus.COMPLETED, transferStatus = TransferStatus.PENDING,
        bootCount = 1, bootEpochMillis = 1700000000000L, lastUpdateElapsedMillis = 600000,
        updatedAt = 1700000600000L
    )
}
