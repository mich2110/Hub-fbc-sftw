# Continuidade — Hub Fábrica Android local compilável

Data: 2026-12-16. Pedido do Michael: Hub aplicativo local compilável para
Android igual ao Studio Arqyon (que compilou no ROG Phone 6).

## O que foi construído

- Projeto Java puro, sem bibliotecas externas, WebView em pé,
  `applicationId br.miline.hubfabrica`, AGP 8.5.2, Gradle 8.7, JDK 17,
  compile/target SDK 34, minSdk 29 — mesmo esqueleto do Studio provado.
- `assets/index.html` único, offline: Produção (Triadora Gemini com chave
  mascarada + reserva, 4 departamentos), Projetos (checklist 14, 7 etapas,
  handoff, cofre de versões, exportação cifrada com senha), Preços
  (faixas + proposta), Dono (compradores, licença, bloqueio, pagamento,
  reparo autorizado), Notas, Engrenagem (Gemini, Supabase URL/anon
  mascarados, senha de sincronização, backup cifrado, SQL).
- Dados no aparelho: localStorage + espelho IndexedDB.
- Sincronização Supabase REST com payload cifrado PBKDF2 210k + AES-GCM
  256, formato {versao:2, sal, iv, textoCifrado}, tabela hub_sync id=hub —
  mesmo formato do Hub web, para os dois conversarem.
- Backup `.hubbackup` e projeto `.hubprojeto` cifrados AES-GCM com senha
  definida na hora. Não é zip (nome honesto registrado na tela e no
  README); zip AES exigiria biblioteca externa, fora do padrão Java puro.
- Pasta `pwa/` com manifest, sw.js, ícones e supabase.sql.
- Downloads em `Download/HubFabrica/` via MediaStore; links externos
  abrem no navegador; seletor de arquivo para restaurar.

## Provado aqui

- `node --check` no JavaScript embutido: OK.
- Criptografia executada de verdade: payload sem texto puro, senha certa
  abre, errada recusa, adulteração recusa. Triadora reserva: erro→Claude
  Pro, catálogo→ChatGPT Go, padrão→Meta Muse.

## Não provado (selo: pronto para compilar, não pronto comprovado)

- Compilação APK: ambiente sem JDK/Android SDK. Teste real é no Termux
  do ROG, comandos exatos no README.
- Triadora com chave Gemini real, ida e volta Supabase real: dependem da
  chave/projeto do Michael.
- WebCrypto em WebView file:// e fetch Gemini/Supabase a partir do app:
  confirmar no aparelho.

## Próximo passo

Michael compila no Termux (ambiente do Studio já pronto, passo 5 em
diante do README), instala, testa: criar projeto, Triadora sem e com
chave, comprador vencido e bloqueio, backup cifrado e restauração,
sincronização quando criar o projeto Supabase. Erro de compilação: trazer
`~/hub-build.log`.


## Correção Triadora Gemini 404 — 1.0.1 (2026-12-16)

- Causa provada no aparelho do Michael: reserva com
  `Gemini respondeu 404`. O código chamava modelo fixo
  `gemini-2.0-flash`, listado pelo Google como desligado (shut down).
- Correção: `ListModels` (`GET /v1beta/models?pageSize=1000`, chave no
  header `x-goog-api-key`, fora da URL), filtro por
  `supportedGenerationMethods` contendo `generateContent`, exclusão de
  imagem/áudio/TTS/live/transcrição/embedding, preferência sequencial
  `gemini-3.5-flash-lite` → `gemini-3.5-flash` →
  `gemini-3.1-flash-lite` → `gemini-3.8-flash` →
  `gemini-2.5-flash-lite` → aliases latest listados → demais Flash
  listados, máximo 12 tentativas. Modelo que funcionou fica salvo em
  `settings.geminiModel` (não é segredo; chave continua fora de
  sync/backup) e é tentado primeiro na próxima análise. Erro mostra
  status + mensagem do Google e as tentativas; 401/403/429 param na hora.
- `versionCode 2`, `versionName 1.0.1`: instala por cima mantendo dados.
- `assets/index.html` SHA-256 `19859359b8da83b290c526f8e8273759e4ca7a0a970bbf1975a94767eacc3c0a`.
- Zip anterior substituído: SHA-256
  `c01fc01c52245c21dc29c672eace402dff86be56b8612b26e46c2acfda102fec`.
- Provado aqui: `node --check` OK; teste com fetch simulado executando o
  código real — ListModels filtrou modelo de imagem, 404 no primeiro
  modelo caiu para o segundo, sucesso salvou o modelo; falha 403 mostrou
  mensagem detalhada e parou. Não provado: chamada real com a chave do
  Michael (não pedida) e compilação/instalação no ROG desta versão.
- Próximo passo: Michael recompila, instala por cima sem desinstalar e
  clica Analisar; sucesso mostra `Gemini real (<modelo>)`.
