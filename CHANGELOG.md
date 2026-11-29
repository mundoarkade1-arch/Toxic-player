# Changelog

## Não lançado
### Adicionado (Etapa 1 dos mixes automáticos: Mix do dia, Descubra e mix do período — sem IA, sem internet)
- **Mix do dia** agora usa o seu histórico de escuta e perfil de gosto (antes era sorteio). **Descubra** (novo): só artistas que você ainda não ouviu, em estilos que você gosta, sem repetir músicas do Mix do dia. **Sua manhã / tarde / noite / madrugada** (novo): o que você mais ouve nesse período do dia. Aparecem em "Feito para você" no Início. Sem histórico suficiente, o Mix do dia continua sendo o sorteio de antes e os outros não aparecem.
- Histórico passou a guardar em qual período do dia cada música foi ouvida (`HistoryEntry.dayParts`, campo `dp` no JSON; histórico antigo continua carregando, com zeros). O mix do período só aparece depois de alguns dias de uso.
- `UserTasteProfile.norm` usa Regex pré-compilada (era recriada a cada chamada).
- Arquivos: novo `taste/DailyMixes.kt`; `taste/ListeningHistory.kt`, `taste/UserTasteProfile.kt`, `ui/CloudHome.kt`. Testes novos: `DailyMixesTest` (9) e 3 em `ListeningHistoryTest`. NÃO compilado aqui (sem Kotlin/Gradle) e NÃO testado no aparelho.
### Corrigido (capas nas listas, capa das playlists e dos artistas, voltar do player, busca inteligente)
- **Capa sumia nas listas e só aparecia no player**: a miniatura tentava achar o arquivo da capa UMA vez; se a capa ainda não tinha sido lida do Drive, ficava sem imagem para sempre (o player abre depois, quando o arquivo já existe). Agora (1) `rememberCover` tenta de novo sozinha quando chega capa nova (`CoverLoader.version`, aviso com intervalo de 0,7 s) e (2) **pede ao app para buscar a capa daquela música no Drive na hora** (`CoverLoader.request` -> `CloudManager.requestCover`: fila com 2 leitores, as da tela primeiro, cada música só uma vez por abertura do app, para quando falta rede/sessão). A capa gravada ganhou nome de arquivo temporário único (leitura em lote e sob demanda podem gravar a mesma capa juntas). Arquivos: `CoverLoader.kt`, `cloud/CloudStorage.kt`, `cloud/CloudRepository.kt` (`fetchCover`, `flush`), `cloud/CloudManager.kt`, `ui/Screens.kt`.
- **Capa das playlists (mosaico de 4 fotos, como no Spotify)**: o mosaico só olhava capas que JÁ estavam no aparelho e nunca pedia as que faltavam. Agora pede as das primeiras músicas e refaz quando chegam. `PlaylistCover` virou um envoltório do novo `TracksCover` (serve para playlist e pasta). Arquivo: `ui/PlaylistsScreen.kt`.
- **Artistas com foto**: "Seus artistas" no Início e as listas de Artistas, Álbuns e Pastas mostram a capa da primeira música que tiver capa (qualquer uma serve). Novo `ui/ArtistCover.kt` (`FirstCover`); `GroupTile` ganhou o parâmetro `cover`. Arquivos: `ui/CloudHome.kt`, `ui/CloudScreen.kt`, `ui/Screens.kt`.
- **Voltar do player levava para o Início**: ao abrir o player, a tela de baixo era desmontada e a playlist aberta se perdia. Agora as telas ficam sempre montadas e o player abre POR CIMA (fecha primeiro no voltar). Volta para a playlist, na mesma posição da lista. Arquivo: `ui/Screens.kt` (`App`).
- **Busca inteligente**: `PlaylistSearch.Needle` acha pelo começo ("ch" -> Charlie Brown Jr), em qualquer ordem das palavras ("brown charlie"), pela sigla ("cbj") e perdoa uma letra errada ("charlei"); melhor combinação primeiro. A busca de músicas também aceita palavras soltas em qualquer ordem (`CloudLibrary.filter`) e põe primeiro quem tem o texto no começo do título/artista. **Pastas do Drive que não viram playlist** (menos de 20 músicas diretas, ou só subpastas) agora aparecem na busca como "Pasta · N músicas", com capa; tocar abre a pasta. Arquivos: `cloud/PlaylistSearch.kt`, `cloud/CloudLibrary.kt`, `ui/PlaylistSearchResults.kt`, `ui/CloudHome.kt`, `ui/CloudScreen.kt`. Testes novos em `PlaylistSearchTest` (13 passando numa JVM de teste) e `CloudLogicTest` (`searchWordsInAnyOrder`, não executado).
- App NÃO compilado aqui (sem Android SDK) e NÃO testado no aparelho. Validar no Actions e no celular.
### Corrigido (app não lia nenhuma capa)
- **Causa provável**: as capas ficavam em `cacheDir`; o "Limpar cache" do Android (ou falta de espaço) apagava todas, mas o índice continuava dizendo "tem capa" e nada mandava ler de novo. Músicas lidas sem capa em versões antigas também nunca eram relidas (só as marcadas "tem capa" voltavam à fila).
- **Correção**: (1) capas agora ficam em `filesDir/toxic_cloud/covers`, que o Android não apaga sozinho; (2) novo `repairCovers()` em `CloudRepository`: a cada leitura de metadados, devolve à fila as músicas cuja capa sumiu do disco e, UMA vez (`COVER_SCAN = 1`), as músicas lidas sem capa; (3) ao abrir o app conectado, `CloudManager` já roda `enrichPending`, então as capas voltam sem precisar sincronizar. Arquivos: `cloud/CloudStorage.kt`, `cloud/CloudRepository.kt`, `cloud/CloudManager.kt`. A playlist agora procura a capa pelo arquivo (`ui/PlaylistsScreen.kt`).
- NÃO compilado nem testado no aparelho. Na primeira abertura a leitura é grande (relê todas as músicas sem capa); a barra de progresso "Lendo informações" aparece.
### Corrigido (busca acha as playlists + capa de 4 músicas)
- **Busca**: no Início e na lista de todas as músicas, a busca agora mostra as **playlists (pastas do Drive)** no topo, como linhas com capa, nome e "Playlist · N músicas", antes das músicas. Uma playlist aparece se o NOME tem o texto (sem diferenciar acento, maiúscula nem ponto: "Charlie Brown Jr." acha a pasta "Charlie Brown Jr") ou se pelo menos 40% das músicas dela são do artista/álbum buscado. Tocar abre a playlist. Antes só comparava o nome com acento e ponto exatos, e a lista de músicas nem olhava playlists. Arquivos: novo `cloud/PlaylistSearch.kt` (lógica pura, teste `PlaylistSearchTest`), novo `ui/PlaylistSearchResults.kt`, `ui/CloudHome.kt`, `ui/CloudScreen.kt`.
- **Capa da playlist**: o mosaico agora pega 4 músicas com IMAGEM diferente (antes agrupava por nome do álbum, e playlist baixada com o mesmo álbum em tudo ficava com 1 capa só). As 4 capinhas ficam dentro da capa grande com uma fresta fina, como no Spotify; menos de 4 imagens diferentes = uma capa só; nenhuma = degradê com as letras. A capa grande da tela da playlist usa o mesmo mosaico. Arquivos: `ui/PlaylistsScreen.kt`, `ui/PlaylistDetail.kt`.
- Código escrito; NÃO compilado e NÃO testado no aparelho (sem Gradle neste ambiente). Validar no Actions e no celular.
### Adicionado/Corrigido (equalizador e processador de áudio de carro)
- Os recursos de carro (corte de graves e agudos, grave virtual, sub-harmônico, limitador de graves, contorno, foco na voz, ar, graves em mono, atraso/ganho/polaridade) agora estão LIGADOS ao motor, ao salvamento (JSON) e à tela (nova aba **Carro** na Mesa de áudio). Antes o código existia, mas nada o usava.
- Medidor **entrada x saída** (graves/médios/agudos em dB) e cartão de estado no topo da Mesa: mostra se os efeitos estão ligados, qual preset vale (**● ATIVO**), se o motor está processando o áudio e o formato; botão para comparar com/sem efeitos.
- Presets de carro refeitos e medidos (o principal passou de ~+3 dB para ~+8 dB aos 60 Hz sobre os médios); o preset ativo continua marcado ao trocar de faixa e ao reabrir o app.
- O processador agora aceita PCM 16/24/32 bits e float (antes ignorava 24 bits/float sem avisar).
- Arquivos: `audio/DspCore.kt`, `Biquad.kt`, `AudioFx.kt`, `DspProcessor.kt`, `PcmCodec.kt` (novo), `CarDsp.kt`, `CarPresets.kt`, `presets/*.json`, `ui/Screens.kt`, `docs/AUDITORIA_EQUALIZADOR.md`. Motor, AudioFx e presets: 56 testes passando numa JVM de teste; tela e DspProcessor NÃO compilados, nada testado no aparelho.
### Corrigido (playlist sem capa)
- A capa da playlist agora é refeita quando as capas da nuvem chegam (antes ficava presa no desenho genérico até a playlist mudar) e procura capa na playlist inteira, não só nas 60 primeiras músicas. O mosaico prefere álbuns diferentes. Se nenhuma música tem imagem embutida, continua o desenho genérico (degradê com as letras do nome). Arquivo: `ui/PlaylistsScreen.kt`. Ainda não compilado nem testado no aparelho.
### Alterado (visual líquido, Início do Drive, Biblioteca offline, player, atualização, ícone)
- Visual "vidro líquido": o `glass` ganhou brilho especular curvo, reflexo verde, filete de luz na borda e borda que acende nos cantos; barra de busca em vidro com borda verde ao digitar. Valem em todas as telas.
- Início reorganizado: saudação, busca no topo (acha músicas e playlists), 3 atalhos (Curtidas, Recentes, Aleatório), "Suas playlists" em cartões de vidro com o nome em até 2 linhas e a quantidade de músicas sempre visível (antes cortava), "Suas músicas" (Todas, Artistas, Álbuns, Gêneros, Pastas, Recentes) e os mixes. "Ver todas" abre a grade de playlists; "Todas as músicas" abre a lista com filtros. TUDO do Drive fica no Início.
- A aba Buscar saiu (a busca está no Início). Abas agora: Início, Biblioteca, Ajustes.
- Biblioteca (novo `ui/OfflineLibrary.kt`): só o que está salvo no aparelho: "Baixadas" (do Drive) e "No celular", com busca, Tocar tudo e Aleatório. Nada do Drive que não esteja baixado aparece aí. Saiu "Músicas do aparelho" de Ajustes e os botões de importar/sincronizar playlists (.json) do Avançado.
- Tocar numa música (em playlist, busca, lista ou atalhos) agora abre o Player. O voltar do Player só minimiza.
- Playlists só de pastas com NO MÍNIMO 20 músicas (`FolderPlaylists.MIN_TRACKS`). As "Descobertas do dia" automáticas foram desligadas (e a que existir com menos de 20 é apagada). Limpeza automática apaga playlists antigas criadas pelo app que não valem mais (só se tudo nelas foi posto pelo app).
- Atualização: ao abrir o app, se houver versão nova, aparece uma janela "Nova versão disponível" com "Atualizar agora" ou "Depois" (não fecha tocando fora). O pontinho em Ajustes continua.
- Ícone novo: disco de vidro com borda em degradê e ondas de som (equalizador) nas cores do app; versão monocromática atualizada.
- Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Alterado (só as pastas viram playlist)
- As playlists do app agora vêm SÓ das pastas do Drive (nome da pasta = nome da playlist). Os arquivos de playlists do site e do motor não são mais lidos, porque criavam playlists de 1 ou 2 músicas. Pasta com menos de 5 músicas não vira playlist (`FolderPlaylists.MIN_TRACKS`).
- Limpeza única: as playlists que esses arquivos já tinham criado são apagadas do app se só tiverem músicas postas pelo app (se você pôs uma música à mão, a playlist fica) e se não forem de uma pasta. Nada é apagado no Drive.
- Importar arquivo de playlists ficou desligado (mostra um aviso). Arquivos: `cloud/SmartPlaylistManager.kt`, `cloud/FolderPlaylists.kt`, `PlayerViewModel.kt`, teste `FolderPlaylistsTest`. Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Alterado (tela de playlist no estilo Spotify + progresso da atualização)
- Playlist aberta agora ocupa a tela toda: capa grande com o nome por cima, artistas, origem (pasta do Drive, sua playlist...), total de músicas e tempo ("3h 10min"), botões Baixar (só músicas da nuvem, com confirmação), Aleatório e Tocar/Pausar (verde, grande) e a lista de músicas com capa, título, artista e menu de três pontinhos (curtir, tocar a seguir, fila, adicionar à lista, remover). Apagar a playlist ficou no menu do canto da capa, com confirmação. Não tem botão de compartilhar de propósito (o app nunca expõe link do Drive). Arquivo novo: `ui/PlaylistDetail.kt`.
- Faixa de progresso da atualização automática no Início e na Biblioteca ("Atualizando suas músicas", porcentagem e "Lendo as informações: X de Y"). Só aparece se a atualização passar de 1 segundo, para não piscar. Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Alterado (Início: abrir a playlist em vez de tocar)
- Tocar numa playlist no Início (cartões de "Suas playlists" e os 3 atalhos de playlist) agora abre a playlist na Biblioteca, com "Tocar tudo", "Aleatório" e a lista de músicas para escolher. Antes ela saía tocando.
- Removido o bloco "Continuar ouvindo" do Início: o mini player já guarda a última música. Arquivos: `ui/CloudHome.kt`, `ui/CloudScreen.kt`, `ui/PlaylistsScreen.kt`, `PlayerViewModel.kt` (`openPlaylistRequest`). Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Adicionado (pastas do Drive viram playlists)
- Cada pasta do Drive que tem música direto dentro vira uma playlist com o nome da pasta, e aparece em "Suas playlists" no Início (marcada como pasta). Pasta nova, música nova na pasta e pasta renomeada entram sozinhas depois de cada sincronização. Vale também sem o arquivo de playlists do site. Duas pastas com o mesmo nome em lugares diferentes ficam com o caminho no nome ("Música / Rock"). Música em subpasta fica só na playlist da subpasta. Nunca remove faixa, respeita o que o usuário tirou e não recria playlist apagada (mesma regra das playlists do site). Pasta renomeada cria uma playlist nova; a antiga continua até o usuário apagar. Código novo em `cloud/FolderPlaylists.kt`, ligação em `SmartPlaylistManager`; testes em `FolderPlaylistsTest`. Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Alterado (app mais parecido com o Spotify, itens 2 a 9)
- Barra de baixo com 4 abas: Início, Buscar, Biblioteca, Ajustes. "No aparelho" foi para Ajustes > Músicas do aparelho.
- Botões de bastidor (sincronizar, atualizar biblioteca, importar playlists .json, sincronizar playlists do Drive, cache, downloads) foram para Ajustes > Avançado. O app continua sincronizando sozinho.
- Mensagens de sincronização só aparecem em caso de erro; o Início não mostra mais "sincronizando" nem o botão Biblioteca.
- Biblioteca limpa: só Playlists e Músicas, com busca no topo; filtros, visões e ordem atrás de um botão pequeno.
- Linhas de música simples: capa, título, artista, coração e menu.
- Primeira conexão com texto curto e botão "Entrar com o Google".
- Início com "Continuar ouvindo" e "Suas playlists" no topo.
- Sem internet: faixa leve de aviso e só as músicas salvas no aparelho; sincronização automática pausa e volta com a rede. Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Adicionado (aviso de conta caída)
- Notificação "Reconecte sua conta do Google" quando a conta do Drive cai ou o acesso é revogado (na sincronização ou durante a música). Tocar nela abre o app e a reconexão. A permissão de notificação só é pedida nesse momento, com explicação curta, uma vez. Código escrito; ainda não compilado pelo Actions nem testado no aparelho.
### Adicionado (playlists do motor)
- O app lê também o `playlists-motor.json` (gerado pelo Toxic Music Engine, procurado em qualquer pasta do Drive) e junta com o `playlists-inteligentes.json` do site (`SmartMerge`). Nunca remove faixas escolhidas à mão e não recria playlist apagada pelo usuário. Testes em `SmartMergeTest`. Código escrito e testes unitários criados; ainda não validado no celular.
### Adicionado (velocidade)
- Pré-carregamento: com a música atual já bem à frente no buffer, o app guarda no cache o começo (1 MB) das 2 próximas músicas da nuvem, em segundo plano e com prioridade mínima; funciona em 3G sem atrapalhar a música tocando. Cache de capas proporcional à memória do aparelho.
### Alterado (navegação)
- App com abas Início, Buscar, Biblioteca, No aparelho e Ajustes; player recolhido (mini player) que abre ao tocar; sincronização, equalizador e atualização foram para Ajustes; playlists com capa genérica colorida.
### Adicionado (playlists do site)
- Leitura do arquivo `playlists-inteligentes.json` (pasta "Toxic Playlists" do Drive): cria/atualiza playlists sozinhas depois de cada sincronização, sem remover faixas escolhidas à mão. Testes em `SmartPlaylistsTest`.
- Telas: botões "Importar playlists (.json)" e "Sincronizar playlists do Drive" e cartão de resultado em destaque.
### Redesign visual (UX/UI)
- Novo visual "vidro" (glass): fundo aurora que acompanha a cor da capa, cartões de vidro com borda de brilho, botões com degradê verde → limão, diálogos e menus no mesmo estilo.
- Novo ícone do app (trevo de radiação com botão de play, com versão monocromática para ícones temáticos do Android 13+), tela de abertura e widget redesenhados.
- Mini player em todas as telas; Player com capa grande, fundo desfocado (Android 12+), botão de favoritar, indicador de posição na fila e layout horizontal.
- Biblioteca: busca em pílula, abas segmentadas, botão "Aleatório", música atual destacada (por id, não por título) com barrinhas animadas, estados vazios.
- Equalizador: seções recolhíveis (compressor, limitador, multibanda, efeitos, presets), curva de resposta com preenchimento, medidores em degradê.
- Cloud: tela de conexão, cartão da conta e listas com o novo visual. Nenhuma mudança de lógica, login ou armazenamento.
### Adicionado
- Toxic Cloud: conexão com Google Drive, biblioteca na nuvem com indexação local, sincronização incremental (Changes API), streaming com Range e cache LRU configurável, downloads offline opcionais, aba Cloud, tratamento de erros, testes unitários e documentação.
### Alterado
- `Track` ganhou `cloudId` e `coverStamp`; `PlaybackService` usa fonte de dados com Drive autenticado; `PlayerViewModel` unifica faixas locais e da nuvem; erro de rede em faixa da nuvem pausa e retoma em vez de pular.
- Manifesto: permissão `ACCESS_NETWORK_STATE`. Dependências: `play-services-auth`, `media3-datasource`, `media3-database`.
- Adicionado `.gitignore` (keystores, credenciais, build).

### Adicionado (gêneros e recentes)
- Aba Cloud: visões **Gêneros** (listas automáticas por gênero das tags, ex.: Funk, Rock) e **Recentes**; essas listas mostram sempre as músicas mais novas do Drive no topo. Menu da música ganhou "Adicionar à lista...".
- Índices antigos são migrados sozinhos (varredura completa + releitura de tags uma vez).
- Aba Cloud: visão **Pastas** (pastas do Drive com subpastas; tocar uma pasta toca também as subpastas). A busca também encontra pelo nome da pasta. Migração automática do índice (schema 3).
- Aba Cloud agora abre numa **tela inicial** estilo plataforma de streaming: saudação, atalhos (curtidas, recentes, aleatório, suas playlists), "Feito para você" (Mix do dia, Mix por gênero e por artista), carrossel de recentes, seus artistas, gêneros e "Redescubra". O botão "Biblioteca" leva à navegação completa.
