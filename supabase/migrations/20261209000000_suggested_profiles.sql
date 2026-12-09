-- Suggest basic profiles for signed-in users who are not yet friends or pending.
begin;

create or replace function public.get_suggested_profiles(max_results integer default 10)
returns table (user_id uuid, username text, name text, profile_image text)
language plpgsql stable security definer set search_path = ''
as $$
declare
  actor_id uuid := auth.uid();
  safe_limit integer := least(greatest(coalesce(max_results, 10), 1), 20);
begin
  if actor_id is null then
    raise exception 'Sign in before viewing suggested profiles.' using errcode = '42501';
  end if;

  return query
    select p.user_id, p.username, p.name, p.profile_image
    from public.profiles as p
    where p.user_id <> actor_id
      and not exists (
        select 1
        from public.friendships as f
        where f.status in ('pending', 'accepted')
          and (
            (f.requester_id = actor_id and f.recipient_id = p.user_id)
            or (f.recipient_id = actor_id and f.requester_id = p.user_id)
          )
      )
    order by p.created_at desc, p.user_id
    limit safe_limit;
end;
$$;

revoke all on function public.get_suggested_profiles(integer) from public, anon, authenticated;
grant execute on function public.get_suggested_profiles(integer) to authenticated;

commit;
