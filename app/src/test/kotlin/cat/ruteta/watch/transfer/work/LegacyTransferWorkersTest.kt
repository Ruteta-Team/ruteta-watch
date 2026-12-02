package cat.ruteta.watch.transfer.work

import android.content.Context
import androidx.work.WorkerParameters
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyTransferWorkersTest {
    /** Els noms ja persistits han de continuar resolent un worker amb constructor públic. */
    @Test fun queuedWorkerClassNamesRemainLoadable() {
        val replacements = mapOf(
            "cat.ruteta.watch.RouteTransferWorker" to RouteTransferWorker::class.java,
            "cat.ruteta.watch.RouteAcknowledgmentWorker" to RouteAcknowledgmentWorker::class.java,
            "cat.ruteta.watch.RouteTransferRecoveryWorker" to RouteTransferRecoveryWorker::class.java
        )
        replacements.forEach { (oldName, replacement) ->
            val legacy = Class.forName(oldName, false, javaClass.classLoader)
            assertTrue(oldName, replacement.isAssignableFrom(legacy))
            assertNotNull(legacy.getConstructor(Context::class.java, WorkerParameters::class.java))
        }
    }
}
