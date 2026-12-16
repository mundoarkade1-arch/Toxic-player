# Estado do projeto

## Visual novo: cores quentes e vivas (2026-12-16)

- Os três temas foram refeitos: Escuro (padrão, fundo preto + laranja fogo `#FF5A1F`, amarelo `#FFC21A`, rosa-vermelho `#FF2E63`), Claro (creme quente) e Invertido (fundo laranja, destaque preto). Cores em `ui/Theme.kt` (`AppThemeOption`).
- Vidro do tema escuro agora tem tinta quente em vez de cinza fosco; textos de apoio (`Neon.Dim`, `Neon.Faint`) mais fortes.
- Ícone novo: fundo fogo, gorro preto e fone preto liso (sem os botões das conchas que pareciam olhos). Animação de abertura nova: ondas de choque + barras mais altas + disco colorido. Widget e cores do sistema (`colors.xml`) também mudaram.
- NÃO compilado e NÃO testado no aparelho antes de subir; conferir no teste automático.

## O app agora se chama ASC Music

- Nome, telas, widget, perfis de som e nome do APK trocados de Toxic para ASC.
- Perfis salvos com o nome antigo são renomeados sozinhos.
- A Release publica também uma cópia `ToxicPlayer-*.apk`, para quem já tem o app instalado receber a atualização.
- De propósito NÃO mudaram (senão perderia dados ou quebraria o site/IA): pacote, preferências e arquivos internos, pastas "Toxic Playlists" e "Toxic Engine" do Drive, formatos JSON `toxic-*`, Worker `toxic-ia`.
- O repositório foi renomeado de `Toxic-player` para `asc-music`. `GH_REPO` em `app/build.gradle.kts` já aponta para o nome novo. Aparelhos com versão anterior (que ainda procuram `Toxic-player`) precisam instalar o APK da Release uma vez, manualmente; depois disso o atualizador do app volta a funcionar.

## Três temas com prévias e novo ícone (2026-12-16) — NÃO compilado, NÃO testado no aparelho
- Temas: Escuro (padrão), Claro e Invertido. Cada um é uma `ThemePalette` em `AppThemeOption` (`ui/Theme.kt`). `ThemeMode.option` é o estado; guarda em SharedPreferences `asc_theme`, chave `option` (nome do enum). Se a chave não existe, lê a antiga `dark` (true = Escuro, false = Claro). `ThemeMode.dark` virou propriedade calculada: verdadeira só no Escuro.
- Invertido: `Bg` #C9EDE0, `Glow`/`Surface` #A6DCC9, `Green` (destaque) #263B43, `Lime`/`Teal` #405A62, `Ink` #10221E, `AccentText` #263B43, `OnGreen` #F2F8F7, `Danger` #B3202F. Trata-se como tema claro: `lightColorScheme`, `glass()` claro e ícones escuros nas barras do sistema.
- `Neon.OnGreen` deixou de ser fixo: é escuro no Escuro e no Claro e claro no Invertido. Não use `Color(0xFF04211A)` na mão para texto sobre o destaque; use `Neon.OnGreen`.
- Para trocar as cores de um tema, mude só a paleta dele em `AppThemeOption`. Para um quarto tema, acrescente uma entrada no enum (a prévia em Ajustes aparece sozinha).
- `ui/SettingsScreen.kt`: `ThemeChoice` mostra uma `ThemePreviewOption` por tema (telinha com as cores do tema, nome embaixo, anel e selo no escolhido). Papel `Role.RadioButton` para o leitor de tela.
- Ícone: `ic_launcher_foreground.xml` (rosto, gorro, fone), `ic_launcher_background.xml` (degradê #405A62 para #263B43) e `ic_launcher_monochrome.xml`. Desenho dentro da zona segura de 66 dp. `previa-icone.png` é a prévia redonda do ícone novo.
- Não mudam com o botão (cores fixas): ícone do app, widget e animação de abertura (`AscSplash.kt`, ainda com o logo de barras e play). O fundo da janela ao abrir segue escuro (`res/values/colors.xml`), então no Claro e no Invertido pode aparecer um instante escuro antes da primeira tela.
- Para validar: Actions verde; Ajustes > Tema do app mostra 3 prévias e a troca é imediata e continua depois de fechar e abrir; texto legível nos três temas nas telas Início, Biblioteca, Player, Ajustes, diálogos e menus; barras do sistema com ícones claros só no Escuro; ícone novo na gaveta de apps e em modo temático.

## Tema escuro (padrão) e claro, com botão em Ajustes (2026-12-15) — NÃO compilado, NÃO testado no aparelho
- O padrão agora é o ESCURO "Menta + cinza azulado": `Bg` #263B43 (60%), `Glow`/`Surface` #405A62 (30%), `Green`/`Teal` #00D6A3, `Lime` #70F0C5 (5% cada), `Ink` #F2F8F7, `AccentText` #70F0C5, `Danger` #FF6B7A, `OnGreen` #04211A. O claro (menta + cinza claro) continua igual, mas só quando a pessoa escolhe.
- `ui/Theme.kt`: `ThemeMode` (estado `dark`, `load`, `set`; guarda em SharedPreferences `asc_theme`, chave `dark`, padrão `true`). Os valores de `Neon` viraram `get()` que leem `ThemeMode.dark`, então nenhuma tela precisou mudar. NUNCA guarde um valor de `Neon` em `val` de nível superior nem em `remember {}` sem chave: ele não acompanha a troca. `AppTheme` escolhe `darkColorScheme`/`lightColorScheme` e ajusta as barras do sistema. `glass()` tem versão escura (branco bem mais fraco).
- `ui/SettingsScreen.kt`: cartão "Tema do app" no topo de Ajustes, com Escuro e Claro (`ThemeChoice`).
- `res/values/colors.xml` e `themes.xml` (e `values-v31`): janela e barras começam escuras, ícones das barras claros.
- Não mudam com o botão (cores fixas): ícone do app, widget, animação de abertura nos desenhos XML.
- Para validar: Actions verde; app abre escuro; Ajustes > Tema do app > Claro muda na hora e continua depois de fechar e abrir; texto legível nas telas Início, Biblioteca, Player, Ajustes, diálogos e menus; barra de cima com ícones claros no escuro e escuros no claro.

## Acessibilidade e leitura (2026-12-12) — NÃO compilado, NÃO testado no aparelho
- Funções de papel (`Role.Tab`, `Role.Button`) e estado selecionado nos componentes compartilhados de `ui/Screens.kt` (barra de baixo, abas internas, botões, chips, mini player). `Neon.Faint` agora 50%. Vidro líquido intocado. Ainda não feito: tamanho mínimo de toque (48 dp) em `MiniAction` e `Chip`, e respeitar "remover animações" do sistema.

## Tema claro menta + cinza claro (2026-12-15) — NÃO compilado, NÃO testado no aparelho
- Substitui as cores 60/30/10 de baixo. Tokens em `Neon` (`ui/Theme.kt`) e `res/values/colors.xml`: `Bg` #DCE7E5, `Glow`/`Surface` #B7CBC6, `Green`/`Teal` #00B98B, `Lime` #007F65, `Ink` (texto) #0F1F1B, `AccentText` (destaque como texto) #007F65, `OnGreen` #04211A, `Danger` #C62839.
- `AppTheme` usa `lightColorScheme`. Texto escuro: nunca use `Color.White` para texto sobre o fundo; use `Neon.Ink`/`Neon.Dim`. Branco só sobre capas ou escurecimentos.
- Ícone (`ic_launcher_*`), splash (`AscSplash.kt`), widget (`widget_*`, `ic_w_*`) e `previa-icone.png` seguem a mesma paleta.

## Cores 60/30/10 com verde-limão (2026-12-12) — NÃO compilado, NÃO testado no aparelho
- Cores do app inteiro vêm de `Neon` em `ui/Theme.kt` (e `res/values/colors.xml` para o sistema). 60% grafite (`Bg`), 30% petróleo (`Glow`, `Surface`, `Teal`), 10% limão (`Green`, `Lime`). `Neon.Green` agora é o limão (nome mantido de propósito). Ícone, widget e animação de abertura usam os mesmos valores. Para trocar de novo, mude só o `Neon` e os XMLs de `res/drawable`.

## Animação de abertura com o logo (2026-12-12) — NÃO compilada, NÃO testada no aparelho
- `ui/AscSplash.kt`: `AscSplash(ready)` desenha o logo no `Canvas` (barras balançam com `rememberInfiniteTransition`). `ready` = `PlayerViewModel.appReady`, que `checkReady()` liga uma vez quando `controller != null && localLoaded && cloud.indexLoaded` (índice vem do cache, não depende de internet). `done` = pronto + 1,5 s mínimo, ou 10 s de trava; aí `amp` vai a 0 em 0,5 s (animação para) e a tela some em 0,35 s e sai da composição.
- `MainActivity`: `Box { App(...); AscSplash(vm.appReady) }`. A tela engole toques até sumir.
- Ícone: `res/drawable/ic_launcher_foreground|background|monochrome.xml` refeitos: só o botão de play (anel em degradê + triângulo) centralizado, sem barras. A animação de abertura (`AscSplash`) continua com o logo de barras de propósito.
- Validar: Actions verde; abrir o app e ver o logo animado e depois sumir sozinho; com muitas músicas, a animação dura até carregar; sem permissão de áudio ou sem internet também sai.

## Modo offline automático (2026-12-10) — NÃO compilado, NÃO testado no aparelho
- `CloudManager.onLost` -> `startOfflineCountdown` (só se há favorita baixada): 5 s em `offlineCountdown`; ao fim, se `hasInternet()` (INTERNET + VALIDATED) ainda é falso, `offlineMode=true` e `onEnterOffline` (VM: `playOfflineFavorites`). `online` fica falso e `onAvailable` é ignorado enquanto `offlineMode`. `checkInternet()` (botão Reconectar no `OfflineBanner`) desliga o modo. A UI inteira já lia `cloud.online`, então nada mais mudou.
- Não coberto: abrir o app já sem internet não dispara a contagem.
- Validar: Actions verde; com favoritas baixadas, ligar o modo avião: contagem 5-4-3-2-1, começa a tocar sozinha; desligar o modo avião: continua offline; tocar em Reconectar: some o aviso e aparece "Internet de volta"; com modo avião, Reconectar mostra "Ainda sem internet."; Cancelar na contagem não entra no modo.

## Pasta "Favoritas" offline automática (2026-12-10) — validado só até o Actions verde (v1.2.93); download ainda NÃO conferido no aparelho
- `FolderPlaylists.OFFLINE_FOLDER`/`offlineFolder(library, paths)` (pura) acha as músicas; `CloudManager.autoOfflineFolder()` baixa uma por vez (`download` + `join`), só com `NET_CAPABILITY_NOT_METERED`, chamada no `init` (índice carregado), no fim de `doSync` e em `onAvailable`. Não apaga arquivo de música que saiu da pasta.
- Próximo: ao cair a internet, aviso de 5 s com "Cancelar" e tocar as favoritas baixadas (`cloud.online` já existe).
- Validar: Actions verde; no Wi-Fi, abrir o app e ver Biblioteca > baixadas crescer até 85; sem Wi-Fi (só dados móveis) não baixa.

## IA pelo porteiro (2026-12-10) — validado no aparelho pelo dono (v1.2.92): "Usando a IA do app" e "Testar a IA" responderam; D1 contou o pedido
- Cloudflare (conta do dono): Worker `toxic-ia` (`https://toxic-ia.mundoarkade1.workers.dev`), D1 `toxic-ia-uso` (id 383b7958-cb72-48ec-b262-a80663d862c4), variáveis `LIM_IP=60`, `LIM_ALL=1000`, secret `GEMINI_API_KEY` (definido separado; sem ele o porteiro responde 503). Trocar a chave não exige APK novo. Código: `worker/ia.js`; para republicar manter o secret (`keep_bindings: ["secret_text"]`).
- App: `AiSettings.PROXY`/`source()==1`; `GeminiClient.call` usa o porteiro quando a chave é vazia. Não mexer em `ai/*Logic` (o porteiro devolve o JSON do Gemini sem alterar).
- Para validar: Actions verde; depois de cadastrar o secret, Ajustes > Assistente de IA mostra "Usando a IA do app" e "Testar a IA" responde; colar chave própria muda para "Usando a chave que você colou" e continua funcionando; pedir mais de 60 vezes no dia dá a mensagem de limite.

## Chave da IA fora do APK e widget (2026-12-10) — validado no aparelho pelo dono (v1.2.92): widget abre o app com ele fechado e tocar/pausar/próxima respondem com música
- `AiSettings`: sem `BuildConfig.GEMINI_API_KEY`; a IA só funciona com a chave colada em Ajustes. `build.gradle.kts` e `build.yml` não leem mais o secret `GEMINI_API_KEY` (o secret pode ser apagado do GitHub). Revogar a chave antiga: ela segue dentro dos APKs já publicados.
- `ToxicWidget.build` escolhe o `PendingIntent` dos 3 botões pelo estado do player (broadcast se vivo, abrir o app se não); `PlaybackService.onDestroy` chama `ToxicWidget.refresh`.
- Para validar: Actions verde; Ajustes > Assistente de IA mostra "sem chave" até colar uma; colar e tocar "Testar a IA" responde; com o app fechado e sem música, tocar nos botões do widget abre o app; com música tocando, tocar/pausar/próxima pelo widget funciona.

## Presets refeitos e volume acima de 100% (2026-12-06) — motor testado na JVM; tela NÃO compilada, NÃO testada no aparelho
- `PresetLibrary` (carro 11, fone 8, caixa 8) é a fonte dos presets da tela; `AudioFx.applyCarPreset` lê ela primeiro. `AudioFx.boostPct` (100..400) -> `DspParams.boostDb` -> ganho antes do limitador em `DspCore`. `VolumeBoostCard` em `ui/Screens.kt`.
- Medido no motor (música sintética): presets +2,5 a +10 dB de volume percebido a −17 dB RMS; volume acima de 100% segura o pico em −1 dB. Em músicas já muito altas o ganho real do botão é bem menor (limitador).
- Para validar: Actions verde; Mesa de áudio > Presets mostra Carro/Fone/Caixa; aplicar um e ver ● ATIVO; cartão de volume sobe o som e continua depois de trocar de preset e reabrir o app.

## Relatório de buscas sem resultado — Etapa D (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `SearchMissLog` (pura) + `SearchMissStore`; `PlayerViewModel.searchMisses` / `recordSearchMiss` / `clearSearchMisses`; gancho `LaunchedEffect` no `CloudHome` (espera 1,5 s); página 8 em `SettingsScreen` (`SearchMissesPage`).
- Fora do plano por decisão do usuário: etapa E (IA na busca) e etapa F (organizar o Drive; ele fará à parte).
- Para validar: Actions verde; buscar algo que não existe (ex.: "zzzqq"), esperar 2 segundos; Ajustes > App e dados > Buscas sem resultado mostra o texto; "Copiar a lista" copia; "Apagar a lista" esvazia.

## Lista "<Gênero> para hoje" pela IA — Etapa C parte 2 (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `AiDailyMixes`: `genreSongs`, `buildGenrePrompt` (grupos g1..g3 com numeração contínua), `buildGenre` (checa que o número é do grupo certo), `parseIds`; ids de mix de gênero = `genre:<gênero normalizado>`; `merge` põe esses no fim; `fromJson` aceita o prefixo `genre:`.
- `PlayerViewModel.aiMixesAuto()`: 1º pedido (mix + descobertas) e 2º pedido (gêneros) na mesma tentativa do dia. `CloudHome` esconde o "Mix <gênero>" por regras quando a IA fez o do gênero. `GenreArt.mixEmoji` entende " para hoje".
- Para validar: Actions verde; no dia seguinte ao teste (ou limpando os dados do app, pois só há uma tentativa por dia) o Início mostra "Funk para hoje" etc. depois do Mix do dia e das Descobertas.

## Mixes do dia pela IA — Etapa C (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `ai/AiDailyMixes.kt` (pura): `shortlist`, `buildPrompt`, `parseReply` (id -> números), `build` (valida e aplica as regras de novo), `merge` (IA no lugar do mix por regras de mesmo id), `toJson`/`fromJson`. `ai/AiMixStore.kt`: mixes do dia e `attempt_day` (um pedido por dia).
- `PlayerViewModel.aiMixesAuto()` roda em `onIndexLoaded`; `aiDailyMixes` (estado) alimenta o `produceState` do Início. Reserva: `DailyMixes` (regras), intacto.
- Para validar: Actions verde; abrir o app com chave e internet; "Feito para você" mostra "Mix do dia" com subtítulo "Feito pela IA..." e "Descobertas do dia"; fechar e abrir de novo no mesmo dia não faz novo pedido; sem chave/internet o Início fica como antes.
- Próximas: D relatório de buscas sem resultado, E IA na busca, listas "em alta" (só depois de confirmar a pesquisa do Google no plano grátis), F organizar o Drive.

## Gênero automático + playlists por gênero — Etapa B parte 2 (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `CloudManager.applyTracks`: música sem gênero ganha o gênero da pasta e, se ainda faltar, o da IA (`genreByArtist` = cache de `ArtistGenreStore`, ligado no `init` do `PlayerViewModel`). `reapplyGenres()` refaz a lista depois de novos gêneros. Guarda `rawTracks` (lista original do índice).
- `PlayerViewModel.organizeGenres(auto)` / `organizeGenresAuto()`: roda ao abrir (`onIndexLoaded`) e após sincronizar (`onSynced`); `autoGenreFailed` impede nova tentativa na mesma abertura depois de um erro. Ao terminar com algo novo: `cloud.reapplyGenres()` e `smart.reapplyStored()`.
- `cloud/GenrePlaylists.kt` (pura): `build(biblioteca, nomesReservados)`; `MIN_TRACKS = 20`; usa `ArtistGenreLogic.normalizeGenre` (memoizado por texto). `SmartPlaylistManager.withFolders` junta pastas + gêneros + artistas; `genreKeys` guardado em `made_genres` (entra em `origins()`, `forget()`, limpeza e `userKeysNow`). `CloudHomeLogic.KIND_GENRE = 5`; chip "Gêneros" em Playlists.
- Para validar: Actions verde; Playlists > "Gêneros" mostra Funk/Sertanejo/Rock... (só gêneros com 20+ músicas); digitar "funk" na busca mostra a playlist de funk antes das músicas; "Navegue por gênero" no Início agora inclui artistas organizados pela IA; abrir o app com artista novo organiza sozinho (aviso em Ajustes > Assistente de IA).
- Próximas: C mixes diários pela IA (reserva: DailyMixes), D relatório de buscas sem resultado, E IA na busca, F organizar o Drive.

## Gênero por artista com IA — Etapa B parte 1 (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `ai/ArtistGenreLogic.kt` (pura): lista fechada `GENRES`, `normalizeGenre`, `pending(tracks, known)`, `effectiveGenre(track, cache)`, `buildPrompt`, `parseReply` (número -> gênero), cache em JSON. `ai/ArtistGenreStore.kt`: cache em `toxic_artist_genres` (chave = `SmartMatcher.key(artista principal)`).
- `PlayerViewModel.organizeGenres()`: lotes de 80, pausa de 4 s entre pedidos, para no 1º erro; `genreWorking`, `genreMessage`, `genreArtistCount`. Botão em `AiSettingsPage`.
- Ainda NÃO ligado às telas. Parte 2: usar `effectiveGenre` em `CloudHome` (topGenres/byGenre/Candidate.genre), `PlayerViewModel` (aiLibrary, mixes) e criar playlists fixas por gênero (origem nova, ex. "Gênero", mínimo 20; acrescentar o caso em `CloudHomeLogic.playlistKind` e um filtro em Playlists).
- Para validar: Actions verde; Ajustes > App e dados > Assistente de IA > "Organizar gêneros" mostra progresso e termina com "Pronto: N artistas organizados"; tocar de novo diz que todos já têm gênero.

## Playlists por artista — Etapa A (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `cloud/ArtistPlaylists.kt` (pura): `build(biblioteca, nomesReservados)` -> `SmartFile` com origem "Cantor", `MIN_TRACKS = 10`. `artistsOf(artista, título)` separa feat/ft/featuring, vírgula, ";", " x ", " vs " e "(feat. X)" do título: a música entra na playlist de cada artista; duplas ("&", "e") não são separadas.
- `SmartPlaylistManager.withFolders(lib, paths, userKeys)` junta pastas + artistas (pasta tem prioridade; nome igual ao de playlist do usuário é pulado). `artistKeys` (guardado em `made_artists`) = playlists de artista criadas pelo app; entra em `origins()` e `forget()` e é poupado por `cleanupOldSmart`. `origins()` refaz o mapa quando `keysVersion` muda.
- `CloudHome`: carrossel "Suas playlists" filtra `KIND_ARTIST`. Playlists > "Cantores" lista todas.
- Decisão do usuário: mixes que alternam por dia só no Início. Próximas: B gênero por artista (IA com cache), C mixes pela IA (reserva: DailyMixes), D relatório de buscas sem resultado, E IA na busca, F organizar o Drive.
- Para validar: Actions verde; Playlists > Cantores mostra artistas com 10+ músicas; buscar o nome de um artista mostra a playlist antes das músicas; Início não fica com fila enorme; apagar uma playlist de artista e sincronizar não a traz de volta.

## Ajustes em 3 itens + cartões do Início (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `SettingsScreen`: páginas 1 conta, 2 áudio, **7 App e dados** (menu com 6 IA, privacidade (janela), 4 sincronização/armazenamento, 3 atualização). `parentPage(p)`: 3, 4 e 6 voltam para 7; o resto para 0.
- `CloudHome`: `minLines = 2` nos nomes/legendas dos cartões para a altura ser igual; `GenreArt.emojiFor/mixEmoji` (cloud/GenreArt.kt) dá a figurinha de gêneros e mixes. Regras por palavra inteira, sem acento; para um gênero novo, acrescentar uma linha em `RULES` e um caso em `GenreArtTest`.
- Para validar: Ajustes mostra 3 itens; App e dados abre os 4; voltar da IA vai para App e dados; Início com cartões de playlist da mesma altura; mixes e gêneros com figurinha.

## Busca sem travar (2026-11-29) — NÃO compilado, NÃO testado no aparelho
- `CloudHome`: `settled` (busca com atraso de 300 ms), `searchIndex` (produceState em Dispatchers.Default) e `foundResult` (resultado + texto a que pertence; `searchReady`). `rememberPlaylistMatches`/`rememberFolderMatches` recebem `settled`.
- `CloudLibrary.searchIndex/searchIn` devem seguir a mesma regra de `filter` (teste `CloudSearchIndexTest`).
- Pendente se ainda travar: mover busca de playlists/pastas para segundo plano (cuidado: `vm.tracksIn` lê estado do ViewModel) e pré-calcular as chaves de playlists.
- Para validar: digitar "ch", "brown charlie", "cbj" no Início; o campo deve acompanhar o dedo, e os resultados aparecem logo depois de parar de digitar.

## Assistente de IA — Etapa 2 (2026-11-28) — NÃO compilado, NÃO testado no aparelho
- Pasta `ai/`: `AiPlaylistLogic` (pura: lista curta, pedido, leitura tolerante da resposta, mensagens de erro), `GeminiClient` (HTTPS, chave no cabeçalho `x-goog-api-key`, tenta o próximo modelo no 404), `AiSettings` (chave colada em `toxic_ai` ou `BuildConfig.GEMINI_API_KEY`) e `AiUiState`.
- `PlayerViewModel`: `aiSuggest` (só preenche `aiState`), `aiApprove` (cria a playlist), `aiTest`, `aiSaveKey/aiClearKey`.
- Telas: `ui/AiAssistant.kt` (`AiPlaylistDialog`, `AiSettingsPage`); entrada em Playlists > Nova playlist e em Ajustes > Assistente de IA (página 6).
- Build: `GEMINI_API_KEY` (secret) e `GEMINI_MODEL` (variável, opcional) em `.github/workflows/build.yml` > "Compilar APK assinado"; sem o secret o app compila igual, sem chave.
- Para validar: Actions verde; Ajustes > Assistente de IA mostra "chave que veio dentro do app" e "Testar a IA" responde; pedir uma playlist, ver a sugestão, Criar, e ela aparecer em Playlists; sem internet mostra erro simples.
- Etapa 3 (depois): relatório de buscas sem resultado.

## Mixes automáticos sem IA — Etapa 1 (2026-11-28) — NÃO compilado, NÃO testado no aparelho
- `taste/DailyMixes.kt` (lógica pura): `build(candidatos, perfil, histórico, agora, hora)` devolve `DailyMix` (Mix do dia, Descubra, mix do período). Usa `MusicRecommendationEngine` (semente = número do dia). Mínimos: 10 / 8 / 6 músicas, senão o mix não aparece.
- `ListeningHistory`: `DayPart` (0 madrugada, 1 manhã, 2 tarde, 3 noite) e `HistoryEntry.dayParts`; só escuta completa ou pela metade conta.
- `ui/CloudHome.kt`: `produceState` calcula em segundo plano; enquanto isso (ou sem histórico) vale o Mix do dia sorteado de antes.
- Plano combinado: Etapa 2 = IA gratuita (Gemini/Groq) só SUGERINDO, usuário aprova; chave digitada nas Ajustes, nunca no código. Etapa 3 = relatório de buscas sem resultado (registrar buscas vazias localmente).
- Para validar: Actions verde; tocar músicas por alguns dias; Início > "Feito para você" com Mix do dia, Descubra e Sua manhã/tarde/noite.

## Capas sob demanda, artistas, voltar do player, busca inteligente (2026-11-28) — NÃO compilado, NÃO testado no aparelho
- `rememberCover` (Screens.kt): estado + `LaunchedEffect`; sem capa lê `CoverLoader.version` para tentar de novo; se segue sem capa chama `CoverLoader.request(cloudId)` (hook preenchido por `CloudManager`, que tem a fila `requestCover` com 2 leitores, mais novo primeiro, uma vez por música por abertura, para em erro de rede/sessão). `CloudStorage.saveCover/deleteCover/clearCovers` avisam `CoverLoader` (chave do cache inclui a "geração" da capa de cada música).
- `TracksCover` (PlaylistsScreen.kt) = mosaico de 4 capas diferentes para qualquer lista de músicas; `PlaylistCover` e a capa de pasta nos resultados de busca usam. `FirstCover` (ArtistCover.kt) = uma foto (primeira capa achada) para artista/álbum/pasta.
- `App` (Screens.kt): telas das abas sempre montadas; o player é desenhado por cima com seu próprio `BackHandler` (registrado depois, então vence os das telas). Não volte a trocar por `if (showPlayer) Player else Telas`: perde a playlist aberta.
- Busca: `PlaylistSearch.Needle.rank` (6 igual, 5 começa, 4 palavra começa, 3 palavras/sigla, 2 no meio, 1 um erro de letra). `CloudLibrary.filter` por palavras soltas. `rememberFolderMatches` mostra pastas fora das playlists.
- Para validar: abrir o app conectado e rolar a lista de músicas (capas aparecem em poucos segundos); playlist e pasta com mosaico; "Seus artistas" e lista de Artistas com foto; abrir playlist > tocar > voltar volta para a playlist; buscar "ch", "brown charlie", "cbj" e o nome de uma pasta pequena.

## Equalizador / processador de carro (2026-11-26) — motor testado na JVM; tela e DspProcessor NÃO compilados
Ver `docs/AUDITORIA_EQUALIZADOR.md`. Para validar: Actions verde; Mesa de áudio > aba Carro; aplicar um preset de carro e ver **● ATIVO**; tocar música e ver "Motor processando" e as barras graves/médios/agudos; "Comparar: ouvir sem efeitos"; FLAC 24 bits com efeito.

## ASC Cloud — implementado (código escrito)
Autorização Google (AuthorizationClient), cliente Drive v3 (list, changes, Range, download), leitores de tags por Range (ID3v1/v2, FLAC, Ogg Vorbis/Opus, MP4/M4A, WAV), índice JSON local, sincronização completa e incremental (Changes), streaming com cache LRU em disco, downloads offline com verificação de tamanho e MD5, aba Cloud (conta, sincronizar, filtros, busca, ordenação, indicadores, cache, offline), tratamento de erros em português.

## Verificação — IMPORTANTE
O ambiente onde o código foi escrito não tinha Android SDK, Gradle nem internet. **Nada foi compilado nem executado.** Testes unitários foram escritos (ver TESTING.md) mas ainda não rodaram. Primeiro passo obrigatório: `gradle testDebugUnitTest assembleDebug` (ou o workflow do GitHub) e corrigir eventuais erros de compilação.

## Pendente do usuário
Configurar Google Cloud (docs/GOOGLE_DRIVE_SETUP.md): projeto, Drive API, tela de consentimento, clientes OAuth Android (debug e release, com SHA-1) e usuário de teste.

## Não validado em aparelho
Login real, Range no Drive, streaming em segundo plano/Bluetooth/tela de bloqueio, retomada após queda de rede, downloads offline.

## Playlists do site (JSON no Drive) — lógica pronta, SEM TELA (etapas 1 e 2 do Prompt 2)
**Feito (código escrito; testes só rodaram numa JVM de teste, o app ainda não foi compilado pelo Actions):**
- `cloud/SmartPlaylists.kt`: leitor tolerante do JSON `toxic-playlists` (v2), casamento de faixas (1º `id`, 2º `fn` sem diferenciar maiúsculas, 3º título + artista normalizados), regras `artista`/`pasta`/`lista`, mesclagem que **nunca remove** faixa, contagem de faixas novas e de não encontradas, textos em português simples.
- `cloud/SmartPlaylistManager.kt`: guarda o JSON e as regras em SharedPreferences (`toxic_smart`), reaplica depois de CADA sincronização do Drive e ao abrir o app, lê o JSON direto do Drive (pasta "Toxic Playlists", só leitura), só baixa de novo se o `modifiedTime` mudou.
- `DriveApi`: `findPlaylistsFile()` e `readTextFile()`. `DriveJson.parseNamedFiles`. `CloudConfig.PLAYLISTS_FOLDER/FILE`.
- `CloudManager`: `onSynced` (chamado após sincronizar) e `appendMessage`. `PlayerViewModel`: `smart`, `importSmartPlaylistsJson(texto)`, `syncSmartPlaylistsNow()`; apagar playlist avisa o `smart` para não recriá-la.
- Testes: `app/src/test/.../cloud/SmartPlaylistsTest.kt` (28 testes).
- Regras de comportamento: faixa que o usuário tirou de uma playlist não volta; playlist apagada pelo usuário não é recriada (importar o arquivo à mão libera de novo); sem internet no modo automático = silêncio.
**Telas feitas (autorizadas):** aba Biblioteca > Listas: botões "Importar playlists (.json)" e "Sincronizar playlists do Drive"; aba Cloud: botão "Sincronizar playlists do Drive"; cartão verde em destaque (`SmartInfoCard`) com o resultado e as faixas não encontradas, nas telas Listas, Cloud e Início da Cloud.
**Já validado no aparelho (antes das telas):** leitura do Drive, 35 playlists, +590 faixas, músicas tocando.
**(Texto antigo, já feito acima) Falta (telas, só com autorização):** botão "Importar playlists (.json)" ao lado do M3U (`ui/Screens.kt`, ~linha 422), botão "Sincronizar playlists do Drive" e o retorno destacado ("3 playlists atualizadas, +27 faixas, 4 não encontradas" + lista das não encontradas, que já está em `vm.smart.lastReport`). Hoje o resultado aparece na mensagem da aba Cloud.
**Não validado:** build no Actions, leitura real do Drive, aparelho.

## Reparo de capas (2026-11-26) — NÃO compilado, NÃO testado
- Capas movidas de `cacheDir` para `filesDir/toxic_cloud/covers` (`CloudStorage.coversDir`). `CloudRepository.repairCovers()` (chamado no início de `enrichPending`) requeue: hasCover sem arquivo, e uma vez por `COVER_SCAN` as músicas DONE sem capa. `CloudManager` init chama `enrichPending` ao abrir conectado. `PlaylistCover` procura capa pelo arquivo (`CloudStorage.coverFile(id).exists()`) em IO.
- Validar: abrir app conectado, ver "Lendo informações", capas das músicas e das playlists (mosaico de 4) aparecendo; "Limpar cache" nos Ajustes e abrir de novo traz as capas de volta.

## Busca de playlists e mosaico (2026-11-26) — NÃO compilado, NÃO testado no aparelho
- `cloud/PlaylistSearch.kt` (puro): `score(query, nome, nomesPorMúsica, total)` -> BY_NAME / BY_CONTENT (>=40% das músicas) / NO_MATCH; compara sem acento, caixa e pontuação. Teste: `PlaylistSearchTest`.
- `ui/PlaylistSearchResults.kt`: `rememberPlaylistMatches` e `PlaylistSearchRow`. Usados em `CloudHome` (busca do Início) e `DriveSongs` (lista de músicas, novo parâmetro `onOpenPlaylist`).
- `PlaylistCover`: 4 imagens diferentes (fingerprint = tamanho do arquivo da capa na nuvem; álbum no local), fresta de 1,5dp, parâmetros `shape` e `coverPx`. `PlaylistDetail` usa o mesmo componente na capa grande.
- Para validar: buscar "Charlie Brown Jr" mostra a playlist/pasta no topo; playlists com 4+ capas mostram mosaico; playlist sem nenhuma capa embutida continua com o degradê.

## Capa de playlist (2026-11-22) — NÃO compilado, NÃO testado
- `PlaylistCover` (`ui/PlaylistsScreen.kt`): `remember` agora depende de `vm.cloud.playerTracks`; olha todas as músicas; `distinctBy` álbum; até 4 capas (mosaico se 4, senão a primeira). Sem nenhuma capa: degradê com letras.

## Visual líquido, Início do Drive, Biblioteca offline (2026-11-22) — código escrito, NÃO compilado, NÃO testado no aparelho
- Abas: 0 Início (`ui/CloudScreen.kt` > `DriveHub`: página 0 `CloudHome`, 1 todas as músicas com filtros (`DriveSongs`), 2 grade de playlists (`PlaylistsSection`), e `PlaylistDetail` por cima), 1 Biblioteca (`ui/OfflineLibrary.kt`: baixadas + músicas do celular), 2 Ajustes. Buscar e `LibraryHub` foram removidos; `CloudMode` também.
- `goPlayer` agora é real (`showPlayer = true` no `App`): tocar música abre o Player; o voltar minimiza.
- `UpdatePrompt` (em `Screens.kt`): janela ao abrir se `vm.update != null`; "Depois" vale até fechar o app.
- `Theme.kt`: `glass()` com brilho especular/reflexo/filete. `SearchField` com cores de vidro. `SongRow` (em `PlaylistDetail.kt`) é a linha de música compartilhada.
- `FolderPlaylists.MIN_TRACKS = 20`. `runDailyDiscoveries` não cria mais nada; apaga "Descobertas do dia" com menos de 20. `cleanupOldSmart` também apaga playlists de pasta antigas que ficaram abaixo do mínimo (guarda os nomes em `made`).
- Ícone: `res/drawable/ic_launcher_{background,foreground,monochrome}.xml` (disco de vidro + barras de equalizador).
- Para validar: Actions verde; Início com busca e playlists sem texto cortado; tocar música abre o Player e o voltar minimiza; Biblioteca só com baixadas e músicas do celular; nenhuma playlist com menos de 20 músicas; janela de atualização ao abrir quando há versão nova; ícone novo.

## Só pastas viram playlist (2026-11-22) — código escrito, NÃO compilado, NÃO testado no aparelho
- `SmartPlaylistManager` não lê mais o JSON do site/motor no Drive: `syncFromDrive` só refaz as playlists das pastas (`FolderPlaylists`). `withFolders` devolve só o arquivo das pastas. `importText` ficou desligado (aviso).
- `FolderPlaylists.MIN_TRACKS = 5`: pasta com menos músicas não vira playlist.
- `cleanupOldSmart` (uma vez, só com as pastas já carregadas): apaga playlists criadas antes pelo arquivo do site/motor, se tudo nelas foi posto pelo app (`added()`) e o nome não é de uma pasta; depois apaga o arquivo guardado. Usa o novo parâmetro `remove` do manager (ligado no `PlayerViewModel`).
- Para validar: Início só com Curtidas, playlists suas e as pastas (40–50 músicas); sumiram as de 1–2 músicas; tocar numa abre a tela da playlist.

## Tela de playlist estilo Spotify e progresso (2026-11-22) — código escrito, NÃO compilado, NÃO testado no aparelho
- `ui/PlaylistDetail.kt` (novo): `PlaylistDetail` (capa grande da 1ª música com capa, ou degradê com iniciais; nome por cima; artistas mais frequentes; origem; tempo total; Baixar/Aleatório/Tocar; lista de músicas). `LibraryHub` (`ui/PlaylistsScreen.kt`) mostra esta tela em tela cheia quando há playlist aberta (sem cabeçalho nem abas); o voltar fecha a playlist. O antigo `TrackList` continua para pastas, artistas e álbuns.
- Baixar usa `cloud.downloadAll` com confirmação; mostra ícone de progresso enquanto baixa e "baixada" quando tudo está salvo.
- `AddToListDialog(vm, track)` em `ui/Screens.kt` virou `internal` para a nova tela usar.
- Progresso: `SyncStatus` (agora `internal`, com porcentagem) e `SyncBanner` (`ui/CloudScreen.kt`) aparecem no Início e na Biblioteca quando `cloud.syncing` ou `cloud.progress` não é Idle, depois de 1 s.
- Para validar: abrir playlist (capa, nome, botões); Tocar/Pausar; Aleatório; Baixar; menu das músicas; apagar pelo menu da capa; barra de progresso aparecendo numa atualização longa.

## Início abre a playlist (2026-11-22) — código escrito, NÃO compilado, NÃO testado no aparelho
- Tocar numa playlist no Início chama `onOpenPlaylist` (`ui/CloudHome.kt`): `CloudScreen` guarda o nome em `vm.openPlaylistRequest`, limpa o grupo aberto e troca para a aba Biblioteca. `LibraryHub` (`ui/PlaylistsScreen.kt`) lê o pedido uma vez e abre direto na playlist (tela `TrackList`: Tocar tudo, Aleatório, músicas).
- Os atalhos de playlist (até 3) também abrem a playlist. "Músicas curtidas", "Adicionadas recentemente" e "Aleatório" continuam tocando direto.
- O bloco "Continuar ouvindo" saiu do Início (o item 8 do plano acima não vale mais nesse ponto). O mini player continua guardando a última música.
- O botão voltar do celular, dentro da playlist, volta para a lista de playlists da Biblioteca (não para o Início).
- Para validar: tocar numa playlist no Início abre a lista; "Tocar tudo" toca; escolher uma música toca ela; o Início não mostra "Continuar ouvindo".

## Pastas do Drive viram playlists — código escrito, NÃO compilado, NÃO testado no aparelho (2026-11-21)
- `cloud/FolderPlaylists.kt` (novo, lógica pura): cada pasta com música direto dentro vira uma `SmartPlaylist` com origem "Pasta" (nome = nome da pasta; nome repetido em outro lugar = caminho "A / B"; raiz do Drive e músicas soltas ignoradas; subpasta não junta na pasta de cima).
- `SmartPlaylistManager`: `withFolders` junta (`SmartMerge`) o arquivo do site/motor com as pastas, antes de aplicar. Roda ao abrir o app e depois de cada sincronização; vale mesmo sem arquivo no Drive. `origins()` e `forget()` também conhecem as playlists de pasta (para o Início marcar como pasta e para playlist apagada não voltar). A assinatura que pula a conta agora inclui os caminhos das pastas (renomear pasta refaz a conta).
- Tela: nenhuma mudança. O Início já lista todas as playlists em "Suas playlists" (`ui/CloudHome.kt`), as de pasta aparecem com a marca de pasta.
- Regras mantidas: nunca remove faixa; faixa tirada pelo usuário não volta; playlist apagada não é recriada. Limites conhecidos: pasta renomeada gera playlist nova (a antiga fica); música movida de pasta continua na playlist antiga.
- Testes: `app/src/test/.../cloud/FolderPlaylistsTest.kt` (7 testes, ainda não rodaram).
- Para validar: Actions verde; Início mostrando as pastas; pasta nova e música nova aparecendo depois de sincronizar; apagar uma playlist de pasta e ela não voltar.

## Nova navegação estilo Spotify (etapa 1) — código escrito, ainda não compilado pelo Actions
Abas: **Início** (playlists, mixes, descubra), **Buscar** (procura no Drive; menu da música guarda em playlist), **Biblioteca** (Playlists com capas genéricas + Músicas do Drive), **No aparelho** (músicas do celular; permissão só aqui), **Ajustes** (Conta e sincronização, Áudio e equalizador, Atualização do app). O player fica recolhido (mini player) e só abre ao tocar nele; a fila é restaurada na última música.
Arquivos: `ui/Screens.kt` (App/NavBar), `ui/CloudScreen.kt` (Início/Buscar/DriveSongs/CloudSettings), `ui/PlaylistsScreen.kt` (LibraryHub, capas), `ui/SettingsScreen.kt`, `ui/CloudHome.kt` (seção "Suas playlists").
**(Antigo — substituído pelo item 9 abaixo)** Abas antigas: Início, Buscar, Biblioteca, No aparelho, Ajustes. Agora são 4 (Início, Buscar, Biblioteca, Ajustes).

## Velocidade (etapa de desempenho)
- Playlists do Drive: `Regex` agora é compilada uma vez (antes recompilava milhares de vezes a cada abertura, na thread principal); palavras de artista e pastas calculadas uma vez; a conta roda em segundo plano (Dispatchers.Default) e é PULADA se biblioteca e arquivo não mudaram (assinatura guardada em `toxic_smart/sig`). `CloudLibrary.normalize` também usa Regex pré-compilada (ajuda busca e filtros).
- Player: `DefaultLoadControl` (começa a tocar com 1 s de áudio, guarda até 2 min à frente).
- Capas de playlist: mosaico de 4 capas / capa da primeira música; sem capa, degradê com símbolo.
- Pré-carregamento FEITO: `CloudPlayback.prefetch` guarda 1 MB do começo das 2 próximas músicas (thread de prioridade mínima, espera 20 s de buffer à frente). Ideias futuras: cache de miniaturas em disco; Baseline Profile.

## Plano "mais parecido com o Spotify" (9 itens, um por vez)
1. Notificação de conta caída — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
2. Botões de manutenção para Ajustes > Avançado — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
3. Mensagens de sincronização só em caso de erro — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
4. Biblioteca limpa (Playlists e Músicas, busca em cima, filtros atrás de botão) — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
5. Linhas de música simples — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
6. Primeira conexão mais curta — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
7. "No aparelho" dentro da Biblioteca/Ajustes; barra com 4 abas — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
8. Início com "continuar ouvindo" e playlists — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
9. Funcionar sem internet — **FEITO (código escrito, ainda não compilado pelo Actions nem testado no aparelho)**
Regras: não mudar cores nem o estilo de vidro; não mudar o formato do `toxic-playlists` v2.

### Item 1 — notificação de conta caída
- `cloud/CloudAuthNotifier.kt` (novo): cria e mostra a notificação "Reconecte sua conta do Google" (canal `toxic_account`), sem repetir enquanto a anterior não for resolvida; `clear` apaga e libera a próxima. Pede permissão só no Android 13+ e só uma vez.
- `CloudManager`: `notifyReconnectNeeded()` (chamado quando a sincronização falha com ACCESS_REVOKED ou TOKEN_EXPIRED), `askNotifPermission`/`notifPermissionHandled`, `reconnectFromNotification()`. O aviso some ao reconectar, ao sincronizar com sucesso ou ao desconectar de propósito.
- `PlayerViewModel`: avisa também quando a música para porque a sessão do Google expirou e a renovação silenciosa falhou.
- `MainActivity`: `onNewIntent`/intent inicial com `toxic_reconnect` chama a reconexão; diálogo curto "Avisar se a conta cair?" antes de pedir `POST_NOTIFICATIONS`.
- `AndroidManifest.xml`: `MainActivity` com `launchMode="singleTop"`.
- A tela de consentimento do Google continua em `CloudAuthEffect` (Screens.kt), que já vale em todas as abas.
- **Não validado:** compilação (sem Android SDK aqui), toque na notificação num aparelho real, Android 13+ pedindo permissão.

### Itens 2 a 9 — o que mudou (tudo em código escrito, NÃO compilado, NÃO testado no aparelho)
- **Barra de baixo com 4 abas** (Início, Buscar, Biblioteca, Ajustes). "No aparelho" virou Ajustes > "Músicas do aparelho" (página 5 de `SettingsScreen`; a permissão de música só é pedida ali). O botão "No aparelho" do aviso de "sem internet" abre direto essa página (`settingsStart = 5`).
- **Ajustes** (`ui/SettingsScreen.kt`): Conta do Google, Áudio e equalizador, Músicas do aparelho, Atualização do app, Privacidade e a seção **AVANÇADO** > "Sincronização e armazenamento" (`CloudSettings(vm, advanced = true)`): Sincronizar, Atualizar biblioteca, Sincronizar playlists do Drive, Importar playlists (.json), cartão de resultado das playlists, cache, downloads e teste de streaming. A página "Conta do Google" ficou só com o cartão da conta, Trocar conta e Desconectar.
- **Mensagens** (`CloudManager.doSync`): sucesso não gera mais mensagem ("+3 novas", "Biblioteca já está em dia" somem). Só erros. Erro de "sem internet" durante a sincronização não vira mensagem (o aviso leve de rede cobre). `SmartInfoCard` (resultado das playlists do Drive) só aparece em Avançado. O Início não tem mais "Sincronizando sua biblioteca..." nem botão "Biblioteca".
- **Biblioteca** (`ui/PlaylistsScreen.kt`, `ui/CloudScreen.kt`): só "Playlists" e "Músicas"; busca no topo (playlists: filtra por nome; músicas: `cloud.query`); botão pequeno (ícone Tune, acende quando há filtro) abre `FiltersDialog` (Ver por, Ordem, Mostrar, Formato). Playlists: um botão "Nova playlist" com menu (vazia / por intenção). Sem os botões Sincronizar, Importar .json.
- **Linha de música** (`CloudTrackRow`): capa, título, artista, coração, menu. Sem formato, tamanho, "nuvem/cache/streaming". Só aparece o anel de progresso enquanto baixa.
- **Primeira conexão** (`ConnectCard`): uma frase, botão "Entrar com o Google" e uma linha pequena "Só leitura. Você sai quando quiser."
- **Início** (`ui/CloudHome.kt`): saudação, "Continuar ouvindo" (música atual retoma de onde parou + últimas ouvidas pelo histórico `vm.history`), "Suas playlists", depois atalhos, mixes, recentes, artistas, gêneros.
- **Sem internet** (`CloudManager.online`, `ConnectivityManager.registerDefaultNetworkCallback`): faixa leve "Sem internet. Mostrando o que está salvo no aparelho." com atalho "No aparelho"; Início, Buscar e Biblioteca > Músicas mostram só músicas baixadas; a sincronização automática não roda sem rede e roda quando a rede volta (se passaram 6 h). Músicas de playlists que não foram baixadas ainda tentam tocar e mostram o erro de rede de sempre.
- **Não mudou:** cores, estilo de vidro, formato do `toxic-playlists` v2, testes automáticos existentes (nenhum deles toca a interface).
- **Para validar:** build do Actions; login/reconexão; Ajustes > Avançado; filtros; modo avião (faixa de "sem internet" e lista só com baixadas); "Continuar ouvindo" retomando a posição.

## Atalhos do Drive
- `cloud/Shortcuts.kt` liga atalhos às músicas (`CloudTrack.shortcutParents`). Quem usar a pasta de uma música deve usar `folderIds`. O site cria os atalhos antes de mandar cópias idênticas para a lixeira. Falta testar no aparelho.
