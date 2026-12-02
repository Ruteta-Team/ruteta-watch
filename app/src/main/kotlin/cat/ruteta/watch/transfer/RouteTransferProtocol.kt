package cat.ruteta.watch.transfer

import java.util.UUID

/** Constants compartides amb el mòbil. El límit inclou tot el JSON UTF-8, sense comprimir. */
internal object RouteTransferProtocol {
    const val SCHEMA_VERSION = 1
    const val MAX_PAYLOAD_BYTES = 16L * 1024 * 1024
    const val ACTIVITY_PREFIX = "/ruteta/activities/v1/"
    const val ACK_PREFIX = "/ruteta/activity-acks/v1/"
    const val PAYLOAD_KEY = "payload"
    const val ACTIVITY_ID_KEY = "activityId"
    const val VERSION_KEY = "schemaVersion"

    /** Rebutja també les formes abreujades que UUID.fromString accepta. */
    fun isActivityId(value: String): Boolean =
        runCatching { UUID.fromString(value).toString() == value }.getOrDefault(false)

    /** La ruta i els tipus del DataMap formen part del contracte, no només els valors. */
    fun acknowledgment(path: String?, activityId: Any?, version: Any?): RoutePhoneAcknowledgment? {
        if (activityId !is String || version !is Int || version != SCHEMA_VERSION) return null
        if (!isActivityId(activityId) || path != ACK_PREFIX + activityId) return null
        return RoutePhoneAcknowledgment(activityId, version)
    }
}
