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
| 007 | 26/12/2026 | Permitir escolher explicitamente qual equipamento MIDI usar quando houver vários dispositivos conectados, mantendo a opção automática. | 🟡 Seletor e roteamento por ID salvos nos commits f6bb8ab, d2418ad e 84d7b16; aguardando build e APK. |

## Auditoria do checklist MIDI OUT — atualização 26/12/2026

O pedido 004 foi compilado no run **51879024609** (run 574, SHA `3d6353b`). O pedido 005 foi compilado no run **51879226116** (run 578, SHA `80bda6b`). O pedido 006 de robustez de reconexão foi compilado no run **51879404100** (run 581, SHA `203415d`). O pedido 007 de seleção explícita de dispositivo está salvo em código e aguarda build.

| Item auditado | Status | Evidência / observação |
|---|---|---|
| Teclado principal e 2º teclado enviam Note On/Off | ✅ Pronto e já no APK mais recente | Fluxo de notas MIDI OUT e correção do SLOT no Note Off incluídos no run 572. |
| PANIC / All Notes Off nos 16 canais | ✅ Pronto e já no APK mais recente | CC123 enviado nos canais 1–16; compilado no run 572. |
| Áudio interno junto com MIDI OUT | ✅ Pronto e já no APK mais recente | O callback mantém as chamadas de áudio local além do envio MIDI. |
| Faders MASTER e SLOTs ligados ao MIDI OUT | ✅ Pronto e já no APK mais recente | MASTER envia CC7 nos 16 canais; cada SLOT envia CC11 no seu canal e notas nos canais 1–8. Build verde no run 574, SHA `3d6353b`. |
| Controles de Bank Select e Program Change na interface | ✅ Pronto e já no APK mais recente | Nova seção MIDI OUT permite selecionar banco/programa e enviar ao canal escolhido. Build verde no run 578, SHA `80bda6b`. |
| Controle de Pitch Bend na interface | ✅ Pronto e já no APK mais recente | Botões de pitch mínimo, centro e máximo enviam valor 14-bit ao canal selecionado. Build verde no run 578, SHA `80bda6b`. |
| Seleção de canal MIDI 1–16 para Bank/Program/Pitch Bend | ✅ Pronto e já no APK mais recente | Seletor 1–16 adicionado à tela MIDI. O mapeamento automático de SLOTs continua nos canais 1–8. Build verde no run 578. |
| Desconexão/reconexão robusta | ✅ Pronto e já no APK mais recente | Geração de conexão, invalidação de callbacks antigos, proteção contra registro duplicado e fechamento de portas compilados no run 581, SHA `203415d`. |
| Seleção explícita entre vários equipamentos MIDI | 🟡 Salvo no código, mas ainda NÃO compilado/publicado no APK | Seletor lista os equipamentos encontrados, oferece modo automático e encaminha a escolha pelo ID do dispositivo. Commits `f6bb8ab`, `d2418ad` e `84d7b16`; aguardando build. |
| Teste com equipamento MIDI físico (notas, sustain, timbres, pitch bend e MIDI IN/OUT simultâneos) | ⬜ Ainda não feito | Não há evidência de teste físico. Build verde não substitui teste em equipamento real. |

### Último APK e código pendente

- Último APK com build verde comprovado antes do seletor multi-dispositivo: run **51879404100** (run 581), SHA `203415dfbfc9893b807c85a41ba0a4947cdf59e5`.
- Artefato Debug APK: `TMTeclas-debug-apk`, ID `17885575811`.
- Integração dos faders/canais: commits `ea7a393` e `3d6353b`, compilada no run 574.
- Controles Bank/Program/Pitch Bend: commits `b919fe6` e `80bda6b`, compilados no run 578.
- Robustez de reconexão: commit `203415d`, compilado no run 581.
- Seletor de múltiplos dispositivos: commits `f6bb8ab`, `d2418ad` e `84d7b16`, aguardando build.
- Não declarar validação física concluída até testar com equipamento MIDI real.
