-- =============================================================================
-- CHORALE SAINT NICOLAS — SCHEMA SUPABASE, RLS & STOCKAGE PRIVÉ
-- Exécuter ce script dans Supabase SQL Editor pour initialiser la plateforme.
-- =============================================================================

create extension if not exists "pgcrypto";

-- 1. TABLES PRINCIPALES
create table if not exists public.roles (
    id uuid primary key default gen_random_uuid(),
    code text unique not null check (code in ('admin', 'chef_choeur', 'liturgiste', 'choriste')),
    label text not null,
    description text not null default '',
    permissions jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now()
);

insert into public.roles (code, label, description, permissions) values
    ('admin', 'Administrateur', 'Gestion complète des membres, invitations, partitions, liturgie et annonces.', '["all"]'::jsonb),
    ('chef_choeur', 'Chef de chœur', 'Gestion des partitions, pistes audio, répétitions et événements.', '["partitions","audio","events"]'::jsonb),
    ('liturgiste', 'Liturgiste', 'Publication des lectures dominicales, documents et calendrier liturgique.', '["liturgy","announcements"]'::jsonb),
    ('choriste', 'Choriste', 'Consultation des partitions, écoute audio, lectures et événements.', '["read"]'::jsonb)
on conflict (code) do nothing;

create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text unique not null,
    full_name text not null,
    voice_part text not null default 'Soprano' check (voice_part in ('Soprano', 'Alto', 'Ténor', 'Basse', 'Direction')),
    role_code text not null default 'choriste' references public.roles(code),
    is_suspended boolean not null default false,
    phone text,
    joined_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.invitations (
    id uuid primary key default gen_random_uuid(),
    email text not null,
    invite_code text unique not null,
    role_code text not null default 'choriste' references public.roles(code),
    voice_part text not null default 'Soprano',
    invited_by uuid references public.profiles(id) on delete set null,
    status text not null default 'pending' check (status in ('pending', 'accepted', 'revoked', 'expired')),
    note text not null default '',
    expires_at timestamptz not null default (now() + interval '14 days'),
    accepted_at timestamptz,
    created_at timestamptz not null default now()
);

create table if not exists public.partitions (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    composer text not null,
    liturgical_season text not null default 'Temps Ordinaire',
    liturgical_usage text not null default 'Entrée',
    voice_parts text not null default 'SATB',
    key_signature text not null default '',
    lyrics_excerpt text not null default '',
    pdf_storage_path text,
    pdf_file_name text,
    created_by uuid references public.profiles(id) on delete set null,
    created_at timestamptz not null default now()
);

create table if not exists public.audio_files (
    id uuid primary key default gen_random_uuid(),
    partition_id uuid not null references public.partitions(id) on delete cascade,
    title text not null,
    voice_part text not null default 'Tutti' check (voice_part in ('Tutti', 'Soprano', 'Alto', 'Ténor', 'Basse')),
    duration_seconds integer not null default 0,
    storage_path text not null,
    uploaded_by uuid references public.profiles(id) on delete set null,
    created_at timestamptz not null default now()
);

create table if not exists public.liturgical_calendar (
    id uuid primary key default gen_random_uuid(),
    celebration_date date unique not null,
    liturgical_season text not null,
    liturgical_color text not null check (liturgical_color in ('Violet', 'Blanc', 'Vert', 'Rouge', 'Rose')),
    celebration_title text not null,
    sunday_cycle text not null default 'Année C',
    notes text not null default '',
    created_at timestamptz not null default now()
);

create table if not exists public.liturgical_readings (
    id uuid primary key default gen_random_uuid(),
    calendar_id uuid references public.liturgical_calendar(id) on delete cascade,
    celebration_date date not null,
    celebration_title text not null,
    first_reading_ref text not null,
    first_reading_text text not null,
    psalm_ref text not null,
    psalm_refrain text not null,
    psalm_text text not null default '',
    second_reading_ref text not null default '',
    second_reading_text text not null default '',
    gospel_ref text not null,
    gospel_text text not null,
    document_storage_path text,
    published_by uuid references public.profiles(id) on delete set null,
    created_at timestamptz not null default now()
);

create table if not exists public.choir_events (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    event_type text not null check (event_type in ('Répétition', 'Messe', 'Concert', 'Veillée')),
    event_datetime timestamptz not null,
    location text not null,
    dress_code text not null default 'Tenue de chœur (Aube & étole)',
    description text not null default '',
    created_by uuid references public.profiles(id) on delete set null,
    created_at timestamptz not null default now()
);

create table if not exists public.announcements (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    content text not null,
    category text not null default 'Vie du chœur',
    is_pinned boolean not null default false,
    image_storage_path text,
    author_id uuid references public.profiles(id) on delete set null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- 2. FONCTIONS HELPER RLS (SÉCURITÉ ZÉRO-CONFIANCE)
create or replace function public.is_active_member()
returns boolean language sql stable security definer as $$
    select exists (
        select 1 from public.profiles
        where id = auth.uid() and is_suspended = false
    );
$$;

create or replace function public.has_role(required_roles text[])
returns boolean language sql stable security definer as $$
    select exists (
        select 1 from public.profiles
        where id = auth.uid()
          and is_suspended = false
          and role_code = any(required_roles)
    );
$$;

-- Fonction publique sécurisée pour vérifier une invitation avant inscription
create or replace function public.verify_invitation(p_email text, p_code text)
returns table (id uuid, role_code text, voice_part text)
language sql stable security definer as $$
    select i.id, i.role_code, i.voice_part
    from public.invitations i
    where lower(i.email) = lower(trim(p_email))
      and upper(i.invite_code) = upper(trim(p_code))
      and i.status = 'pending'
      and i.expires_at > now()
    limit 1;
$$;

-- Trigger d'inscription uniquement sur invitation valide
create or replace function public.handle_invited_user_signup()
returns trigger language plpgsql security definer as $$
declare
    v_invite record;
begin
    select * into v_invite
    from public.invitations
    where lower(email) = lower(new.email)
      and status = 'pending'
      and expires_at > now()
    order by created_at desc
    limit 1;

    if not found then
        raise exception 'Inscription refusée : aucune invitation active trouvée pour cet e-mail.';
    end if;

    insert into public.profiles (id, email, full_name, voice_part, role_code)
    values (
        new.id,
        new.email,
        coalesce(new.raw_user_meta_data->>'full_name', split_part(new.email, '@', 1)),
        coalesce(new.raw_user_meta_data->>'voice_part', v_invite.voice_part),
        v_invite.role_code
    );

    update public.invitations
    set status = 'accepted', accepted_at = now()
    where id = v_invite.id;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_invited_user_signup();

-- 3. ACTIVATION RLS SUR TOUTES LES TABLES
alter table public.roles enable row level security;
alter table public.profiles enable row level security;
alter table public.invitations enable row level security;
alter table public.partitions enable row level security;
alter table public.audio_files enable row level security;
alter table public.liturgical_calendar enable row level security;
alter table public.liturgical_readings enable row level security;
alter table public.choir_events enable row level security;
alter table public.announcements enable row level security;

-- Politiques de lecture pour membres actifs (non suspendus)
create policy "roles_select" on public.roles for select using (public.is_active_member());
create policy "profiles_select_self_or_active" on public.profiles for select using (auth.uid() = id or public.is_active_member());
create policy "profiles_update_admin" on public.profiles for update using (public.has_role(array['admin'])) with check (public.has_role(array['admin']));

create policy "invitations_admin_all" on public.invitations for all using (public.has_role(array['admin'])) with check (public.has_role(array['admin']));

create policy "partitions_select" on public.partitions for select using (public.is_active_member());
create policy "partitions_manage" on public.partitions for all using (public.has_role(array['admin', 'chef_choeur'])) with check (public.has_role(array['admin', 'chef_choeur']));

create policy "audio_select" on public.audio_files for select using (public.is_active_member());
create policy "audio_manage" on public.audio_files for all using (public.has_role(array['admin', 'chef_choeur'])) with check (public.has_role(array['admin', 'chef_choeur']));

create policy "calendar_select" on public.liturgical_calendar for select using (public.is_active_member());
create policy "calendar_manage" on public.liturgical_calendar for all using (public.has_role(array['admin', 'liturgiste', 'chef_choeur'])) with check (public.has_role(array['admin', 'liturgiste', 'chef_choeur']));

create policy "readings_select" on public.liturgical_readings for select using (public.is_active_member());
create policy "readings_manage" on public.liturgical_readings for all using (public.has_role(array['admin', 'liturgiste'])) with check (public.has_role(array['admin', 'liturgiste']));

create policy "events_select" on public.choir_events for select using (public.is_active_member());
create policy "events_manage" on public.choir_events for all using (public.has_role(array['admin', 'chef_choeur', 'liturgiste'])) with check (public.has_role(array['admin', 'chef_choeur', 'liturgiste']));

create policy "announcements_select" on public.announcements for select using (public.is_active_member());
create policy "announcements_manage" on public.announcements for all using (public.has_role(array['admin', 'liturgiste', 'chef_choeur'])) with check (public.has_role(array['admin', 'liturgiste', 'chef_choeur']));

-- 4. BUCKETS PRIVÉS SUPABASE STORAGE
insert into storage.buckets (id, name, public) values
    ('partitions_pdf', 'partitions_pdf', false),
    ('audio_mp3', 'audio_mp3', false),
    ('liturgical_docs', 'liturgical_docs', false),
    ('announcements_media', 'announcements_media', false)
on conflict (id) do nothing;

create policy "storage_read_active_members" on storage.objects
    for select using (
        bucket_id in ('partitions_pdf', 'audio_mp3', 'liturgical_docs', 'announcements_media')
        and public.is_active_member()
    );

create policy "storage_write_managers" on storage.objects
    for insert with check (
        bucket_id in ('partitions_pdf', 'audio_mp3', 'liturgical_docs', 'announcements_media')
        and public.has_role(array['admin', 'chef_choeur', 'liturgiste'])
    );

create policy "storage_delete_managers" on storage.objects
    for delete using (
        bucket_id in ('partitions_pdf', 'audio_mp3', 'liturgical_docs', 'announcements_media')
        and public.has_role(array['admin', 'chef_choeur', 'liturgiste'])
    );
