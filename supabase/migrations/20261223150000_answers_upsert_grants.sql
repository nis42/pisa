-- Fix for 20261223120000: the app pushes answers as an upsert (POST … ?on_conflict=user_id,question_number
-- with `Prefer: resolution=merge-duplicates`). PostgREST turns that into
--   INSERT … ON CONFLICT (user_id, question_number) DO UPDATE SET <every column in the payload>
-- so updating an existing answer needs UPDATE on the key columns too, not only on text/updated_at/status.
--
-- Still safe: row level security only lets users touch rows with user_id = auth.uid() (USING and WITH
-- CHECK), so a user can't move a row to someone else. `rejection_reason` stays reviewer-only, and the
-- answers_review_rules trigger still limits what authors may do with `status`.
grant update (user_id, question_number) on public.answers to authenticated;
