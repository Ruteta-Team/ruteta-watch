package cat.ruteta.watch.transfer.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cat.ruteta.watch.transfer.RouteTransferProtocol
import cat.ruteta.watch.transfer.RouteTransferRuntime
import cat.ruteta.watch.transfer.wear.WearRoutePhoneTransport
import kotlinx.coroutines.CancellationException

/** L'ACK és persistent a WorkManager abans de sortir del callback de Data Layer. */
open class RouteAcknowledgmentWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(RouteTransferScheduler.ID_KEY) ?: return Result.failure()
        val version = inputData.getInt(RouteTransferScheduler.VERSION_KEY, -1)
        val ack = RouteTransferProtocol.acknowledgment(RouteTransferProtocol.ACK_PREFIX + id, id, version)
            ?: return Result.failure()
        return try {
            RouteTransferRuntime.get(applicationContext).transfer.onPhoneAcknowledged(ack)
            Log.i(WearRoutePhoneTransport.TAG, "ACK processat per $id.")
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(WearRoutePhoneTransport.TAG, "Cal reprendre la confirmació o la neteja de $id.", error)
            Result.retry()
        }
    }
}
