# Guia para agentes e colaboradores

- Código ativo: `app/src/main/java/com/meuapp/player/`. Testes: `app/src/test/java/`. Não crie cópias soltas na raiz.
- Toxic Cloud vive em `cloud/` (lógica) e `ui/CloudScreen.kt` (tela). O estado é um `CloudManager` dentro do `PlayerViewModel` (`vm.cloud`).
- Faixas da nuvem usam `Track.cloudId != null`, id numérico negativo (`CloudTrack.numericId`) e URI interna `toxiccloud://drive/<fileId>`. Nunca coloque link do Drive nem token em MediaItem, log ou mensagem de erro.
- Token OAuth só em memória (`CloudAuth`). Nunca grave token em disco/prefs nem adicione Client Secret ou keystore ao repositório.
- Escopo do Drive fica só em `CloudConfig.DRIVE_SCOPE`. Qualquer escopo maior exige justificativa em `docs/TOXIC_CLOUD.md`.
- Sem backend, Firebase ou serviço pago. Sem sincronização em segundo plano periódica.
- Não declare algo como testado sem ter executado (`gradle testDebugUnitTest assembleDebug`). Atualize `PROJECT_STATE.md` e `CHANGELOG.md` a cada mudança.
- IA (Gemini grátis, pasta `ai/`): a chave só entra pelo secret `GEMINI_API_KEY` do Actions (`BuildConfig.GEMINI_API_KEY`) ou digitada em Ajustes; nunca no repositório, log ou mensagem. A IA só SUGERE (números de uma lista); nada é criado, apagado ou mudado sem o usuário tocar em "Criar".
