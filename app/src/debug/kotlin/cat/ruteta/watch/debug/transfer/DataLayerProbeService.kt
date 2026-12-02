package cat.ruteta.watch.debug.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.util.UUID

class DataLayerProbeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val path = when (intent.action) {
            "cat.ruteta.debug.PING" -> "/ruteta/debug/ping"
            "cat.ruteta.debug.SEND_ACTIVITY" -> "/ruteta/debug/activity-v1"
            else -> return
        }

        val pending = goAsync()
        val messages = Wearable.getMessageClient(context)
        Wearable.getNodeClient(context).connectedNodes
            .onSuccessTask { nodes ->
                check(nodes.isNotEmpty()) { "No connected Wear OS Data Layer nodes" }
                val payload = if (path == "/ruteta/debug/ping") {
                    UUID.randomUUID().toString().encodeToByteArray()
                } else {
                    context.assets.open("wear-activity-v1.json").use { it.readBytes() }
                }
                Log.i("RutetaDataLayer", "Sending $path (${payload.size} bytes)")
                Tasks.whenAll(nodes.map { node ->
                    messages.sendMessage(node.id, path, payload)
                })
            }
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) Log.e("RutetaDataLayer", "Send failed for $path", task.exception)
                pending.finish()
            }
    }
}

class DataLayerProbeService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == "/ruteta/debug/pong") {
            Log.i("RutetaDataLayer", "PONG received: ${event.data.decodeToString()}")
        } else if (event.path == "/ruteta/debug/activity-ack") {
            Log.i("RutetaDataLayer", "Activity ACK received: ${event.data.decodeToString()}")
        }
    }
}
