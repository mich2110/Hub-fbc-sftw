-- Hub Fábrica de Software: tabela de sincronização
-- Rode uma vez no SQL Editor do seu projeto Supabase.
-- O Hub grava aqui só o payload CIFRADO (AES-GCM, senha de
-- sincronização digitada nos seus aparelhos): quem tiver a URL do
-- projeto + a chave anon vê texto cifrado, não os seus dados.
-- Ainda assim, não compartilhe URL + chave: com os dois dá para
-- sobrescrever a linha com lixo e quebrar a sincronização até o
-- próximo envio (ler, não lê nada).
create table if not exists public.hub_sync (
  id text primary key,
  payload jsonb not null,
  updated_at timestamptz not null default now()
);

alter table public.hub_sync enable row level security;

-- Acesso pela chave anon pública (a mesma colada na engrenagem do Hub).
drop policy if exists "hub_sync anon select" on public.hub_sync;
create policy "hub_sync anon select" on public.hub_sync
  for select to anon using (true);

drop policy if exists "hub_sync anon insert" on public.hub_sync;
create policy "hub_sync anon insert" on public.hub_sync
  for insert to anon with check (true);

drop policy if exists "hub_sync anon update" on public.hub_sync;
create policy "hub_sync anon update" on public.hub_sync
  for update to anon using (true) with check (true);
