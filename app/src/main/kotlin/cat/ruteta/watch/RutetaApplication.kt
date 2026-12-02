package cat.ruteta.watch

import android.app.Application
import cat.ruteta.watch.transfer.work.RouteTransferScheduler

/** Room és la font de veritat: un reinici també cobreix el buit entre el commit i l'encuament. */
class RutetaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        RouteTransferScheduler.recover(this)
    }
}
