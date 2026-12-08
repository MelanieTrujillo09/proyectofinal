package com.example.monitorciudadano

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun NuevoReporteScreen(vm: AppViewModel, alEnviar: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var categoria by rememberSaveable { mutableStateOf("alumbrado") }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var latitud by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitud by rememberSaveable { mutableStateOf<Double?>(null) }
    var buscandoGps by rememberSaveable { mutableStateOf(false) }
    var errorGps by rememberSaveable { mutableStateOf<String?>(null) }
    var fotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }

    // ----- GPS automático -----
    fun buscarUbicacion() {
        scope.launch {
            buscandoGps = true
            errorGps = null
            val r = obtenerUbicacion(context)
            if (r != null) {
                latitud = r.first
                longitud = r.second
            } else {
                errorGps = "No se pudo obtener la ubicación. Activa el GPS e inténtalo de nuevo."
            }
            buscandoGps = false
        }
    }

    val permisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.any { it }) {
            buscarUbicacion()
        } else {
            errorGps = "Se necesita el permiso de ubicación para registrar dónde está la falla."
        }
    }

    fun solicitarUbicacion() {
        val fina = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val aprox = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fina == PackageManager.PERMISSION_GRANTED || aprox == PackageManager.PERMISSION_GRANTED) {
            buscarUbicacion()
        } else {
            permisoUbicacion.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    LaunchedEffect(Unit) {
        if (latitud == null) solicitarUbicacion()
    }

    // ----- Foto: cámara y galería -----
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) fotoUri = uriCamara
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) fotoUri = uri
    }

    fun tomarFoto() {
        val carpeta = File(context.cacheDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, "reporte_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        uriCamara = uri
        camara.launch(uri)
    }

    val lat = latitud
    val lon = longitud
    val puedeEnviar = titulo.isNotBlank() && lat != null && lon != null && !vm.ocupado

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("¿Qué quieres reportar?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Catalogo.categorias) { c ->
                FilterChip(
                    selected = categoria == c.id,
                    onClick = { categoria = c.id },
                    label = { Text(c.nombre) },
                    leadingIcon = { Icon(c.icono, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Título (ej. Poste sin luz)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción (opcional)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        // ----- Tarjeta de ubicación -----
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Ubicación de la falla", fontWeight = FontWeight.SemiBold)
                    when {
                        buscandoGps -> Text("Obteniendo ubicación…", style = MaterialTheme.typography.bodySmall)
                        lat != null && lon != null -> Text(
                            String.format(Locale.US, "Lat %.6f, Lon %.6f", lat, lon),
                            style = MaterialTheme.typography.bodySmall
                        )
                        else -> Text(
                            errorGps ?: "Sin ubicación todavía",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (buscandoGps) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { solicitarUbicacion() }) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Actualizar ubicación")
                    }
                }
            }
        }

        // ----- Evidencia fotográfica -----
        Text("Evidencia fotográfica", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { tomarFoto() }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Tomar foto")
            }
            OutlinedButton(onClick = { galeria.launch("image/*") }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Galería")
            }
        }
        if (fotoUri != null) {
            Box {
                AsyncImage(
                    model = fotoUri,
                    contentDescription = "Foto del reporte",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            OutlinedButton(onClick = { fotoUri = null }) { Text("Quitar foto") }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                if (lat != null && lon != null) {
                    vm.enviarReporte(
                        categoria = categoria,
                        titulo = titulo.trim(),
                        descripcion = descripcion.trim().ifBlank { null },
                        latitud = lat,
                        longitud = lon,
                        foto = fotoUri,
                        alTerminar = alEnviar
                    )
                }
            },
            enabled = puedeEnviar,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (vm.ocupado) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Enviar reporte")
            }
        }
        if (lat == null || lon == null) {
            Text(
                "Para enviar el reporte se necesita la ubicación GPS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
