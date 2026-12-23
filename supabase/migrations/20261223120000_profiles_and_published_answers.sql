-- Profiles (public display name, private publishing default) and publishing of answers.
--
--   * profiles: one row per user. `display_name` is public (shown on published answers),
--     `publish_answers_by_default` is private. `updated_at` is set by the client; last write wins.
--   * answers.status: 'private' | 'in_review' | 'rejected' | 'published'. The author asks for publication
--     ('in_review') or keeps it 'private'; only admins set 'published' or 'rejected' (with
--     `rejection_reason`). Changing the text of a reviewed answer sends it back to review. Published
--     answers need a display name to be visible (see published_answers()).
--
-- Other users' answers and names are only readable through published_answers(), which returns
-- exactly the public fields. The tables themselves stay private to their owner (RLS below).

-- ---------------------------------------------------------------------------------------------
-- profiles
-- ---------------------------------------------------------------------------------------------

create table public.profiles (
  user_id                    uuid        primary key default auth.uid() references auth.users (id) on delete cascade,
  display_name               text        check (display_name is null or length(btrim(display_name)) between 2 and 40),
  publish_answers_by_default boolean     not null default false,
  updated_at                 timestamptz not null
);

-- Last write wins, like answers: an update that is not newer than the stored row is skipped.
create function public.profiles_keep_newest()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if new.updated_at <= old.updated_at then
    return null;
  end if;
  return new;
end;
$$;

create trigger profiles_keep_newest
  before update on public.profiles
  for each row execute function public.profiles_keep_newest();

alter table public.profiles enable row level security;

create policy "users can read their own profile"
  on public.profiles for select
  to authenticated
  using ((select auth.uid()) = user_id);

create policy "users can insert their own profile"
  on public.profiles for insert
  to authenticated
  with check ((select auth.uid()) = user_id);

create policy "users can update their own profile"
  on public.profiles for update
  to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

revoke all on public.profiles from anon, authenticated;
grant select, insert, update on public.profiles to authenticated;

-- ---------------------------------------------------------------------------------------------
-- answers: publishing with review
-- ---------------------------------------------------------------------------------------------

alter table public.answers
  add column status           text not null default 'private'
    check (status in ('private', 'in_review', 'rejected', 'published')),
  add column rejection_reason text check (length(rejection_reason) <= 1000);

-- Published answers are listed per question, newest first.
create index answers_published_idx on public.answers (question_number, updated_at desc)
  where status = 'published';

-- Reviewers: admins (app_metadata.role) and the database owner / service role (SQL editor, dashboard).
create function public.is_reviewer()
returns boolean
language sql
stable
set search_path = ''
as $$
  select (select public.is_admin()) or current_user in ('postgres', 'service_role', 'supabase_admin')
$$;

-- Last write wins for authors, as before. A review carries no newer client timestamp, so it is stamped
-- just after the stored version: clients then pull the result (they keep the newer row).
create or replace function public.answers_keep_newest()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if public.is_reviewer() then
    new.updated_at = greatest(now(), old.updated_at + interval '1 millisecond');
    return new;
  end if;
  if new.updated_at <= old.updated_at then
    return null;
  end if;
  return new;
end;
$$;

-- Review rules (runs after answers_keep_newest: triggers fire in name order). Authors may only keep an
-- answer private or ask for review; re-pushing an unchanged answer keeps its review result, and any other
-- change by the author clears it. Reviewers set 'published' / 'rejected' and the reason.
create function public.answers_review_rules()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if public.is_reviewer() then
    if new.status <> 'rejected' then
      new.rejection_reason = null;
    end if;
    return new;
  end if;
  if tg_op = 'UPDATE' and new.status = old.status and new.text = old.text then
    new.rejection_reason = old.rejection_reason;
    return new;
  end if;
  if new.status <> 'private' then
    new.status = 'in_review';
  end if;
  new.rejection_reason = null;
  return new;
end;
$$;

create trigger answers_review_rules
  before insert or update on public.answers
  for each row execute function public.answers_review_rules();

-- Authors write text, timestamp and status (the trigger above limits the status); `rejection_reason`
-- only reviewers write. Column privileges also cover upserts (INSERT … ON CONFLICT DO UPDATE).
revoke insert, update on public.answers from authenticated;
grant insert (user_id, question_number, text, updated_at, status) on public.answers to authenticated;
grant update (text, updated_at, status) on public.answers to authenticated;

-- ---------------------------------------------------------------------------------------------
-- published_answers(): other users' published answers to one question
-- ---------------------------------------------------------------------------------------------

-- SECURITY DEFINER so it can read across users; it returns only public fields of rows that are
-- published (reviewed) and whose author has a display name. The caller's own answer is left out
-- (the app shows it separately). Readable without signing in.
create function public.published_answers(p_question_number integer)
returns table (
  author_id   uuid,
  author_name text,
  text        text,
  updated_at  timestamptz
)
language sql
stable
security definer
set search_path = ''
as $$
  select a.user_id, btrim(p.display_name), a.text, a.updated_at
  from public.answers a
  join public.profiles p on p.user_id = a.user_id
  where a.question_number = p_question_number
    and a.status = 'published'
    and p.display_name is not null
    and a.user_id is distinct from (select auth.uid())
  order by a.updated_at desc
  limit 500
$$;

revoke all on function public.published_answers(integer) from public;
grant execute on function public.published_answers(integer) to anon, authenticated;
