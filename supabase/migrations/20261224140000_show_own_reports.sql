-- Reported answers stay visible to the reporting user, marked with their own report, instead of disappearing.
--
-- published_answers() now returns answers the caller reported, plus the caller's report (reason, comment).
-- Answers taken offline by reports (reported_hidden) stay hidden for everybody. Once a moderator resolves the
-- reports (publish, reject, dismiss), they are deleted, and the mark disappears with them.
--
-- The result type changes, so the function is dropped and created again.

drop function public.published_answers(integer);

create function public.published_answers(p_question_number integer)
returns table (
  author_id         uuid,
  author_name       text,
  text              text,
  updated_at        timestamptz,
  my_report_reason  text,
  my_report_comment text
)
language sql
stable
security definer
set search_path = ''
as $$
  select a.user_id, btrim(p.display_name), a.published_text, a.published_at, r.reason, r.comment
  from public.answers a
  join public.profiles p on p.user_id = a.user_id
  left join public.answer_reports r
    on r.author_id = a.user_id
   and r.question_number = a.question_number
   and r.reporter_id = (select auth.uid())
  where a.question_number = p_question_number
    and a.published_text is not null
    and not a.reported_hidden
    and p.display_name is not null
    and a.user_id is distinct from (select auth.uid())
  order by a.published_at desc
  limit 500
$$;

revoke all on function public.published_answers(integer) from public;
grant execute on function public.published_answers(integer) to anon, authenticated;
