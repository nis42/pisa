-- Roles (moderator, admin) for reviewing, and keeping the approved version of an answer online while a
-- revision is reviewed.
--
-- `text` / `status` stay the author's working version (edited, reviewed). `published_text` / `published_at`
-- are the version others see: set when a reviewer publishes, kept when a revision is rejected or still in
-- review, cleared when the author makes the answer private. Only the review trigger writes them (users have
-- no column privilege; BEFORE triggers may change any column).

-- ---------------------------------------------------------------------------------------------
-- Roles: user (default), moderator, admin
-- ---------------------------------------------------------------------------------------------

-- Like is_admin(): the role lives in `app_metadata.role`, which only the service role can change.
-- Admins can do everything moderators can. Policies call these helpers only, so the role storage can
-- later move to a table + access token hook without touching them.
create or replace function public.is_moderator()
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce((select auth.jwt()) -> 'app_metadata' ->> 'role', '') in ('moderator', 'admin')
$$;

-- Reviewers (publish / reject answers): moderators and admins, plus the database owner / service role.
create or replace function public.is_reviewer()
returns boolean
language sql
stable
set search_path = ''
as $$
  select (select public.is_moderator()) or current_user in ('postgres', 'service_role', 'supabase_admin')
$$;

-- ---------------------------------------------------------------------------------------------
-- Published version of an answer
-- ---------------------------------------------------------------------------------------------

alter table public.answers
  add column published_text text check (length(published_text) <= 20000),
  add column published_at   timestamptz;

-- Answers published so far are their own approved version.
update public.answers
set published_text = text, published_at = updated_at
where status = 'published';

drop index public.answers_published_idx;
create index answers_published_idx on public.answers (question_number, published_at desc)
  where published_text is not null;

create or replace function public.answers_review_rules()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if public.is_reviewer() then
    if new.status <> 'rejected' then
      new.rejection_reason = null;
    end if;
    -- Approving makes the working version the one others see; rejecting a revision keeps the old one.
    if new.status = 'published' then
      new.published_text = new.text;
      new.published_at = now();
    end if;
    return new;
  end if;
  -- Authors never set the published version themselves.
  if tg_op = 'INSERT' then
    new.published_text = null;
    new.published_at = null;
  else
    new.published_text = old.published_text;
    new.published_at = old.published_at;
  end if;
  if tg_op = 'UPDATE' and new.status = old.status and new.text = old.text then
    new.rejection_reason = old.rejection_reason;
    return new;
  end if;
  if new.status <> 'private' then
    new.status = 'in_review';
  else
    -- Making the answer private takes the published version offline, too.
    new.published_text = null;
    new.published_at = null;
  end if;
  new.rejection_reason = null;
  return new;
end;
$$;

create or replace function public.published_answers(p_question_number integer)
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
  select a.user_id, btrim(p.display_name), a.published_text, a.published_at
  from public.answers a
  join public.profiles p on p.user_id = a.user_id
  where a.question_number = p_question_number
    and a.published_text is not null
    and p.display_name is not null
    and a.user_id is distinct from (select auth.uid())
  order by a.published_at desc
  limit 500
$$;
