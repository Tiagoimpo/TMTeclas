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
