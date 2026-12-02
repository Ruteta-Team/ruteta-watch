package cat.ruteta.watch.testing

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/** Les proves no han d'activar la recuperació ni transferir les gravacions reals de l'usuari. */
class RouteTransferTestRunner : AndroidJUnitRunner() {
    override fun newApplication(loader: ClassLoader, name: String, context: Context): Application =
        super.newApplication(loader, Application::class.java.name, context)
}
