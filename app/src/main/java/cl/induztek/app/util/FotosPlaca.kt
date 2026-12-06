package cl.induztek.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

object FotosPlaca {

    private fun carpeta(contexto: Context): File =
        File(contexto.filesDir, "placas").also { it.mkdirs() }

    fun crearArchivo(contexto: Context): File =
        File(carpeta(contexto), "placa_${System.currentTimeMillis()}.jpg")

    fun uriDe(contexto: Context, archivo: File): Uri =
        FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)

    fun borrar(ruta: String?) {
        if (ruta != null) File(ruta).delete()
    }

    fun cargarReducida(ruta: String, anchoMaximo: Int = 800): Bitmap? {
        val archivo = File(ruta)
        if (!archivo.exists()) return null
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(ruta, medidas)
        var reduccion = 1
        while (medidas.outWidth / reduccion > anchoMaximo) reduccion *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = reduccion }
        return BitmapFactory.decodeFile(ruta, opciones)
    }

    // Igual que cargarReducida, pero desde los bytes descargados del servidor.
    fun decodificarReducida(bytes: ByteArray, anchoMaximo: Int = 800): Bitmap? {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, medidas)
        var reduccion = 1
        while (medidas.outWidth / reduccion > anchoMaximo) reduccion *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = reduccion }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)
    }

    // Antes de subirla, la foto se achica (máx. 1600 px de ancho) y se vuelve a comprimir en JPG al 85 %:
    // una foto de celular puede pesar varios MB y el servidor acepta hasta 5 MB. Además gasta menos datos.
    fun comprimirParaSubir(ruta: String): ByteArray? {
        val imagen = cargarReducida(ruta, anchoMaximo = 1600) ?: return null
        val salida = ByteArrayOutputStream()
        imagen.compress(Bitmap.CompressFormat.JPEG, 85, salida)
        return salida.toByteArray()
    }
}
