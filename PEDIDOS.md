# PEDIDOS — TM Teclas

Registro cumulativo de solicitações do projeto. Não apagar entradas anteriores. Um pedido só pode ser marcado como concluído após alteração salva no repositório, commit/push na branch de desenvolvimento e build verde no GitHub Actions.

| Nº | Data | Pedido | Status |
|---|---|---|---|
| 001 | 25/12/2026 | Completar a integração de áudio e MIDI, incluindo sustain consistente entre o sintetizador nativo e as camadas SoundFont. | Concluído — implementação enviada e build Debug APK aprovado no GitHub Actions (run 51876059419). |
| 002 | 25/12/2026 | Ampliar a entrada MIDI com Bank Select (CC0/CC32), Program Change e Pitch Bend, aplicando troca de banco/programa e afinação às camadas SoundFont. | Concluído — build Debug APK aprovado no GitHub Actions (run 51877201258). |
| 003 | 25/12/2026 | Implementar MIDI OUT: abrir portas de entrada dos dispositivos MIDI para envio do teclado do app, com Note On/Off, Bank Select, Program Change, Control Change, Pitch Bend e All Notes Off. | Em validação — teclado principal e 2º teclado enviam Note On/Off; correção de SLOT no Note Off e All Notes Off nos 16 canais compilados com sucesso no run 51878751537 (SHA db8344c). Áudio interno permanece ativo. Falta validar em equipamento MIDI físico e concluir controles de saída. |
| 004 | 26/12/2026 | Integrar os faders do palco ao MIDI OUT e mapear os canais dos SLOTs: MASTER por CC7 nos 16 canais, volume de cada SLOT por CC11 e notas no canal correspondente ao SLOT. | Concluído — build Debug APK aprovado no run 51879024609 (run 574), SHA 3d6353b; artefato TMTeclas-debug-apk ID 17884833374. |
| 005 | 26/12/2026 | Adicionar controles de saída MIDI para selecionar canal 1–16, enviar Bank Select/Program Change e controlar Pitch Bend. | 🟡 Interface e callbacks salvos nos commits b919fe6 e 80bda6b; aguardando build e publicação do APK. |

## Auditoria do checklist MIDI OUT — atualização 26/12/2026

A branch contém o pedido 004 compilado e publicado como artefato Debug APK no run **51879024609** (run 574, SHA `3d6353b`). Os novos controles Bank/Program/Pitch Bend do pedido 005 estão salvos em código e aguardam compilação no run 578.

| Item auditado | Status | Evidência / observação |
|---|---|---|
| Teclado principal e 2º teclado enviam Note On/Off | ✅ Pronto e já no APK mais recente | Fluxo de notas MIDI OUT e correção do SLOT no Note Off incluídos no run 572. |
| PANIC / All Notes Off nos 16 canais | ✅ Pronto e já no APK mais recente | CC123 enviado nos canais 1–16; compilado no run 572. |
| Áudio interno junto com MIDI OUT | ✅ Pronto e já no APK mais recente | O callback mantém as chamadas de áudio local além do envio MIDI. |
| Faders MASTER e SLOTs ligados ao MIDI OUT | ✅ Pronto e já no APK mais recente | MASTER envia CC7 nos 16 canais; cada SLOT envia CC11 no seu canal e notas nos canais 1–8. Build verde no run 574, SHA `3d6353b`. |
| Controles de Bank Select e Program Change na interface | 🟡 Salvo no código, mas ainda NÃO compilado/publicado no APK | Nova seção MIDI OUT na tela MIDI permite selecionar banco/programa e enviar ao canal escolhido. Commit `b919fe6` + ligação no MainActivity `80bda6b`. |
| Controle de Pitch Bend na interface | 🟡 Salvo no código, mas ainda NÃO compilado/publicado no APK | Botões de pitch mínimo, centro e máximo enviam valor 14-bit ao canal selecionado. Commits `b919fe6` e `80bda6b`. |
| Seleção de canal MIDI 1–16 para Bank/Program/Pitch Bend | 🟡 Salvo no código, mas ainda NÃO compilado/publicado no APK | Seletor 1–16 adicionado à tela MIDI. O mapeamento automático de SLOTs continua nos canais 1–8. |
| Desconexão/reconexão robusta e múltiplos dispositivos | ⚠️ Parcial | Há callback e revarredura, mas o gerenciador ainda escolhe apenas o primeiro dispositivo e precisa de proteção adicional contra callbacks assíncronos duplicados. |
| Teste com equipamento MIDI físico (notas, sustain, timbres, pitch bend e MIDI IN/OUT simultâneos) | ⬜ Ainda não feito | Não há evidência de teste físico. Build verde não substitui teste em equipamento real. |

### Último APK e código pendente

- Último APK com build verde comprovado para o pedido 004: run **51879024609** (run 574), SHA `3d6353bdcca4a5c73f2ad78fc7ac919af0adac2e`.
- Artefato Debug APK: `TMTeclas-debug-apk`, ID `17884833374`.
- Integração dos faders/canais: commits `ea7a393` e `3d6353b`, compilada com sucesso.
- Controles Bank/Program/Pitch Bend: commits `b919fe6` e `80bda6b`; run 578 ainda em andamento no momento desta atualização.
- Pedido 005 só será marcado concluído após build verde com os controles novos.
- Não declarar validação física concluída até testar com equipamento MIDI real.
