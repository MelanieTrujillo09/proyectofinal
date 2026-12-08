-- =====================================================================
-- MONITOR DE SERVICIOS PÚBLICOS (Reporte ciudadano)
-- Esquema de base de datos para Supabase (PostgreSQL)
-- Ejecutar completo en: Supabase > SQL Editor > New query > Run
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. TABLAS
-- ---------------------------------------------------------------------

-- Perfil de cada usuario (se enlaza con auth.users de Supabase Auth)
create table if not exists public.profiles (
  id         uuid primary key references auth.users(id) on delete cascade,
  nombre     text not null default '',
  email      text,
  rol        text not null default 'ciudadano'
             check (rol in ('ciudadano', 'administrador')),
  creado_en  timestamptz not null default now()
);

-- Reportes de incidencias
create table if not exists public.reportes (
  id             uuid primary key default gen_random_uuid(),
  usuario_id     uuid not null references public.profiles(id) on delete cascade,
  categoria      text not null
                 check (categoria in ('alumbrado', 'calles', 'alcantarillado',
                                      'agua', 'basura', 'otro')),
  titulo         text not null,
  descripcion    text,
  latitud        double precision not null check (latitud  between -90  and 90),
  longitud       double precision not null check (longitud between -180 and 180),
  foto_url       text,
  estado         text not null default 'pendiente'
                 check (estado in ('pendiente', 'en_proceso', 'completado', 'rechazado')),
  avance         int  not null default 0 check (avance between 0 and 100),
  creado_en      timestamptz not null default now(),
  actualizado_en timestamptz not null default now()
);

create index if not exists idx_reportes_usuario on public.reportes(usuario_id);
create index if not exists idx_reportes_estado  on public.reportes(estado);

-- Historial de cambios de estado (ciclo de vida del problema)
create table if not exists public.historial_estados (
  id              bigint generated always as identity primary key,
  reporte_id      uuid not null references public.reportes(id) on delete cascade,
  estado_anterior text,
  estado_nuevo    text not null,
  cambiado_por    uuid references public.profiles(id),
  comentario      text,
  fecha           timestamptz not null default now()
);

create index if not exists idx_historial_reporte on public.historial_estados(reporte_id);

-- ---------------------------------------------------------------------
-- 2. FUNCIONES Y TRIGGERS
-- ---------------------------------------------------------------------

-- ¿El usuario actual es administrador?
create or replace function public.es_admin()
returns boolean
language sql
security definer
set search_path = public
stable
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and rol = 'administrador'
  );
$$;

-- Al registrarse un usuario, se crea su perfil como CIUDADANO.
-- (El rol nunca se toma de lo que envíe el cliente.)
create or replace function public.crear_perfil_nuevo_usuario()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, nombre, email, rol)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'nombre', ''),
    new.email,
    'ciudadano'
  );
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.crear_perfil_nuevo_usuario();

-- Antes de actualizar un reporte: fecha de actualización y avance sugerido
create or replace function public.reportes_antes_de_actualizar()
returns trigger
language plpgsql
as $$
begin
  new.actualizado_en := now();

  -- Si cambió el estado y el admin no fijó un avance distinto, se asigna uno por defecto
  if new.estado is distinct from old.estado and new.avance = old.avance then
    new.avance := case new.estado
      when 'pendiente'  then 0
      when 'en_proceso' then 50
      when 'completado' then 100
      else old.avance
    end;
  end if;

  return new;
end;
$$;

drop trigger if exists trg_reportes_antes_update on public.reportes;
create trigger trg_reportes_antes_update
  before update on public.reportes
  for each row execute function public.reportes_antes_de_actualizar();

-- Después de actualizar: se guarda el cambio de estado en el historial
create or replace function public.reportes_registrar_historial()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.estado is distinct from old.estado then
    insert into public.historial_estados (reporte_id, estado_anterior, estado_nuevo, cambiado_por)
    values (new.id, old.estado, new.estado, auth.uid());
  end if;
  return new;
end;
$$;

drop trigger if exists trg_reportes_historial on public.reportes;
create trigger trg_reportes_historial
  after update on public.reportes
  for each row execute function public.reportes_registrar_historial();

-- Al crear un reporte se guarda el primer registro del historial
create or replace function public.reportes_historial_inicial()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.historial_estados (reporte_id, estado_anterior, estado_nuevo, cambiado_por)
  values (new.id, null, new.estado, new.usuario_id);
  return new;
end;
$$;

drop trigger if exists trg_reportes_historial_inicial on public.reportes;
create trigger trg_reportes_historial_inicial
  after insert on public.reportes
  for each row execute function public.reportes_historial_inicial();

-- ---------------------------------------------------------------------
-- 3. SEGURIDAD POR FILAS (RLS) — control de roles
-- ---------------------------------------------------------------------
alter table public.profiles          enable row level security;
alter table public.reportes          enable row level security;
alter table public.historial_estados enable row level security;

-- PROFILES: cada usuario ve su perfil; el administrador ve todos
drop policy if exists "perfil_select" on public.profiles;
create policy "perfil_select" on public.profiles
  for select to authenticated
  using (id = auth.uid() or public.es_admin());

-- REPORTES
-- Ciudadano: ve solo los suyos. Administrador: ve todos.
drop policy if exists "reportes_select" on public.reportes;
create policy "reportes_select" on public.reportes
  for select to authenticated
  using (usuario_id = auth.uid() or public.es_admin());

-- Ciudadano: solo puede crear reportes propios y siempre en estado pendiente.
drop policy if exists "reportes_insert" on public.reportes;
create policy "reportes_insert" on public.reportes
  for insert to authenticated
  with check (
    usuario_id = auth.uid()
    and estado = 'pendiente'
    and avance = 0
  );

-- Solo el administrador puede modificar reportes (estado y avance).
drop policy if exists "reportes_update_admin" on public.reportes;
create policy "reportes_update_admin" on public.reportes
  for update to authenticated
  using (public.es_admin())
  with check (public.es_admin());

-- Solo el administrador puede eliminar reportes.
drop policy if exists "reportes_delete_admin" on public.reportes;
create policy "reportes_delete_admin" on public.reportes
  for delete to authenticated
  using (public.es_admin());

-- HISTORIAL: el ciudadano ve el historial de sus reportes; el admin, todo.
drop policy if exists "historial_select" on public.historial_estados;
create policy "historial_select" on public.historial_estados
  for select to authenticated
  using (
    public.es_admin()
    or exists (
      select 1 from public.reportes r
      where r.id = reporte_id and r.usuario_id = auth.uid()
    )
  );

-- ---------------------------------------------------------------------
-- 4. ALMACENAMIENTO DE FOTOS (evidencia)
-- ---------------------------------------------------------------------
-- Bucket público para poder mostrar las fotos por URL en la app y en la web.
insert into storage.buckets (id, name, public)
values ('evidencias', 'evidencias', true)
on conflict (id) do nothing;

-- Cada usuario solo puede subir a su propia carpeta: evidencias/<user_id>/archivo.jpg
drop policy if exists "evidencias_insert" on storage.objects;
create policy "evidencias_insert" on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'evidencias'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- Lectura pública de las fotos del bucket.
drop policy if exists "evidencias_select" on storage.objects;
create policy "evidencias_select" on storage.objects
  for select to public
  using (bucket_id = 'evidencias');

-- ---------------------------------------------------------------------
-- 5. TIEMPO REAL (opcional): el panel web se actualiza solo con nuevos reportes
-- ---------------------------------------------------------------------
alter publication supabase_realtime add table public.reportes;

-- ---------------------------------------------------------------------
-- 6. CREAR EL PRIMER ADMINISTRADOR
-- Primero registra una cuenta desde la app o el panel y luego ejecuta:
--
--   update public.profiles
--   set rol = 'administrador'
--   where email = 'correo_del_admin@ejemplo.com';
-- ---------------------------------------------------------------------
