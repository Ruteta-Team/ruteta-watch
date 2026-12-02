package cat.ruteta.watch.transfer

import java.io.Closeable
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordina Room i Data Layer. La instància del procés serialitza enviaments i confirmacions;
 * WorkManager conserva els reintents quan el procés o el rellotge s'aturen.
 */
internal class RoutePhoneTransfer(
    private val storage: RouteTransferStorage,
    private val transport: RoutePhoneTransport
) {
    private val operations = Mutex()

    /** Publicar només deixa les dades a Play Services; mai confirma l'emmagatzematge al mòbil. */
    suspend fun sendPendingActivity(activityId: String) = operations.withLock {
        require(RouteTransferProtocol.isActivityId(activityId))
        submitPending(activityId)
    }

    /** Desa primer la confirmació. Si falla la retirada, Room conserva la neteja pendent. */
    suspend fun onPhoneAcknowledged(acknowledgment: RoutePhoneAcknowledgment) = operations.withLock {
        acknowledge(acknowledgment)
    }

    /**
     * Recupera confirmacions ja presents encara que no hi hagi un nou esdeveniment.
     * Retorna true mentre calgui esperar la confirmació del mòbil.
     */
    suspend fun synchronize(activityId: String): Boolean = operations.withLock {
        require(RouteTransferProtocol.isActivityId(activityId))
        if (storage.needsCleanup(activityId)) {
            cleanup(activityId)
            return@withLock false
        }
        if (!storage.isPending(activityId)) return@withLock false
        transport.findAcknowledgment(activityId)?.let { ack ->
            // Una implementació de transport tampoc pot confirmar un altre UUID.
            if (ack.activityId == activityId) acknowledge(ack)
        }
        submitPending(activityId)
        storage.isPending(activityId)
    }

    private suspend fun submitPending(activityId: String) {
        val export = storage.openPendingExport(activityId) ?: return
        export.use { transport.submit(it) }
    }

    private suspend fun acknowledge(acknowledgment: RoutePhoneAcknowledgment) {
        if (RouteTransferProtocol.acknowledgment(
                RouteTransferProtocol.ACK_PREFIX + acknowledgment.activityId,
                acknowledgment.activityId,
                acknowledgment.schemaVersion
            ) == null) return
        if (storage.markAcknowledged(acknowledgment)) cleanup(acknowledgment.activityId)
    }

    private suspend fun cleanup(activityId: String) {
        transport.removeActivity(activityId)
        storage.markCleaned(activityId)
    }
}

/** L'exportació és una instantània coherent de dades finalitzades i immutables. */
internal interface RouteTransferStorage {
    suspend fun openPendingExport(activityId: String): RoutePhoneExport?
    suspend fun isPending(activityId: String): Boolean
    /** Retorna true si existeix una activitat finalitzada i confirmada, també en un ACK repetit. */
    suspend fun markAcknowledged(acknowledgment: RoutePhoneAcknowledgment): Boolean
    suspend fun needsCleanup(activityId: String): Boolean
    suspend fun markCleaned(activityId: String)
}

internal interface RoutePhoneTransport {
    suspend fun submit(export: RoutePhoneExport)
    suspend fun findAcknowledgment(activityId: String): RoutePhoneAcknowledgment?
    /** Elimina exclusivament el DataItem d'activitat creat per aquest rellotge. */
    suspend fun removeActivity(activityId: String)
}

/** El propietari ha de tancar l'exportació, també si el transport falla o es cancel·la. */
internal data class RoutePhoneExport(
    val activityId: String,
    val schemaVersion: Int,
    val payloadFile: File
) : Closeable {
    override fun close() {
        check(payloadFile.delete() || !payloadFile.exists()) { "No s'ha pogut retirar l'exportació temporal." }
    }
}

internal data class RoutePhoneAcknowledgment(val activityId: String, val schemaVersion: Int)

/** Error permanent de les dades o del límit acordat; no canvia l'estat PENDING. */
internal class InvalidRouteExportException(message: String) : IllegalArgumentException(message)
