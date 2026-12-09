-- Run once in Supabase SQL Editor.
-- The posts bucket is private. Only signed-in users can list, download, and upload videos.

insert into storage.buckets (id, name, public)
values ('posts', 'posts', false)
on conflict (id) do update set public = false;

drop policy if exists "Anyone can list videos" on storage.objects;
drop policy if exists "Only app owner can upload videos" on storage.objects;
drop policy if exists "Only app owner can update videos" on storage.objects;
drop policy if exists "Only app owner can delete videos" on storage.objects;
drop policy if exists "Signed-in users can list videos" on storage.objects;
drop policy if exists "Signed-in users can upload videos" on storage.objects;

create policy "Signed-in users can list videos"
on storage.objects for select
to authenticated
using (bucket_id = 'posts');

create policy "Signed-in users can upload videos"
on storage.objects for insert
to authenticated
with check (bucket_id = 'posts');
