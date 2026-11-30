begin;

-- Replace any broader table-level write grants with the intended client access.
revoke update, delete on public.posts from public, anon, authenticated;
grant update (image_description) on public.posts to authenticated;
grant delete on public.posts to authenticated;

create policy "Authors can edit their post captions"
on public.posts for update to authenticated
using (user_id = (select auth.uid()))
with check (user_id = (select auth.uid()));

create policy "Authors can delete their posts"
on public.posts for delete to authenticated
using (user_id = (select auth.uid()));

-- Keep ownership mandatory if another permissive policy also allows writes.
create policy "Post edits require authorship"
on public.posts as restrictive for update to anon, authenticated
using (user_id = (select auth.uid()))
with check (user_id = (select auth.uid()));

create policy "Post deletion requires authorship"
on public.posts as restrictive for delete to anon, authenticated
using (user_id = (select auth.uid()));

-- Existing foreign keys cascade to likes, comments and post notifications.
-- The Storage object stays private to its uploader when the post is gone.
commit;
