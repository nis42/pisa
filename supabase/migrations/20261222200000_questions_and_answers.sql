-- Question catalog (read-only for the app) and per-user answers, mirroring the app's Room schema.
--
-- Sync model (see .claude/rules/architecture.md):
--   * questions: pulled incrementally via `updated_at`; removals are soft deletes (`deleted`) so
--     clients learn about them. Only admins write.
--   * answers:   one row per (user, question). `updated_at` is set by the client; last write wins,
--     enforced server-side by `answers_keep_newest`.

-- ---------------------------------------------------------------------------------------------
-- Helpers
-- ---------------------------------------------------------------------------------------------

-- Admins are marked via `app_metadata.role = 'admin'`. app_metadata can only be changed with the
-- service role, never by the user (unlike user_metadata), so it is safe to trust in policies.
create or replace function public.is_admin()
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce((select auth.jwt()) -> 'app_metadata' ->> 'role', '') = 'admin'
$$;

create or replace function public.touch_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- ---------------------------------------------------------------------------------------------
-- questions
-- ---------------------------------------------------------------------------------------------

create table public.questions (
  number     integer     primary key check (number > 0),
  text       text        not null check (length(text) between 1 and 5000),
  points     integer     not null check (points >= 0),
  deleted    boolean     not null default false,
  updated_at timestamptz not null default now()
);

create index questions_updated_at_idx on public.questions (updated_at);

create trigger questions_touch_updated_at
  before insert or update on public.questions
  for each row execute function public.touch_updated_at();

alter table public.questions enable row level security;

-- Everybody may read the catalog (including tombstones, needed for incremental sync).
create policy "questions are readable by everyone"
  on public.questions for select
  to anon, authenticated
  using (true);

create policy "admins can insert questions"
  on public.questions for insert
  to authenticated
  with check ((select public.is_admin()));

create policy "admins can update questions"
  on public.questions for update
  to authenticated
  using ((select public.is_admin()))
  with check ((select public.is_admin()));

create policy "admins can delete questions"
  on public.questions for delete
  to authenticated
  using ((select public.is_admin()));

revoke all on public.questions from anon, authenticated;
grant select on public.questions to anon, authenticated;
grant insert, update, delete on public.questions to authenticated;

-- ---------------------------------------------------------------------------------------------
-- answers
-- ---------------------------------------------------------------------------------------------

-- No foreign key to `questions` on purpose: removing a question must not delete a user's answer
-- (same decision as in the local Room schema).
create table public.answers (
  user_id         uuid        not null default auth.uid() references auth.users (id) on delete cascade,
  question_number integer     not null check (question_number > 0),
  text            text        not null check (length(text) <= 20000),
  updated_at      timestamptz not null,
  primary key (user_id, question_number)
);

create index answers_user_updated_at_idx on public.answers (user_id, updated_at);

-- Last write wins: ignore an update that is not newer than the stored row. Returning NULL skips
-- the row silently, so an upsert with stale data from an offline client is a harmless no-op.
create function public.answers_keep_newest()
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

create trigger answers_keep_newest
  before update on public.answers
  for each row execute function public.answers_keep_newest();

alter table public.answers enable row level security;

create policy "users can read their own answers"
  on public.answers for select
  to authenticated
  using ((select auth.uid()) = user_id);

create policy "users can insert their own answers"
  on public.answers for insert
  to authenticated
  with check ((select auth.uid()) = user_id);

create policy "users can update their own answers"
  on public.answers for update
  to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

create policy "users can delete their own answers"
  on public.answers for delete
  to authenticated
  using ((select auth.uid()) = user_id);

revoke all on public.answers from anon, authenticated;
grant select, insert, update, delete on public.answers to authenticated;
