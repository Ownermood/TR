-- Phase 1: identity and role profile. Do not grant users permission to update their role.
create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    role text not null default 'student' check (role in ('owner', 'student')),
    display_name text,
    created_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

create policy "Users can read their own profile"
    on public.profiles for select
    to authenticated
    using (auth.uid() = id);

create or replace function public.create_student_profile()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id, role)
    values (new.id, 'student')
    on conflict (id) do nothing;
    return new;
end;
$$;

create trigger on_auth_user_created_create_profile
    after insert on auth.users
    for each row execute procedure public.create_student_profile();

-- Owner accounts are promoted only by a trusted operator in the Supabase dashboard/SQL editor:
-- update public.profiles set role = 'owner' where id = '<verified auth user UUID>';
