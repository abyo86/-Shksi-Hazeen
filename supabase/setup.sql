-- Run this in Supabase SQL Editor after creating your admin Auth user.
-- Replace the UUID below with the admin user's ID from Authentication > Users.
-- Keep the bucket named "posts" and set it to PRIVATE.

insert into storage.buckets (id, name, public)
values ('posts', 'posts', false)
on conflict (id) do update set public = false;

drop policy if exists "Anyone can list videos" on storage.objects;
create policy "Anyone can list videos"
on storage.objects for select
to anon, authenticated
using (bucket_id = 'posts');

drop policy if exists "Only app owner can upload videos" on storage.objects;
create policy "Only app owner can upload videos"
on storage.objects for insert
to authenticated
with check (
  bucket_id = 'posts'
  and auth.uid() = 'REPLACE_WITH_ADMIN_USER_UUID'::uuid
);

drop policy if exists "Only app owner can update videos" on storage.objects;
create policy "Only app owner can update videos"
on storage.objects for update
to authenticated
using (
  bucket_id = 'posts'
  and auth.uid() = 'REPLACE_WITH_ADMIN_USER_UUID'::uuid
)
with check (
  bucket_id = 'posts'
  and auth.uid() = 'REPLACE_WITH_ADMIN_USER_UUID'::uuid
);

drop policy if exists "Only app owner can delete videos" on storage.objects;
create policy "Only app owner can delete videos"
on storage.objects for delete
to authenticated
using (
  bucket_id = 'posts'
  and auth.uid() = 'REPLACE_WITH_ADMIN_USER_UUID'::uuid
);
