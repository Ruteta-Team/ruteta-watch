package cat.ruteta.watch

/**
 * Watch-side transfer skeleton. The recording service will schedule a transfer after
 * committing the finished activity and its PENDING status.
 *
 * The worker will call sendPendingActivity on startup or retry. The phone receiver
 * must save by activity ID so duplicate deliveries are safe. Its acknowledgment
 * confirms durable phone storage and leaves backend upload to the phone.
 */
internal class RoutePhoneTransfer(
    private val storage: RouteTransferStorage,
    private val transport: RoutePhoneTransport
) {
    /**
     * Pendent d'implementar. Ha d'obtenir l'exportació de [RouteTransferStorage] i lliurar-la a
     * [RoutePhoneTransport]; l'activitat queda pendent fins a la confirmació del telèfon.
     */
    suspend fun sendPendingActivity(activityId: String): Unit =
        TODO("Load the pending export and submit it through Wear OS Data Layer")

    /**
     * Pendent d'implementar. Ha d'aplicar una confirmació del telèfon a través de
     * [RouteTransferStorage] si coincideixen l'activitat i la versió.
     */
    suspend fun onPhoneAcknowledged(acknowledgment: RoutePhoneAcknowledgment): Unit =
        TODO("Mark the matching pending activity as acknowledged")
}

/** Implement this contract in the future Room repository. Exports contain only finalized data. */
internal interface RouteTransferStorage {
    /**
     * Ha d'obrir l'exportació local d'una activitat finalitzada i pendent. Retorna null si no hi ha
     * cap exportació disponible.
     */
    suspend fun openPendingExport(activityId: String): RoutePhoneExport?

    /**
     * Ha de marcar com a confirmada, en una sola operació, l'activitat pendent que coincideix amb la
     * confirmació.
     */
    suspend fun markAcknowledged(acknowledgment: RoutePhoneAcknowledgment)
}

/**
 * The future transport implementation will use Wear OS Data Layer. Submission
 * returns when the transport accepts the payload for delivery.
 */
internal interface RoutePhoneTransport {
    /**
     * Ha de lliurar el fitxer al transport de Wear OS. L'acceptació del transport encara no confirma
     * que el telèfon hagi desat l'activitat.
     */
    suspend fun submit(export: RoutePhoneExport)
}

/** A local file containing versioned activity metadata and the ordered route segments. */
internal data class RoutePhoneExport(
    val activityId: String,
    val schemaVersion: Int,
    val payloadFile: java.io.File
)

internal data class RoutePhoneAcknowledgment(
    val activityId: String,
    val schemaVersion: Int
)
