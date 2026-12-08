# Monitor Ciudadano

Plataforma en la nube para reportar y dar seguimiento a fallas en servicios públicos (alumbrado, calles, alcantarillado, agua y basura). El ciudadano reporta desde una app Android con GPS y foto, y la autoridad gestiona los reportes desde un panel web con mapa interactivo.

- **Proyecto final:** Cómputo en la Nube
- **Escuela:** Universidad Autónoma de Sinaloa, Facultad de Ingeniería Mochis
- **Carrera:** Ingeniería en Software
- **Autora:** Melanie Trujillo Espinoza
- **Profesor:** Gibran Uriel López Coronel
- **Ciudad y fecha:** Los Mochis, Sinaloa, 7 de diciembre de 2026

## Contenido de la entrega

| Carpeta o archivo | Qué contiene |
|---|---|
| `app-debug.apk` | Instalador de la app Android del ciudadano. |
| `android/` (en el ZIP: `codigo_kotlin_android/`) | Código fuente de la app en Kotlin con Jetpack Compose. Las librerías están en `gradle/libs.versions.toml` y `app/build.gradle.kts`. |
| `web/` (en el ZIP: `panel_web/`) | `index.html`: panel web del administrador con mapa Leaflet, filtros y cambio de estado y avance. |
| `backend/` | `supabase_schema.sql`: tablas, triggers, reglas de seguridad (RLS) y almacenamiento de fotos de Supabase. |
| `README.md` | Este archivo. |

## Qué hace cada parte

**App Android (ciudadano)**
- Inicio de sesión y registro.
- Nuevo reporte con categoría, título, descripción, ubicación GPS automática (latitud y longitud) y foto de la cámara o la galería.
- Mis reportes: lista solo los reportes propios, con estado en color y barra de avance.
- Detalle del reporte con foto, avance e historial de cambios.

**Panel web (administrador)**
- Acceso solo para cuentas con rol administrador.
- Mapa interactivo con un punto por reporte, según su estado.
- Contadores y lista con filtros por estado y categoría.
- Cambio de estado (pendiente, en proceso, completado, rechazado) y avance de 0 a 100 %.

**Backend (Supabase)**
- `profiles`: usuarios y su rol (ciudadano o administrador).
- `reportes`: categoría, descripción, coordenadas, foto, estado y avance.
- `historial_estados`: registro de cada cambio de estado.
- Seguridad por filas (RLS): el ciudadano solo ve y crea sus reportes; solo el administrador cambia estados.
- Bucket `evidencias` para las fotos.

## Cómo probarlo

1. **App:** instalar `app-debug.apk` en un celular Android (permitir la instalación de orígenes desconocidos), crear una cuenta y enviar un reporte con foto y GPS.
2. **Panel web:** abrir `web/index.html` en el navegador (requiere internet por el mapa) e iniciar sesión con una cuenta de rol administrador. El reporte enviado aparece en el mapa; al cambiar su estado, el ciudadano lo ve en "Mis reportes".
3. **Compilar la app:** abrir la carpeta `android` en Android Studio, esperar el Sync de Gradle y pulsar Run. Requiere Android SDK mínimo 26 y, para el emulador, una imagen con Google Play.
4. **Backend nuevo (opcional):** crear un proyecto en Supabase, ejecutar `backend/supabase_schema.sql` en el SQL Editor y poner la URL del proyecto y la clave pública (`sb_publishable_...`) en la app y en el panel. Nunca se debe usar la clave secreta en la app ni en el panel.

## Herramientas y librerías

- **Herramientas:** Android Studio, Supabase, Git y GitHub, PowerShell, emulador Android, OpenStreetMap.
- **App:** Kotlin 2.4.21, Jetpack Compose, Material 3 e íconos extendidos, supabase-kt 3.9.0 (Auth, Postgrest, Storage y Realtime), Ktor (OkHttp), Kotlinx Serialization, Kotlinx Coroutines, Coil 3 y Google Play Services Location.
- **Panel web:** HTML y JavaScript, Leaflet y mapas de OpenStreetMap.

## Referencias

- https://supabase.com/docs
- https://github.com/supabase-community/supabase-kt
- https://developer.android.com/compose
- https://kotlinlang.org
- https://coil-kt.github.io/coil/
- https://leafletjs.com
- https://www.openstreetmap.org
