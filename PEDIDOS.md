# PEDIDOS — TM Teclas

> Registro permanente de pedidos e ideias. Não apagar entradas: apenas atualizar o status e acrescentar histórico.
> Branch de trabalho/build acompanhado: `feat/in-app-apk-updater`.
> Critério de ✅: alteração no arquivo real + commit/push no branch + GitHub Actions verde para o commit correspondente. Build pendente nunca é ✅.
> Inventário inicial reconstruído do histórico disponível em 25/12/2026; pedidos antigos podem ser acrescentados quando forem recuperados.

## Status
- ✅ Confirmado no build mais recente correspondente.
- 🟡 Salvo/commitado no código, mas ainda sem confirmação no build mais recente.
- ⚠️ Erro ou incompleto; requer correção.
- ⬜ Na fila.

## Pedidos

| ID | Data | Pedido / resumo | Status | Evidência / observação |
|---|---|---|---|---|
| TM-001 | 25/12/2026 | Criar e manter este `PEDIDOS.md`, registrar todo pedido novo sem apagar histórico e aplicar o fluxo “CONTINUAR COM MEMÓRIA DE PEDIDOS”. | ✅ | Arquivo presente na raiz e incluído no commit `1c1ff4e`; workflow `51853732812` concluiu com sucesso (build debug e upload do artefato). |
| TM-002 | 25/12/2026 | Biblioteca de timbres em grade compacta, separar bancos/pastas de timbres individuais, navegação por subpastas, seleção ativa, fechar visível, toque para atribuir ao slot de origem e duplo toque/USAR para confirmar e fechar; 10 temas persistentes que mudam o visual real da biblioteca. | ✅ | Correção de interpolação Kotlin commit `37375c1`; build debug do run `51852627568` concluído com sucesso. Conferência visual/funcional no aparelho ainda é etapa manual. |
| TM-003 | 25/12/2026 | Corrigir a navegação de retorno da biblioteca de bancos/pastas, incluindo retorno ao nível raiz. | ✅ | Build debug `51852627568` concluído com sucesso para o código que contém a correção. Conferência de navegação no aparelho ainda é etapa manual. |
| TM-004 | 25/12/2026 | Criar mini displays OLED nos cabeçalhos dos canais/faders e no Master, com identificação do slot/canal, nome do timbre e nível de volume. | ✅ | Código presente no commit `1c1ff4e`, compilação debug validada pelo workflow `51853732812`. Conferência visual no aparelho e atividade MIDI real continuam sendo testes manuais. |
| TM-005 | 25/12/2026 | Ajustar o segundo teclado em retrato: posição centro-baixo, tamanho/altura mais confortável e controles proporcionais. | ✅ | Código presente no commit `1c1ff4e`, compilação debug validada pelo workflow `51853732812`. Conferência de proporções e toque no aparelho continua manual. |
| TM-006 | 23/12/2026 | Implementar atualização do app por dentro das Configurações, com verificação/baixar atualização e fluxo de instalação. | 🟡 | Workflow `51853732812` validou o APK debug, mas as etapas de APK release assinado e publicação foram ignoradas por ser evento `pull_request`. Não publicar/instalar sem validar assinatura compatível com a versão instalada. |
| TM-007 | 24/12/2026 | Ao abrir o app, não carregar timbres de fábrica nos faders; deixar somente os timbres que o usuário adicionou ou selecionou. | ⬜ | Pedido registrado para implementação e validação; preservar seleção/carregamento de timbres do usuário. |
| TM-008 | 25/12/2026 | Revisão visual geral da interface: menu lateral mais compacto, alinhamento, espaçamentos e acabamento de produto final, mantendo tema escuro/ciano. | ⬜ | Ideia registrada; executar depois de corrigir e validar a compilação prioritária. |
| TM-009 | 25/12/2026 | Ajustes visuais da aba SEGUNDO TECLADO em retrato e revisão das telas sem alterar áudio, MIDI ou lógica de execução. | ✅ | Código presente no commit `1c1ff4e`, compilação debug validada pelo workflow `51853732812`. A revisão visual final permanece dependente de conferência no aparelho. |
| TM-010 | 25/12/2026 | Otimizar o motor C++/Oboe/TinySoundFont + Kotlin para 5–8 slots simultâneos: limites de polifonia e voice stealing, bypass de slots inativos, mix buffer pré-alocado, limiter master, Oboe low-latency e fila lock-free de eventos MIDI; preservar UI, SF2 e canais MIDI. | ⚠️ | Etapas anteriores de SF2 por slot e controles individuais salvas e com builds verdes (run `51857551409` e runs `51859108598`, `51859140735`, `51859165536`, `51859230020`, `51859267692`). Pré-alocação dos oito buffers SF2 e do buffer fallback validada pelo build `51859829006` (commit `e6f35f2`). O build do commit de documentação `b237bec` também concluiu com sucesso (`51859848132`). Correção do fallback por slot e pan validada pelo build `51863294007` (commit `7037e21`); o commit de documentação `6d4bb26` também passou (`51863310985`). Polifonia do fallback limitada a 16 vozes por slot (64 globais), com voice stealing priorizando release/sustain, menor envelope e maior idade; commits `cfdf058` e `94d3d22` validados pelos builds `51864385144` e `51864409892` (sucesso). Nova etapa salva nos commits `1a7ddaa`, `d2c9475`, `bf07cf0`, `a40e702`, `76f4db5`, `961521a`, `e794f45`, `27a976f`, `b841129` e `ae670bc`: fila MPMC lock-free limitada a 1024 eventos, eventos de Note On/Off, sustain release e All Notes Off consumidos na callback; VoiceManager oferece operações exclusivas da thread de áudio e a callback usa iteração sem mutex; PANIC envia um evento único; contador de vozes publicado atomicamente; limpeza de segurança após overflow da fila, aplicada depois do consumo do lote para evitar reativação de notas antigas. O build do cabeçalho da fila `1a7ddaa` passou (`51864600484`); builds da integração ainda em andamento no último acompanhamento. O caminho de renderização do SoundFont ainda usa `try_lock` (não bloqueante, mas ainda é mutex) e Note On/Off SF2 continuam sincronizados pelo loader fora da callback. O limite de polifonia/voice stealing é do sintetizador fallback, não limita a polifonia interna dos SF2. Bypass refinado e testes com 5–8 SF2 simultâneos continuam pendentes. TM-010 permanece ⚠️. |
| TM-011 | 25/12/2026 | Na tela principal de faders em retrato e paisagem, remover o bloco intermediário de slot/timbre/transposição entre status MIDI e faders; aumentar a altura dos cards e do curso dos faders SOM 01–08 e MASTER, mantendo sincronização do slot selecionado e borda ciano, sem alterar áudio/MIDI/SF2. | 🟡 | Implementado no commit `5137001` em `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`: removido o bloco duplicado e aumentada a área vertical dos faders para 300 dp em retrato e 226 dp em paisagem. Build pendente; conferência visual nos dois modos ainda necessária. |

## Regras de execução
1. Toda ideia nova entra primeiro aqui com novo ID, data e status ⬜.
2. Ao receber “CONTINUAR”, ler este arquivo e conferir arquivos reais, branch, último commit e GitHub Actions antes de agir.
3. Primeiro apresentar o quadro de status; depois executar o próximo ⬜ ou corrigir o ⚠️ prioritário.
4. Nunca marcar ✅ só por escrever código. Exigir arquivo atualizado, commit/push no branch de build e run verde do GitHub Actions para o commit.
5. Nunca apagar pedidos; atualizar status, evidências e observações mantendo o histórico.
6. Ao finalizar cada etapa, informar o caminho exato dentro do app para conferir a mudança.
7. Se o build ainda não rodou ou estiver em andamento, declarar isso explicitamente.
