-- ============================================================================
-- MANASIK (مناسك) — Complete Supabase PostgreSQL Schema & Row Level Security
-- Run this script once in Supabase SQL Editor.
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. Profiles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  full_name text not null default '',
  preferred_language text not null default 'ar',
  created_at timestamptz not null default now()
);

-- 2. Server-side Admin Roles (Never editable by regular users)
create table if not exists public.admin_roles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  role text not null check (role in ('SUPER_ADMIN', 'MODERATOR')),
  granted_at timestamptz not null default now()
);

create or replace function public.is_admin()
returns boolean
language sql
security definer
stable
as $$
  select exists (
    select 1 from public.admin_roles where user_id = auth.uid()
  );
$$;

-- 3. Pilgrim Groups
create table if not exists public.groups (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  invite_code text not null unique,
  leader_id uuid not null references auth.users(id) on delete cascade,
  accommodation_name text not null default '',
  accommodation_lat double precision,
  accommodation_lng double precision,
  gathering_name text not null default '',
  gathering_lat double precision,
  gathering_lng double precision,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. Group Members
create table if not exists public.group_members (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  display_name text not null,
  role text not null default 'MEMBER' check (role in ('LEADER', 'MEMBER')),
  joined_at timestamptz not null default now(),
  unique (group_id, user_id)
);

-- 5. Group Member Live/Last Known Locations
create table if not exists public.group_locations (
  user_id uuid primary key references auth.users(id) on delete cascade,
  group_id uuid not null references public.groups(id) on delete cascade,
  display_name text not null,
  latitude double precision not null,
  longitude double precision not null,
  accuracy_meters real not null default 0,
  updated_at timestamptz not null default now()
);

-- 6. Group Alerts
create table if not exists public.group_alerts (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  sender_name text not null,
  title text not null,
  message text not null,
  alert_type text not null default 'GENERAL',
  created_at timestamptz not null default now()
);

-- 7. OTA Educational Guide Items (Readable by all, writable by admins)
create table if not exists public.guide_items (
  id text primary key,
  category text not null,
  step_order int not null default 1,
  title_ar text not null,
  title_en text not null,
  title_fr text not null,
  title_ur text not null,
  summary_ar text not null,
  summary_en text not null,
  summary_fr text not null,
  summary_ur text not null,
  details_ar text not null,
  details_en text not null,
  details_fr text not null,
  details_ur text not null,
  dua_arabic text not null default '',
  dua_transliteration text not null default '',
  updated_at timestamptz not null default now()
);

-- 8. OTA Places & Mazarats (Readable by all, writable by admins)
create table if not exists public.places (
  id text primary key,
  category text not null,
  city text not null,
  name_ar text not null,
  name_en text not null,
  name_fr text not null,
  name_ur text not null,
  description_ar text not null,
  description_en text not null,
  description_fr text not null,
  description_ur text not null,
  latitude double precision not null,
  longitude double precision not null,
  drawable_key text not null default 'img_makkah_banner',
  is_mazar boolean not null default false,
  updated_at timestamptz not null default now()
);

-- 9. Global Admin Announcements
create table if not exists public.announcements (
  id uuid primary key default gen_random_uuid(),
  title_ar text not null,
  title_en text not null,
  message_ar text not null,
  message_en text not null,
  severity text not null default 'INFO',
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);

-- 10. Pilgrim Reports & Feedback
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  user_email text not null default '',
  category text not null,
  title text not null,
  details text not null,
  status text not null default 'OPEN' check (status in ('OPEN', 'RESOLVED')),
  created_at timestamptz not null default now()
);

-- Helper for membership checks
create or replace function public.is_group_member(gid uuid)
returns boolean
language sql
security definer
stable
as $$
  select exists (
    select 1 from public.group_members where group_id = gid and user_id = auth.uid()
  );
$$;

create or replace function public.is_group_leader(gid uuid)
returns boolean
language sql
security definer
stable
as $$
  select exists (
    select 1 from public.group_members where group_id = gid and user_id = auth.uid() and role = 'LEADER'
  );
$$;

-- Enable RLS on all tables
alter table public.profiles enable row level security;
alter table public.admin_roles enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_locations enable row level security;
alter table public.group_alerts enable row level security;
alter table public.guide_items enable row level security;
alter table public.places enable row level security;
alter table public.announcements enable row level security;
alter table public.reports enable row level security;

-- RLS Policies
create policy "profiles_select_own_or_admin" on public.profiles
  for select using (id = auth.uid() or public.is_admin());
create policy "profiles_upsert_own" on public.profiles
  for insert with check (id = auth.uid());
create policy "profiles_update_own" on public.profiles
  for update using (id = auth.uid() or public.is_admin());

create policy "admin_roles_read_own_or_admin" on public.admin_roles
  for select using (user_id = auth.uid() or public.is_admin());
create policy "admin_roles_manage_super_admin" on public.admin_roles
  for all using (
    exists (select 1 from public.admin_roles where user_id = auth.uid() and role = 'SUPER_ADMIN')
  );

create policy "groups_select_auth" on public.groups
  for select using (auth.uid() is not null);
create policy "groups_insert_leader" on public.groups
  for insert with check (leader_id = auth.uid());
create policy "groups_update_leader_or_admin" on public.groups
  for update using (leader_id = auth.uid() or public.is_group_leader(id) or public.is_admin());
create policy "groups_delete_leader_or_admin" on public.groups
  for delete using (leader_id = auth.uid() or public.is_admin());

create policy "members_select_group_or_admin" on public.group_members
  for select using (user_id = auth.uid() or public.is_group_member(group_id) or public.is_admin());
create policy "members_insert_self" on public.group_members
  for insert with check (user_id = auth.uid());
create policy "members_update_leader_or_admin" on public.group_members
  for update using (public.is_group_leader(group_id) or public.is_admin());
create policy "members_delete_self_or_leader" on public.group_members
  for delete using (user_id = auth.uid() or public.is_group_leader(group_id) or public.is_admin());

create policy "locations_select_group_or_admin" on public.group_locations
  for select using (user_id = auth.uid() or public.is_group_member(group_id) or public.is_admin());
create policy "locations_upsert_own" on public.group_locations
  for insert with check (user_id = auth.uid() and public.is_group_member(group_id));
create policy "locations_update_own" on public.group_locations
  for update using (user_id = auth.uid());

create policy "alerts_select_group_or_admin" on public.group_alerts
  for select using (public.is_group_member(group_id) or public.is_admin());
create policy "alerts_insert_member" on public.group_alerts
  for insert with check (sender_id = auth.uid() and public.is_group_member(group_id));

create policy "guide_items_public_read" on public.guide_items
  for select using (true);
create policy "guide_items_admin_write" on public.guide_items
  for all using (public.is_admin());

create policy "places_public_read" on public.places
  for select using (true);
create policy "places_admin_write" on public.places
  for all using (public.is_admin());

create policy "announcements_public_read" on public.announcements
  for select using (true);
create policy "announcements_admin_write" on public.announcements
  for all using (public.is_admin());

create policy "reports_select_own_or_admin" on public.reports
  for select using (user_id = auth.uid() or public.is_admin());
create policy "reports_insert_own" on public.reports
  for insert with check (user_id = auth.uid());
create policy "reports_update_admin" on public.reports
  for update using (public.is_admin());
