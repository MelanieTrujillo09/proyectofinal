package com.example.monitorciudadano

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Fechas ----------
fun formatearFecha(iso: String): String = try {
    val formato = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale("es", "MX"))
    OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).format(formato)
} catch (e: Exception) {
    iso.take(16).replace('T', ' ')
}

// ---------- GPS ----------
/** Devuelve (latitud, longitud) del dispositivo o null si no se pudo obtener. Requiere permiso de ubicación. */
@SuppressLint("MissingPermission")
suspend fun obtenerUbicacion(context: Context): Pair<Double, Double>? {
    val cliente = LocationServices.getFusedLocationProviderClient(context)
    val actual = try {
        cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
    } catch (e: Exception) {
        null
    }
    val loc = actual ?: try {
        cliente.lastLocation.await()
    } catch (e: Exception) {
        null
    }
    return loc?.let { it.latitude to it.longitude }
}

// ---------- Fotos ----------
object Fotos {
    private const val LADO_MAX = 1280

    /** Lee la imagen, la reduce a 1280 px y la comprime a JPEG para subirla más rápido. */
    fun comprimir(context: Context, uri: Uri): ByteArray {
        val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            val origen = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(origen) { decoder, info, _ ->
                val mayor = maxOf(info.size.width, info.size.height)
                if (mayor > LADO_MAX) {
                    val r = LADO_MAX.toFloat() / mayor
                    decoder.setTargetSize((info.size.width * r).toInt(), (info.size.height * r).toInt())
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, medidas) }
            var muestra = 1
            while (maxOf(medidas.outWidth, medidas.outHeight) / muestra > LADO_MAX) muestra *= 2
            val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
                ?: error("No se pudo leer la imagen")
        }
        val salida = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, salida)
        return salida.toByteArray()
    }
}
