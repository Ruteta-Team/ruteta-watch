package cat.ruteta.watch.transfer

import cat.ruteta.watch.transfer.storage.LimitedPayloadOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RoutePhoneTransferTest {
    @get:Rule val temporary = TemporaryFolder()
    private val id = "a83d3703-8cb0-4d27-89ba-3f3ad694ac50"
    private val other = "b83d3703-8cb0-4d27-89ba-3f3ad694ac50"

    @Test fun publicationKeepsPendingAndDeletesTemporaryFile() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage)
        RoutePhoneTransfer(storage, transport).sendPendingActivity(id)
        assertTrue(storage.pending)
        assertFalse(storage.lastFile!!.exists())
        assertEquals(1, transport.submissions)
        assertEquals(0, transport.removals)
    }

    @Test fun temporaryFailureAndCancellationReleaseTheExport() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage).apply { failSubmit = true }
        val transfer = RoutePhoneTransfer(storage, transport)
        try { transfer.sendPendingActivity(id); fail("Cal propagar la fallada.") } catch (_: IOException) { }
        assertTrue(storage.pending)
        assertFalse(storage.lastFile!!.exists())
        transport.failSubmit = false
        transport.entered = CompletableDeferred()
        transport.release = CompletableDeferred()
        val job = launch { transfer.sendPendingActivity(id) }
        transport.entered!!.await()
        job.cancelAndJoin()
        assertTrue(storage.pending)
        assertFalse(storage.lastFile!!.exists())
    }

    @Test fun invalidAcknowledgmentsNeverChangeRoomOrDeleteAnActivity() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage)
        val transfer = RoutePhoneTransfer(storage, transport)
        transfer.onPhoneAcknowledged(RoutePhoneAcknowledgment(id, 2))
        transfer.onPhoneAcknowledged(RoutePhoneAcknowledgment(other, 1))
        transfer.onPhoneAcknowledged(RoutePhoneAcknowledgment("bad-id", 1))
        assertTrue(storage.pending)
        assertEquals(0, transport.removals)
    }

    @Test fun acknowledgmentIsDurableBeforeCleanupAndRepeatedAckIsHarmless() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage).apply { failRemove = true }
        val transfer = RoutePhoneTransfer(storage, transport)
        try { transfer.onPhoneAcknowledged(RoutePhoneAcknowledgment(id, 1)); fail() } catch (_: IOException) { }
        assertFalse(storage.pending)
        assertTrue(storage.cleanup)
        // Simula un procés nou: només l'estat durable de storage es conserva.
        transport.failRemove = false
        assertFalse(RoutePhoneTransfer(storage, transport).synchronize(id))
        assertFalse(storage.cleanup)
        transfer.onPhoneAcknowledged(RoutePhoneAcknowledgment(id, 1))
        assertFalse(storage.pending)
        assertFalse(storage.cleanup)
        assertEquals(0, transport.submissions)
    }

    @Test fun existingAckIsReconciledWithoutRepublishing() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage).apply { ack = RoutePhoneAcknowledgment(id, 1) }
        assertFalse(RoutePhoneTransfer(storage, transport).synchronize(id))
        assertFalse(storage.pending)
        assertEquals(0, transport.submissions)
    }

    @Test fun reconciliationCannotApplyAnAckForAnotherActivity() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage).apply { ack = RoutePhoneAcknowledgment(other, 1) }
        assertTrue(RoutePhoneTransfer(storage, transport).synchronize(id))
        assertTrue(storage.pending)
        assertEquals(0, transport.removals)
    }

    @Test fun concurrentJobsNeverSubmitTheSameActivitySimultaneously() = runBlocking {
        val storage = Storage()
        val transport = Transport(storage)
        val transfer = RoutePhoneTransfer(storage, transport)
        (1..8).map { async { transfer.sendPendingActivity(id) } }.awaitAll()
        assertEquals(1, transport.maximumActive)
        assertFalse(storage.lastFile!!.exists())
    }

    @Test fun ackRequiresExactPathUuidAndIntegerVersion() {
        assertNotNull(RouteTransferProtocol.acknowledgment(RouteTransferProtocol.ACK_PREFIX + id, id, 1))
        for (path in listOf(null, "/ruteta/debug/activity-ack", RouteTransferProtocol.ACK_PREFIX + other,
                RouteTransferProtocol.ACK_PREFIX + id + "/extra")) {
            assertNull(RouteTransferProtocol.acknowledgment(path, id, 1))
        }
        for (version in listOf(null, "1", 1L, 1.0, 2)) {
            assertNull(RouteTransferProtocol.acknowledgment(RouteTransferProtocol.ACK_PREFIX + id, id, version))
        }
        assertFalse(RouteTransferProtocol.isActivityId("1-1-1-1-1"))
    }

    @Test fun byteLimitIsExactAndCountsUtf8InsteadOfCharacters() {
        assertEquals(16L * 1024 * 1024, RouteTransferProtocol.MAX_PAYLOAD_BYTES)
        val output = ByteArrayOutputStream()
        val stream = LimitedPayloadOutputStream(output, 4)
        val bytes = "àà".toByteArray(Charsets.UTF_8)
        stream.write(bytes)
        assertEquals(4, output.size())
        try { stream.write(0); fail() } catch (_: InvalidRouteExportException) { }
        assertEquals(4, output.size())
    }

    private inner class Storage : RouteTransferStorage {
        var pending = true
        var acknowledged = false
        var cleanup = false
        var lastFile: File? = null
        override suspend fun openPendingExport(activityId: String): RoutePhoneExport? {
            if (!pending || activityId != id) return null
            val file = temporary.newFile().apply { writeText("{}") }
            lastFile = file
            return RoutePhoneExport(id, 1, file)
        }
        override suspend fun isPending(activityId: String) = pending && activityId == id
        override suspend fun markAcknowledged(acknowledgment: RoutePhoneAcknowledgment): Boolean {
            if (acknowledgment.activityId != id) return false
            if (pending) { pending = false; acknowledged = true; cleanup = true }
            return acknowledged
        }
        override suspend fun needsCleanup(activityId: String) = cleanup && activityId == id
        override suspend fun markCleaned(activityId: String) { cleanup = false }
    }

    private inner class Transport(private val storage: Storage) : RoutePhoneTransport {
        var submissions = 0
        var removals = 0
        var failSubmit = false
        var failRemove = false
        var ack: RoutePhoneAcknowledgment? = null
        var entered: CompletableDeferred<Unit>? = null
        var release: CompletableDeferred<Unit>? = null
        var active = 0
        var maximumActive = 0
        override suspend fun submit(export: RoutePhoneExport) {
            assertTrue(export.payloadFile.exists())
            active++
            maximumActive = maxOf(active, maximumActive)
            try {
                entered?.complete(Unit)
                release?.await()
                yield()
                if (failSubmit) throw IOException("Sense connexió.")
                submissions++
            } finally { active-- }
        }
        override suspend fun findAcknowledgment(activityId: String) = ack
        override suspend fun removeActivity(activityId: String) {
            assertFalse("Cal confirmar Room abans d'esborrar.", storage.pending)
            if (failRemove) throw IOException("Neteja interrompuda.")
            removals++
        }
    }
}
