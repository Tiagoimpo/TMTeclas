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
| TM-010 | 25/12/2026 | Otimizar o motor C++/Oboe/TinySoundFont + Kotlin para 5–8 slots simultâneos: limites de polifonia e voice stealing, bypass de slots inativos, mix buffer pré-alocado, limiter master, Oboe low-latency e fila lock-free de eventos MIDI; preservar UI, SF2 e canais MIDI. | ⚠️ | Correção de `Note Off` por slot salva nos commits `227ffa9` a `3eeda96`; build verde confirmado no commit `aafed2e` (run `51855175662`). Arquitetura de oito `SoundFontLoader` independentes salva nos commits `41eb354`, `e68c829`, `db2ae4f` e `cfba068`; build verde confirmado no run `51857551409` (commit `cfba068`). Correção seguinte salva nos commits `9fc6ad8`, `9c68ffa`, `e3148b2`, `0cd2997`, `76f1ea1`, `2dda924`, `f869bfe` e `b1c4091`: controles enabled/volume/pan/transpose por slot com atomics, roteamento corrigido nos dois conjuntos JNI, limiter suave no Master e mapeamento da nota transposta para manter Note Off correto se a transposição mudar com a tecla pressionada. Esta etapa aguarda build. Ainda faltam remover mutexes e alocações possíveis da callback, implementar fila lock-free de eventos MIDI, limites de polifonia/voice stealing, bypass eficiente de slots sem vozes e validar 5–8 SF2 simultâneos em aparelho real. TM-010 permanece ⚠️. |

## Regras de execução
1. Toda ideia nova entra primeiro aqui com novo ID, data e status ⬜.
2. Ao receber “CONTINUAR”, ler este arquivo e conferir arquivos reais, branch, último commit e GitHub Actions antes de agir.
3. Primeiro apresentar o quadro de status; depois executar o próximo ⬜ ou corrigir o ⚠️ prioritário.
4. Nunca marcar ✅ só por escrever código. Exigir arquivo atualizado, commit/push no branch de build e run verde do GitHub Actions para o commit.
5. Nunca apagar pedidos; atualizar status, evidências e observações mantendo o histórico.
6. Ao finalizar cada etapa, informar o caminho exato dentro do app para conferir a mudança.
7. Se o build ainda não rodou ou estiver em andamento, declarar isso explicitamente.
