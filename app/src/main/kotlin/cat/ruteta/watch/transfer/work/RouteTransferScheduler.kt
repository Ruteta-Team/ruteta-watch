package cat.ruteta.watch.transfer.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.workDataOf
import cat.ruteta.watch.transfer.RoutePhoneAcknowledgment
import cat.ruteta.watch.transfer.RouteTransferProtocol
import java.util.concurrent.TimeUnit

internal object RouteTransferScheduler {
    const val ID_KEY = "activityId"
    const val VERSION_KEY = "schemaVersion"

    fun send(context: Context, activityId: String): Operation {
        require(RouteTransferProtocol.isActivityId(activityId))
        val request = OneTimeWorkRequestBuilder<RouteTransferWorker>()
            .setInputData(workDataOf(ID_KEY to activityId))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // Sense restricció CONNECTED: Data Layer també funciona amb Bluetooth sense Internet.
        return WorkManager.getInstance(context).enqueueUniqueWork(
            "route-transfer-$activityId", ExistingWorkPolicy.KEEP, request
        )
    }

    fun acknowledge(context: Context, ack: RoutePhoneAcknowledgment): Operation {
        val request = OneTimeWorkRequestBuilder<RouteAcknowledgmentWorker>()
            .setInputData(workDataOf(ID_KEY to ack.activityId, VERSION_KEY to ack.schemaVersion))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // Una cua separada evita esperar el backoff d'un enviament sense connexió.
        return WorkManager.getInstance(context).enqueueUniqueWork(
            "route-ack-${ack.activityId}", ExistingWorkPolicy.KEEP, request
        )
    }

    fun recover(context: Context): Operation = WorkManager.getInstance(context).enqueueUniqueWork(
        "route-transfer-recovery", ExistingWorkPolicy.KEEP,
        OneTimeWorkRequestBuilder<RouteTransferRecoveryWorker>().build()
    )
}
