package cat.ruteta.watch.transfer.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cat.ruteta.watch.transfer.InvalidRouteExportException
import cat.ruteta.watch.transfer.RouteTransferProtocol
import cat.ruteta.watch.transfer.RouteTransferRuntime
import cat.ruteta.watch.transfer.wear.WearRoutePhoneTransport
import kotlinx.coroutines.CancellationException

/** Un únic treball viu per UUID. Els errors temporals i l'absència d'ACK mantenen PENDING. */
open class RouteTransferWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(RouteTransferScheduler.ID_KEY) ?: return Result.failure()
        if (!RouteTransferProtocol.isActivityId(id)) return Result.failure()
        return try {
            val pending = RouteTransferRuntime.get(applicationContext).transfer.synchronize(id)
            if (pending) Result.retry() else Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (invalid: InvalidRouteExportException) {
            Log.e(WearRoutePhoneTransport.TAG, "Exportació rebutjada per $id; es conserva PENDING.", invalid)
            Result.failure()
        } catch (error: Exception) {
            Log.w(WearRoutePhoneTransport.TAG, "Transferència temporalment pendent per $id.", error)
            Result.retry()
        }
    }
}
