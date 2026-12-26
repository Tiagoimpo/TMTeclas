# PEDIDOS — TM Teclas

Registro cumulativo de solicitações do projeto. Não apagar entradas anteriores. Um pedido só pode ser marcado como concluído após alteração salva no repositório, commit/push na branch de desenvolvimento e build verde no GitHub Actions.

| Nº | Data | Pedido | Status |
|---|---|---|---|
| 001 | 25/12/2026 | Completar a integração de áudio e MIDI, incluindo sustain consistente entre o sintetizador nativo e as camadas SoundFont. | Concluído — implementação enviada e build Debug APK aprovado no GitHub Actions (run 51876059419). |
| 002 | 25/12/2026 | Ampliar a entrada MIDI com Bank Select (CC0/CC32), Program Change e Pitch Bend, aplicando troca de banco/programa e afinação às camadas SoundFont. | Concluído — build Debug APK aprovado no GitHub Actions (run 51877201258). |
| 003 | 25/12/2026 | Implementar MIDI OUT: abrir portas de entrada dos dispositivos MIDI para envio do teclado do app, com Note On/Off, Bank Select, Program Change, Control Change, Pitch Bend e All Notes Off. | Em validação — teclado principal e 2º teclado enviam Note On/Off; correção de SLOT no Note Off e All Notes Off nos 16 canais compilados com sucesso no run 51878751537 (SHA db8344c). Áudio interno permanece ativo. Falta validar em equipamento MIDI físico e concluir controles de saída. |
| 004 | 26/12/2026 | Integrar os faders do palco ao MIDI OUT e mapear os canais dos SLOTs: MASTER por CC7 nos 16 canais, volume de cada SLOT por CC11 e notas no canal correspondente ao SLOT. | Concluído — build Debug APK aprovado no run 51879024609 (run 574), SHA 3d6353b; artefato TMTeclas-debug-apk ID 17884833374. |
| 005 | 26/12/2026 | Adicionar controles de saída MIDI para selecionar canal 1–16, enviar Bank Select/Program Change e controlar Pitch Bend. | Concluído — build Debug APK aprovado no run 51879226116 (run 578), SHA 80bda6b; artefato TMTeclas-debug-apk ID 17884862911. |
| 006 | 26/12/2026 | Reforçar a reconexão MIDI: impedir callbacks assíncronos antigos de reabrirem dispositivos removidos, evitar registros duplicados e fechar portas/dispositivos ao desconectar. | Concluído — build Debug APK aprovado no run 51879404100 (run 581), SHA 203415d; artefato TMTeclas-debug-apk ID 17885575811. |
| 007 | 26/12/2026 | Permitir escolher explicitamente qual equipamento MIDI usar quando houver vários dispositivos conectados, mantendo a opção automática. | Build Debug APK aprovado no run 51879724315 (run 587), SHA 03b44557; artefato TMTeclas-debug-apk ID 17885645241. Implementação e compilação concluídas; falta validação física com múltiplos equipamentos. |
| 008 | 26/12/2026 | Corrigir regressão visual do PALCO: retirar bloco SLOT/Timbre/transpose intermediário, compactar MASTER em knob, ampliar faders e evitar corte lateral; remover timbres fictícios nos slots vazios; persistir sessão; centralizar Home com toggle; corrigir URL de atualização HTTP 404. | Implementações compiladas com sucesso no run 596, commit `6eea3e4fe132ecd4d92de4c39f124b4b8c8ca0d4`, artefato `TMTeclas-debug-apk` ID `17885971994` e release `tmteclas-build-596`. Pendente somente validação visual/física no aparelho, restauração real da sessão e teste do atualizador. |

## Auditoria do checklist MIDI OUT — atualização 26/12/2026

Os pedidos 004, 005, 006 e 007 foram compilados com sucesso, respectivamente nos runs **51879024609** (run 574, SHA `3d6353b`), **51879226116** (run 578, SHA `80bda6b`), **51879404100** (run 581, SHA `203415d`) e **51879724315** (run 587, SHA `03b44557`).

| Item auditado | Status | Evidência / observação |
|---|---|---|
| Teclado principal e 2º teclado enviam Note On/Off | ✅ Pronto e compilado | Fluxo de notas MIDI OUT e correção do SLOT no Note Off incluídos no run 572. |
| PANIC / All Notes Off nos 16 canais | ✅ Pronto e compilado | CC123 enviado nos canais 1–16; compilado no run 572. |
| Áudio interno junto com MIDI OUT | ✅ Pronto e compilado | O callback mantém as chamadas de áudio local além do envio MIDI. |
| Faders MASTER e SLOTs ligados ao MIDI OUT | ✅ Pronto e compilado | MASTER envia CC7 nos 16 canais; cada SLOT envia CC11 no seu canal e notas nos canais 1–8. Build verde no run 574, SHA `3d6353b`. |
| Controles de Bank Select e Program Change na interface | ✅ Pronto e compilado | Nova seção MIDI OUT permite selecionar banco/programa e enviar ao canal escolhido. Build verde no run 578, SHA `80bda6b`. |
| Controle de Pitch Bend na interface | ✅ Pronto e compilado | Botões de pitch mínimo, centro e máximo enviam valor 14-bit ao canal selecionado. Build verde no run 578, SHA `80bda6b`. |
| Seleção de canal MIDI 1–16 para Bank/Program/Pitch Bend | ✅ Pronto e compilado | Seletor 1–16 adicionado à tela MIDI. O mapeamento automático de SLOTs continua nos canais 1–8. Build verde no run 578. |
| Desconexão/reconexão robusta | ✅ Pronto e compilado | Geração de conexão, invalidação de callbacks antigos, proteção contra registro duplicado e fechamento de portas compilados no run 581, SHA `203415d`. |
| Seleção explícita entre vários equipamentos MIDI | ✅ Implementado e compilado | Seletor lista os equipamentos encontrados, oferece modo automático e encaminha a escolha pelo ID do dispositivo. Build verde no run 587, SHA `03b44557`. |
| Teste com equipamento MIDI físico (notas, sustain, timbres, pitch bend e MIDI IN/OUT simultâneos) | ⬜ Ainda não feito | Não há evidência de teste físico. Build verde não substitui teste em equipamento real. |

### Último APK e código

- Último APK com build verde: run **51879724315** (run 587), branch `melhorias/audio-midi-completo`, SHA `03b44557fdbda75ac0439de78dd3ae91514926a5`.
- Artefato Debug APK: `TMTeclas-debug-apk`, ID `17885645241` (17.460.438 bytes).
- Integração dos faders/canais: commits `ea7a393` e `3d6353b`, compilada no run 574.
- Controles Bank/Program/Pitch Bend: commits `b919fe6` e `80bda6b`, compilados no run 578.
- Robustez de reconexão: commit `203415d`, compilado no run 581.
- Seletor de múltiplos dispositivos: commits `f6bb8ab`, `d2418ad`, `84d7b16` e wiring final `61aa4b9`; build verde no run 587.
- Não declarar validação física concluída até testar com equipamento MIDI real.


## Auditoria da regressão visual e correções — 26/12/2026

A comparação do histórico de `LiveStageUi.kt` mostrou que os commits recentes de MIDI (`84d7b16` e `61aa4b9`) adicionaram o seletor de equipamento, mas não introduziram o layout compacto solicitado. Não foi localizado merge recente que tenha sobrescrito essas mudanças: o código da branch já continha o bloco intermediário SLOT, o MASTER em fader vertical e o comportamento antigo. Portanto, a evidência aponta para ajustes de layout que não estavam reaplicados na branch/APK usada, e não para um commit de merge identificado como causador.

| Item | Status | Correção / evidência |
|---|---|---|
| Áudio/MIDI, Oboe e TinySoundFont | ✅ Preservado | Correções focadas na interface e persistência Kotlin; nenhum arquivo C/C++, Oboe, TinySoundFont ou gerenciador MIDI foi alterado. |
| Assinatura, keystore e applicationId | ✅ Preservados no código | `app/tmteclas-fixed.jks` não foi alterado; `app/build.gradle.kts` mantém o signing config `tmFixed` e applicationId `com.tmteclas.app`. |
| Bloco intermediário SLOT/Timbre/transpose | ⚠️ Regressão encontrada e removida | `LiveStageUi.kt`, commit `03f10d4`: removido o card intermediário antes dos canais/faders. |
| MASTER em fader vertical | ⚠️ Regressão encontrada e corrigida | `LiveStageUi.kt`, commit `03f10d4`: MASTER substituído por `ConsoleKnob` compacto. |
| Altura e corte lateral dos faders | ⚠️ Ajustado | `LiveStageUi.kt`, commit `03f10d4`: altura útil aumentada e faixa dos canais recortada com `clipToBounds()`. A conferência visual em aparelho ainda é necessária. |
| Slots vazios com “Sinus / Base” | ⚠️ Corrigido | `MainActivity.kt`, commits `9a8aa40` e `6f1cbb7`: removido rótulo fictício e mantido estado inicial dos slots sem timbre atribuído. |
| Restaurar última sessão | ⚠️ Implementado, aguardando validação | `MainActivity.kt`, commit `9a8aa40`: persistência local de timbre/caminho, habilitação, volume, pan, transpose, SLOT selecionado e MASTER. `LiveStageUi.kt`: persistência do estado Módulos/Faders. |
| Home centralizado com abrir/fechar | ⚠️ Corrigido no código | `LiveStageUi.kt`, commit `03f10d4`: botão centralizado e toggle de abrir/fechar. |
| Atualizar app / HTTP 404 | ⚠️ URL corrigida e publicação automática configurada | `CoreGuardsBundle.kt`, commit `c048171`: aponta para o APK da release mais recente. `.github/workflows/build-apk.yml`, commits `8fc0d29`, `c7ac12e` e `a90f662`: publica APK e fixa a release ao SHA compilado. |
| Teste visual, restauração de sessão e atualização no aparelho | ⬜ Pendente | Exige instalar o APK gerado e validar em aparelho; build verde não comprova comportamento físico. |

**APK gerado:** commit `6eea3e4fe132ecd4d92de4c39f124b4b8c8ca0d4`, run **51882014163** (run 596), build verde. Artefato `TMTeclas-debug-apk`, ID `17885971994` (17.454.439 bytes). Release `tmteclas-build-596`, asset `TMTeclas.apk` (19.848.704 bytes). O pedido 008 está compilado e publicado; permanece pendente a validação no aparelho dos faders/corte SOM 04, restauração da sessão e atualização pelo app.


## Auditoria de atualização do APK — 26/12/2026

- Último run do GitHub Actions consultado: **51882741598** (run **597**), workflow **Build TMTeclas APK**, branch `melhorias/audio-midi-completo`, commit `5378c848259803288d9d063eb63b95af8a818d3e`; conclusão **success**.
- O run 597 gerou o artefato `TMTeclas-debug-apk`, ID **17886228196**, tamanho **17.454.453 bytes**, SHA-256 `a037edf15d96adeef51e00d5237afcfd4937db91242d8c70443d5594482f8343`.
- Portanto, o APK mais recente é o artefato do **run 597**, e não mais o run 596 citado na auditoria anterior. O run 597 é posterior e recompilou o código da branch; a atualização do documento foi o conteúdo do commit desse run.
- Itens que dependem de equipamento/aparelho real continuam **pendentes de validação**: MIDI IN/OUT físico, sustain/timbres/pitch bend simultâneos; inspeção visual dos faders/corte no aparelho; restauração da sessão; teste do atualizador dentro do app. Não há evidência de execução física nesta auditoria.
- O usuário enviou o marcador `[cole aqui a lista acima]` em vez de uma nova lista; esta auditoria usa as solicitações e os itens já registrados neste arquivo. Não foram criados requisitos novos a partir de uma lista ausente.

### Próxima ação prioritária

- **⬜ Validação física do APK 597**: instalar o artefato no aparelho e testar primeiro a seleção de equipamento MIDI e o fluxo Note On/Off/All Notes Off, depois sustain, troca de timbre/banco/programa, Pitch Bend e MIDI IN/OUT simultâneos. Esta etapa não pode ser executada remotamente pelo repositório/GitHub Actions; depende do aparelho e de equipamento MIDI real. Manter pendente até haver resultado observado.
