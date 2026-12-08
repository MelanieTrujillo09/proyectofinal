package com.example.monitorciudadano

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------- Modelos que se leen/escriben en Supabase ----------

@Serializable
data class Perfil(
    val id: String,
    val nombre: String = "",
    val email: String? = null,
    val rol: String = "ciudadano"
)

@Serializable
data class Reporte(
    val id: String,
    @SerialName("usuario_id") val usuarioId: String,
    val categoria: String,
    val titulo: String,
    val descripcion: String? = null,
    val latitud: Double,
    val longitud: Double,
    @SerialName("foto_url") val fotoUrl: String? = null,
    val estado: String = "pendiente",
    val avance: Int = 0,
    @SerialName("creado_en") val creadoEn: String = "",
    @SerialName("actualizado_en") val actualizadoEn: String = ""
)

/** Datos que envía el ciudadano. El estado y el avance los pone la base de datos (pendiente / 0). */
@Serializable
data class NuevoReporte(
    @SerialName("usuario_id") val usuarioId: String,
    val categoria: String,
    val titulo: String,
    val descripcion: String? = null,
    val latitud: Double,
    val longitud: Double,
    @SerialName("foto_url") val fotoUrl: String? = null
)

@Serializable
data class Historial(
    val id: Long,
    @SerialName("reporte_id") val reporteId: String,
    @SerialName("estado_anterior") val estadoAnterior: String? = null,
    @SerialName("estado_nuevo") val estadoNuevo: String,
    val fecha: String = ""
)

// ---------- Catálogos de la interfaz ----------

data class Categoria(val id: String, val nombre: String, val icono: ImageVector)

object Catalogo {
    val categorias = listOf(
        Categoria("alumbrado", "Alumbrado", Icons.Filled.Lightbulb),
        Categoria("calles", "Calles y baches", Icons.Filled.Construction),
        Categoria("alcantarillado", "Alcantarillado", Icons.Filled.WaterDrop),
        Categoria("agua", "Agua potable", Icons.Filled.Opacity),
        Categoria("basura", "Basura", Icons.Filled.Delete),
        Categoria("otro", "Otro", Icons.Filled.Warning)
    )

    fun categoria(id: String): Categoria =
        categorias.firstOrNull { it.id == id } ?: categorias.last()
}

object Estados {
    fun etiqueta(estado: String): String = when (estado) {
        "pendiente" -> "Pendiente"
        "en_proceso" -> "En proceso"
        "completado" -> "Completado"
        "rechazado" -> "Rechazado"
        else -> estado
    }

    fun color(estado: String): Color = when (estado) {
        "pendiente" -> Color(0xFFF9A825)
        "en_proceso" -> Color(0xFF1976D2)
        "completado" -> Color(0xFF2E7D32)
        "rechazado" -> Color(0xFFC62828)
        else -> Color.Gray
    }
}
