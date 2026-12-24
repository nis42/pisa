-- Reporting published answers, and moderation by moderators / admins.
--
--   * answer_reports: one report per user and answer (reason + optional comment), max. 20 per user and day.
--     Only published answers of others can be reported.
--   * answers.reported_hidden: set automatically from 3 reports on; the answer is then offline (not in
--     published_answers / published_answer_counts) until a moderator decides.
--   * moderation_queue(), review_answer(), dismiss_reports(): the moderation workflow, only for moderators and
--     admins (is_moderator()). The app's review screen uses nothing else.
--
-- Reporting and moderation are online only; nothing of it is cached in the app.

-- ---------------------------------------------------------------------------------------------
-- answers.reported_hidden
-- ---------------------------------------------------------------------------------------------

alter table public.answers add column reported_hidden boolean not null default false;
-- No column privilege for users: only the report trigger and the moderation functions write it.

-- ---------------------------------------------------------------------------------------------
-- answer_reports
-- ---------------------------------------------------------------------------------------------

create table public.answer_reports (
  id              bigint      generated always as identity primary key,
  author_id       uuid        not null,
  question_number integer     not null,
  reporter_id     uuid        not null default auth.uid() references auth.users (id) on delete cascade,
  reason          text        not null check (reason in ('inappropriate', 'wrong_or_dangerous', 'spam', 'other')),
  comment         text        check (length(comment) <= 500),
  created_at      timestamptz not null default now(),
  unique (author_id, question_number, reporter_id),
  foreign key (author_id, question_number) references public.answers (user_id, question_number) on delete cascade
);

create index answer_reports_reporter_idx on public.answer_reports (reporter_id, created_at);

alter table public.answer_reports enable row level security;

-- Users only file reports; reading and resolving them goes through the moderation functions.
create policy "users can report answers of others"
  on public.answer_reports for insert
  to authenticated
  with check ((select auth.uid()) = reporter_id and author_id <> (select auth.uid()));

revoke all on public.answer_reports from anon, authenticated;
grant insert (author_id, question_number, reason, comment) on public.answer_reports to authenticated;

-- Before a report: the answer must be visible to others, and a user may report at most 20 answers a day.
-- Errors use SQLSTATE P0001 with a fixed message the app recognizes.
create function public.answer_reports_check()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1 from public.answers a
    where a.user_id = new.author_id and a.question_number = new.question_number
      and a.published_text is not null and not a.reported_hidden
  ) then
    raise exception 'answer_not_published';
  end if;
  if (
    select count(*) from public.answer_reports r
    where r.reporter_id = new.reporter_id and r.created_at > now() - interval '1 day'
  ) >= 20 then
    raise exception 'report_limit_reached';
  end if;
  return new;
end;
$$;

create trigger answer_reports_check
  before insert on public.answer_reports
  for each row execute function public.answer_reports_check();

-- After a report: from 3 reports on, the answer goes offline until a moderator decides.
create function public.answer_reports_hide()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (
    select count(*) from public.answer_reports r
    where r.author_id = new.author_id and r.question_number = new.question_number
  ) >= 3 then
    update public.answers
    set reported_hidden = true
    where user_id = new.author_id and question_number = new.question_number and not reported_hidden;
  end if;
  return null;
end;
$$;

create trigger answer_reports_hide
  after insert on public.answer_reports
  for each row execute function public.answer_reports_hide();

-- ---------------------------------------------------------------------------------------------
-- What others see: leave out hidden answers and the ones the caller reported
-- ---------------------------------------------------------------------------------------------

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
    and not a.reported_hidden
    and p.display_name is not null
    and a.user_id is distinct from (select auth.uid())
    and not exists (
      select 1 from public.answer_reports r
      where r.author_id = a.user_id and r.question_number = a.question_number
        and r.reporter_id = (select auth.uid())
    )
  order by a.published_at desc
  limit 500
$$;

create or replace function public.published_answer_counts()
returns table (
  question_number integer,
  answer_count    integer
)
language sql
stable
security definer
set search_path = ''
as $$
  select a.question_number, count(*)::integer
  from public.answers a
  join public.profiles p on p.user_id = a.user_id
  where a.published_text is not null
    and not a.reported_hidden
    and p.display_name is not null
  group by a.question_number
$$;

-- ---------------------------------------------------------------------------------------------
-- Moderation (moderators and admins only)
-- ---------------------------------------------------------------------------------------------

-- Everything a moderator has to look at: answers waiting for review and answers with open reports.
-- `text` is the version to decide on; `published_text` what others see right now (if anything).
create function public.moderation_queue()
returns table (
  author_id       uuid,
  author_name     text,
  question_number integer,
  text            text,
  status          text,
  published_text  text,
  reported_hidden boolean,
  report_count    integer,
  report_reasons  text[],
  report_comments text[],
  updated_at      timestamptz
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if not public.is_moderator() then
    raise exception 'not_a_moderator';
  end if;
  return query
    select a.user_id, p.display_name, a.question_number, a.text, a.status, a.published_text, a.reported_hidden,
           count(r.id)::integer,
           coalesce(array_agg(distinct r.reason) filter (where r.id is not null), '{}'),
           coalesce(array_agg(r.comment) filter (where r.comment is not null), '{}'),
           a.updated_at
    from public.answers a
    left join public.profiles p on p.user_id = a.user_id
    left join public.answer_reports r on r.author_id = a.user_id and r.question_number = a.question_number
    where a.status = 'in_review'
       or exists (
         select 1 from public.answer_reports x
         where x.author_id = a.user_id and x.question_number = a.question_number
       )
    group by a.user_id, p.display_name, a.question_number, a.text, a.status, a.published_text,
             a.reported_hidden, a.updated_at
    -- Reported answers first (most reports first), then the oldest waiting answers.
    order by count(r.id) desc, a.updated_at asc
    limit 200;
end;
$$;

-- Publish or reject the version the moderator saw (p_seen_updated_at), and resolve its reports.
--   publish: the version goes online, reports are cleared.
--   reject:  the version gets the reason. If it was taken offline by reports, its online version is removed
--            too; otherwise (a revision of a published answer) the approved version stays online.
-- Fails with 'answer_changed' if the author changed the answer in the meantime.
create function public.review_answer(
  p_author_id        uuid,
  p_question_number  integer,
  p_seen_updated_at  timestamptz,
  p_decision         text,
  p_reason           text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not public.is_moderator() then
    raise exception 'not_a_moderator';
  end if;
  if p_decision not in ('publish', 'reject') then
    raise exception 'invalid_decision';
  end if;
  if p_decision = 'reject' and coalesce(btrim(p_reason), '') = '' then
    raise exception 'reason_required';
  end if;

  update public.answers a
  set status = case when p_decision = 'publish' then 'published' else 'rejected' end,
      rejection_reason = case when p_decision = 'reject' then btrim(p_reason) end,
      published_text = case
        when p_decision = 'reject' and a.reported_hidden then null
        else a.published_text
      end,
      published_at = case
        when p_decision = 'reject' and a.reported_hidden then null
        else a.published_at
      end,
      reported_hidden = false
  where a.user_id = p_author_id
    and a.question_number = p_question_number
    and a.updated_at = p_seen_updated_at;

  if not found then
    raise exception 'answer_changed';
  end if;

  delete from public.answer_reports r
  where r.author_id = p_author_id and r.question_number = p_question_number;
end;
$$;

-- The reports were unfounded: remove them and bring the answer back online.
create function public.dismiss_reports(p_author_id uuid, p_question_number integer)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not public.is_moderator() then
    raise exception 'not_a_moderator';
  end if;
  delete from public.answer_reports r
  where r.author_id = p_author_id and r.question_number = p_question_number;
  update public.answers
  set reported_hidden = false
  where user_id = p_author_id and question_number = p_question_number and reported_hidden;
end;
$$;

revoke all on function public.moderation_queue() from public;
revoke all on function public.review_answer(uuid, integer, timestamptz, text, text) from public;
revoke all on function public.dismiss_reports(uuid, integer) from public;
grant execute on function public.moderation_queue() to authenticated;
grant execute on function public.review_answer(uuid, integer, timestamptz, text, text) to authenticated;
grant execute on function public.dismiss_reports(uuid, integer) to authenticated;
