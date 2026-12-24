-- Unique display names, and the number of published answers per question.

-- ---------------------------------------------------------------------------------------------
-- Unique display names (case and surrounding spaces don't matter)
-- ---------------------------------------------------------------------------------------------

-- Names that already exist more than once: the oldest profile keeps the name, the others get a number.
with ranked as (
  select user_id,
         btrim(display_name) as name,
         row_number() over (partition by lower(btrim(display_name)) order by updated_at, user_id) as rank
  from public.profiles
  where display_name is not null
)
update public.profiles p
set display_name = left(r.name, 36) || ' ' || r.rank,
    updated_at = now()
from ranked r
where p.user_id = r.user_id
  and r.rank > 1;

-- A second profile with the same name fails with 23505 (PostgREST: 409 Conflict); the app reports it.
create unique index profiles_display_name_unique
  on public.profiles (lower(btrim(display_name)))
  where display_name is not null;

-- ---------------------------------------------------------------------------------------------
-- published_answer_counts(): how many answers others can see, per question
-- ---------------------------------------------------------------------------------------------

-- Counts exactly what published_answers() can return (an online version and an author with a name),
-- including the caller's own answer. Questions without published answers are left out.
create function public.published_answer_counts()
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
    and p.display_name is not null
  group by a.question_number
$$;

revoke all on function public.published_answer_counts() from public;
grant execute on function public.published_answer_counts() to anon, authenticated;
