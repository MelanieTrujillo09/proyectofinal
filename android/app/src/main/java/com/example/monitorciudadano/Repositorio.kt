package com.example.monitorciudadano

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/** Cliente único de Supabase para toda la app (Auth + Base de datos + Storage). */
object SupabaseApp {
    val client = createSupabaseClient(
        supabaseUrl = Config.SUPABASE_URL,
        supabaseKey = Config.SUPABASE_KEY
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}

/** Todas las operaciones contra el backend en un solo lugar. */
object Repositorio {
    private val c get() = SupabaseApp.client

    // ----- Autenticación -----
    suspend fun esperarSesion() = c.auth.awaitInitialization()

    fun usuarioActualId(): String? = c.auth.currentUserOrNull()?.id

    suspend fun iniciarSesion(correo: String, clave: String) {
        c.auth.signInWith(Email) {
            email = correo
            password = clave
        }
    }

    suspend fun registrar(nombre: String, correo: String, clave: String) {
        c.auth.signUpWith(Email) {
            email = correo
            password = clave
            // El trigger de la base de datos lee "nombre" para crear el perfil
            data = buildJsonObject { put("nombre", nombre) }
        }
    }

    suspend fun cerrarSesion() = c.auth.signOut()

    // ----- Datos -----
    suspend fun obtenerPerfil(id: String): Perfil =
        c.from("profiles").select {
            filter { eq("id", id) }
        }.decodeSingle<Perfil>()

    suspend fun misReportes(usuarioId: String): List<Reporte> =
        c.from("reportes").select {
            filter { eq("usuario_id", usuarioId) }
            order(column = "creado_en", order = Order.DESCENDING)
        }.decodeList<Reporte>()

    suspend fun historial(reporteId: String): List<Historial> =
        c.from("historial_estados").select {
            filter { eq("reporte_id", reporteId) }
            order(column = "fecha", order = Order.ASCENDING)
        }.decodeList<Historial>()

    suspend fun crearReporte(nuevo: NuevoReporte) {
        c.from("reportes").insert(nuevo)
    }

    /** Sube la foto a evidencias/<id_usuario>/<uuid>.jpg y devuelve su URL pública. */
    suspend fun subirFoto(usuarioId: String, bytes: ByteArray): String {
        val ruta = "$usuarioId/${UUID.randomUUID()}.jpg"
        val bucket = c.storage.from("evidencias")
        bucket.upload(ruta, bytes)
        return bucket.publicUrl(ruta)
    }
}
