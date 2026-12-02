package cat.ruteta.watch.debug.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import cat.ruteta.watch.data.RouteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** Diagnòstic de només lectura per ADB. No exposa coordenades ni valors de pols. */
class RouteTransferDiagnosticsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "cat.ruteta.debug.TRANSFER_STATUS") return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8_000) {
                    RouteDatabase.get(context).openHelper.readableDatabase.query("""
                        SELECT a.id, a.recordingStatus, a.transferStatus, a.transferCleanupPending,
                          (SELECT COUNT(*) FROM track_points p WHERE p.activityId = a.id),
                          (SELECT COUNT(DISTINCT p.segmentIndex) FROM track_points p WHERE p.activityId = a.id),
                          (SELECT COUNT(*) FROM heart_rate_samples h WHERE h.activityId = a.id)
                        FROM activities a ORDER BY a.updatedAt DESC LIMIT 10
                    """.trimIndent()).use { rows ->
                        while (rows.moveToNext()) {
                            Log.i("RutetaTransfer", "Local ${rows.getString(0)}: ${rows.getString(1)} " +
                                "${rows.getString(2)}, cleanup=${rows.getInt(3)}, " +
                                "points=${rows.getInt(4)}, segments=${rows.getInt(5)}, heartRates=${rows.getInt(6)}.")
                        }
                    }
                }
            } catch (error: Exception) {
                Log.e("RutetaTransfer", "No s'ha pogut consultar l'estat local.", error)
            } finally {
                pending.finish()
            }
        }
    }
}
