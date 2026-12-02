package cat.ruteta.watch.transfer.wear

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import cat.ruteta.watch.transfer.RoutePhoneAcknowledgment
import cat.ruteta.watch.transfer.RoutePhoneExport
import cat.ruteta.watch.transfer.RoutePhoneTransport
import cat.ruteta.watch.transfer.RouteTransferProtocol
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Adaptador de Data Layer: dades persistents per activitat, sense dependre d'una connexió activa. */
internal class WearRoutePhoneTransport(context: Context) : RoutePhoneTransport {
    private val client = Wearable.getDataClient(context.applicationContext)
    private val nodes = Wearable.getNodeClient(context.applicationContext)

    override suspend fun submit(export: RoutePhoneExport) {
        require(export.schemaVersion == RouteTransferProtocol.SCHEMA_VERSION)
        require(RouteTransferProtocol.isActivityId(export.activityId))
        require(export.payloadFile.length() in 1..RouteTransferProtocol.MAX_PAYLOAD_BYTES)
        // El descriptor i el fitxer han de continuar vius fins que Play Services acabi de copiar-los.
        withContext(NonCancellable) {
            ParcelFileDescriptor.open(export.payloadFile, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                val request = PutDataMapRequest.create(RouteTransferProtocol.ACTIVITY_PREFIX + export.activityId)
                request.dataMap.putAsset(RouteTransferProtocol.PAYLOAD_KEY, Asset.createFromFd(fd))
                client.putDataItem(request.asPutDataRequest().setUrgent()).await()
            }
        }
        Log.i(TAG, "Publicada activitat ${export.activityId} (${export.payloadFile.length()} bytes); pendent d'ACK.")
    }

    override suspend fun findAcknowledgment(activityId: String): RoutePhoneAcknowledgment? {
        val uri = Uri.Builder().scheme("wear").authority("*")
            .path(RouteTransferProtocol.ACK_PREFIX + activityId).build()
        // El buffer pertany a aquesta consulta i s'allibera encara que el DataMap sigui invàlid.
        val items = client.getDataItems(uri, DataClient.FILTER_LITERAL).await()
        try {
            for (item in items) {
                readAcknowledgment(item)?.let { return it }
            }
            return null
        } finally {
            items.release()
        }
    }

    override suspend fun removeActivity(activityId: String) {
        require(RouteTransferProtocol.isActivityId(activityId))
        val localNode = nodes.localNode.await()
        val uri = Uri.Builder().scheme("wear").authority(localNode.id)
            .path(RouteTransferProtocol.ACTIVITY_PREFIX + activityId).build()
        client.deleteDataItems(uri, DataClient.FILTER_LITERAL).await()
        // Es conserva expressament el DataItem d'ACK del mòbil per recuperar-lo després.
    }

    companion object {
        const val TAG = "RutetaTransfer"

        /** S'executa abans que el buffer d'esdeveniments deixi de ser vàlid. */
        fun readAcknowledgment(item: DataItem): RoutePhoneAcknowledgment? {
            if (item.uri.scheme != "wear" || item.uri.host.isNullOrEmpty()) return null
            return try {
                val map = DataMapItem.fromDataItem(item).dataMap
                RouteTransferProtocol.acknowledgment(
                    item.uri.path,
                    map.get<Any>(RouteTransferProtocol.ACTIVITY_ID_KEY),
                    map.get<Any>(RouteTransferProtocol.VERSION_KEY)
                ).also { if (it == null) Log.w(TAG, "ACK rebutjat: ruta, UUID, tipus o versió incorrectes.") }
            } catch (error: RuntimeException) {
                Log.w(TAG, "ACK amb DataMap invàlid.", error)
                null
            }
        }
    }
}
