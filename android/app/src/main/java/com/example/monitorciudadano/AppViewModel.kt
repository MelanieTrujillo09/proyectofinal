package com.example.monitorciudadano

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {

    enum class Pantalla { CARGANDO, LOGIN, CIUDADANO, ADMIN }

    var pantalla by mutableStateOf(Pantalla.CARGANDO)
        private set
    var perfil by mutableStateOf<Perfil?>(null)
        private set
    var ocupado by mutableStateOf(false)
        private set
    var mensaje by mutableStateOf<String?>(null)

    var reportes by mutableStateOf<List<Reporte>>(emptyList())
        private set
    var cargandoReportes by mutableStateOf(false)
        private set
    var reporteSel by mutableStateOf<Reporte?>(null)
        private set
    var historial by mutableStateOf<List<Historial>>(emptyList())
        private set

    init {
        // Al abrir la app se restaura la sesión guardada (si existe)
        viewModelScope.launch {
            try {
                Repositorio.esperarSesion()
                val id = Repositorio.usuarioActualId()
                if (id == null) pantalla = Pantalla.LOGIN else entrar(id)
            } catch (e: Exception) {
                pantalla = Pantalla.LOGIN
            }
        }
    }

    /** Según el rol del perfil se decide qué pantalla ve el usuario. */
    private suspend fun entrar(id: String) {
        val p = Repositorio.obtenerPerfil(id)
        perfil = p
        if (p.rol == "administrador") {
            pantalla = Pantalla.ADMIN
        } else {
            pantalla = Pantalla.CIUDADANO
            reportes = Repositorio.misReportes(id)
        }
    }

    private fun lanzar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            ocupado = true
            try {
                bloque()
            } catch (e: Exception) {
                mensaje = traducirError(e)
            } finally {
                ocupado = false
            }
        }
    }

    // ---------- Sesión ----------
    fun iniciarSesion(correo: String, clave: String) = lanzar {
        Repositorio.iniciarSesion(correo.trim(), clave)
        val id = Repositorio.usuarioActualId() ?: error("Sesión no disponible")
        entrar(id)
    }

    fun registrar(nombre: String, correo: String, clave: String) = lanzar {
        Repositorio.registrar(nombre.trim(), correo.trim(), clave)
        val id = Repositorio.usuarioActualId()
        if (id == null) {
            mensaje = "Cuenta creada. Confirma tu correo e inicia sesión."
        } else {
            entrar(id)
        }
    }

    fun cerrarSesion() = lanzar {
        Repositorio.cerrarSesion()
        perfil = null
        reportes = emptyList()
        reporteSel = null
        pantalla = Pantalla.LOGIN
    }

    // ---------- Reportes ----------
    fun cargarReportes() {
        val id = Repositorio.usuarioActualId() ?: return
        viewModelScope.launch {
            cargandoReportes = true
            try {
                reportes = Repositorio.misReportes(id)
            } catch (e: Exception) {
                mensaje = traducirError(e)
            } finally {
                cargandoReportes = false
            }
        }
    }

    fun seleccionarReporte(r: Reporte) {
        reporteSel = r
        historial = emptyList()
        viewModelScope.launch {
            try {
                historial = Repositorio.historial(r.id)
            } catch (e: Exception) {
                mensaje = traducirError(e)
            }
        }
    }

    fun cerrarDetalle() {
        reporteSel = null
        cargarReportes() // refresca por si el administrador cambió el estado
    }

    fun enviarReporte(
        categoria: String,
        titulo: String,
        descripcion: String?,
        latitud: Double,
        longitud: Double,
        foto: Uri?,
        alTerminar: () -> Unit
    ) = lanzar {
        val uid = Repositorio.usuarioActualId() ?: error("Sesión no disponible")
        val urlFoto = foto?.let {
            val bytes = withContext(Dispatchers.IO) { Fotos.comprimir(getApplication(), it) }
            Repositorio.subirFoto(uid, bytes)
        }
        Repositorio.crearReporte(
            NuevoReporte(
                usuarioId = uid,
                categoria = categoria,
                titulo = titulo,
                descripcion = descripcion,
                latitud = latitud,
                longitud = longitud,
                fotoUrl = urlFoto
            )
        )
        reportes = Repositorio.misReportes(uid)
        mensaje = "Reporte enviado correctamente"
        alTerminar()
    }

    private fun traducirError(e: Throwable): String {
        val m = e.message.orEmpty()
        return when {
            m.contains("Invalid login credentials", true) -> "Correo o contraseña incorrectos."
            m.contains("already registered", true) -> "Ese correo ya está registrado."
            m.contains("Password should be", true) -> "La contraseña debe tener al menos 6 caracteres."
            m.contains("Unable to resolve host", true) || m.contains("timeout", true) ->
                "Sin conexión a Internet. Inténtalo de nuevo."
            else -> "Ocurrió un error: ${m.take(140)}"
        }
    }
}
