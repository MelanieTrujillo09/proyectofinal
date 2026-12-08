package com.example.monitorciudadano

/**
 * Datos de conexión con Supabase.
 * La "publishable key" es pública por diseño: la seguridad real la dan las políticas RLS de la base de datos.
 * NUNCA pongas aquí la "secret key" / "service_role".
 */
object Config {
    const val SUPABASE_URL = "https://vffkheuztgwtgrsrrdhs.supabase.co"
    const val SUPABASE_KEY = "sb_publishable_-cPz6onEw846ZYDWcgFPbQ_FQgHe43K"
}
