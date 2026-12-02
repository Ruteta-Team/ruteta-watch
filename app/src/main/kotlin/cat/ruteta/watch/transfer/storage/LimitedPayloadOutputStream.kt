package cat.ruteta.watch.transfer.storage

import cat.ruteta.watch.transfer.InvalidRouteExportException
import java.io.FilterOutputStream
import java.io.OutputStream

/** Compta bytes reals després de codificar UTF-8 i talla abans d'escriure per sobre del límit. */
internal class LimitedPayloadOutputStream(
    output: OutputStream,
    private val maximumBytes: Long
) : FilterOutputStream(output) {
    private var written = 0L

    override fun write(value: Int) {
        reserve(1)
        out.write(value)
    }

    override fun write(buffer: ByteArray, offset: Int, length: Int) {
        reserve(length)
        out.write(buffer, offset, length)
    }

    private fun reserve(count: Int) {
        if (count > maximumBytes - written) {
            throw InvalidRouteExportException("El JSON supera el límit de $maximumBytes bytes.")
        }
        written += count
    }
}
