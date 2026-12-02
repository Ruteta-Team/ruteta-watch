package cat.ruteta.watch

import android.content.Context
import androidx.work.WorkerParameters

/**
 * Conserva els noms de classe que WorkManager ja pot tenir desats a la seva base de dades.
 * Els treballs nous es creen amb les classes de transfer.work; aquests adaptadors només
 * permeten acabar els treballs encuats abans de reorganitzar els paquets.
 */
class RouteTransferWorker(context: Context, parameters: WorkerParameters) :
    cat.ruteta.watch.transfer.work.RouteTransferWorker(context, parameters)

class RouteAcknowledgmentWorker(context: Context, parameters: WorkerParameters) :
    cat.ruteta.watch.transfer.work.RouteAcknowledgmentWorker(context, parameters)

class RouteTransferRecoveryWorker(context: Context, parameters: WorkerParameters) :
    cat.ruteta.watch.transfer.work.RouteTransferRecoveryWorker(context, parameters)
