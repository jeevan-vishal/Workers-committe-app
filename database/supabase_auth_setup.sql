-- Supabase auth setup for Worker Committee
-- Run once in: Supabase Dashboard -> SQL Editor

create table if not exists public.members (
  id uuid primary key references auth.users(id) on delete cascade,
  employee_id text unique not null,
  full_name text not null,
  department text,
  phone_number text,
  email text unique,
  role text not null default 'MEMBER',
  committee_role text,
  preferred_language text,
  date_of_birth date,
  profile_photo_url text,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

grant select, insert, update, delete on public.members to authenticated;
grant select on public.members to anon;
grant select, insert, update, delete on public.members to service_role;

alter table public.members enable row level security;

create or replace function public.set_members_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists set_members_updated_at on public.members;
create trigger set_members_updated_at
before update on public.members
for each row execute function public.set_members_updated_at();

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  insert into public.members (
    id, employee_id, full_name, department, phone_number, email,
    role, preferred_language, date_of_birth, is_active
  ) values (
    new.id,
    coalesce(new.raw_user_meta_data->>'employee_id', split_part(new.email, '@', 1)),
    coalesce(new.raw_user_meta_data->>'full_name', new.email),
    new.raw_user_meta_data->>'department',
    new.raw_user_meta_data->>'phone_number',
    new.email,
    case
      when coalesce(new.raw_user_meta_data->>'role', 'MEMBER') = 'ADMIN' then 'MEMBER'
      else 'MEMBER'
    end,
    new.raw_user_meta_data->>'preferred_language',
    nullif(new.raw_user_meta_data->>'date_of_birth', '')::date,
    true
  )
  on conflict (id) do update set
    employee_id = excluded.employee_id,
    full_name = excluded.full_name,
    department = excluded.department,
    phone_number = excluded.phone_number,
    email = excluded.email,
    preferred_language = excluded.preferred_language,
    date_of_birth = excluded.date_of_birth,
    is_active = true;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

create or replace function public.employee_login_email(p_employee_id text)
returns table(email text)
language sql
stable
security definer
set search_path = public
as $$
  select m.email
  from public.members m
  where m.employee_id = trim(p_employee_id)
    and m.is_active = true
    and m.email is not null
  limit 1;
$$;

revoke all on function public.employee_login_email(text) from public;
grant execute on function public.employee_login_email(text) to anon, authenticated;

drop policy if exists "members_read_own" on public.members;
create policy "members_read_own"
  on public.members for select
  to authenticated
  using (auth.uid() = id);

drop policy if exists "members_update_own" on public.members;
create policy "members_update_own"
  on public.members for update
  to authenticated
  using (auth.uid() = id)
  with check (auth.uid() = id);

drop policy if exists "members_insert_own" on public.members;
create policy "members_insert_own"
  on public.members for insert
  to authenticated
  with check (auth.uid() = id);
