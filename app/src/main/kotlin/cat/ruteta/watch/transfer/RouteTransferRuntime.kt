package cat.ruteta.watch.transfer

import android.content.Context
import cat.ruteta.watch.data.ActivityRepository
import cat.ruteta.watch.data.RouteDatabase
import cat.ruteta.watch.transfer.storage.RoomRouteTransferStorage
import cat.ruteta.watch.transfer.wear.WearRoutePhoneTransport
import java.io.File

/** Dependències manuals de procés, independents del cicle de vida de la pantalla i del gravador. */
internal class RouteTransferRuntime private constructor(context: Context) {
    val repository = ActivityRepository(RouteDatabase.get(context))
    val transfer = RoutePhoneTransfer(
        RoomRouteTransferStorage(repository, File(context.cacheDir, "route-transfers")),
        WearRoutePhoneTransport(context)
    )

    companion object {
        @Volatile private var instance: RouteTransferRuntime? = null
        fun get(context: Context): RouteTransferRuntime = instance ?: synchronized(this) {
            instance ?: RouteTransferRuntime(context.applicationContext).also { instance = it }
        }
    }
}
