package cat.ruteta.watch.transfer.wear

import android.util.Log
import cat.ruteta.watch.transfer.work.RouteTransferScheduler
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import java.util.concurrent.TimeUnit

/**
 * Data Layer verifica el paquet i la signatura de l'app remota. WearableListenerService valida
 * el vincle de Play Services; no s'hi afegeix un permís privat que n'impedeixi la vinculació.
 */
class RouteAcknowledgmentService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val ack = WearRoutePhoneTransport.readAcknowledgment(event.dataItem) ?: continue
            try {
                // Aquest callback ja s'executa al fil de fons de WearableListenerService.
                // Només espera l'encuament durable; el treball de Room i la neteja són del worker.
                RouteTransferScheduler.acknowledge(this, ack).result.get(10, TimeUnit.SECONDS)
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                return
            } catch (error: Exception) {
                // El DataItem d'ACK es conserva i es tornarà a consultar en el següent reintent.
                Log.w(WearRoutePhoneTransport.TAG, "No s'ha pogut encuar l'ACK de ${ack.activityId}.", error)
            }
        }
    }
}
