package cat.ruteta.watch.transfer.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cat.ruteta.watch.transfer.RouteTransferRuntime
import cat.ruteta.watch.transfer.wear.WearRoutePhoneTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.guava.await

/** Inclou tant enviaments com retirades interrompudes després de confirmar Room. */
open class RouteTransferRecoveryWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        RouteTransferRuntime.get(applicationContext).repository.findTransferWorkIds().forEach {
            RouteTransferScheduler.send(applicationContext, it).result.await()
        }
        Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(WearRoutePhoneTransport.TAG, "No s'han pogut recuperar les transferències.", error)
        Result.retry()
    }
}
