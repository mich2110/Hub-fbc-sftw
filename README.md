# Hub Fábrica de Software — Android local compilável

Aplicativo Android **local**, Java puro, sem bibliotecas externas, igual ao
Studio Arqyon que já compilou no ROG Phone 6. O Hub inteiro vive em
`app/src/main/assets/index.html` e roda **offline** na WebView; os dados
ficam no armazenamento do app (localStorage + espelho IndexedDB).

## O que tem dentro

- **Produção**: IA Triadora (chave gratuita do Gemini na engrenagem =
  análise real; sem chave ou com falha = análise básica de reserva) e os
  4 departamentos (ChatGPT Go produto, Meta Muse protótipo, Claude Pro
  engenharia, Gemini Plus arquitetura) com prompt mestre editável, botão
  Abrir e Copiar. Assinatura de chat não é API: o vínculo é pacote de
  passagem + abrir a plataforma + registrar o retorno. Nada simula
  conversa automática entre IAs.
- **Projetos**: checklist de 14 itens, 7 etapas, pacote de passagem
  (handoff) gerado e copiável, registro de passagens e retornos, cofre
  de versões (rótulo, SHA-256, onde está) e exportação do projeto
  travada com senha.
- **Preços**: faixas editáveis (simples R$ 600–2.500, completo
  R$ 3.000–6.000, SaaS R$ 49–99/mês, manutenção R$ 150–300/mês) e
  calculadora que gera proposta copiável com entrada de 50%.
- **Dono**: compradores com código de licença gerado, plano, mensalidade,
  vencimento, vencido calculado, cobrança copiável, bloquear/desbloquear,
  bloquear vencidos em lote, pagamento que avança o vencimento e reativa,
  verificação de licença e registro de autorização de reparo (quem
  autorizou e por qual canal). Reparo só com autorização registrada.
- **Notas**: notas rápidas da fábrica.
- **Engrenagem**: chave Gemini mascarada, URL do Projeto Supabase, Chave
  Anon Pública mascarada, senha de sincronização, exportar/restaurar
  backup cifrado e copiar o SQL de criação da tabela.

## Segurança (sem simulação)

- Sincronização Supabase: os dados são **cifrados neste aparelho**
  (PBKDF2 210 mil iterações + AES-GCM 256, WebCrypto nativo). Sobe só
  `{versao, sal, iv, textoCifrado}` para a tabela `hub_sync`, via API REST
  oficial do Supabase. Sem senha de sincronização, **nada sobe** — não
  existe caminho em texto puro. Senha errada ou adulteração são recusadas
  na descida. A mesma senha precisa estar digitada nos dois aparelhos.
- Limite que resta: quem tiver URL + chave anon juntos vê só texto
  cifrado, mas pode sobrescrever a linha com lixo e quebrar a
  sincronização até o próximo envio. Não compartilhe URL + chave.
- Segredos nunca entram em sincronização nem em backup: chave Gemini,
  chave anon e senha de sincronização ficam só neste aparelho.
- Backup/exportação de projeto: arquivo `.hubbackup` / `.hubprojeto`
  **cifrado com AES-GCM 256 e a senha que você definir**. Nome honesto:
  **não é zip** — sem biblioteca externa, este aplicativo local gera
  arquivo cifrado que abre só no Hub com a senha certa. Sem a senha, não
  abre em nenhum aparelho. Guarde a senha separada do arquivo.
- Downloads gravados em `Download/HubFabrica/` no celular.

## Versões fixadas (iguais ao Studio que compilou)

- Android Gradle Plugin **8.5.2**, Gradle **8.7**, JDK **17**
- compileSdk / targetSdk **34** (Android 14), minSdk **29**
- applicationId `br.miline.hubfabrica`

## Compilar no Termux (ROG Phone 6, Android 14)

Se você já compilou o Studio Arqyon neste aparelho, o ambiente já está
pronto: pule para o passo 5.

```bash
# 1. Acesso ao armazenamento e pacotes
termux-setup-storage
pkg update && pkg upgrade -y
pkg install -y openjdk-17 gradle aapt2 apksigner zipalign wget unzip

# 2. Java 17
export JAVA_HOME=$PREFIX/lib/jvm/java-17-openjdk
java -version

# 3. Android SDK (command-line tools)
mkdir -p ~/android-sdk/cmdline-tools
wget -O ~/clt.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -o ~/clt.zip -d ~/android-sdk/cmdline-tools
mv ~/android-sdk/cmdline-tools/cmdline-tools ~/android-sdk/cmdline-tools/latest
export ANDROID_HOME=$HOME/android-sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

# 4. aapt2 do Termux (o do Google é x86_64 e não roda no ARM)
mkdir -p ~/.gradle
echo "android.aapt2FromMavenOverride=$PREFIX/bin/aapt2" >> ~/.gradle/gradle.properties

# 5. Projeto (ajuste se o zip estiver em outra pasta)
cp /sdcard/Download/hub-android-compilavel.zip ~/
cd ~ && unzip -o hub-android-compilavel.zip
cd ~/hub-android
echo "sdk.dir=$HOME/android-sdk" > local.properties
export JAVA_HOME=$PREFIX/lib/jvm/java-17-openjdk
export ANDROID_HOME=$HOME/android-sdk

# 6. Wrapper Gradle 8.7 e compilação
gradle wrapper --gradle-version 8.7
chmod +x gradlew
./gradlew assembleDebug --no-daemon

# 7. APK para Download e instalação
cp app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/HubFabrica-debug.apk
termux-open /sdcard/Download/HubFabrica-debug.apk
```

O APK de debug já vem assinado com a chave de debug e instala direto
(autorize "instalar apps desconhecidos" se pedir).

## Ligar a sincronização (quando quiser)

1. Crie o projeto gratuito no Supabase.
2. No SQL Editor, rode o conteúdo de `pwa/supabase.sql` (ou botão
   **Copiar SQL** na engrenagem do Hub).
3. Na engrenagem, cole URL do projeto + chave anon public e crie a senha
   de sincronização (mínimo 8). Repita a **mesma senha** no outro
   aparelho/versão web.
4. **Sincronizar agora** faz o primeiro envio cifrado; **Baixar da nuvem**
   traz e decifra neste aparelho.

## Pasta pwa/

`manifest.json`, `sw.js`, `icon-192.png`, `icon-512.png` e
`supabase.sql` para hospedar a versão web instalável (PWA) no Android e
no Windows. O APK já é aplicativo independente, sem barra de navegador.

## Se der erro

- **AAPT2 daemon startup failed**: confira o passo 4 em
  `~/.gradle/gradle.properties`.
- **SDK location not found**: confira `local.properties` e
  `echo $ANDROID_HOME`.
- **Gradle/JDK**: `java -version` tem que mostrar 17.
- Guarde o log: `./gradlew assembleDebug --no-daemon 2>&1 | tee ~/hub-build.log`

## Estado de teste (honesto)

- Sintaxe do JavaScript verificada (`node --check`).
- Criptografia provada executando o código real: payload só com
  versao/sal/iv/textoCifrado, nenhum texto puro, senha certa abre, senha
  errada recusa, adulteração recusa.
- **Não compilado aqui** (ambiente sem JDK/Android SDK) e **não testado
  no ROG**. A primeira compilação no Termux é o teste real, igual foi com
  o Studio. Triadora com chave Gemini real e ida e volta ao Supabase só
  provam com a sua chave e o seu projeto.


## Atualização 1.0.1 — Triadora Gemini (2026-12-16)

O erro 404 era o modelo fixo `gemini-2.0-flash`, já desligado pelo Google.
Agora a Triadora consulta `ListModels` com a sua chave, filtra modelos com
`generateContent`, tenta em sequência os Flash atuais disponíveis
(`gemini-3.5-flash-lite`, `gemini-3.5-flash`, `gemini-3.1-flash-lite`,
`gemini-3.8-flash`, `gemini-2.5-flash-lite` e aliases latest quando
listados), guarda o modelo que funcionou para usar primeiro na próxima vez
e mostra o erro detalhado do Google se todos falharem. Chave inválida,
sem permissão ou cota (401/403/429) param na hora com o motivo, sem
queimar tentativas. Para atualizar: baixe o zip novo, descompacte por cima
e compile de novo pelos mesmos comandos; instale o APK por cima do atual,
sem desinstalar, para manter chave e dados.
