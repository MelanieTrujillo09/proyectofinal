package com.example.monitorciudadano

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleReporteScreen(vm: AppViewModel, r: Reporte) {
    BackHandler { vm.cerrarDetalle() }
    val cat = Catalogo.categoria(r.categoria)
    val colorEstado = Estados.color(r.estado)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Detalle del reporte") },
                navigationIcon = {
                    IconButton(onClick = { vm.cerrarDetalle() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (r.fotoUrl != null) {
                AsyncImage(
                    model = r.fotoUrl,
                    contentDescription = "Evidencia",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Text(r.titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(cat.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(cat.nombre, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.size(10.dp))
                EstadoChip(r.estado)
            }

            // ----- Avance -----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Avance de la atención", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(
                    progress = { r.avance / 100f },
                    color = colorEstado,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text("${r.avance}% completado", style = MaterialTheme.typography.bodySmall)
                LineaEstados(r.estado)
            }

            if (!r.descripcion.isNullOrBlank()) {
                Text("Descripción", fontWeight = FontWeight.SemiBold)
                Text(r.descripcion)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(6.dp))
                Text(
                    String.format(Locale.US, "%.6f, %.6f", r.latitud, r.longitud),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                "Enviado: ${formatearFecha(r.creadoEn)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )

            // ----- Historial -----
            Text("Historial de estados", fontWeight = FontWeight.SemiBold)
            if (vm.historial.isEmpty()) {
                Text("Cargando historial…", style = MaterialTheme.typography.bodySmall)
            } else {
                vm.historial.forEach { h ->
                    val texto = if (h.estadoAnterior == null) {
                        "Reporte creado (${Estados.etiqueta(h.estadoNuevo)})"
                    } else {
                        "${Estados.etiqueta(h.estadoAnterior)} → ${Estados.etiqueta(h.estadoNuevo)}"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .background(Estados.color(h.estadoNuevo), CircleShape)
                        )
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text(texto, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatearFecha(h.fecha),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Pasos del ciclo de vida: Pendiente → En proceso → Completado. */
@Composable
private fun LineaEstados(estado: String) {
    if (estado == "rechazado") {
        Text(
            "Este reporte fue rechazado por la autoridad.",
            color = Estados.color("rechazado"),
            style = MaterialTheme.typography.bodySmall
        )
        return
    }
    val pasos = listOf("pendiente", "en_proceso", "completado")
    val actual = pasos.indexOf(estado)
    Row(Modifier.fillMaxWidth()) {
        pasos.forEachIndexed { i, paso ->
            val activo = i <= actual
            val color = if (activo) Estados.color(paso) else Color(0xFFBDBDBD)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(color, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (activo) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    Estados.etiqueta(paso),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = if (activo) color else Color.Gray
                )
            }
        }
    }
}
