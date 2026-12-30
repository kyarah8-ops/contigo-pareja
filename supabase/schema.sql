-- Ejecuta este script una sola vez en Supabase (SQL Editor -> New query -> Run)
-- Crea la tabla compartida para sincronizar los dos teléfonos de la pareja en Contigo.

create table if not exists public.contigo_items (
    id text not null,
    couple_code text not null,
    item_type text not null,
    payload jsonb not null,
    updated_at bigint not null,
    deleted boolean not null default false,
    primary key (couple_code, id)
);

create index if not exists idx_contigo_items_couple_updated
    on public.contigo_items (couple_code, updated_at);

alter table public.contigo_items enable row level security;

-- Permite leer y escribir elementos filtrados por su código de pareja (sin requerir correo).
-- Consejo: usen un código único de pareja de 8 caracteres generado por la app (ej. AMOR-4K8P).
drop policy if exists "Contigo couple read" on public.contigo_items;
create policy "Contigo couple read"
    on public.contigo_items
    for select
    using (char_length(couple_code) >= 4);

drop policy if exists "Contigo couple insert" on public.contigo_items;
create policy "Contigo couple insert"
    on public.contigo_items
    for insert
    with check (char_length(couple_code) >= 4);

drop policy if exists "Contigo couple update" on public.contigo_items;
create policy "Contigo couple update"
    on public.contigo_items
    for update
    using (char_length(couple_code) >= 4)
    with check (char_length(couple_code) >= 4);
