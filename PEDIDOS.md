# PEDIDOS — TM Teclas

Registro cumulativo de solicitações do projeto. Não apagar entradas anteriores. Um pedido só pode ser marcado como concluído após alteração salva no repositório, commit/push na branch de desenvolvimento e build verde no GitHub Actions.

| Nº | Data | Pedido | Status |
|---|---|---|---|
| 001 | 25/12/2026 | Completar a integração de áudio e MIDI, incluindo sustain consistente entre o sintetizador nativo e as camadas SoundFont. | Concluído — implementação enviada e build Debug APK aprovado no GitHub Actions (run 51876059419). |
| 002 | 25/12/2026 | Ampliar a entrada MIDI com Bank Select (CC0/CC32), Program Change e Pitch Bend, aplicando troca de banco/programa e afinação às camadas SoundFont. | Concluído — build Debug APK aprovado no GitHub Actions (run 51877201258). |
| 003 | 25/12/2026 | Implementar MIDI OUT: abrir portas de entrada dos dispositivos MIDI para envio do teclado do app, com Note On/Off, Bank Select, Program Change, Control Change, Pitch Bend e All Notes Off. | Em validação — teclado principal e 2º teclado enviam Note On/Off; correção de SLOT no Note Off e All Notes Off nos 16 canais compilados com sucesso no run 51878751537 (SHA db8344c). Áudio interno permanece ativo. Falta validar em equipamento MIDI físico e concluir controles de saída. |

| 004 | 26/12/2026 | Integrar os faders do palco ao MIDI OUT e mapear os canais dos SLOTs: MASTER por CC7 nos 16 canais, volume de cada SLOT por CC11 e notas no canal correspondente ao SLOT. | 🟡 Salvo no código nos commits ea7a393 e 3d6353b; aguardando compilação e publicação do APK. |

## Auditoria do checklist MIDI OUT

Base da auditoria: último APK com build verde disponível no run **51878751537**, SHA `db8344cdb8c8c01a31aa116338a467af8e05ac78`. O código posterior já está na branch, mas ainda aguarda build.

| Item auditado | Status | Evidência / observação |
|---|---|---|
| Teclado principal envia Note On/Off por MIDI OUT | ✅ Pronto e já no APK mais recente | O teclado principal e o 2º teclado usam os callbacks `onTriggerQuickPad` / `onReleaseQuickPad`; correção para liberar a nota no SLOT original está no APK do run 572. |
| Bank Select, Program Change, CC e Pitch Bend ligados aos controles da interface | ⚠️ Parcial | As funções de envio existem, mas Bank/Program/Pitch Bend ainda não têm controles de saída ligados na interface. CC7/CC11 dos faders foram conectados no código mais recente, aguardando build. |
| Canais MIDI 1–16 | ⚠️ Parcial | O gerenciador aceita canais 1–16 e o MASTER envia CC7 aos 16; notas dos SLOTs foram mapeadas para canais 1–8 no código ainda não compilado. Não há seletor de canal para escolher 9–16 na interface. |
| Desconexão/reconexão robusta | ⚠️ Parcial | Há callback de dispositivo e nova varredura ao conectar/desconectar, mas o gerenciador escolhe apenas o primeiro dispositivo e ainda não protege totalmente contra aberturas assíncronas duplicadas/concorrentes. |
| Áudio interno continua tocando junto com MIDI OUT | ✅ Pronto e já no APK mais recente | Os callbacks enviam MIDI e também chamam o motor de áudio local; nenhuma das chamadas locais foi removida. |
| Teste com equipamento MIDI físico (notas, sustain, timbres, pitch bend e simultaneidade IN/OUT) | ⬜ Ainda não feito | Não há evidência de teste físico no repositório ou nos workflows. Build verde não substitui esse teste. |
| PANIC / All Notes Off em todos os canais | ✅ Pronto e já no APK mais recente | O run 572 compilou a implementação que envia CC123 nos 16 canais e faz limpeza ao encerrar o gerenciador. |

### Último build e APK

- Último build concluído com sucesso: run **51878751537** (run number 572), SHA `db8344cdb8c8c01a31aa116338a467af8e05ac78`.
- Artefato Debug APK: `TMTeclas-debug-apk`, artefato ID `17885086031`.
- Commits posteriores com integração dos faders/canais por SLOT: `ea7a393` e `3d6353b`; seus workflows ainda estão pendentes na hora desta auditoria.
- Não declarar validação física concluída até testar com equipamento MIDI real.
