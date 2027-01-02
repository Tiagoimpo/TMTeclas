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
| 011 | 26/12/2026 | Integrar e expandir o Arranjador Inteligente: seis pistas independentes, detecção de acordes/inversões/extensões/Bass Lock, estilos Gospel, seções, Tap Tempo, editor de estilos e sincronização OLED. | Implementação inicial enviada; build e validação física pendentes. |
| 013 | 27/12/2026 | Limpar a tela de performance e concentrar navegação, temas, status MIDI, atualização e pausa no menu Home integrado à coluna MASTER. | Em implementação — alterações de UI enviadas; aguardando build verde e validação no aparelho. |
| 014 | 27/12/2026 | Refatorar o modal PALCO OLED • CANAL X para hub radial com núcleo de instrumento central clicável, knobs Montage de VOLUME/PAN e ações compactas na base. | Em implementação — UI enviada; aguardando build verde e validação física. |
| 023 | 27/12/2026 | Corrigir importação, validação, exibição e carregamento dos timbres SF2, impedindo sucesso falso quando o motor nativo rejeitar o arquivo. | Implementação enviada; build #842 verde para a versão anterior; novas correções do pedido 024 aguardam build e teste físico. |
| 024 | 27/12/2026 | Fazer todos os caminhos de acesso à biblioteca de timbres funcionarem de forma consistente: biblioteca principal, seletor dos SLOTs, 2º teclado e pistas do Arranjador; impedir seleção de WAV/arquivos SF2 sem presets e validar restauração dos timbres salvos. | Correções enviadas; aguardando build verde desta revisão e validação física no Android. |
| 025 | 29/12/2026 | Padronizar o liga/desliga automático em todos os controles de volume: volume zero desativa o canal e qualquer valor acima de zero reativa imediatamente, incluindo SLOTs, MIDI learn, 2º teclado e pistas do Arranjador. | Em implementação — regra aplicada nos callbacks de volume dos SLOTs e MIDI learn, no volume do 2º teclado e no slider/CC de volume do Arranjador; build e validação física pendentes. |
| 099 | 30/12/2026 | Exportar e importar uma cena completa do Teclas ao Senhor, incluindo canais, timbres/presets, parâmetros, cenas Montage, Segundo Teclado e Arranjador, para permitir testes sem perder a configuração atual. | Implementação enviada; build e teste de exportação/importação pendentes. Os arquivos SF2 permanecem na Biblioteca local e o pacote guarda referências, sem duplicar bancos grandes. |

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


## Auditoria da lista consolidada do usuário — 26/12/2026

Base da auditoria: código da branch `melhorias/audio-midi-completo`, commit-base do APK 598 `d01e589709f87afb7b3e871d9390b830b5205938`, e alterações de temas iniciadas nesta auditoria. Build 598: run **51886083039**, conclusão **success**; release `tmteclas-build-598`, asset `TMTeclas.apk`. O build comprova compilação/publicação, não comportamento visual ou teste em hardware.

| Área / requisito | Status | Evidência / pendência |
|---|---|---|
| applicationId `com.tmteclas.app` e keystore `app/tmteclas-fixed.jks` | ✅ No código | `app/build.gradle.kts` mantém applicationId, signing config `tmFixed` e referência ao keystore versionado. A identidade criptográfica do APK 598 ainda deve ser confirmada por instalação por cima no aparelho. |
| Investigar regressão e impedir retorno de layout/timbres antigos | ⚠️ Parcial | Auditoria anterior identificou layout antigo reaplicado na branch e fez correções; não há evidência suficiente para atribuir a regressão a merge/cache. Testar instalação por cima e persistência após reiniciar. |
| Remover bloco intermediário SLOT/Timbre/transpose | ✅ No código | `LiveStageUi.kt` mantém a área principal sem o card intermediário descrito. |
| SOM 01–08 com faders maiores e MASTER em knob compacto | 🟡 Parcial | Tela principal tem faders por canal e MASTER em `ConsoleKnob`; a tela modal `ModulesAndFadersScreen` ainda apresenta MASTER como fader vertical. |
| Mini telas OLED/LED por canal com número, canal MIDI, LED, nome, percentual e barra | 🟡 Parcial | Existem cartões SOM 01–08, nome, controle de volume e estado ON/MUTE; não foi localizada a composição completa com canal MIDI, LED de status e barra/percentual conforme especificado. |
| MUTE vermelho somente quando ativo | 🟡 Parcial | Estado desativado é exibido em vermelho; o controle é rotulado MUTE quando desativado e ON quando ativo. Validar visualmente o estado e o comportamento. |
| Encaixe horizontal/vertical, sem vazamento/cortes e rodapé visível | 🟡 No código, requer aparelho | Há `clipToBounds()`, rolagem e ajustes por orientação; não há evidência de validação em diferentes resoluções/orientações. |
| HOME centralizado com toggle do menu | ✅ No código | Botão Home centralizado alterna `showMenuBar`. |
| Faixa preta de chips não cobrir teclado/rodapé | 🟡 Parcial | Controles de formato/oitavas estão em uma faixa rolável própria antes do teclado; falta validar se não encobrem o teclado em aparelhos reais. |
| Menu lateral/header sem cortes de texto | 🟡 Parcial | Menu horizontal e vertical possuem rolagem; conferir truncamento e legibilidade no aparelho. |
| Pastas/bancos abrirem sub-tela; timbres avulsos selecionarem direto | 🟡 Parcial | Biblioteca importa e registra caminhos de pastas; seletor de módulos atualmente lista timbres de forma plana. Navegação hierárquica por banco/pasta ainda não comprovada. |
| 1 toque pré-escuta MIDI; 2 toques/confirmar atribui ao canal de origem | ⬜ Pendente | Seletor atual atribui timbre ao tocar no item; fluxo de pré-escuta e confirmação em dois passos não está implementado no trecho auditado. |
| Botão Temas com 10 temas reais | 🟡 Implementado no código, aguardando build | Antes havia somente 3 temas. Esta auditoria adicionou 7 paletas (total 10), ciclo de seleção persistido e aplicação do acento do tema no teclado. Commits `c09f245` e `7d96b81`; aguardar build verde e testar a troca de tema no aparelho. |
| Segundo teclado isolado em timbre/volume/oitava/slot e sem MIDI externo | ⚠️ Não isolado | Modal atual encaminha notas para `onTriggerQuickPad` e `onReleaseQuickPad`, compartilhando o fluxo do teclado principal. Requer motor/estado de voz separado e bloqueio de MIDI externo. |
| Segundo teclado central-baixo e reduzir espaço vazio | 🟡 Parcial / validar | Existe modal independente visualmente, mas o posicionamento e o espaço precisam ser conferidos; a independência de áudio ainda não existe. |
| Oboe + TinySoundFont para 5–8 canais sem xruns/estalos | 🟡 Código presente, desempenho não validado | O projeto contém Oboe e engine SoundFont; build não comprova carga simultânea, latência nem ausência de xruns. Requer teste prolongado no aparelho. |
| Persistir última sessão/tela e manter slots vazios sem Sinus/Base | 🟡 Parcial | Há persistência de preferências e estado de palco no código; confirmar restauração real após encerrar/reabrir. Não preencher slots vazios com timbres padrão fictícios. |
| Atualizador: corrigir 404, checar ao abrir, mostrar versão e instalar via FileProvider | 🟡 Parcial | URL de release e FileProvider estão no código e o workflow publica `TMTeclas.apk`; confirmar se a checagem automática é chamada na inicialização e testar download/instalação real. |

### Próximo item executado nesta auditoria

- Ampliado o seletor de temas de 3 para **10 temas**: Console Digital Dark, Mesa Analógica, Estúdio Técnico Pro, Neon Ciano, Palco Âmbar, Noite Roxa, Oceano Azul, Matrix Verde, Vermelho Crimson e Gelo Claro.
- O botão de tema agora percorre as 10 opções, salva a seleção e aplica a cor de destaque ao teclado.
- Commits: `c09f245c7be22e4fd729bfe9bcccffaf1d2e2844` (paletas) e `7d96b813aba2a3b8f677aac9cbaba02af0223216` (seletor/interface).
- **Status ainda 🟡** até build verde e teste no aparelho.

### Próximas pendências técnicas prioritárias

1. Isolar o segundo teclado: estado próprio de timbre, volume, oitava e slot; não encaminhar eventos para o Quick Pad/teclado principal nem aceitar MIDI externo.
2. Completar a pré-escuta/atribuição de timbres e navegação por pastas/bancos.
3. Corrigir o MASTER vertical que ainda aparece na tela modal de Módulos/Faders e completar os indicadores OLED/LED por canal.
4. Validar no aparelho: assinatura/instalação por cima, layout em retrato/paisagem, persistência, atualização e teste de áudio/MIDI físico.

Não marcar testes físicos, de desempenho ou de instalação como concluídos sem evidência observada.


## Continuação da implementação — Segundo Teclado isolado — 26/12/2026

- [x] Reservado o canal de áudio nativo 09 (índice 8) exclusivamente para o Segundo Teclado; os oito canais SOM 01–08 continuam nos índices 0–7.
- [x] O Segundo Teclado agora envia Note On/Note Off diretamente ao canal 09, sem reutilizar os callbacks do Quick Pad.
- [x] A seleção de timbre do Segundo Teclado carrega o SoundFont no canal 09; a opção Synth Lead Independente limpa o SoundFont desse canal e usa o sintetizador interno.
- [x] O volume do Segundo Teclado controla somente o ganho do canal 09.
- [x] A entrada MIDI externa continua limitada aos oito canais principais (0–7); o canal 09 não participa do roteamento de notas MIDI recebidas.
- [x] Compilação e publicação: build Debug APK aprovado no run 51889384842 (build 608), commit `95a24b0c6db995cf1619f9227c12ec7b941c5a82`; release `tmteclas-build-608` com asset `TMTeclas.apk`.
- [ ] Teste no aparelho: tocar simultaneamente nos dois teclados, alterar timbre/volume do Segundo Teclado e confirmar que SOM 01–08 não muda.
- [ ] Validar que sustain/pitch bend globais não causem interferência perceptível no Segundo Teclado; estes controles ainda são globais no motor.

**Arquivos alterados:** `app/src/main/cpp/core/EngineCore.h` e `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

**Observação técnica:** o canal 09 é um canal interno dedicado no motor de áudio, não um novo dispositivo MIDI. Os testes físicos de isolamento ainda são necessários.


## Biblioteca de timbres — pastas e pré-escuta — 26/12/2026

- [x] Navegação hierárquica por pastas/subpastas usando o caminho relativo já salvo na biblioteca; botão VOLTAR retorna ao nível anterior.
- [x] Primeiro toque em um timbre faz pré-escuta; segundo toque no mesmo timbre confirma a atribuição ao SOM selecionado. O timbre interno Sinus/Base segue o mesmo fluxo.
- [x] A pré-escuta usa o canal interno dedicado de índice 9, separado dos oito canais principais (0–7) e do Segundo Teclado (índice 8). O roteamento MIDI externo continua limitado à lista dos oito canais principais.
- [x] Compilação e publicação: build Debug APK aprovado no run 51889384842 (build 608), commit `95a24b0c6db995cf1619f9227c12ec7b941c5a82`; release `tmteclas-build-608` com asset `TMTeclas.apk`.
- [ ] Teste no aparelho: navegar por pastas/subpastas, ouvir timbres SF2/WAV, confirmar atribuição com segundo toque e verificar que o SOM selecionado só muda após confirmação.
- [ ] Testar pré-escuta enquanto o Segundo Teclado está tocando; confirmar ausência de interferência entre canal 09 e canal de pré-escuta.

**Arquivos alterados:** `app/src/main/cpp/core/EngineCore.h` e `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

**Limite desta etapa:** a pré-escuta dispara uma nota de referência (C4) por 650 ms no canal dedicado; não reproduz automaticamente um trecho musical nem oferece teclado de pré-escuta nesta tela.

## Continuação — MASTER compacto e indicadores OLED/LED — 26/12/2026

- [x] Na tela Módulos/Faders, substituído o fader vertical do MASTER por um knob compacto com leitura percentual e ajuste por arraste vertical.
- [x] Cada canal agora apresenta um painel compacto estilo OLED com LED de estado (verde ligado/vermelho desligado), número do canal, indicação MIDI, nome do timbre em uma linha, barra de volume e percentual.
- [x] Mantidos os faders verticais individuais dos oito canais; a alteração do MASTER não removeu os controles de volume por canal.
- [ ] Aguardar compilação/publicação desta alteração e conferir o resultado visual em retrato e paisagem no aparelho.
- [ ] Validar fisicamente a resposta do knob e dos faders; o build não comprova a interação no dispositivo.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Commit de código:** `1816a164df57acbdbe3eef3f11985492933719fc`.


## Correção de segurança da pré-escuta de timbres — 26/12/2026

- [x] Adicionado encerramento explícito da nota de pré-escuta (Note Off) quando a tela da biblioteca de timbres é fechada ou descartada antes do fim dos 650 ms.
- [x] O canal dedicado de pré-escuta (índice 9) também é desabilitado ao sair da tela, evitando que permaneça ativo após fechar a biblioteca.
- [ ] Aguardar build verde e testar no aparelho: iniciar pré-escuta e fechar imediatamente a biblioteca; confirmar que o som para sem nota presa.
- [ ] Confirmar que o canal de pré-escuta volta a funcionar normalmente ao abrir a biblioteca novamente.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Commit de código:** `74373e970e370fe97593ac42db40c44c9361335d`.

## Isolamento de Sustain e Pitch Bend por canal — 26/12/2026

- [x] Criados estados independentes de Sustain e Pitch Bend para cada layer no motor de áudio.
- [x] O Note Off agora consulta o Sustain do próprio canal; soltar o pedal em um canal libera somente as notas sustentadas daquele canal.
- [x] SoundFonts recebem Sustain e Pitch Bend individualmente por layer; o sintetizador interno aplica o Pitch Bend correspondente à voz/canal.
- [x] Os controles gerais e o Pitch Bend MIDI de entrada foram limitados aos canais principais SOM 01–08 (índices 0–7).
- [x] Criadas funções JNI por canal para Sustain e Pitch Bend, permitindo controlar o Segundo Teclado separadamente no canal 09 (índice 8).
- [ ] Testar no aparelho: sustentar notas no SOM 01–08 e tocar o Segundo Teclado; soltar o Sustain principal sem cortar notas sustentadas do Segundo Teclado.
- [ ] Testar Pitch Bend nos canais principais enquanto o Segundo Teclado toca; confirmar que a afinação do canal 09 permanece estável.
- [ ] Validar com SoundFonts e sintetizador interno, além de MIDI IN/OUT físico.

Arquivos alterados: app/src/main/cpp/audio/OboeAudioStream.h, app/src/main/cpp/audio/OboeAudioStream.cpp, app/src/main/cpp/voices/VoiceManager.h, app/src/main/cpp/voices/VoiceManager.cpp, app/src/main/cpp/jni/jni_bridge.cpp e app/src/main/java/com/tmteclas/app/MainActivity.kt.

Commits de implementação: 6eb28e9, 163a253, 6a5c80e, da25220, f9f3390 e aa2ec0b. Aguardar build verde antes de marcar a compilação/publicação como concluída.


## Continuação — controles independentes do Segundo Teclado — 26/12/2026

- [x] Adicionados controles próprios de Sustain (ON/OFF) e Pitch Bend (-2, 0, +2 semitons) na interface do Segundo Teclado.
- [x] Os controles chamam as funções JNI específicas da layer 8 (canal interno 09), sem usar os controles gerais dos SOM 01–08.
- [x] Ao fechar a tela, o Sustain do Segundo Teclado é desligado e o Pitch Bend retorna ao centro.
- [x] Compilação e publicação: build 622 aprovado no GitHub Actions (run 51891787798), commit `aebf77b53cdf8480be123ca8953378db2fdc6604`; release `tmteclas-build-622`, asset `TMTeclas.apk`.
- [ ] Testar no aparelho o Sustain do Segundo Teclado enquanto os SOM 01–08 tocam; confirmar que os estados não interferem entre si.
- [ ] Testar Pitch Bend do Segundo Teclado e dos canais principais simultaneamente, confirmando isolamento de afinação.
- [ ] Validar com SoundFonts, sintetizador interno e equipamento MIDI físico.

**Arquivo de interface alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Arquivos do motor/JNI:** ver a seção “Isolamento de Sustain e Pitch Bend por canal” acima.


## Responsividade — tela Módulos/Faders — 26/12/2026

- [x] Ajustada a largura dos cartões conforme a orientação e a largura real da tela: até cinco cartões visíveis em paisagem e aproximadamente três em retrato, mantendo rolagem horizontal para os demais canais.
- [x] Limitada a largura máxima dos cartões em paisagem para evitar módulos excessivamente largos em telas grandes.
- [x] Reduzidos os espaçamentos externos em paisagem para aproveitar melhor a altura útil; mantido espaçamento maior em retrato.
- [x] Adicionado título da seção ao cabeçalho, preservando o botão VOLTAR.
- [ ] Aguardar build verde e conferir visualmente em retrato e paisagem no aparelho.
- [ ] Testar no aparelho os faders, seleção de timbre, botões ON/OFF e knob MASTER após a mudança de layout.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Commit de código:** `57b7bd5c0edd4b27ca795ef39a28479f89ad03d9`.


## Continuação — ajuste da Menu Bar e HOME — 26/12/2026

- [x] Reduzida a opacidade do fundo da Menu Bar para diminuir a faixa escura sobre o palco.
- [x] Compactados altura e espaçamento dos botões da barra horizontal.
- [x] Corrigida a sobreposição entre o botão HOME e a Menu Bar quando posicionada no topo: a barra abre abaixo do HOME e o conteúdo reserva espaço adicional enquanto ela está aberta.
- [ ] Aguardar build verde.
- [ ] Validar no aparelho se HOME, Menu Bar, teclado e rodapé permanecem visíveis em retrato e paisagem; conferir também posições inferior e laterais.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Commit de código:** `cbcca71977791c68db13ed55e29f74fea0911461`.


## Ajuste visual — Segundo Teclado independente — 26/12/2026

- [x] Removido o espaço vazio artificial antes do piano do Segundo Teclado.
- [x] Posicionado o piano na parte inferior da área disponível, centralizado horizontalmente.
- [x] Adicionada rolagem vertical ao conteúdo do modal para telas menores, preservando os controles e callbacks existentes.
- [x] Build Debug APK aprovado no GitHub Actions: run **51894522980** (build **629**), commit `5a711b27be6a8ba334a90958ea4c316f196e6a97`.
- [ ] Validar no aparelho em retrato e paisagem: posição do piano, rolagem, controles e ausência de sobreposição.
- [ ] Confirmar que altura, quantidade de teclas, oitava, timbre, volume, Sustain e Pitch Bend continuam funcionando após a alteração.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Observação:** compilação aprovada; teste visual e funcional no aparelho ainda não realizado.


## Correção de notas presas nos dois teclados — 26/12/2026

- Pedido: corrigir o comportamento de notas que continuam soando ou parecem repetir quando o usuário toca acordes com uma mão e notas com a outra, tanto no teclado principal quanto no Segundo Teclado.
- Análise: os dois teclados compartilham o componente `CustomizablePianoKeyboard`, cujo tratamento manual dependia de eventos `Press/Release/Exit`. O tratamento de saída/cancelamento podia encerrar a nota fora do ciclo completo do gesto.
- Alteração em andamento: substituir o tratamento manual por gestos individuais com `awaitEachGesture`, `awaitFirstDown` e `waitForUpOrCancellation`; emitir Note On no início do toque e garantir Note Off no encerramento ou cancelamento. Aplicado às teclas brancas e pretas do componente compartilhado.
- Separação preservada: teclado principal continua nos slots 0–7; Segundo Teclado continua na layer 8. Sustain por layer permanece inalterado.
- Status: implementação enviada para compilação; build e teste físico pendentes. Não considerar corrigido até build verde e validação do usuário.


## Verificação automática e robustez do atualizador — 26/12/2026

- [x] Confirmado que a release mais recente segue a convenção `tmteclas-build-N` e publica o asset `TMTeclas.apk`; a release atual consultada é a build 631.
- [x] Implementada consulta à API oficial de Releases do GitHub ao abrir o aplicativo, comparando o número da tag com `BuildConfig.VERSION_CODE`.
- [x] O app informa se existe nova versão ou se já está atualizado; a instalação continua manual pelo botão, sem iniciar instalador automaticamente.
- [x] Melhorado o download: receiver registrado antes de iniciar o download, consulta ao estado real do DownloadManager e verificação de arquivo concluído/tamanho mínimo antes de abrir o instalador.
- [x] Mantidos URL de release, FileProvider, permissões, applicationId e assinatura existentes.
- [x] Build Debug APK aprovado no GitHub Actions: run **51944142072** (build **632**), commit `3845e077e7236fa5b2d237bbc98cd61e5e38a25f`.
- [ ] Testar no aparelho: checagem ao abrir, mensagem de versão atual, aviso de atualização disponível, download, falhas HTTP/rede e instalação por cima.
- [ ] Confirmar que a assinatura permite atualizar a instalação existente sem desinstalar.

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/ApkUpdater.kt` e `app/src/main/java/com/tmteclas/app/core/CoreGuardsBundle.kt`.
**Build de referência:** 631. A nova implementação ainda não foi compilada; não distribuir APK até o build desta alteração ficar verde.


## Pacote de revisão visual geral — 26/12/2026

Escopo consolidado para execução em um pacote, preservando áudio, MIDI, Sustain, Pitch Bend, timbres, roteamento, persistência e atualizador:

1. Tela PALCO: hierarquia visual, MASTER compacto, faders e aproveitamento do espaço.
2. Módulos SOM 01–08: painéis OLED, estados ON/OFF, leitura de timbre e volume.
3. HOME e Menu Bar: alinhamento, espaçamento, transparência e prevenção de sobreposição.
4. Responsividade em retrato e paisagem, sem cortes laterais ou rodapé escondido.
5. Teclado principal: compactação dos controles e visibilidade das teclas.
6. Menu lateral e cabeçalho: textos legíveis, rolagem e alinhamento.
7. Segundo Teclado: espaço, posição inferior, centralização e rolagem.
8. Temas: aplicar a paleta selecionada de forma consistente aos componentes do PALCO e modais.

### Etapa inicial da revisão

- [x] Build 633 aprovado antes do início do pacote visual (run 51944433273).
- [x] Auditoria identificou uso de cores fixas OledPalette dentro da tela principal, mesmo com os 10 temas já disponíveis.
- [x] Removida uma linha de layout vazia na área de controles do teclado.
- [ ] Aplicar a paleta selecionada a todos os componentes visuais e modais.
- [ ] Revisar medidas e responsividade de PALCO, HOME, Menu Bar, teclado e Segundo Teclado.
- [ ] Revisar cabeçalho, menu lateral e painéis OLED.
- [ ] Build verde do pacote completo.
- [ ] Testes visuais em aparelho, retrato e paisagem (dependem de confirmação do usuário).

**Regra:** os itens só serão marcados como concluídos após commit, build verde e, quando aplicável, teste físico confirmado. Não distribuir APK intermediário.


### Revisão visual — atualização 26/12/2026

- [x] Build 634 aprovado: primeira aplicação da paleta temática na tela principal PALCO.
- [x] Segundo Teclado passa a receber a paleta ativa do tema; fundo, cartões, bordas, destaques, indicadores e botões usam as cores do tema selecionado.
- [ ] Validar todos os temas em execução no aparelho e revisar eventuais cores fixas remanescentes em outras telas/modais.


### Correção de compilação da tematização do Segundo Teclado — 26/12/2026

- [x] Build 635 falhou por ausência do import de `StageThemePalette` em `LiveStageUi.kt`; os erros seguintes eram consequências da referência de tipo não resolvida.
- [x] Adicionado o import explícito de `com.tmteclas.app.stage.StageThemePalette`.
- [x] Build 636 aprovado (run 51945846172), commit `4b10a9f4ead29fd61dadfcbe08cba66ce7c034c9`.
- [ ] Teste visual e funcional no aparelho continua pendente.

**Build com falha:** 635 — run 51945520870. **Correção compilada:** build 636.


### Tematização da tela Módulos / Faders — 26/12/2026

- [x] A tela Módulos / Faders recebe a mesma `StageThemePalette` ativa da tela PALCO, em vez de usar a paleta fixa `OledPalette`.
- [x] Cartões dos canais, cabeçalho OLED, MASTER e seletor de timbres usam cores derivadas do tema selecionado; removidos dois fundos fixos nessa tela.
- [x] Botão FECHAR do seletor de timbres recebe cores compatíveis com o tema.
- [x] Preservados callbacks, seleção de canal/timbre, volume, MASTER e controles dos faders.
- [x] Build 637 aprovado no run `51947063560`.
- [ ] Validar os 10 temas no aparelho.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.


### Tematização do painel TM Timbres — 26/12/2026

- [x] O painel TM Timbres recebe a paleta ativa dos 10 temas.
- [x] Cores fixas de fundo, cartões, botões, textos e estados de MIDI Learn são substituídas por cores da paleta.
- [x] Preservadas importação de arquivos/pastas, biblioteca e pastas de timbres, seleção de timbres, MIDI IN/OUT, Bank Select, Program Change, Pitch Bend, áudio e MIDI Learn.
- [x] Build 638 aprovado no run `51948547195`.
- [ ] Validar visualmente todos os temas no aparelho.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

## Correção do Sustain físico MIDI CC64 — 26/12/2026
- [x] Garantir que o pedal Sustain físico (CC64) seja processado mesmo quando o modo MIDI Learn estiver armado.
- [x] Aplicar CC64 aos oito canais principais (layers 0–7), sem alterar o Sustain independente do Segundo Teclado (layer 8) ou o preview (layer 9).
- [x] Build 639 aprovado no GitHub Actions: run `51949551179`, commit `1c4b5ec3e40951d34832f583371ea490eda089e2`.
- [ ] Testar no aparelho com pedal físico: pressionar (CC64 ≥ 64), soltar (CC64 < 64), acordes e notas sustentadas; verificar que o Segundo Teclado permanece independente.



### Tematização dos controles compartilhados — 26/12/2026

- [ ] Knobs: arco, corpo, contorno e rótulos usam a paleta ativa; o acento de cada canal continua respeitando seu estado.
- [ ] Faders verticais: trilho, marcas e puxador usam cores da paleta ativa; gestos e callback de volume preservados.
- [ ] Teclado principal e Segundo Teclado: fundo, teclas pretas, contornos e rótulos acompanham o tema, mantendo as teclas brancas com contraste legível.
- [ ] Menu Bar e painel de posição usam superfícies, bordas e acentos do tema ativo.
- [ ] Aguardar build verde; validar visualmente os 10 temas no aparelho.

**Arquivo:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.


### Correção de sintaxe da tematização compartilhada — 26/12/2026
- [x] Corrigidos os separadores Kotlin ausentes identificados no Build 642 em `LiveStageUi.kt` (Canvas, Brush e teclado preto).
- [x] Build 643 aprovado no GitHub Actions: run `51952769713`, commit `56f4a677a02df784498ac3f0bbc8143055e24fcb`.
- [ ] Testes visuais dos 10 temas no aparelho continuam pendentes.

### Tematização dos componentes compartilhados — 26/12/2026
- [x] Adicionada paleta de tema aos faders compartilhados e à faixa de canais; fundos, bordas, status e estados ON/OFF passam a usar as cores do tema recebido.
- [x] Adicionada paleta configurável ao teclado auxiliar e à moldura do palco, substituindo fundos e controles com cores fixas.
- [x] Propagada a paleta ao overlay de faders expandidos, mantendo os callbacks e gestos existentes.
- [ ] Build e validação visual em aparelho pendentes.

### Continuação da tematização — MASTER da faixa principal — 26/12/2026
- [x] Substituído o fundo fixo do cartão MASTER na faixa principal pela superfície elevada da paleta ativa (`palette.surfaceElevated`).
- [x] Mantidos o knob, leitura percentual, indicador de estado e callback de volume.
- [ ] Aguardar build verde desta alteração.
- [ ] Continuar a auditoria de cores fixas em componentes compartilhados, principalmente `StageChromeBundle.kt`, sem alterar gestos, áudio ou MIDI.
- [ ] Validar os 10 temas em aparelho; compilação não comprova teste visual.


### Continuação da auditoria visual — pós-build 645 — 26/12/2026

- [x] Build 645 aprovado no GitHub Actions (run 51955072582), commit `6f1568dda0e0b5786ecd29b74770729da6b94728`.
- [x] Revisados os componentes compartilhados de teclado e overlays: controles de oitava, estados pressionados, indicadores, painel de inspeção e botões do overlay de faders passam a usar a paleta recebida.
- [x] Mantido o contraste físico das teclas brancas e pretas do piano; apenas o estado pressionado e os elementos de interface acompanham os acentos/superfícies do tema.
- [ ] Compilar as alterações desta etapa.
- [ ] Validar visualmente os 10 temas no aparelho, em retrato e paisagem.
- [ ] Continuar a revisão de responsividade e de cores residuais nas telas efetivamente utilizadas.

**Arquivos:** `app/src/main/java/com/tmteclas/app/components/StageChromeBundle.kt` e `app/src/main/java/com/tmteclas/app/overlays/StageOverlaysBundle.kt`.


## Novos ajustes do Segundo Teclado — 26/12/2026

Status geral: 🟡 Pendente de implementação.

1. [x] **Acesso direto na tela PALCO:** botão “SEGUNDO TECLADO — ABRIR” adicionado diretamente à tela PALCO, abrindo o teclado independente sem exigir abrir o Menu Bar. Build 657 aprovado (run `51987583008`, commit `e09c3d74b3e6eae317288191538a5d6733f96fe0`).
2. [ ] **Controle RELEASE em tempo real:** incluir controle de release do envelope do layer 8, ajustável enquanto toca, com faixa/escala adequada e persistência da configuração. Investigar e implementar no motor de áudio (não simular apenas na interface); preservar Sustain e Pitch Bend independentes.
3. [x] **Posicionamento ajustável:** deslocamento horizontal e vertical por arraste na faixa “SEGURE E ARRASTE PARA MOVER”, com limites adaptados à tela e persistência da posição. Build 662 aprovado; teste visual/funcional no aparelho ainda pendente.
4. [ ] **Arrastar para tocar:** adicionar modo opcional de glide/legato por toque contínuo: ao deslizar o dedo pelas teclas, disparar Note On ao entrar em cada nova tecla e Note Off da nota anterior, inclusive ao cruzar teclas pretas/brancas; ao levantar/cancelar o gesto, liberar todas as notas ativas para evitar notas presas. Preservar o modo atual de toque individual e a independência do layer 8.

**Critérios de validação:** compilação GitHub Actions verde; testar no aparelho o acesso direto, RELEASE audível em tempo real, posicionamento fino em retrato/paisagem e arraste contínuo por teclas brancas/pretas, incluindo interrupção do gesto e ausência de notas presas. Não marcar testes físicos como concluídos sem confirmação do usuário. Não distribuir APK intermediário.


### Correções adicionais — Segundo Teclado e roteamento de áudio — 26/12/2026

- [ ] **Persistência do instrumento do Segundo Teclado:** salvar separadamente o identificador/caminho e o nome do timbre selecionado no layer 8; restaurar após reiniciar o aplicativo, sem usar automaticamente o primeiro item da biblioteca nem herdar o timbre do fader/canal principal. Validar arquivo ausente ou biblioteca alterada.
- [ ] **Troca de saída de áudio em tempo real:** permitir alternar entre alto-falante, fone e interface/placa externa sem reiniciar o aplicativo; implementar reconfiguração/reabertura segura do stream Oboe quando a rota/dispositivo mudar e tratar eventos de conexão/desconexão.
- [ ] **Prioridade para interface externa:** quando houver interface de áudio externa disponível e nenhuma escolha manual persistida pelo usuário estiver ativa, priorizá-la automaticamente. Quando o usuário selecionar manualmente outra saída, persistir essa preferência e respeitá-la até nova seleção; se a rota escolhida ficar indisponível, fazer fallback seguro e recuperar a preferência quando possível.
- [x] Build 647 aprovado no GitHub Actions (run 51961076470, commit bfa662abc30e62d83e9bb9bb6c3ab547ae692526).
- [ ] Testar persistência do timbre do layer 8 após encerramento forçado e reabertura; confirmar que os canais 0–7 permanecem independentes.
- [ ] Testar troca em tempo real entre alto-falante, fone e interface externa, conexão/desconexão da interface e preferência após reiniciar.
- [ ] Não marcar testes físicos como concluídos sem confirmação do usuário; não distribuir APK intermediário.

**Diagnóstico inicial:** SecondIndependentKeyboardModal inicializa selectedToneName/selectedToneFormat a partir de toneLibrary.firstOrNull() e executa onSelectIndependentTone(toneLibrary.firstOrNull()), o que pode sobrescrever a seleção anterior do layer 8. O estado salvo dos canais principais está em tmteclas_audio_session (slot_0 a slot_7), mas não foi localizado equivalente persistente para o layer 8. O método OboeAudioStream::start() abre o stream sem selecionar explicitamente um dispositivo e não há, no trecho auditado, lógica de reconfiguração dinâmica da rota; investigar os callbacks/eventos Android e a política de dispositivo antes de implementar.


## Implementação — Segundo Teclado (26/12/2026)

- [x] Build 648 aprovado no GitHub Actions (run 51964055544, commit 58eb522e456e80e4c6e8fce562c989e44d0da690).
- [x] Implementada a persistência do timbre do layer 8: salvar caminho, nome e formato; restaurar o instrumento escolhido sem herdar os canais 0–7 e sem selecionar o primeiro item da biblioteca. Build 649 aprovado (run 51964407765, commit `90adb435874e94771dbfa4884e47c2b168504c56`).
- [ ] Validar no aparelho a restauração após encerramento forçado/reabertura e o fallback quando o arquivo salvo não existir mais ou a biblioteca for alterada.
- [ ] Implementar seleção automática prioritária da interface de áudio externa e troca manual persistente de saída, com fallback/reconexão segura. Diagnóstico confirmado: Oboe aceita `setDeviceId()` com IDs de `AudioManager.getDevices(GET_DEVICES_OUTPUTS)`; o app ainda não seleciona deviceId nem observa `AudioDeviceCallback`. Antes da troca dinâmica, preservar SoundFonts: o `stop()` atual descarrega todos os loaders, então a reabertura do stream deve ser separada do descarregamento dos instrumentos.
- [ ] Implementar controle RELEASE em tempo real no motor de áudio.
- [ ] Implementar posição ajustável e modo glide/legato por arraste no Segundo Teclado.
- [ ] Testes físicos dos recursos acima continuam pendentes; build verde não equivale a teste em dispositivo.


### Preparação do motor para roteamento de áudio — 26/12/2026

- [x] Adicionado ao Oboe o parâmetro de dispositivo de saída (deviceId) e uma operação JNI para solicitar a troca sem reiniciar a Activity.
- [x] Separada a reabertura do stream do descarregamento definitivo dos SoundFonts; na troca de rota, os caminhos SF2 são mantidos e os timbres recarregados na taxa de amostragem do novo stream.
- [x] Antes da troca, as notas são liberadas e o estado de Sustain por layer é preservado.
- [ ] Compilar e revisar o comportamento do fallback para saída padrão quando o dispositivo solicitado não puder ser aberto.
- [ ] Integrar enumeração/eventos AudioDeviceCallback, prioridade automática USB e seleção manual persistente na interface.
- [ ] Testar em aparelho com alto-falante, fone e interface USB; build verde não substitui teste físico.

Arquivos alterados: OboeAudioStream.h, OboeAudioStream.cpp e jni_bridge.cpp.

## Diretriz confirmada pelo usuário — preservar áudio/MIDI e escopo do RELEASE (26/12/2026)

- [x] O usuário confirmou que a qualidade do som atual está ótima e que a parte MIDI também está funcionando bem.
- [x] Congelar como comportamento aprovado o áudio atual e o fluxo MIDI: não fazer refatorações, ajustes de ganho, latência, timbres, roteamento MIDI ou mudanças gerais no motor sem necessidade comprovada e autorização.
- [x] O controle RELEASE é exclusivo do Segundo Teclado (layer 8 / canal interno 09). Não aplicar RELEASE aos SOM 01–08, à pré-escuta (layer 9) ou ao MIDI externo.
- [ ] Ao implementar RELEASE, alterar somente o envelope/voz do layer 8, preservando a qualidade e o comportamento dos demais layers; validar que Sustain e Pitch Bend independentes continuam funcionando.
- [ ] Continuar as funções pendentes do Segundo Teclado (posição ajustável e glide/legato) sem alterar o teclado principal.
- [ ] O roteamento USB deve ser tratado como seleção de saída do dispositivo, preservando o processamento de áudio existente; qualquer falha de troca deve retornar com segurança à saída padrão.

**Regra de segurança:** nenhuma alteração deve reverter a branch para uma versão antiga, substituir arquivos inteiros por cópias antigas ou remover funcionalidades já registradas. Trabalhar sempre sobre o estado atual da branch melhorias/audio-midi-completo; main permanece intocada.


### Acesso direto ao Segundo Teclado — 26/12/2026

- [x] Botão “SEGUNDO TECLADO — ABRIR” incluído diretamente na tela PALCO, sem depender do Menu Bar.
- [x] Build 657 aprovado no GitHub Actions (run `51987583008`, commit `e09c3d74b3e6eae317288191538a5d6733f96fe0`); APK `TMTeclas-debug-apk` publicado como artifact `17927567516`.
- [ ] Validar no aparelho se o botão aparece corretamente e abre o Segundo Teclado.
- [ ] Continuam pendentes: RELEASE exclusivo do layer 8, posição ajustável e glide/legato por arraste.


### Posicionamento ajustável — build 662 — 26/12/2026

- [x] Corrigida a ordem de declaração dos limites de movimento horizontal e vertical, eliminando referências não resolvidas encontradas no build 661.
- [x] O piano do Segundo Teclado pode ser deslocado horizontal e verticalmente pela faixa dedicada de arraste; os gestos das teclas permanecem separados do gesto de posicionamento.
- [x] Posição salva nas preferências do Segundo Teclado (`position_x_dp` e `position_y_dp`) e limitada para manter as teclas acessíveis.
- [x] Build 662 aprovado no GitHub Actions: run `51994889897`, commit `9fd9c788f0ec283929f35e7ac8a22510df361351`.
- [x] Artefato `TMTeclas-debug-apk`, ID `17930705719`, SHA-256 `20020cee1d2d25b21624357c2ac8f82437becc9345efdff0d65d2bbfe48fef0a`.
- [ ] Validar no aparelho o arraste, os limites e a restauração da posição após fechar/reabrir, em retrato e paisagem.
- [ ] Glide/Legato por arraste continua pendente; implementar de forma opcional somente no Segundo Teclado, preservando o teclado principal.


### Glide/Legato por arraste — build 665 — 26/12/2026

- [x] Implementado modo de glide/legato por toque contínuo exclusivamente no Segundo Teclado (layer 8 / canal interno 09).
- [x] Ao deslizar entre teclas brancas e pretas, a nota anterior recebe Note Off antes do Note On da nova nota.
- [x] Ao levantar ou cancelar o gesto, a nota ativa é liberada para evitar nota presa.
- [x] O teclado principal mantém o comportamento de toque individual; áudio engine, timbres e roteamento MIDI não foram alterados.
- [x] Build 665 aprovado no GitHub Actions: run 51995745155, commit `abc33698e733b80b73c081151f4a6649caecfc04`.
- [x] Artefato `TMTeclas-debug-apk`, ID `17930212460`, tamanho 17.496.496 bytes, SHA-256 `553d4400b6d244ad6740c4e3c78e6f75c6b19574b574bd46699ff83989faf0f7`.
- [ ] Testar no aparelho o arraste contínuo entre teclas brancas/pretas, a transição Note Off/Note On e a liberação ao levantar/cancelar o toque.
- [ ] Testar em conjunto com o posicionamento ajustável, em retrato e paisagem.

**Status:** implementação e compilação concluídas; validação física ainda pendente. O build verde não comprova o comportamento no aparelho.


### Layout horizontal do PALCO — build 677 — 26/12/2026

- [x] Cabeçalho horizontal compacto com tema, status MIDI e ação PAUSA em uma linha.
- [x] Mixer dimensionado para apresentar os oito canais e MASTER no modo paisagem; MUTE com menor destaque visual que ON.
- [x] Controles de formato, teclas, altura e oitava organizados em uma linha no modo paisagem.
- [x] Teclado com maior altura inicial e divisor visual antes dos pads C3, E3, G3 e C4.
- [x] Preservada a rolagem horizontal dos canais no modo retrato.
- [x] Build 677 aprovado no GitHub Actions (run 51998791714, commit `cec5775402be1b9f14b3b73cca71ec7b9a795700`).
- [ ] Validar no aparelho em modo paisagem, diferentes larguras, orientação e escala de tela; confirmar que os canais, MASTER, controles, teclado e pads aparecem inteiros sem cortes.

### Atualização automática ao abrir o TMTeclas — 26/12/2026

- [x] Reutilizar consulta existente à última release do GitHub e comparação com o `versionCode` instalado.
- [x] Ao abrir o aplicativo, consultar atualizações automaticamente; se não houver versão nova, não exibir interrupção.
- [x] Se houver versão nova, apresentar diálogo com build disponível e opções “Instalar agora” e “Depois”.
- [x] Ao escolher instalar, baixar o APK e abrir o instalador oficial do Android; a instalação continua exigindo confirmação do usuário.
- [x] Build 679 aprovado no GitHub Actions (run 51999141422, commit `1fe62fe1861fde7eadf6e72c4b6264d9578d909e`); todas as etapas concluídas com sucesso, incluindo preparação e publicação da atualização pública.
- [x] Confirmado no código que `DirectApkUpdateButton()` é chamado dentro do `setContent` da `MainActivity`, iniciando a consulta automática na abertura da interface.
- [x] Artefato `TMTeclas-debug-apk`, ID `17931513742`, tamanho 17.501.541 bytes, SHA-256 `cc120e3a00aa03cba2f2f562aae26775c8e4b83849289714d512f3e550360cd2`.
- [ ] Validar no aparelho o fluxo completo: sem atualização, atualização disponível, adiar, baixar, permissão para instalar apps desconhecidos e substituição por cima mantendo dados.
- [ ] Tratar e validar erros de rede/download e retorno das configurações de instalação sem travar a abertura do sintetizador.

**Status:** implementação, compilação e publicação concluídas no build 679; teste físico e validação do fluxo de instalação ainda pendentes. A instalação silenciosa não é permitida pelo fluxo normal de APK do Android.


## Integração OLED Novation Launchkey MK4 — 26/12/2026

Pedido e implementação:
- [x] Identificar a porta USB MIDI DAW In/Out (priorizando o nome da porta e usando a segunda porta como fallback documentado) e reservar essa interface para controle/SysEx; notas, CC, Program Change e Pitch Bend continuam na interface MIDI convencional.
- [x] Reconhecer o cabeçalho SysEx regular `F0 00 20 29 02 14` e Mini `F0 00 20 29 02 13`.
- [x] Entrar no modo DAW ao conectar/ativar (`9F 0C 7F`) e sair ao encerrar/desconectar (`9F 0C 00`).
- [x] Criar helper OLED de duas linhas com debounce de 80 ms, atualização ao selecionar canal e mover fader; texto limitado a 16 caracteres, linha 1 com F1–F8 + separador + timbre/MUTE e linha 2 com volume/estado.
- [x] Configurar display estacionário (target 20h, arrangement 1), preencher Field 0/1, acionar o display e limpar ao encerrar.
- [x] Fallback seguro: ausência/falha da porta DAW ou envio SysEx desativa somente o OLED; o MIDI convencional e o áudio não são interrompidos.
- [x] Build 681 aprovado no GitHub Actions: run `52006950185`, commit `dc8375d34ed3fa26b04c18ef37840f600bcb2805`; todas as etapas concluídas com sucesso, incluindo publicação da release.
- [x] APK artifact `TMTeclas-debug-apk`, ID `17934937087`, tamanho 17.511.404 bytes.
- [x] Release pública `tmteclas-build-681`: https://github.com/Tiagoimpo/TMTeclas/releases/download/tmteclas-build-681/TMTeclas.apk
- [ ] Teste físico em Launchkey MK4 regular e Mini: confirmar porta DAW detectada, entrada/saída do modo DAW, atualização OLED ao trocar F1–F8 e mover fader, caracteres/limite de 16 posições, limpeza ao sair/desconectar e funcionamento normal de notas/CC.
- [ ] Testar fallback em controlador sem SysEx e confirmar que nenhuma falha do display interrompe o MIDI convencional.

**Arquivos:** `app/src/main/java/com/tmteclas/app/midi/MidiControllerManager.kt`, novo `app/src/main/java/com/tmteclas/app/midi/LaunchkeyMk4Display.kt`, `MainActivity.kt` e `PEDIDOS.md`.

**Status:** implementação e build 681 concluídos; release publicada. Validação física continua pendente. Build verde confirma compilação, não comunicação real com o Launchkey.


### Mini-visores OLED interativos por canal e expansão ao toque — build 687 — 26/12/2026

- [x] Criados visores compactos nos cabeçalhos dos oito canais, com identificação CH/F, ícone leve por categoria/nome do timbre, volume e estado ON/MUTE.
- [x] Painel ampliado ao tocar no visor, com troca de timbre/SF2, Mute, Solo com restauração do estado anterior, controles de Volume/Pan, atalho para FX e Fechar; toque fora fecha o painel.
- [x] Mesmo visor reutilizado na tela MÓDULOS/FADERS.
- [x] Indicador visual de atividade de nota conectado aos eventos MIDI e às notas disparadas pelos pads/teclado; sem processamento no caminho de áudio.
- [x] Qualquer movimento de fader seleciona o canal correspondente e atualiza o OLED externo; throttle de 80 ms durante o arraste, usando a porta DAW separada.
- [x] Motor Oboe/TinySoundFont e roteamento principal de notas/CC não foram modificados.
- [x] Build 687 aprovado no GitHub Actions: run `52008295386`, commit `747a48e5a8b4d0467ed46a1d2c990dba1e42c0da`; compilação, preparação, publicação da release e upload do APK concluídos.
- [x] APK artifact `TMTeclas-debug-apk`, ID `17935870344`, tamanho 17.530.405 bytes.
- [x] Release pública `tmteclas-build-687`: https://github.com/Tiagoimpo/TMTeclas/releases/download/tmteclas-build-687/TMTeclas.apk
- [ ] Testar no aparelho em paisagem: largura dos oito canais + MASTER, expansão/toque fora, controles de Volume/Pan/Mute/Solo/FX e atividade visual durante notas.
- [ ] Teste físico com Launchkey MK4 regular e Mini: confirmar atualização do OLED ao mover cada fader, debounce contínuo, entrada/saída DAW e ausência de impacto no áudio e no roteamento MIDI.
- [ ] Confirmar em uso real que nenhuma falha do display interrompe Oboe/TinySoundFont, notas, CC ou reprodução contínua.

**Status:** implementação e build 687 concluídos; validação física ainda pendente. Build verde comprova compilação e publicação, não teste no aparelho/controlador.


## Atualização manual e instalação direta do APK — build 690 — 26/12/2026

- [x] Adicionado ícone discreto de atualização na barra superior do PALCO, ao lado do status MIDI e PAUSA; reutiliza a mesma consulta de releases.
- [x] Mantida a verificação automática ao abrir o app; a busca manual apresenta “Verificando...”, informa quando já está na build mais recente ou abre o diálogo com comparação build atual → nova build.
- [x] Download com progresso real consultando DownloadManager, porcentagem e barra dentro do diálogo; a notificação permanece como apoio quando o app está em segundo plano.
- [x] Download cancelável e repetível; falhas de rede, tamanho, SHA-256 (digest da release) ou validação interna do APK exibem erro e permitem tentar novamente.
- [x] Ao concluir STATUS_SUCCESSFUL, validar pacote, versionCode, tamanho e SHA-256; abrir diretamente o instalador Android por FileProvider com FLAG_GRANT_READ_URI_PERMISSION.
- [x] Se faltar permissão de fontes desconhecidas, manter APK baixado, mostrar “Permitir instalação”, abrir as configurações específicas do app e retomar automaticamente o instalador ao voltar com a permissão concedida.
- [x] Preservados applicationId, assinatura, FileProvider, Oboe/TinySoundFont, MIDI, SF2, faders e demais recursos do palco.
- [x] Build 690 aprovado no GitHub Actions: run `52009317079`, commit `3ed46ebd04290c3c7f7238dab3b407de4670248f`; compilação, preparação, publicação da release e upload do APK concluídos.
- [x] Release pública `tmteclas-build-690`: https://github.com/Tiagoimpo/TMTeclas/releases/download/tmteclas-build-690/TMTeclas.apk
- [x] Artefato `TMTeclas-debug-apk`, ID `17935269339`.
- [ ] Testar no aparelho: busca manual sem atualização e com nova build; diálogo build atual → nova; progresso percentual, cancelamento, retry e falha de rede/hash; permissão desconhecida e abertura automática do instalador.
- [ ] Confirmar substituição por cima preservando dados e assinatura, e validar instalação real no Android.

**Status:** implementação e compilação concluídas no build 690; validação física no aparelho ainda pendente.


### Botão MOVER integrado aos controles do segundo teclado — 26/12/2026

- [x] Removido o controle separado de arraste; botão MOVER integrado à mesma faixa de controles (teclas, altura e oitava).
- [x] Um toque em MOVER ativa o modo de posicionamento; o usuário arrasta diretamente o teclado para a posição desejada.
- [x] Um segundo toque em CONCLUIR desativa o modo de movimento e devolve o teclado ao funcionamento normal para tocar notas.
- [x] Posição X/Y continua salva nas preferências do segundo teclado.
- [x] Aumentado o limite de deslocamento para permitir reposicionamento mais amplo sem alterar o mecanismo de áudio/MIDI.
- [ ] Validar no aparelho: ativar MOVER, arrastar o teclado em diferentes direções, tocar CONCLUIR e confirmar que as teclas voltam a disparar notas normalmente; confirmar persistência após fechar/abrir o app.

**Status:** alteração de interface e gesto implementada; aguardando build verde e teste físico.


## Auditoria de continuidade — build 692 — 26/12/2026

- [x] Branch confirmada: `melhorias/audio-midi-completo`; HEAD `7256d5cb7b68ecc4886d4991dae989a07873b732`.
- [x] Botão MOVER integrado aos controles do Segundo Teclado; modo de arraste ativado/desativado pelo próprio botão e posição persistida.
- [x] Build 692 aprovado no GitHub Actions: run `52013434414`, conclusão `success`.
- [x] Release pública `tmteclas-build-692`; APK `TMTeclas.apk`, SHA-256 `15e786b2d861e0a73f9b67763213e0e0e854472abb8db720d9cbd43fe53be874`.
- [ ] Teste físico do MOVER: arrastar em diferentes direções, concluir o modo, tocar notas e confirmar restauração da posição após reabrir.

### Conferência das pendências de áudio do Segundo Teclado

- [x] RELEASE já está ligado ao controle REL na interface, à chamada JNI `nativeSetSecondKeyboardRelease` e ao setter nativo `OboeAudioStream::setSecondKeyboardRelease`.
- [x] O setter aplica o tempo customizado somente ao SoundFont do layer 8 (`sfLoaders_[8]`) e a envoltória do sintetizador interno usa o tempo customizado somente quando `v.layer == 8`; demais layers mantêm o release padrão.
- [x] Sustain e Pitch Bend do Segundo Teclado continuam usando estado por layer; não foi necessária alteração no motor para esta auditoria.
- [ ] Teste físico do REL com Synth Lead interno e SoundFont, verificando valores AUTO e 0,05–5,00 s, Sustain e Pitch Bend; confirmar que SOM 01–08 e pré-escuta não mudam.
- [ ] Troca de saída de áudio: o backend Oboe já contém `setOutputDevice(deviceId)`, reabertura do stream e fallback para saída padrão; ainda não foi localizada integração Android completa para enumerar dispositivos, observar conexão/desconexão e oferecer seleção manual persistente na interface.
- [ ] Implementar e testar a enumeração/seleção de saída Android e os eventos de conexão/desconexão, preservando os SoundFonts e o áudio atual. Não alterar ganho, latência, timbres ou roteamento MIDI.

**Status geral:** build 692 aprovado e publicado. Os itens que exigem aparelho, interface USB ou controlador MIDI físico continuam pendentes. Build verde comprova compilação/publicação, não validação em hardware.


## Reorganização vertical do PALCO — teclado acima do mixer — 26/12/2026

- [x] Ordem vertical ajustada: faixa superior; teclado principal C3–C6; controles de formato/oitavas/altura; faixa “SEGUNDO TECLADO — ABRIR”; mixer de canais e MASTER.
- [x] Removidos por completo os pads rápidos C3, E3, G3 e C4 e o divisor/espaço reservado abaixo do teclado.
- [x] Altura inicial do teclado principal ampliada para 168 dp; quantidade de teclas, alcance, rótulos de oitava e callbacks Note On/Off preservados.
- [x] Mixer reorganizado para caber na largura disponível sem rolagem horizontal: cartões dos canais dividem o espaço igualmente e MASTER mantém largura compacta; faders usam trilha adaptada ao cartão.
- [x] Mantidos estados ON/MUTE, volumes, mini-visores OLED, controles do Segundo Teclado, barra superior, MIDI/Launchkey MK4 e motor Oboe/TinySoundFont sem alterações de lógica.
- [ ] Validar em aparelho, retrato e paisagem, que todos os canais e MASTER aparecem completos, teclado é confortável para tocar e controles/segundo teclado não se sobrepõem nem são cortados.
- [ ] Confirmar fisicamente notas, volumes/ON/MUTE, MIDI Launchkey MK4 e áudio Oboe/TinySoundFont após a reorganização.

**Status:** código reorganizado; aguardando compilação verde e validação física. Build verde não substitui teste no aparelho.


## Seleção de saída de áudio Android — 26/12/2026

- [x] Conectada a seleção de saída da interface ao JNI `AudioBridge.nativeSetOutputDevice` e ao método Oboe `setOutputDevice` já existente.
- [x] Enumeração das saídas Android: padrão do sistema, alto-falante, auricular, fone/headset, USB, Bluetooth e HDMI quando disponíveis.
- [x] Preferência persistida por identidade estável (tipo, nome e endereço quando disponível), sem depender exclusivamente do ID efêmero do Android.
- [x] Registro de `AudioDeviceCallback` para atualizar a lista em conexão/desconexão; se a saída escolhida desaparecer, retorna à saída padrão do sistema.
- [x] Status da rota exibido na seção ÁUDIO; falha de abertura mantém o fallback padrão implementado no Oboe.
- [x] Alterações limitadas à enumeração/seleção de saída e integração JNI/Kotlin; sem alterações em ganho, latência, timbres, faders ou roteamento MIDI.
- [ ] Confirmar compilação Android e testar fisicamente alto-falante, fone, interface USB, desconexão durante reprodução e reconexão; verificar que SF2 e notas continuam após a troca.

**Status:** integração Android/JNI implementada; aguardando build verde e teste físico em dispositivos de áudio.

## Refinamento visual do painel Segundo Teclado independente — 26/12/2026

- [x] Cartão do modal centralizado com margens uniformes, fundo externo escurecido e cartão interno opaco; botão X permanece no cabeçalho.
- [x] Faixa de cabeçalho e ações preservada em linhas compactas sem quebra de botões, com rolagem horizontal quando necessário.
- [x] Rótulos curtos VOLUME e RELEASE adicionados abaixo dos knobs superiores.
- [x] SUSTAIN e BEND (- / 0 / +) mantidos em uma única barra, com altura/padding reduzidos.
- [x] Altura visual das teclas reduzida em 10 dp, sem alterar os valores de preferência persistidos, os rótulos das oitavas ou os callbacks de toque.
- [x] Nenhuma alteração realizada em Oboe, TinySoundFont, JNI de áudio ou roteamento MIDI; estados independentes e bloqueio de MIDI externo preservados.
- [ ] Confirmar build verde e testar no aparelho: enquadramento, X, escolha/importação de timbre, botões de formato/LED, knobs, Sustain, Bend, rótulos C3–B3 e toque responsivo.

**Status:** interface alterada no commit `fbba40c`; build 698 em fila. Ainda não marcar como concluído até build verde e validação física.


## Redesign compacto do pop-up expandido de canal — 26/12/2026

- [x] Cartão flutuante centralizado e compacto, com largura limitada, fundo escuro opaco e borda sutil.
- [x] Cabeçalho com ícone do instrumento, identificação F/CH, nome do timbre, estado ON/MUTE/nota ativa e botão X.
- [x] VOLUME e PAN redesenhados como trilhos finos de 7 dp, thumb circular e valores alinhados à direita dos rótulos.
- [x] PAN com centro visível e preenchimento simétrico a partir de 0, sem marcador vertical atravessando o trilho.
- [x] Ações reorganizadas em duas linhas: Trocar timbre / Mute / Solo; FX / Fechar. MUTE ativo recebe destaque verde/ciano; demais chips permanecem em tons escuros.
- [x] Alteração limitada à interface Compose em `ChannelOledComponents.kt`; nenhum código de Oboe, TinySoundFont, JNI de áudio ou roteamento MIDI/Launchkey MK4 alterado.
- [ ] Confirmar build verde e validar no aparelho: tamanho em retrato/paisagem, toque preciso nos trilhos, PAN central/esquerda/direita, MUTE, SOLO, troca de timbre e FX.
- [ ] O componente recebe callback de SOLO, mas não recebe o estado atual de SOLO; manter o chip neutro até existir estado confiável disponível, sem simular indicação ativa.

**Status:** interface atualizada no commit `50abec8`; aguardando build verde e validação física.


## Pacote UI de palco, Arranger Gospel e Launchkey MK4 — 26/12/2026

### Preservação obrigatória
- [x] Trabalho mantido na branch `melhorias/audio-midi-completo`.
- [x] Não alterar callback de áudio Oboe/TinySoundFont, JNI de áudio, roteamento de notas/CC nem estabilidade do Launchkey MK4.
- [x] Reutilizar a porta DAW/SysEx e o atual FileProvider/ApkUpdater em vez de criar rotas duplicadas.

### UI de palco e mixer
- [ ] Consolidar visual escuro premium com compatibilidade Clássico, Arredondado e LED Palco.
- [ ] Barra superior compacta de uma linha com temas, status MIDI, busca manual de atualização e PAUSA.
- [ ] Ajustar a ordem e o encaixe horizontal do palco: teclado C3–C6, controles, Segundo Teclado, mixer 8 canais + MASTER.
- [ ] Finalizar modal Segundo Teclado compacto com X, knobs legendados e SUSTAIN/BEND em linha.
- [ ] Mini-OLEDs em cada fader/módulo com canal, timbre, ON/MUTE, volume e atividade; adicionar assets locais leves por família de instrumento.
- [x] Pop-up de canal compacto com barras finas VOLUME/PAN, centro de PAN e chips de ação (commit `50abec8`).
- [ ] Integrar estado real de SOLO ao chip e manter fechamento rápido após ação.

### Arranger Gospel Atual
- [x] Criado núcleo Kotlin isolado com detector de acordes, zona/canal configurável, grace period de notas soltas, tríades/tétrades, suspensões e identificação de inversões comuns.
- [x] Criados modelos de estilos Gospel, seções Intro/Main A/Main B/Fill/Break/Ending, relógio BPM/compasso e geração de eventos de bateria/baixo/pad fora do callback Oboe.
- [ ] Integrar ChordDetector à entrada MIDI da zona de acordes sem interferir no roteamento existente.
- [ ] Criar UI de BPM/tap tempo, fórmula 4/4 e 6/8, contador e controles de seção.
- [ ] Implementar scheduler de eventos em dispatcher/thread de controle com cancelamento seguro, look-ahead e entrega à engine sem trabalho no callback de áudio.
- [ ] Integrar bateria, baixo e pad a canais SF2 independentes do mixer, com mute/volume e fallback seguro.
- [ ] Adicionar patterns musicais completos por estilo, fills automáticos de 4/8 compassos, humanização e testes de timing.

### Launchkey MK4 OLED
- [x] Base existente usa porta DAW separada e cabeçalho SysEx 02 14h/02 13h com debounce de 80 ms.
- [ ] Completar ciclo DAW ao ativar/desativar palco, desconexão e limpeza de display.
- [ ] Adicionar resumos de arranger/acorde/oitava e garantir falha silenciosa quando SysEx não for aceito.
- [ ] Validar modelos Regular e Mini fisicamente.

### Atualização direta
- [x] Manifesto FileProvider e infraestrutura ApkUpdater já existem.
- [ ] Validar progresso real, erros/timeout/cancelamento e abertura automática do instalador com atalho de permissão.
- [ ] Garantir que nenhum erro deixe diálogo preso em “Baixando...”.

### Validação
- [ ] Compilação Android verde no GitHub Actions.
- [ ] Teste físico de áudio, SF2, MIDI/CC, Launchkey MK4, orientação horizontal, atualização e arranger por tempo prolongado.
- [ ] Só marcar o pacote como concluído após todos os itens integrados, build verde e teste físico.

**Status:** base do núcleo do Arranger criada nos commits `a858d69` e `637ae62`; integração com UI/MIDI/engine e validação ainda pendentes.


## Visor circular e fader no pop-up expandido de canal — 26/12/2026

- [x] Redesenhado o cartão com visor circular metálico/escuro, arco de nível proporcional ao volume e indicador de atividade.
- [x] Visor apresenta ícone ilustrativo do instrumento, CH/F, nome curto do timbre e estado ON/MUTE.
- [x] Botão X discreto no cabeçalho superior direito.
- [x] Removida a barra horizontal de volume anterior; agora existe somente um fader vertical compacto com trilho escuro, thumb nítido e valor percentual.
- [x] PAN compacto com centro zero e preenchimento simétrico.
- [x] Ações compactas TROCAR TIMBRE, MUTE/LIGAR, SOLO, FX e FECHAR, com destaque apenas no MUTE ativo.
- [x] Alteração limitada à UI Compose em `ChannelOledComponents.kt`; áudio Oboe/TinySoundFont e roteamento MIDI/CC do Launchkey MK4 não foram alterados.
- [ ] Confirmar build verde e testar visual, fader, PAN, ações, abertura/fechamento e desempenho em palco no aparelho.

**Status:** interface salva no commit `8a97bf7`; aguardando build verde e validação física.


## Correção de compilação do pop-up circular de canal — 26/12/2026

- [x] Diagnóstico do build 708 (run `52022744778`): falha Kotlin em `ChannelOledComponents.kt:21`, causada pela importação direta de `RowColumnParentData?.weight`, que é interna no Compose.
- [x] Removida somente a importação inválida; chamadas `weight()` permanecem dentro dos escopos Row/Column, sem alterar o layout ou o comportamento do pop-up.
- [ ] Aguardar build Debug APK verde da correção e validar visual/interações do pop-up no aparelho.

**Status:** correção enviada no commit `151cc700567915aa6583251ae0f3b5a13cad9118`; build disparado automaticamente. Não considerar concluído até build verde e validação física.


## Correção de compilação do núcleo Arranger Gospel — 26/12/2026

- [x] Diagnóstico do build 710 (run `52024077172`): conflito de assinatura JVM em `GospelArrangerEngine.kt`, pois a propriedade mutável `style` gerava `setStyle(GospelStyle)` e colidia com o método explícito de mesmo nome.
- [x] Substituída a propriedade pública mutável por estado interno `currentStyle` e getter somente leitura `style`; o método `setStyle(value)` continua sendo a entrada de alteração e atualiza o BPM padrão.
- [ ] Confirmar build Debug APK verde após a correção.

**Status:** correção enviada no commit `0bfc06f4ae261c4701dac4eb32de25be0881f04e`; aguardando GitHub Actions. A integração funcional do Arranger e a validação física continuam pendentes.


## Redesign Palco OLED Faders na tela principal — 26/12/2026

- [x] Paleta padrão Console Digital ajustada para grafite #14191E, cartões chumbo #1E242B, ciano #25B8E6 e verde #19C37D.
- [x] Mini-visores de canal usam a paleta do palco, exibem instrumento, percentagem e estado ON/MUTE mesmo quando o canal está silenciado.
- [x] Estado real de SOLO propagado da Activity até o cartão de controlo; chip SOLO destaca apenas o canal isolado.
- [x] Cartão de controlo do canal reduzido, com dial compacto, fader vertical, PAN e ações, mantendo o teclado/mixer visíveis ao redor.
- [x] Alterações limitadas à UI Compose e ao estado visual já existente; Oboe/TinySoundFont, JNI de áudio e roteamento MIDI/CC do Launchkey MK4 preservados.
- [ ] Confirmar build verde no GitHub Actions.
- [ ] Teste físico em retrato/paisagem: teclado largo, 8 canais + MASTER sem cortes, mini-visores, faders, cartão compacto, MUTE/SOLO e legibilidade sob iluminação de palco.
- [ ] Teste prolongado com Launchkey MK4: notas, CC, OLED externo, faders e estabilidade de áudio sem interrupções.

**Status:** implementação visual enviada para compilação; teste físico de palco e controlador ainda pendente. A fonte Inter deverá ser validada/disponibilizada como asset local; a interface mantém a tipografia sans-serif do sistema até essa inclusão.


### Correção do build 717 — dial compacto OLED — 26/12/2026

- [x] Identificada a falha Kotlin: o parâmetro `size` do dial ocultava `DrawScope.size` usado pelo Canvas.
- [x] Renomeado o parâmetro para `dialSize` e atualizada a chamada do dial compacto.
- [ ] Reexecutar build e confirmar compilação verde.
- [ ] Após build verde, validar visualmente o layout e o controlador físico.


### Validação do redesign Palco OLED — build 720 — 26/12/2026

- [x] Build Debug APK aprovado no GitHub Actions: run `52025698449` (run 720), commit-base `915551812e09ecb71831c3a2eed7829c72822b75`.
- [x] Configuração Android SDK/NDK, Java 17 e Gradle 8.9 concluídas; compilação Debug APK, preparação da atualização pública, publicação da release e upload do artefato concluídos com sucesso.
- [x] Correção do dial compacto OLED (`size` para `dialSize`) validada pela compilação.
- [ ] Adicionar a família tipográfica Inter como asset local e aplicar pesos adequados à interface; a tentativa de localizar o binário oficial ainda não foi concluída, portanto o app permanece com sans-serif do sistema.
- [ ] Teste físico em retrato/paisagem, 8 canais + MASTER, teclado, mini-visores, faders, MUTE/SOLO, legibilidade, Launchkey MK4 e estabilidade de áudio.

**Status:** redesign Palco OLED compilado e publicado no build 720. A fonte Inter e os testes físicos continuam pendentes; build verde não substitui validação no aparelho/controlador.

## Cartão expandido OLED e microanimações de palco — 26/12/2026

- [x] Cartão expandido usa grafite/chumbo do tema Palco OLED, bordas discretas e acentos verde/ciano.
- [x] Visor circular mantém identificação CH/F, timbre, ícone do instrumento e estado ON/MUTE; anel de nível suavizado e pulso visual quando há nota ativa.
- [x] Fader vertical ampliado com cap metálico único, escala em dB e brilho proporcional ao valor de volume; sem knob duplicado.
- [x] PAN com indicador suavizado, centro zero e acento ciano.
- [x] Ações reorganizadas em uma linha: TIMBRE / BIBLIOTECA, MUTE, SOLO e FX; X permanece no cabeçalho.
- [x] Microanimações implementadas na camada Compose/UI; nenhuma rotina foi adicionada ao callback Oboe, à geração de padrões ou ao roteamento MIDI.
- [x] Build Debug APK 727 aprovado no GitHub Actions: run `52027344707`, SHA `838a1c1af2d77e190f9e7e8b800948872d4ed987`; compilação, preparação da atualização pública, publicação da release e upload do artefato concluídos com sucesso.
- [ ] Adicionar e aplicar assets locais da fonte Inter; até isso ser feito, a tela mantém a tipografia sans-serif do sistema.
- [ ] Conectar um estado real de FX por canal para destacar o chip quando o efeito estiver ativo; a estrutura atual expõe a abertura da tela de FX, mas não informa um estado FX individual por canal.
- [ ] Testar no aparelho: pulso durante notas, resposta do fader, PAN, leitura da escala dB, MUTE/SOLO/FX e estabilidade de áudio/MIDI com Launchkey MK4.

**Status:** implementação visual compilada e publicada no build 727. Oboe/TinySoundFont e roteamento MIDI foram preservados; fonte Inter, estado individual de FX e validação física continuam pendentes.


## Pedido 009 — Refatorar modal do Segundo Teclado — 27/12/2026

- [x] Cabeçalho reorganizado: selo **INDEPENDENTE (SEM MIDI)** e timbre ativo à esquerda; botão destacado **Abrir Timbre** e botão **X** à direita.
- [x] Ações secundárias agrupadas no menu **Importar / Temas...**: importar arquivo, importar pasta, formatos visuais do teclado e modo MOVER/CONCLUIR.
- [x] Controles VOL, REL, SUSTAIN e BEND (− / 0 / +) alinhados em uma única linha com larguras proporcionais, sem rolagem horizontal.
- [x] Teclado reduzido ao alcance de uma oitava branca C3–B3; controles inferiores reunidos em uma única barra: −1 OIT, +1 OIT, TRANSPOSE (−/+) e FIXAR NOTA.
- [x] FIXAR NOTA mantém a última nota pressionada até desativar o recurso ou selecionar outra nota; Note Off não libera acidentalmente uma nota travada após mudança de transposição. Estado e transposição salvos nas preferências.
- [x] Alterações limitadas à interface e ao estado local do modal em `LiveStageUi.kt`; sem alteração no motor Oboe/TinySoundFont, JNI de áudio ou roteamento MIDI/Launchkey MK4.
- [ ] Confirmar build verde no GitHub Actions após os commits `67882b0e2f3a7fde98507dd1658522fe0df68a50`, `5acf200ccaf14f2069858337f50e9dba2887c859` e `1596d46989e4f1f31f51c1a3ba477ecfc8f4f5a9`.
- [ ] Validar no aparelho: enquadramento em retrato/paisagem, Abrir Timbre, menu Importar / Temas, knobs, sustain, bend, oitavas, transpose, FIXAR NOTA e notas C3–B3.
- [ ] Testar simultaneamente o Segundo Teclado, os oito canais principais e o Novation Launchkey MK4; confirmar áudio estável e que o segundo teclado continua sem receber MIDI externo.

**Status:** refatoração enviada à branch `melhorias/audio-midi-completo`; aguardando build verde e validação física. Não marcar como concluído antes dessas verificações.

## Pedido 010 — Knobs rotativos LED nos canais CH 1–CH 8 — 27/12/2026

- [x] Substituído o fader vertical dos oito canais da tela principal por knob rotativo estilo workstation, com topo mate grafite e sem acabamento metálico escovado.
- [x] Anel LED verde #19C37D acompanha o volume nos canais ON; canais MUTE exibem anel discreto/apagado.
- [x] Indicador central ciano #25B8E6, fundo grafite e cartões existentes preservados.
- [x] Mantidos teclado superior, mini-visores OLED com instrumento/percentagem, botões ON/MUTE, coluna MASTER e atalho 2º.
- [x] Arraste rotativo processado na UI com emissão de atualização limitada a aproximadamente 16 ms; nenhuma rotina de controle foi movida para a thread de áudio.
- [x] Alteração limitada à UI em `LiveStageUi.kt`; callbacks existentes de volume por canal continuam alimentando Oboe/TinySoundFont e MIDI/CC do Launchkey MK4. Nenhuma alteração no motor de áudio, arranger ou protocolo SysEx.
- [ ] Confirmar compilação Debug APK verde no GitHub Actions.
- [ ] Testar no aparelho: precisão/suavidade dos knobs, leitura percentual, estados ON/MUTE, ausência de cortes laterais em retrato/paisagem e resposta simultânea do OLED Launchkey MK4.
- [ ] Teste prolongado de notas/sustain, arranger Gospel Atual, SysEx e estabilidade de áudio ao movimentar vários knobs.

**Status:** primeira compilação (run `52031729590`) falhou porque a função `VerticalConsoleFader`, ainda usada na tela Módulos/Faders, havia sido removida junto da refatoração. A função foi restaurada sem alterar os knobs da tela principal. Correção enviada nos commits `06f6e3185784eeec39a1ec3553fa31602b8cdb42` e `b3f2817aeca1b75b7c2a524933ae08a4fed50826`; nova compilação run `52032216477` está pendente. Validação física continua pendente.



## Pedido 011 — Integração do Arranger Gospel Atual — 26/12/2026

### Auditoria inicial

- [x] Localizado o motor Kotlin existente em `app/src/main/java/com/tmteclas/app/arranger/GospelArrangerEngine.kt`.
- [x] Confirmado que o motor já contém detector de acordes, cinco estilos, relógio musical, geração de eventos de baixo, bateria e PAD, além de viradas automáticas a cada 4 ou 8 compassos.
- [x] Confirmado que o motor ainda não está conectado aos callbacks MIDI/teclado nem ao áudio Oboe/TinySoundFont.
- [x] Mapeamento dos canais atuais: layers 0–7 são os oito canais principais; layer 8 é o Segundo Teclado; layer 9 é a pré-escuta.
- [x] Identificada a limitação atual do motor nativo: `kMaxLayers = 10`, portanto não existem canais livres para baixo, bateria e PAD sem expandir a alocação nativa.
- [ ] Definir e implementar três layers internos dedicados ao Arranger (baixo, bateria e PAD), preservando integralmente os índices 0–9 e os fluxos MIDI atuais.
- [ ] Implementar scheduler musical em dispatcher/thread de controle, nunca no callback de tempo real do Oboe; tratar BPM, compasso, subdivisão, Note On/Off e parada sem notas presas.
- [ ] Ligar a detecção de acordes à entrada do teclado principal e MIDI IN, respeitando a zona/canal configurados e evitando que notas de acompanhamento sejam detectadas como acordes.
- [ ] Implementar baixo monofônico com glide/portamento real, presets Finger, Slap, Acústico/Upright e Synth, tempo de glide ajustável, volume próprio e timbre SF2 independente.
- [ ] Implementar bateria com padrões por estilo, velocity humanizada, viradas a cada 4 ou 8 compassos e timbre/banco de bateria independente.
- [ ] Implementar PAD harmônico independente, seguindo acorde e inversões conforme configuração.
- [ ] Disponibilizar controles de iniciar/parar, estilo, BPM, seção, virada automática, volumes, mute, timbres e configuração dos canais do Arranger.
- [ ] Persistir configurações e timbres do Arranger sem sobrescrever preferências dos canais 0–9.
- [ ] Build Debug APK verde no GitHub Actions.
- [ ] Validar no aparelho o som, troca de acordes, glide do baixo, viradas, volumes/mutes e coexistência com os oito canais, Segundo Teclado e MIDI físico.

**Arquivos auditados:** `GospelArrangerEngine.kt`, `MainActivity.kt`, `EngineCore.h/.cpp`, `OboeAudioStream.h/.cpp`, `jni_bridge.cpp` e `VoiceManager.h`.

**Primeiro passo de implementação:** canais internos 10 (baixo), 11 (bateria) e 12 (PAD) reservados em `EngineCore.h`, elevando `kMaxLayers` de 10 para 13. `OboeAudioStream` inicializa esses três canais desativados, com volume próprio inicial, sem alterar os índices 0–9. Commits: `d280161f96dba523f69d78029ff9929ddb638f2a` e `54907de84538734fb1d5af24de67cc115b363b31`. Build GitHub Actions run `52034642377` (run 746) está pendente; nenhum checklist de implementação foi marcado como concluído.

**Regra de segurança:** não modificar o comportamento aprovado dos layers 0–9, o roteamento MIDI externo ou a qualidade atual do áudio. Novos canais devem ser aditivos e isolados. A geração de padrões e o agendamento ficam fora do callback de áudio. Nenhum item de implementação será marcado como concluído antes do commit e build verde; testes físicos permanecem pendentes até confirmação do usuário.


## Pedido 011 — Arranjador Inteligente: primeira integração

**Implementado nesta etapa**
- Canais internos exclusivos ampliados para seis pistas sem alterar os canais 0–9: baixo 10, bateria 11, PAD 12, Guitar/Arp 13, Keys 14 e Percussão 15. kMaxLayers=16.
- Pistas começam silenciadas; volume, mute, caminho SF2 e banco/programa são independentes. A carga de SF2 é feita em Dispatchers.IO, nunca na callback Oboe.
- IntelligentChordDetector: zona MIDI, janela de liberação, acordes maiores/menores/suspensos/diminutos/aumentados, inversões, acordes com sétima e extensões 6/add9/add11/9/11/13; Bass Lock mantém a nota mais grave como baixo.
- Geração por estilo para baixo, bateria, PAD, Guitar/Arp, Keys e percussão; variações de velocity, viradas, seções e transição por compassos.
- Scheduler Kotlin executa em coroutine/worker, fora da callback Oboe; envia notas ao áudio nativo e MIDI OUT nos canais 11–16. OLED Launchkey recebe estilo, acorde e compasso com o atualizador existente.
- Menu PALCO > ARRANJADOR com Play/Stop, BPM, Tap Tempo, Bass Lock, seleção de estilo e seção, volume/mute e seleção de timbre SF2 por pista.
- Editor por seção com compassos, densidade, swing, kit e preset de baixo; salvar, duplicar, renomear, importar e exportar pacote JSON .tmarranger.json.

**Arquivos alterados**
- app/src/main/cpp/core/EngineCore.h
- app/src/main/cpp/audio/OboeAudioStream.h
- app/src/main/java/com/tmteclas/app/arranger/GospelArrangerEngine.kt
- app/src/main/java/com/tmteclas/app/arranger/ArrangerStudio.kt
- app/src/main/java/com/tmteclas/app/MainActivity.kt
- app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt

**Limitações ainda pendentes de validação**
- O banco SF2 de cada pista deve ser atribuído no painel; sem timbre atribuído a pista permanece sem som.
- Testar em Launchkey MK4 físico, incluindo os canais 11–16, CC7/CC11/CC80 e atualização OLED.
- Confirmar sincronismo de seções, Tap Tempo, áudio simultâneo e ausência de glitches em aparelhos reais.
- Portamento/glide contínuo do baixo e fallback dedicado de bateria acústica ainda precisam de implementação/validação específica.
- Nenhum teste físico foi presumido.

**Commits desta etapa:** 7b3b815, 86d394c, d36a40b, 748c56f, 0cab604, 6d418f2, 23e8057, 05c4105, 7c8a887, e9d646a.


## Continuação do Pedido 011 — Bateria e grade musical — 27/12/2026

### Auditoria e correções enviadas
- [x] Confirmado o repositório correto: `Tiagoimpo/TMTeclas`, branch `melhorias/audio-midi-completo`; não confundir com o projeto separado `TECLAS-TM`.
- [x] Auditoria identificou erro de duração no 6/8: o gerador e o scheduler usavam 24 passos de semicolcheia, fazendo o compasso durar o dobro. A grade foi corrigida para 12 passos (duas semicolcheias por cada uma das seis colcheias), mantendo 16 passos no 4/4.
- [x] Refeitos os grooves de bateria por estilo (Worship 4/4, Pop Worship, Black Gospel, Pentecostal e Worship 6/8), com bumbo, caixa, aro, chimbal fechado/aberto, ride e variações de velocity.
- [x] Viradas FILL/FILL_IN/ENDING passaram a usar sequência de tons/caixa nos últimos passos do compasso e crash de fechamento.
- [x] Ajustados baixo, keys, pad, arpejo e percussão auxiliar à grade de 12 passos no 6/8; BREAK deixa de disparar bateria contínua e baixo.
- [x] Scheduler da Activity alinhado à nova grade 6/8; os canais 0–9, motor Oboe/TinySoundFont e roteamento MIDI existente não foram alterados por estas mudanças.

### Commits desta etapa
- Motor e padrões: `6a789b565eca83be0d67295f17289b615f7abb3b`.
- Scheduler 6/8: `368470d2cd8301245e1cf3ae058fbecaa28e765a`.
- Ajuste BREAK/grade do arpejo: `a confirmar após retorno do GitHub`.


- [x] Corrigido o encerramento das notas do Arranger: cada nota agendada agora tem liberação em `finally`, e o scheduler libera notas ainda ativas quando STOP, troca de estilo/BPM ou cancelamento interrompe a execução.
- Commit da proteção contra notas presas: `b8712c4b80b1d2ec25f2a4d6b618636e1ade0f62`.
- [x] O scheduler agora aplica ao motor a configuração de virada de 4 ou 8 compassos do editor, evitando que o padrão automático fique sempre preso ao padrão interno de 4 compassos.
- Commit da sincronização do intervalo de virada: `a4734a1c8eddad7b44dd65865ae1b5793b060b2a`.

### Validação pendente
- [x] Build Debug APK verde confirmado no GitHub Actions: run 52041116922 (build #772), SHA `8bf7377d3425c3c770ff1454c511a1b185f64136`; compilação, preparação da atualização pública, publicação da release e upload do APK concluídos.
- [ ] Auditar duração real de notas, cancelamento/parada e prevenção de notas presas na troca de seção ou STOP.
- [ ] Validar no aparelho o groove 4/4 e 6/8, fills, timbres SF2 de bateria, MIDI OUT nos canais do arranger e estabilidade junto aos oito canais principais.

**Status:** build #772 verde; implementação compilada e publicada. A bateria/arranjador ainda não está concluída: faltam auditoria funcional detalhada e validação física no aparelho/controlador.

## Pedido 012 — Refatorar modal PALCO OLED • CANAL X — 27/12/2026

- [x] Reorganizado o modal em cartão OLED escuro, com backdrop preto semitransparente e clique fora para fechar.
- [x] Cartão centralizado, largura limitada a 420dp (90% da largura disponível), margens simétricas, cantos de 22dp e altura máxima de 620dp com rolagem interna para telas menores.
- [x] Cabeçalho compacto com "PALCO OLED • CANAL X" à esquerda e botão X à direita.
- [x] Identidade do canal em coluna centralizada: dial/ícone, nome do timbre e metadados "CH X • F X • ON/MUTE".
- [x] Volume vertical: rótulo central, escala dB ao lado do trilho, fader vertical ampliado e leitura percentual/dB abaixo.
- [x] PAN abaixo do volume, com rótulo e valor alinhados no topo, slider horizontal e marcador central.
- [x] Ações em grade 2×2: TIMBRE / BIBLIOTECA e MUTE na primeira linha; SOLO e FX na segunda, com alturas uniformes e destaque dos estados ativos.
- [x] Alteração limitada à UI Compose em `ChannelOledComponents.kt`; motor Oboe/TinySoundFont, JNI, processamento de áudio, MIDI IN/OUT, CC e integração do Novation Launchkey MK4 preservados.
- [ ] Confirmar build Debug APK verde no GitHub Actions após os commits `5f32e5f966d968736a37c6b0bb07a47db5db932e` e `26718aed7989e99a5bbe6801756220e577c4ca20`.
- [ ] Validar em aparelho retrato e paisagem: centralização, clique fora, X, rolagem em telas baixas, precisão do fader, leitura dB, PAN, ações e estado visual.
- [ ] Testar em sessão ao vivo com Launchkey MK4, verificando resposta de áudio/MIDI e ausência de glitches ao operar fader/PAN e ações.

**Status:** refatoração visual enviada; aguardando compilação verde e validação física. Não marcar como concluído antes dessas verificações.


## Pedido 013 — Tela de performance limpa e navegação no Home — 27/12/2026

### Requisitos
- Remover a barra superior de navegação e a sub-barra com TEMAS, status MIDI, atualização e PAUSA.
- Manter no palco principal somente o piano, os oito canais CH 1–CH 8 com knobs e a coluna MASTER.
- Concentrar no painel Home: MÓDULOS, PALCO, TIMBRES, MIDI, FADERS, 2º TECLADO, VS, CIFRAS, PANIC, AJUSTES, ARRANJADOR, TEMAS, status MIDI, atualização e PAUSA.
- Posicionar o gatilho Home na coluna MASTER, abaixo do knob/indicador e junto ao atalho do 2º teclado, com estado visual ativo e sem sobreposição.
- Preservar áudio, roteamento MIDI, volume dos oito canais, MUTE/ON e comportamento do MASTER.

### Implementação enviada
- [x] Removida a barra superior e eliminada a reserva de altura/espaço lateral da antiga Menu Bar.
- [x] Criado painel Home centralizado, com navegação em grade, status MIDI, controles TEMAS/teclado, atualização e PAUSA.
- [x] Movido o botão Home para a coluna MASTER, entre o indicador e o atalho do 2º teclado; o botão destaca visualmente quando o painel está aberto.
- [x] Mantidos os atalhos do 2º teclado e o painel de configuração de TIMBRES/MIDI acessíveis pelo Home.
- [x] Ajustado o tamanho mínimo do piano e ampliados os knobs de canal em retrato; os knobs de paisagem permanecem em 58dp.
- [x] Alterações limitadas à interface Compose em `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`; nenhum arquivo C/C++, Oboe, TinySoundFont, JNI ou gerenciador MIDI foi alterado.
- [ ] Confirmar build Debug APK verde no GitHub Actions após os commits desta solicitação.
- [ ] Validar em retrato e paisagem: palco sem barras, alinhamento do piano/canais, acesso Home, grade do menu, atualização, pausa, temas e status MIDI.
- [ ] Validar no aparelho que o MASTER, CH 1–CH 8, MUTE/ON, áudio e MIDI continuam funcionando sem alteração.

**Status:** interface refatorada e enviada à branch de desenvolvimento. A compilação e a validação física ainda são obrigatórias; não marcar como concluído antes dessas etapas.


## Pedido 014 — Modal OLED radial / hub centrado — 27/12/2026

### Requisitos
- Núcleo do instrumento maior e no centro absoluto do cartão, com anel iluminado, ícone, nome do timbre e metadados do canal integrados.
- Toque no núcleo abre diretamente a biblioteca de timbres.
- Knob radial iluminado de VOLUME em uma lateral, com leitura percentual/dB próxima.
- Knob radial iluminado de PAN na lateral oposta, com leitura L/C/R próxima.
- Conexões visuais sutis entre núcleo e knobs, usando a paleta OLED.
- TIMBRE/BIBLIOTECA, MUTE, SOLO e FX agrupados compactamente na base.
- Preservar os callbacks e o comportamento existente de volume, PAN, biblioteca, MUTE, SOLO e FX; não alterar áudio, MIDI, estado de canais nem MASTER.

### Implementação enviada
- [x] Substituído o layout vertical por composição radial com VOLUME à esquerda, instrumento central e PAN à direita.
- [x] Criado knob Montage com arco iluminado, indicador e interação por toque/arraste.
- [x] Integrados ícone, nome do timbre e metadados CH/F/ON no núcleo clicável.
- [x] Toque no núcleo e botão TIMBRE/BIBLIOTECA acionam o callback existente de troca de timbre.
- [x] Mantidas as quatro ações na base em grade 2 × 2.
- [x] Alteração restrita a `app/src/main/java/com/tmteclas/app/ChannelOledComponents.kt`; nenhum código de áudio, MIDI, JNI, Oboe, TinySoundFont ou MASTER foi alterado.
- [x] Confirmar build Debug APK verde no GitHub Actions — Build #804, run 52129247935, conclusão success.
- [ ] Validar visualmente dimensões e simetria em retrato/paisagem e testar knobs/callbacks no aparelho.

**Status:** refatoração visual enviada; compilação e validação física pendentes.


## Pedido 015 — Compactar mixer CH 1–CH 8 e alinhar MASTER — 27/12/2026

### Requisitos
- Eliminar espaçamento elástico entre mini OLED, knob e botão ON/MUTE nas oito colunas.
- Aproximar os controles com espaçamento vertical curto e uniforme, sem sobra escura na base.
- Ampliar o knob iluminado respeitando a largura real de cada canal.
- Reduzir a altura total do mixer para devolver espaço vertical ao teclado principal.
- Alinhar MASTER, Home e 2º teclado à altura do mixer, sem indicador solto sem função.
- Preservar Oboe/TinySoundFont, áudio, roteamento MIDI e integração Novation Launchkey MK4.

### Implementação enviada
- [x] Reduzida a altura do conjunto de canais para 190dp em paisagem e 224dp em retrato.
- [x] Removido o espaçamento elástico das colunas CH; mini OLED, knob e ON/MUTE agora usam espaçamento curto e uniforme.
- [x] Removido o peso elástico que ocupava a altura restante entre mini OLED, knob e ON/MUTE.
- [x] Knob aumentado em paisagem e dimensionado pela largura disponível de cada canal para evitar corte em telas estreitas.
- [x] Coluna MASTER reorganizada com MASTER, knob geral, Home e 2º teclado em grupo centralizado; removido o ponto indicador isolado.
- [x] Alterações restritas à interface Compose em LiveStageUi.kt; nenhum código de áudio, Oboe, TinySoundFont, JNI ou roteamento MIDI foi alterado.

### Validação pendente
- [ ] Confirmar novo build Debug APK verde no GitHub Actions após a correção do scheduler.
- [ ] Validar em retrato e paisagem: dimensões do knob, leitura e gesto de volume, ON/MUTE, alinhamento MASTER/Home/2º teclado e espaço ganho pelo teclado principal.
- [ ] Testar áudio e MIDI com Novation Launchkey MK4 no aparelho.

**Status:** ajuste visual enviado à branch de desenvolvimento; build e validação física pendentes. Não marcar como concluído antes dessas etapas.


## Pedido 016 — Biblioteca de Timbres unificada e seleção imediata — 27/12/2026

### Requisitos
- Unificar em uma lista única os timbres internos, importados de todas as pastas e presets individuais dos SoundFonts SF2 multi-patch.
- Eliminar navegação por subpastas e manter cabeçalho compacto com título, ARQUIVO, PASTA e FECHAR (X).
- Primeiro toque: carregar imediatamente no canal selecionado, destacar como ativo e manter a biblioteca aberta para teste no teclado principal.
- Segundo toque rápido no mesmo timbre: fechar a biblioteca e retornar ao palco.
- Retrato: lista densa em uma coluna; paisagem: grade compacta de duas ou três colunas.
- Preservar motor Oboe/TinySoundFont, canais, callbacks, roteamento MIDI e integração Launchkey MK4.

### Implementação enviada
- [x] Removida a navegação por pastas; todos os timbres importados são apresentados juntos, ordenados por nome.
- [x] Adicionado o timbre interno Sinus / Base à lista unificada.
- [x] TinySoundFont agora expõe metadados de banco/programa e o JNI enumera os presets existentes em cada SF2 multi-patch; cada preset aparece como item independente.
- [x] Banco/programa do preset selecionado são aplicados ao canal após carregar o arquivo SF2 e persistidos por canal para restauração da sessão.
- [x] Primeiro toque aplica o timbre no canal ativo sem fechar a biblioteca; segundo toque no mesmo item dentro da janela de duplo toque fecha a biblioteca.
- [x] Removida a prévia temporária no slot 9; a seleção usa o canal real e pode ser testada no teclado principal.
- [x] Cabeçalho simplificado para título, ARQUIVO, PASTA e FECHAR (X).
- [x] Retrato em lista única; paisagem em grade com duas ou três colunas conforme a largura disponível.
- [x] Importação de arquivos e pastas continua usando o fluxo existente de armazenamento offline; as pastas são preservadas como origem, não como níveis de navegação.
- [x] Alterações em Compose, carregador de biblioteca e consultas de metadados SF2/JNI. O fluxo de renderização Oboe/TinySoundFont e o roteamento MIDI não foram reescritos.

### Validação pendente
- [ ] Confirmar build Debug APK verde no GitHub Actions.
- [ ] Testar importação de arquivo e pasta com conteúdo em múltiplas subpastas e confirmar lista plana.
- [ ] Testar SF2 multi-patch e confirmar que cada preset selecionado toca o banco/programa correto.
- [ ] Testar um toque (carrega e mantém aberto), troca rápida entre timbres e dois toques (fecha).
- [ ] Validar retrato/paisagem, teclado abaixo da biblioteca, seleção ativa e persistência do preset após reiniciar.
- [ ] Testar áudio e MIDI com Novation Launchkey MK4 no aparelho.

**Status:** implementação enviada à branch de desenvolvimento; build e validação física pendentes. Não marcar como concluído antes dessas etapas.


## Pedido 017 — Corrigir cortes e sobreposições em três telas landscape — 27/12/2026

### Requisitos
- HOME • CENTRAL DE CONTROLE: STATUS MIDI e TEMAS na mesma linha; navegação em três colunas compactas; incluir AJUSTES, ATUALIZAR APP e PAUSA sem rolagem/corte.
- 2º TECLADO: separar topo, controles e teclado/rodapé em faixas sem sobreposição; manter knobs, SUSTAIN, BEND e Importar / Temas visíveis; impedir que o teclado cubra os controles.
- PALCO OLED • CANAL X: preservar núcleo radial central, VOLUME à esquerda e PAN à direita; reduzir espaços verticais; quatro ações inferiores em uma linha.
- Preservar áudio, Oboe/TinySoundFont, MIDI IN/OUT, roteamento por canal e integração com Novation Launchkey MK4.

### Implementação enviada
- [x] Home em paisagem agora usa status MIDI e botão TEMAS lado a lado.
- [x] Navegação do Home em três colunas; AJUSTES, ATUALIZAR APP e PAUSA incluídos na mesma grade compacta.
- [x] Home em paisagem não usa rolagem vertical; botões com altura e espaçamento reduzidos.
- [x] Segundo teclado em paisagem não usa rolagem vertical; área das teclas recebe o espaço restante por pesos.
- [x] Deslocamento vertical manual do teclado é neutralizado em paisagem para impedir sobreposição com controles; o deslocamento horizontal permanece.
- [x] Faixa de controles do segundo teclado compactada, incluindo knobs, SUSTAIN, BEND e Importar / Temas; seletor de timbres reduzido em altura em paisagem.
- [x] Rodapé do segundo teclado compactado e mantido como faixa separada.
- [x] OLED mantém o hub radial, com knobs e núcleo reduzidos em paisagem, menos espaçamento e botões TIMBRE/BIBLIOTECA, MUTE, SOLO e FX na mesma linha.
- [x] Alterações restritas a Compose/UI em `LiveStageUi.kt` e `ChannelOledComponents.kt`; sem alterações no motor de áudio, Oboe, TinySoundFont, JNI ou roteamento MIDI.

### Validação pendente
- [ ] Confirmar build Debug APK verde no GitHub Actions.
- [ ] Validar Home em paisagem: todos os 13 botões completos, STATUS MIDI e TEMAS na mesma linha e sem rolagem.
- [ ] Validar 2º teclado em paisagem: status/timbre/abrir/X; knobs, SUSTAIN, BEND e Importar / Temas; teclado e rodapé sem cortes nem sobreposição.
- [ ] Validar OLED em paisagem: simetria radial, núcleo central, VOLUME/PAN e quatro ações inferiores em uma linha.
- [ ] Testar áudio e MIDI com Novation Launchkey MK4 no aparelho; build verde não substitui teste físico.

**Status:** implementação enviada à branch de desenvolvimento; compilação e validação física pendentes. Não marcar como concluído antes dessas etapas.


## Pedido 018 — Refinar modal do 2.º Teclado em landscape — 27/12/2026

### Requisitos
- VOL e REL sem repetição de rótulos: manter nome no topo do knob e leitura percentual/segundos em destaque abaixo.
- Importar / Temas na mesma faixa visual de SUSTAIN e BEND, com padding horizontal simétrico e sem corte à direita.
- Reduzir ligeiramente a altura do teclado C3–B3 para manter a barra inferior de oitavas, TRANSPOSE e FIXAR NOTA integralmente visível.
- Preservar o layout portrait, áudio, Oboe/TinySoundFont, notas independentes e MIDI IN/OUT.

### Implementação enviada
- [x] Removidos os textos VOL e REL duplicados abaixo das leituras dos knobs.
- [x] Importar / Temas movido para a faixa de controlos junto de VOL, REL, SUSTAIN e BEND; distribuição por pesos e padding horizontal simétrico.
- [x] Altura landscape do teclado reduzida de forma moderada (limite máximo 145dp para 130dp e cálculo com reserva vertical adicional de 15dp).
- [ ] Confirmar build Debug APK verde no GitHub Actions.
- [ ] Validar em aparelho landscape: leitura VOL/REL sem duplicação, botão Importar / Temas inteiro e alinhado, barra inferior sem clipping.
- [ ] Confirmar que o teclado continua tocável e testar sustain, pitch bend, oitavas, transpose, nota fixa e áudio.

**Status:** implementação enviada e Build #804 concluído com sucesso; validação física ainda pendente. Não marcar como concluído antes da confirmação no aparelho.


## Pedido 019 — Recuperar importação e organizar bancos SF2 — 27/12/2026

### Requisitos
- Corrigir a biblioteca que deixou de exibir arquivos SF2/WAV já importados após atualização.
- Permitir importar arquivo individual e pasta sem travar a tela; manter os arquivos salvos no armazenamento interno do app.
- SF2 com um preset deve aparecer como instrumento direto; SF2 com vários presets deve abrir uma lista interna ao tocar no arquivo, permitindo escolher o instrumento.
- Preservar seleção por banco/programa MIDI e compatibilidade com áudio/TinySoundFont.

### Implementação enviada
- [x] Biblioteca reconcilia o índice com varredura de `tmteclas_library`, `filesDir` e diretório externo específico do app, recuperando arquivos que ficaram fora do índice ou em caminhos antigos.
- [x] Índice saneado é regravado após a reconciliação.
- [x] Importação individual valida acesso ao fluxo e rejeita arquivos vazios antes de cadastrá-los.
- [x] Biblioteca principal agrupa SF2 com múltiplos presets em uma entrada de pasta; tocar abre os presets e a opção de voltar retorna à lista.
- [x] SF2 com apenas um preset e arquivos WAV continuam como entradas diretas.
- [x] Corrigida chave de identidade do seletor do 2.º Teclado para usar ID único por preset, evitando colisão entre presets do mesmo arquivo.
- [x] Confirmar build Debug APK verde no GitHub Actions — Build #814, run 52131388703, conclusão success; commit de registro `953d1f7` na branch de desenvolvimento.
- [ ] Testar importação de SF2 individual e pasta com SF2/WAV no aparelho.
- [ ] Testar SF2 de preset único e SF2 multi-preset; conferir nome, banco/programa e som de cada instrumento.
- [ ] Confirmar que arquivos antigos reaparecem após reabrir o app e que continuam presentes após reiniciar.

**Status:** correções implementadas e compiladas com sucesso no Build #814 (run 52131388703; commit de registro `953d1f7`). A validação física continua pendente: importação de SF2/WAV, presets únicos e multi-preset, recuperação após reiniciar e teste com Novation Launchkey MK4. Arquivos apagados do armazenamento do Android não podem ser recuperados automaticamente; a varredura recupera arquivos que ainda estejam no diretório do app.

## Pedido 020 — Rebranding completo para Teclas ao Senhor — 27/12/2026

### Diretriz principal
- Alterar a identidade visual e os nomes exibidos do aplicativo para **Teclas ao Senhor**.
- Manter `applicationId` e `namespace` como `com.tmteclas.app`, preservando a possibilidade de atualização por cima da instalação existente.
- Não renomear caminhos internos, bibliotecas nativas, preferências, arquivos de dados, authorities ou IDs técnicos que possam afetar áudio, MIDI, armazenamento e atualização.

### Implementação enviada
- [x] Nome exibido pelo Android alterado para **Teclas ao Senhor**.
- [x] Ícone adaptativo redesenhado com cruz dourada e teclado musical em fundo azul-escuro.
- [x] Nome do projeto Gradle alterado para `TeclasAoSenhor`.
- [x] Nome do workflow e nome/descrição visíveis das novas releases atualizados para **Teclas ao Senhor**.
- [x] Textos do atualizador, título do diagnóstico e mensagens de início atualizados.
- [x] Preservados o `applicationId`/`namespace` `com.tmteclas.app`, o caminho do repositório usado pelo atualizador, a tag técnica `tmteclas-build-N` e o asset legado `TMTeclas.apk`, para manter compatibilidade com versões instaladas.
- [x] Confirmar build Debug APK verde no GitHub Actions — Build #814, run 52131388703, commit `953d1f702d7ad20051e3ec16364a1c0a0cd8b3ce`.
- [ ] Conferir instalação por cima da versão atual sem desinstalar e sem perder dados.
- [ ] Conferir nome e ícone na tela inicial/launcher, telas de diagnóstico e fluxo de atualização no aparelho.
- [ ] Verificar em aparelho Android anterior ao 8.0 o ícone PNG legado; os ícones adaptativos foram atualizados nesta etapa.

**Status:** rebranding compilado com sucesso no Build #814 (run 52131388703, SHA `953d1f702d7ad20051e3ec16364a1c0a0cd8b3ce`). Permanecem pendentes a instalação por cima, preservação de dados, conferência visual do launcher e teste real do atualizador no Android.


## Pedido 021 — Corrigir importação de arquivos e pastas SF2/WAV — 27/12/2026

### Problema relatado
- Ao selecionar um arquivo para importar, ele não era carregado na biblioteca.
- Ao selecionar uma pasta, o conteúdo também não era lido nem importado para dentro do aplicativo.

### Correções implementadas
- [x] Validação explícita do formato de arquivo: aceitar somente .SF2 e .WAV, sem renomear arquivos incompatíveis para .SF2.
- [x] Reestruturada a varredura SAF de pastas: cada cursor é fechado antes da leitura recursiva das subpastas, evitando incompatibilidades de provedores de documentos do Android.
- [x] Erro explícito quando o Android não consegue consultar a pasta ou abrir um arquivo.
- [x] Removida a solicitação de permissão de escrita da pasta de origem; a importação precisa somente de leitura.
- [x] Falhas individuais de cópia agora são contabilizadas, arquivos parciais são removidos e o resumo informa quantos arquivos foram importados.
- [x] Callbacks de arquivo e pasta protegidos contra exceções; a biblioteca não deve falhar silenciosamente e passa a exibir a mensagem de erro.
- [x] Confirmar build Debug APK verde no GitHub Actions — Build #814, run 52131388703, commit `953d1f702d7ad20051e3ec16364a1c0a0cd8b3ce`.
- [ ] Testar no aparelho a importação de um SF2, um WAV e uma pasta com arquivos nas subpastas.
- [ ] Confirmar que os arquivos foram copiados para o armazenamento interno, aparecem na biblioteca e continuam disponíveis após fechar e reabrir o app.

**Status:** correções compiladas com sucesso no Build #814 (run 52131388703, SHA `953d1f702d7ad20051e3ec16364a1c0a0cd8b3ce`). A validação física continua pendente: importação de SF2/WAV e pastas, persistência após reiniciar e reprodução dos presets no Android.


## Auditoria automática — 27/12/2026

### Estado conferido nesta execução
- Branch de desenvolvimento encontrada: `melhorias/audio-midi-completo`.
- Workflow `.github/workflows/build-apk.yml` confirmado: executa `assembleDebug` em push para a branch de desenvolvimento, publica o APK na release `tmteclas-build-N` e envia o artefato `TMTeclas-debug-apk`.
- Identidade Android conferida: `app_name = Teclas ao Senhor`; `applicationId` e `namespace` permanecem `com.tmteclas.app`; FileProvider continua usando `${applicationId}.fileprovider`.
- Pedido 020: strings/manifest e configuração Gradle conferem o nome novo e a preservação do identificador técnico. Instalação por cima, assinatura efetiva, ícone em launcher e atualização real continuam dependendo de teste no Android.
- Pedido 021: MainActivity chama `SoundBankLoader.importSingleFile` e `importFolderTree`, executa as importações em coroutine, atualiza a biblioteca e apresenta mensagens de erro. A validação real de cópia, persistência e leitura de SF2/WAV ainda depende de teste no Android.
- O workflow está configurado para disparar build em push; o run 814 confirmou o código presente no commit `953d1f7`. A atualização documental `b017652` não altera código executável.
- Confirmado nesta execução: Build #814, run 52131388703, head SHA `953d1f702d7ad20051e3ec16364a1c0a0cd8d3ce`, conclusão `success`; as etapas Build Debug APK, Prepare public update APK, Publish latest update release e Upload APK artifact concluíram com sucesso. Artefato `TMTeclas-debug-apk`, ID `17984772117`, 17.693.365 bytes, SHA-256 `b160aa47d900b6a288888e3158a56692e66d973739d6a6e59509b61bb2977773`. O commit posterior `b017652` altera apenas este documento; não modifica o código compilado.
- Nenhum teste físico de áudio, MIDI, instalação, importação ou atualização foi declarado concluído nesta auditoria.

### Próximas ações obrigatórias
1. Build #814 já conferido como verde para o código do commit `953d1f7`; a atualização documental posterior não exige nova compilação do APK.
2. No Android, testar instalação por cima sem desinstalar, preservação dos dados, nome/ícone e atualizador.
3. Testar importação de um SF2, um WAV e uma pasta com subpastas; fechar/reabrir o app e confirmar persistência.
4. Testar preset único e multi-preset, banco/programa e reprodução de cada timbre.
5. Testar áudio interno, MIDI IN/OUT e Novation Launchkey MK4; conferir estabilidade e ausência de interferência entre teclados.

**Resultado desta auditoria:** rebranding e correções de importação estão compilados no Build #814 e o APK foi publicado. Permanecem pendentes apenas as validações físicas e de instalação/atualização no aparelho.


### Atualização da auditoria — Build #832 — 27/12/2026
- Repositório/branch conferidos: `Tiagoimpo/TMTeclas` — `melhorias/audio-midi-completo` (projeto **Teclas ao Senhor**).
- Build #832: run `52139744956`, commit `1e1ee6d197bbb94b9b4938f5a4d4401d545c2dbf`, conclusão `success`.
- Etapas confirmadas: Build Debug APK, preparação do APK público, publicação da release de atualização e upload do artefato concluídos.
- Artefato `TMTeclas-debug-apk`, ID `17987944100`, tamanho `17.677.565` bytes; SHA-256 `8d3e7cf3d6f33befa4d8948ce40e026d46607254d7bc201c63d20d5523a2ffc5`.
- A execução #831 foi cancelada durante a atualização documental; a #832 é a execução posterior concluída com sucesso. Não confundir com o repositório separado `Tiagoimpo/TECLAS-TM`.
- Pendências que exigem aparelho: testar instalação por cima sem desinstalar e preservação dos dados; validar nome/ícone e atualizador; importar SF2, WAV e pasta com subpastas; confirmar persistência após reiniciar; testar presets único/múltiplos e reprodução; testar áudio/MIDI IN/OUT com Novation Launchkey MK4. Nenhum desses testes físicos foi marcado como concluído.

## Pedido 022 — Corrigir seleção dos SF2 importados e padronizar presets — 27/12/2026

### Problema identificado na auditoria
- Após importar uma pasta, a biblioteca era atualizada, mas a seleção automática usava o primeiro item da lista completa. Esse item podia ser um timbre antigo, não um dos arquivos recém-importados.
- A comunicação JNI/Kotlin dos metadados de presets usava o texto literal `\\t` como separador. Embora os dois lados estivessem configurados para esse formato, o protocolo era frágil e difícil de diagnosticar.

### Correções implementadas
- [x] A importação de pasta registra os caminhos realmente copiados e devolve os respectivos timbres no final da lista.
- [x] A seleção automática após importar pasta passa a selecionar um item recém-importado, não um arquivo antigo.
- [x] JNI passa a separar banco, programa e nome do preset com tabulação real (`\\t`).
- [x] Kotlin passa a interpretar a tabulação real no retorno JNI.
- [ ] Confirmar build Debug APK verde no GitHub Actions para os commits desta correção.
- [ ] Testar importação de pasta contendo SF2 e confirmar que o instrumento selecionado pertence à pasta recém-importada.
- [ ] Testar SF2 com um e vários presets; conferir nomes, banco/programa e reprodução.
- [ ] Testar importação de arquivo individual, persistência após reiniciar e carregamento de som no teclado.

**Status:** correções enviadas à branch de desenvolvimento. Compilação e validação física pendentes. Não considerar o problema SF2 resolvido até o build verde e o teste real no Android.


## Pedido 023 — SF2: validar importação e confirmar carregamento no motor — 27/12/2026

### Problemas identificados
- A rotina de importação aceitava um arquivo SF2 apenas porque a cópia tinha tamanho maior que zero; isso não confirmava que o TinySoundFont conseguia ler o banco nem que havia presets.
- O JNI de `nativeSetLayerSoundPath` descartava o retorno booleano de `loadSoundFontSlot`. A interface atualizava o SLOT como se o timbre estivesse carregado mesmo quando o motor nativo falhava.
- Arquivos WAV eram aceitos na biblioteca, mas o motor atual de reprodução de timbres usa TinySoundFont/SF2; a interface não deve apresentá-los como timbres reproduzíveis.

### Correções implementadas nesta execução
- [x] Importação individual de SF2 consulta o TinySoundFont e só registra o arquivo se houver presets válidos.
- [x] Importação de pasta valida cada SF2 antes de adicioná-lo ao índice; arquivos inválidos são removidos e a falha aparece no resumo.
- [x] JNI `nativeSetLayerSoundPath` agora retorna sucesso/falha real do carregador nativo e valida o índice do SLOT.
- [x] Kotlin recebe o booleano e só atribui o timbre ao SLOT quando o carregamento nativo retorna sucesso.
- [x] A interface informa claramente quando um WAV foi salvo, mas não pode ser reproduzido pelo motor SF2 atual.
- [ ] Build Debug APK verde após as alterações deste pedido.
- [ ] Testar no aparelho importação de SF2 individual e de pasta com subpastas.
- [ ] Confirmar que presets aparecem com banco/programa correto e que cada preset produz áudio.
- [ ] Testar persistência após fechar e reabrir o app.

**Status:** correção de código enviada à branch. Build e validação física ainda pendentes. Não declarar 100% funcional até concluir os testes reais no Android.


## Pedido 024 — Unificar e corrigir todos os acessos à biblioteca de timbres — 27/12/2026

### Auditoria dos pontos de entrada
- Biblioteca principal na aba TIMBRES do menu Home.
- Acesso à biblioteca pelo nome do timbre na faixa do SLOT/fader.
- Seletor de timbres do módulo/SLOT.
- Seletor do 2º teclado independente.
- Seleção de SoundFont nas pistas do Arranjador.
- Restauração dos timbres salvos quando o aplicativo abre.

### Correções implementadas
- [x] SF2 sem presets reconhecíveis deixa de aparecer como instrumento válido na biblioteca.
- [x] A restauração dos SLOTs verifica o retorno real do carregador nativo; se o SF2 salvo falhar, limpa a atribuição inválida e registra diagnóstico em vez de manter um timbre fantasma.
- [x] As importações individual e de pasta selecionam automaticamente apenas um preset SF2 reproduzível, nunca um WAV.
- [x] Os seletores do 2º teclado e dos módulos usam IDs únicos de preset, evitando colisões de chave quando um mesmo SF2 possui vários instrumentos.
- [x] WAV permanece armazenado, mas não aparece como opção de instrumento enquanto o motor não oferecer reprodução WAV.
- [x] As opções das pistas do Arranjador passam a mostrar a origem e o banco/programa do preset para diferenciar instrumentos com nomes iguais.
- [ ] Confirmar build Debug APK verde para todos os commits do Pedido 024.
- [ ] Testar cada ponto de entrada no aparelho: abrir biblioteca, navegar entre bancos/presets, atribuir ao SLOT, 2º teclado e pistas do Arranjador.
- [ ] Testar SF2 com um preset e com múltiplos presets, arquivo inválido, pasta com subpastas e arquivo WAV.
- [ ] Fechar e reabrir o aplicativo e confirmar que os timbres válidos continuam carregando e reproduzindo áudio.

**Status:** correções de código enviadas à branch de desenvolvimento. A build desta revisão e os testes físicos ainda estão pendentes. Build verde, isoladamente, não comprova reprodução real no aparelho.


## Pedido 025 — MIDI Learn por toque longo nos controles de volume — 27/12/2026

### Comportamento solicitado
- Segurar por um instante um knob de volume do palco, de canal ou do Segundo Teclado deve abrir uma confirmação perguntando se o usuário deseja mapear aquele controle.
- Ao confirmar, o app entra em escuta MIDI e aguarda o usuário mover o knob/fader no controlador físico.
- Ao receber o primeiro controle MIDI válido, o vínculo deve ser salvo, a escuta encerrada e a tela/modal de configuração fechada automaticamente.
- O mapeamento deve continuar salvo após fechar e abrir o aplicativo.

### Implementação enviada
- [x] Toque longo nos knobs de volume dos oito canais principais.
- [x] Toque longo no knob MASTER, tanto no palco quanto na tela Módulos/Faders.
- [x] Toque longo no knob de volume do Segundo Teclado.
- [x] Confirmação antes de armar o MIDI Learn, com texto identificando o controle de destino.
- [x] Captura do CC/NOTE recebido pelo controlador MIDI conectado e gravação da regra em `midi_mappings.json`.
- [x] Ação dedicada para aplicar o mapeamento ao volume do Segundo Teclado (layer 8).
- [x] Após capturar o controle, encerra o MIDI Learn e fecha as telas/modais de configuração automaticamente.
- [ ] Confirmar build Debug APK verde após a implementação.
- [ ] Testar no aparelho: toque curto continua ajustando volume normalmente; toque longo abre confirmação sem alterar volume.
- [ ] Confirmar, cancelar e mover um knob físico no controlador MIDI; verificar captura correta de CC/canal e mensagem de sucesso.
- [ ] Reabrir o app e confirmar que o mapeamento continua salvo e controla o volume correto.
- [ ] Testar separadamente os oito knobs, MASTER e volume do Segundo Teclado.

**Status:** implementação enviada à branch de desenvolvimento. Aguardando build verde e validação física com o controlador MIDI. A captura de eventos MIDI depende de um controlador conectado e reconhecido pelo aplicativo.


## Pedido 026 — Biblioteca permanente, restauração da última cena e tela exclusiva de timbres — 27/12/2026

### Comportamento solicitado
- Todo SF2 importado deve permanecer armazenado na biblioteca interna do aplicativo; não exigir nova importação ao reiniciar.
- Ao fechar e abrir o aplicativo, restaurar a última configuração de instrumentos/cena, incluindo os timbres atribuídos aos SLOTs.
- Ao abrir TIMBRES, mostrar somente a biblioteca e suas funções, sem teclado, knobs, mixer ou elementos do palco.
- Manter o comportamento existente de duplo toque no mesmo timbre para fechar a biblioteca.

### Auditoria e implementação
- [x] Confirmado que a biblioteca já copia os arquivos para `filesDir/tmteclas_library`, mantém o índice `library_index.json` e reconstrói a lista a partir dos arquivos internos na inicialização.
- [x] Corrigida a importação para não sobrescrever arquivos anteriores quando arquivos diferentes têm o mesmo nome; aplica sufixo incremental no destino.
- [x] Confirmado que a sessão de áudio já persiste os oito SLOTs, caminhos SF2, banco/programa, estado ON/OFF, volume, pan, transposição, SLOT selecionado e volume MASTER em preferências locais; a inicialização tenta restaurar cada SF2 no motor.
- [x] Biblioteca/configuração passou a ocupar a área inteira disponível; o conteúdo do palco deixa de ser composto enquanto a tela está aberta.
- [x] Abrir TIMBRES/MIDI/AJUSTES fecha previamente as outras telas sobrepostas para evitar teclado, faders ou módulos aparecendo por trás.
- [x] Mantido o fechamento por duplo toque no mesmo timbre.
- [ ] Confirmar build Debug APK verde para este pedido.
- [ ] Testar importação de dois SF2 com mesmo nome, fechar o app, reiniciar e confirmar que ambos continuam na biblioteca.
- [ ] Testar restauração dos oito SLOTs, timbres/presets, volumes, pan, transposição e MASTER após encerramento forçado e reabertura.
- [ ] Testar abertura da biblioteca em retrato e paisagem: somente biblioteca visível; nenhum teclado/knob/mixer; duplo toque fecha e mantém a atribuição escolhida.

**Status:** implementação enviada à branch de desenvolvimento. A persistência do catálogo e dos SLOTs já existia e foi reforçada contra nomes duplicados; a tela exclusiva foi corrigida. Build e testes físicos ainda pendentes.


### Correção da build #866 — 27/12/2026
- Build #866 (run 52160983105), SHA `efb10ce9cfe68fbc0db14eb4c7cdf834ba2dd780`: **failure** na compilação Kotlin.
- Erros identificados em `LiveStageUi.kt`: o efeito `LaunchedEffect(midiLearnArmed)` referenciava `showSecondKeyboard` e `showFadersFullScreen` antes das declarações dessas variáveis.
- [x] Movido o efeito para depois das declarações de estado, preservando seu comportamento.
- [ ] Confirmar nova build verde após a correção.
- [ ] Manter testes físicos do Pedido 026 pendentes até validação no Android.


## Pedido 027 — Ativar o processamento real de EQ e reverb no áudio — 27/12/2026

### Problema identificado na auditoria do motor
- Os parâmetros de equalização de 3 bandas e reverb já eram recebidos e armazenados, mas o callback `OboeAudioStream::onAudioReady` não aplicava os processadores ao sinal final.
- O reverb também não tinha seus buffers preparados explicitamente ao abrir/reabrir o stream.
- A configuração direta do EQ pela thread de interface podia disputar acesso aos coeficientes com a thread de áudio.

### Correções implementadas
- [x] Preparar os buffers do reverb após descobrir a taxa real do dispositivo e antes de iniciar o callback.
- [x] Aplicar reverb ao bus estéreo depois da soma de todos os layers (SF2, sintetizador interno e bateria).
- [x] Aplicar EQ de graves/médios/agudos ao sinal já processado pelo reverb.
- [x] Mover a atualização dos coeficientes do EQ para o callback, usando revisão atômica dos parâmetros para evitar escrita concorrente.
- [x] Limitar os parâmetros do EQ ao intervalo suportado de -18 dB a +18 dB.
- [ ] Confirmar build Debug APK verde após as alterações nativas.
- [ ] Testar no aparelho: reverb em 0%, 25%, 50% e 100%; confirmar mudança audível sem estalos.
- [ ] Testar graves, médios e agudos individualmente em valores negativos, neutros e positivos.
- [ ] Testar os efeitos com vários SLOTs SF2 simultâneos, sintetizador interno e bateria; verificar estabilidade e ausência de xruns.

**Status:** correção implementada na branch `melhorias/audio-midi-completo`; aguardando build verde e teste auditivo/físico. A compilação não comprova o resultado sonoro.

### Auditoria de build — 27/12/2026
- Build #868, run `52161345736`, SHA `5dd53f9150914ccd557f30029091bf131dccb7c2`: **success**, incluindo Build Debug APK, preparação/publicação do APK e upload do artefato.
- Build #867 foi cancelada por commit posterior; não é a versão de referência.
- A correção do Pedido 027 foi enviada depois da #868; portanto, ainda precisa de nova build.


## Pedido 028 — Preservar o timbre atual quando a troca de SF2 falhar — 27/12/2026

### Problema identificado
- `SoundFontLoader::loadSoundFont` fechava e descarregava o SF2 atual antes de tentar abrir o novo arquivo.
- Se o novo caminho estivesse inválido, corrompido ou inacessível, o SLOT perdia o timbre anterior apesar de a troca ter falhado.

### Correção implementada
- [x] Carregar e configurar o novo SF2 em uma instância temporária.
- [x] Manter o banco atual intacto quando a abertura do novo arquivo falhar.
- [x] Substituir e fechar o SF2 anterior somente depois que o novo banco for carregado e configurado com sucesso.
- [ ] Confirmar build Debug APK verde após esta alteração nativa.
- [ ] Testar no aparelho: carregar um SF2 válido, tentar substituir por arquivo inválido e confirmar que o timbre anterior continua reproduzindo.
- [ ] Testar troca entre dois SF2 válidos e confirmar que o novo timbre entra sem travar nem gerar silêncio prolongado.

**Status:** correção implementada na branch `melhorias/audio-midi-completo`; aguardando build verde e teste auditivo no Android.


## Pedido 029 — MIDI por canal e liberação segura de notas na desconexão — 27/12/2026

### Correções aplicadas nesta revisão
- [x] O controlador MIDI mantém o conjunto de notas pressionadas separado por canal.
- [x] Ao remover ou substituir o dispositivo USB, libera as notas ainda pressionadas, envia Sustain OFF por canal e limpa o estado parcial do parser (running status/SysEx/bancos).
- [x] CC120 e CC123 limpam as notas rastreadas do canal e emitem Note Off para cada nota ativa.
- [x] Note On com velocity zero é tratado como Note Off também no rastreamento interno.
- [x] MIDI IN dos canais 1–8 passa a endereçar a camada correspondente para Note On/Off, Sustain, Pitch Bend e Program Change, evitando que um evento de um canal altere os outros sete.
- [ ] Confirmar build Debug APK verde após esta revisão.
- [ ] Testar no aparelho com Launchkey MK4: manter teclas pressionadas e desconectar USB; confirmar que não há notas presas.
- [ ] Testar canais MIDI 1–8 independentemente, Sustain, Pitch Bend, Program Change, CC120 e CC123.
- [ ] Confirmar áudio real e ausência de notas duplicadas em reconexões sucessivas.

**Status:** correção de código preparada nesta revisão; validação de compilação e teste físico pendentes. Não marcar a camada de áudio/MIDI como 100% até esses testes.


## Pedido 030 — Limiter suave no barramento MASTER — 27/12/2026

### Correção aplicada
- [x] Adicionada curva soft-knee estéreo após reverb e EQ no barramento MASTER.
- [x] A curva preserva a região normal de sinal, comprime picos e neutraliza amostras não finitas.
- [x] O processamento usa somente operações por amostra, sem alocação, mutex ou I/O no callback.
- [ ] Confirmar build nativa/Debug APK verde.
- [ ] Testar no aparelho com múltiplos SLOTs, bateria, reverb e EQ em níveis altos; verificar ausência de clipping audível e xruns.

**Status:** código enviado; build e medição/teste auditivo no Android pendentes.


## Pedido 031 — Catálogo SF2 em soundfont_library.json com gravação atômica — 27/12/2026

### Correções aplicadas
- [x] Catálogo principal passa a ser context.filesDir/soundfont_library.json, conforme o formato/local solicitado.
- [x] Leitura compatível com o índice antigo tmteclas_library/library_index.json; a próxima gravação migra o conteúdo para o catálogo novo.
- [x] Escrita protegida por AtomicFile, com sincronização do descritor e rollback em falha, evitando JSON truncado após encerramento inesperado.
- [ ] Confirmar build Debug APK verde.
- [ ] Testar upgrade com biblioteca já existente; confirmar migração, importação, remoção/reabertura e persistência após reiniciar.

**Status:** migração e gravação atômica implementadas no código; build e teste físico pendentes.


## Pedido 032 — Safe area da biblioteca de timbres — 27/12/2026

### Correção aplicada
- [x] Cartão da biblioteca respeita status bars e navigation bars por WindowInsets do Compose.
- [x] Cabeçalho com ARQUIVO, PASTA e FECHAR permanece dentro da área segura em telas com recorte e barras do sistema.
- [ ] Confirmar build Debug APK verde.
- [ ] Conferir em aparelho com barra de status, recorte de câmera e navegação por gestos/botões, em retrato e paisagem.

**Status:** safe area implementada; compilação e inspeção física pendentes.


## Pedido 033 — Impedir que MIDI dos canais 9–16 altere o SLOT 08 — 27/12/2026

### Problema identificado
- O roteamento MIDI convertia qualquer canal acima do oitavo para o índice 7 usando `coerceIn(0, 7)`. Assim, eventos dos canais MIDI 9–16 podiam disparar notas ou alterar sustain, timbre e Pitch Bend do SOM 08 indevidamente.

### Correção aplicada
- [x] Preservar a identificação dos canais MIDI 9–16 para a interface/resumo e eventual controle de pistas do Arranjador.
- [x] Impedir que CC de voz, Note On/Off, Program Change e Pitch Bend dos canais 9–16 sejam roteados para os oito SLOTs principais.
- [x] Remover o clamp de canal no roteamento dos SLOTs 1–8; os índices são usados somente após validação explícita.
- [ ] Confirmar build Debug APK verde após esta revisão.
- [ ] Testar com controlador: notas/CC nos canais 1–8 devem afetar somente o SLOT correspondente; canais 9–16 não devem disparar nem alterar o SOM 08.

**Status:** correção de roteamento aplicada no código; aguardando build verde e teste físico MIDI.


## Pedido 034 — Isolar notas simultâneas por canal no detector de acordes — 27/12/2026

### Problema identificado
- O detector guardava notas apenas pelo número MIDI. Quando a mesma nota era recebida em canais diferentes, um Note Off de um canal podia liberar indevidamente a nota sustentada por outro canal.
- O método `clear()` não era sincronizado, embora o detector receba eventos MIDI e seja consultado pelo worker do Arranjador.

### Correção aplicada
- [x] Identificar cada nota pela combinação canal MIDI + número da nota.
- [x] Fazer Note On e Note Off alterarem somente a nota do canal de origem.
- [x] Manter a filtragem de canal e a faixa de notas configuradas.
- [x] Sincronizar a limpeza do estado compartilhado.
- [ ] Confirmar build Debug APK verde após a alteração.
- [ ] Validar no aparelho com dois canais MIDI tocando a mesma nota e soltando-a em momentos diferentes.

**Status:** correção aplicada; aguardando build verde e teste físico MIDI.


## Pedido 035 — Biblioteca SF2 persistente, sem reimportação e com deduplicação — 27/12/2026

### Correções implementadas
- [x] Persistir SHA-256 e lista de presets de cada SF2 no índice atômico.
- [x] Reutilizar o catálogo de presets ao abrir o app; arquivos antigos sem cache são catalogados uma vez e o índice é atualizado.
- [x] Evitar varredura de todo o armazenamento interno/externo; reconciliar somente o diretório próprio da biblioteca.
- [x] Comparar o conteúdo por SHA-256 ao importar arquivos/pastas e ignorar duplicatas mesmo com nomes ou pastas diferentes.
- [x] Informar no resumo quantos arquivos novos foram importados e quantos repetidos foram ignorados.
- [ ] Confirmar build Debug APK verde.
- [ ] Testar importação, reimportação da mesma pasta, inclusão de arquivos novos e reabertura no Android.
- [ ] Confirmar exibição dos presets e reprodução real após reiniciar o aparelho.

**Status:** código enviado para validação de compilação; testes físicos pendentes.


## Pedido 036 — Restaurar resposta dos knobs e dos controles MIDI — 27/12/2026

### Regressões identificadas
- A proteção dos canais MIDI 9–16 retornava antes do MIDI Learn e dos mapeamentos explícitos, impedindo controles aprendidos nesses canais.
- O knob MASTER (ConsoleKnob) usava um valor capturado no início do gesto, podendo aplicar incrementos a partir de um valor desatualizado.

### Correções aplicadas
- [x] Permitir MIDI Learn e regras MIDI CC/NOTE explícitas nos 16 canais.
- [x] Manter o bloqueio de roteamento padrão dos canais 9–16 para os SLOTs 1–8, sem alias para SLOT 08.
- [x] Atualizar o valor e callback lidos pelo gesto do knob MASTER durante o arraste.
- [ ] Confirmar build Debug APK verde.
- [ ] Testar knobs CH1–CH8 e MASTER na tela.
- [ ] Testar MIDI CC/NOTE mapeado nos canais 1–16 e garantir que CH 9–16 não acionem SLOT 08 sem mapeamento.

**Status:** correções enviadas para compilação; validação física pendente.


## Pedido 037 — Tocar simultaneamente todos os timbres ativos (modo CAMADAS) — 27/12/2026

### Comportamento solicitado
- Uma tecla do teclado virtual ou do controlador MIDI externo deve poder tocar simultaneamente todos os timbres/SLOTs ativos.
- Cada SLOT deve manter seu volume, pan, transposição e estado individual.
- O modo deve poder ser ligado/desligado sem perder o roteamento MIDI individual por canal.

### Implementação aplicada
- [x] Adicionado controle CAMADAS no palco, com estado persistido entre aberturas do aplicativo.
- [x] Teclado virtual dispara Note On para todos os SLOTs ativos quando CAMADAS está ligado; no modo desligado mantém o SLOT selecionado.
- [x] MIDI IN dispara para todos os SLOTs ativos quando CAMADAS está ligado, independentemente do canal de entrada; MIDI Learn e regras explícitas continuam com prioridade.
- [x] Note Off usa a lista de SLOTs capturada no Note On, evitando depender do estado/seleção atual ao soltar a tecla.
- [x] Saída MIDI do teclado virtual envia a nota nos canais correspondentes aos SLOTs acionados.
- [ ] Confirmar build Debug APK verde após esta alteração.
- [ ] Testar no aparelho com dois, quatro e oito timbres ativos; conferir volumes individuais e liberação de notas.
- [ ] Testar controlador MIDI externo nos canais 1–16, alternando CAMADAS ligado/desligado e conferindo ausência de notas presas.
- [ ] Testar com SLOTs mutados/desativados e com modo SOLO; somente os SLOTs ativos devem responder.

**Status:** implementação enviada à branch de desenvolvimento. Build e teste físico ainda pendentes; não considerar a reprodução simultânea validada até testar no Android com teclado MIDI.


## Pedido 038 — Remover trabalho desnecessário do callback de reverb — 27/12/2026

### Problema identificado
- `StereoReverb::processStereo()` chamava `ensureBuffers()` em toda amostra de áudio. Os buffers já são preparados por `setSampleRate()` antes de iniciar o stream Oboe; repetir a verificação no caminho de tempo real é trabalho desnecessário e deixa aberta a possibilidade de realocação caso o estado interno mude.

### Correção aplicada
- [x] Remover a chamada de preparação/verificação de buffers de dentro do processamento por amostra.
- [x] Marcar o processamento do reverb como `noexcept` e documentar que a preparação ocorre antes do callback.
- [x] Confirmar build Debug APK verde na execução #887.
- [ ] Testar reverb desligado e em diferentes intensidades, com oito camadas e bateria simultâneas.
- [ ] Verificar ausência de estalos, xruns e aumento de uso de CPU no aparelho.

**Status:** otimização compilada com sucesso na execução #887; testes físicos de áudio continuam pendentes. A mudança não comprova, por si só, melhoria audível.


## Pedido 039 — Mostrar no teclado as notas recebidas do controlador MIDI em tempo real — 27/12/2026

### Comportamento solicitado
- Ao pressionar uma tecla no controlador MIDI conectado, a tecla correspondente deve acender no teclado visual do PALCO em tempo real.
- Ao receber Note Off, a tecla visual deve apagar imediatamente.
- Exibir notas simultâneas e diferenciar internamente notas iguais recebidas em canais MIDI diferentes, evitando apagar a indicação enquanto outro canal ainda sustenta a mesma nota.
- Acompanhar automaticamente a oitava tocada quando a nota estiver fora da região atualmente visível e retornar à oitava configurada quando todas as teclas externas forem soltas.
- Não introduzir polling nem atrasos no caminho de áudio; a atualização visual deve usar os eventos MIDI já recebidos.

### Implementação aplicada
- [x] Rastrear Note On/Note Off por combinação canal + número da nota.
- [x] Passar as notas pressionadas para o teclado do PALCO e destacar teclas brancas/pretas e LED.
- [x] Fazer o teclado acompanhar a oitava da última nota ativa fora da região visível.
- [x] Limpar o estado visual no PANIC; desconexão deve liberar pelas mensagens Note Off já existentes.
- [ ] Confirmar build Debug APK verde.
- [ ] Testar controlador MIDI físico, acordes, notas iguais em canais diferentes, mudança automática de oitava, Note Off e desconexão.

**Status:** implementação enviada para compilação; validação física com controlador MIDI pendente.


## Pedido 040 — Tornar o processamento SoundFont e VoiceManager seguro para tempo real — 27/12/2026

### Auditoria do código atual
- [x] Confirmado que `OboeAudioStream::onAudioReady()` chama `SoundFontLoader::renderSamples()` para cada SLOT ativo.
- [x] Confirmado que `renderSamples()` usa `std::unique_lock<std::mutex>(mutex_, std::try_to_lock)`; quando perde a disputa, zera todo o bloco estéreo daquele SLOT. Isso pode causar falhas/silêncio intermitente durante Note On/Off, Sustain, Pitch Bend ou troca de preset.
- [x] Confirmado que `noteOn()`, `noteOff()`, `setSustain()`, `setPitchBend()`, `setPreset()`, `setReleaseTime()`, `loadSoundFont()` e `unload()` usam o mesmo mutex do renderizador.
- [x] Confirmado que `VoiceManager::noteOn()`, `noteOff()`, `releaseSustainedNotes()`, `allNotesOff()` e `forEachActiveVoice()` também usam mutex; o último é chamado dentro do callback Oboe. Portanto, o caminho de tempo real ainda pode bloquear, apesar das otimizações anteriores.
- [x] Confirmado que o callback não deve resolver a disputa com mutex bloqueante: isso apenas troca cortes audíveis por risco de xruns.

### Implementação necessária
- [ ] Criar fila de comandos MIDI/controle sem bloqueio para o thread de áudio (Note On/Off, Sustain, Pitch Bend, Program/Preset, All Notes Off e atualizações por SLOT).
- [ ] Fazer o thread Oboe ser o único proprietário do estado mutável do TinySoundFont durante renderização; comandos externos apenas enfileiram operações.
- [ ] Implementar troca segura de instância SF2: preparar o novo banco fora do callback, efetivar a troca no thread de áudio e adiar a liberação do banco antigo até não haver leitores ativos. Nunca fechar `tsf*` enquanto o callback o utiliza.
- [ ] Remover mutex de `VoiceManager` do callback e dos eventos, usando fila/eventos e estado de voz pertencente ao thread de áudio.
- [ ] Definir política de fila cheia sem bloquear: preservar prioridade de Note Off/All Notes Off e evitar notas presas; contabilizar descartes/overflow para diagnóstico.
- [ ] Garantir que o callback não aloque memória, não faça I/O, não espere mutex e não destrua recursos pesados.
- [ ] Adicionar testes automatizados para concorrência, overflow, troca de SF2 durante notas ativas, sustain e PANIC.
- [ ] Confirmar build Debug APK verde e realizar teste físico com 5–8 SLOTs simultâneos, incluindo troca de timbre enquanto toca; medir xruns/callback timing.

**Status:** auditoria do código concluída; risco de bloqueio e silêncio intermitente confirmado. Nenhuma correção de áudio foi marcada como implementada neste pedido. A refatoração deve ser feita em etapas pequenas, preservando a reprodução atual e validando cada etapa por build.

## Pedido 041 — Reorganizar o modal TM CONFIG em quatro abas independentes — 27/12/2026

### Estrutura e navegação
- [x] Substituir o agrupamento único PASTA MIDI & ÁUDIO por abas TIMBRES, ÁUDIO, MIDI e GERAL.
- [x] Manter FECHAR no cabeçalho, alinhado à direita e visível em todas as abas.
- [x] Destacar a aba ativa e mostrar somente o conteúdo da categoria selecionada.
- [x] Aplicar safe drawing insets para barras do sistema e recortes de tela em portrait/landscape.

### TIMBRES
- [x] Manter importação por arquivo e pasta na aba TIMBRES.
- [x] Exibir progresso e resumo da importação.
- [x] Exibir arquivos SF2 e WAV da biblioteca local; WAV fica identificado como arquivado e não é enviado ao player SF2.
- [x] Preservar a carga da biblioteca local salva no início da sessão (SoundBankLoader.loadSavedTones), sem reimportar ao abrir o modal.
- [ ] Validar importação, persistência e reabertura no aparelho.

### ÁUDIO
- [x] Separar seleção de saída e diagnóstico do motor da aba MIDI.
- [x] Exibir estado real do motor, taxa de amostragem, tamanho do buffer e modo real Exclusive/Shared por getters atômicos Oboe/JNI.
- [x] Exibir configuração LowLatency, tentativa Exclusive com fallback Shared e limiter/anti-clipping master.
- [ ] Confirmar no aparelho a leitura dos diagnósticos em diferentes saídas e rotações.

### MIDI
- [x] Separar status do controlador, seleção de entrada, MIDI OUT (canal 1–16, BANK, PROGRAM, Bank Select + Program Change e Pitch Bend) e MIDI Learn/mapeamentos.
- [x] Limitar largura dos chips de dispositivo e manter rolagem horizontal para evitar corte lateral.
- [ ] Validar conexão real com Launchkey MK4 e estado DAW/OLED no aparelho.

### GERAL
- [x] Disponibilizar tema, formato e dimensões do teclado, ajuste de oitava, busca de atualização e PANIC.
- [ ] Validar atualização, tema e PANIC no aparelho.

### Validação
- [ ] Build Debug APK verde no GitHub Actions para o commit final.
- [ ] Teste físico em portrait e landscape, com barras do sistema/recortes, e validação das quatro abas.

**Status:** implementação enviada para compilação. Teste físico ainda pendente. Os itens de build só serão concluídos após Actions verde.


## Pedido 042 — Refatorar visual e funcionalmente o modal Arranjador Inteligente — 27/12/2026

### Contraste e estados
- [x] Botões inativos usam superfície neutra, borda definida e texto da paleta principal, inclusive no tema claro.
- [x] Texto branco fica reservado aos botões ativos com fundo sólido de destaque.
- [x] Reduzir altura dos controles para 36dp e cantos para 9dp.

### Organização landscape
- [x] Cabeçalho com título, compasso/seção/acorde, indicador LED de reprodução e FECHAR.
- [x] Transporte em linha única: PLAY/PARAR, BPM −/+, TAP e BASS LOCK.
- [x] Estilos distribuídos em largura total e seções organizadas em grelha de quatro colunas.

### Pistas e editor
- [x] Mixer compacto com volume, MUTE/ON e seletor SF2 em cada pista; Bateria, Baixo e Pad/Harmonia aparecem primeiro.
- [x] Editor de seção, compassos, densidade percentual, swing, kit, preset de baixo e ações de estilo permanecem acessíveis na área rolável.
- [x] Scroll ocupa a área restante e inclui espaçamento inferior para evitar corte dos últimos controles.

### Validação
- [ ] Build Debug APK verde no GitHub Actions.
- [ ] Conferir tema claro/escuro, landscape, scroll inferior e controles no aparelho Android.

**Status:** refatoração visual enviada; aguardando build verde e validação física.


## Pedido 043 — Execução sequencial das seis fases: áudio, MIDI, SF2, arranjador e UI — 27/12/2026

**Regra de execução:** cumprir rigorosamente a ordem das fases; não pular etapas. Proibidos stub, mock, placeholder e TODO. Cada item só pode ser marcado concluído quando houver implementação funcional, build validado e, quando exigir hardware, teste físico identificado separadamente. Preservar funcionalidades existentes.

### FASE 1 — Áudio ao vivo sem travamentos (prioridade máxima)
- [ ] Auditar e limpar callback em engine_v2 / FluidLiteBridge / Oboe: zero alocação dinâmica, zero locks/mutex bloqueantes, zero I/O de disco.
- [ ] Implementar fila lock-free e troca atómica de ponteiros/recursos de áudio, com ownership seguro no thread de áudio.
- [ ] Configurar Oboe LowLatency, tentativa Exclusive e fallback Shared, sample rate alinhado ao hardware e buffer estável.
- [ ] Implementar limiter/soft-clipping no MASTER e ganho/pan estáveis em CH 1–CH 8.
- [ ] Implementar crossfade/release curto na troca de timbre e noteOff limpo em CC 64, desconexão USB e PANIC.
- [ ] Implementar voice-stealing/limite de polifonia suave para 8 camadas + arranjador.
- [ ] Testes automatizados de concorrência, overflow, troca de SF2, sustain e PANIC; build Android.
- [ ] Teste físico de áudio com 5–8 camadas e arranjador simultâneo; medir xruns/tempo de callback.

### FASE 2 — MIDI completo e Novation Launchkey MK4
- [ ] Consolidar Launchkey MK4 49 e teclado de tela em fila única sem duplicar Note On/Off.
- [ ] Implementar CC64 por canal, Pitch Bend 14-bit, CC1/7/10/11, Program Change, CC120 e CC123.
- [ ] Preservar Layer: notas CH1 distribuídas aos canais ON, ignorando MUTE.
- [ ] Mapear fixamente os oito knobs para volumes CH1–CH8.
- [ ] Mapear pads para ON/MUTE ou comandos do arranjador e retorno mínimo no OLED quando ativo.
- [ ] Testes automatizados MIDI e validação física Launchkey MK4.

### FASE 3 — Persistência de timbres e kit base (sem reimportar)
- [ ] Incluir SF2 General MIDI compacto em app/src/main/assets/soundfonts/ e extrair na primeira abertura para pasta local.
- [ ] Persistir catálogo e mapeamento CH1–CH8 em context.filesDir/soundfont_library.json com escrita atómica.
- [ ] Carregar catálogo no arranque sem reimportação completa.
- [ ] SAF: takePersistableUriPermission; varredura recursiva em background; indicador isImporting/contador; atualização imediata da lista.
- [ ] Remover fallback/override que force “Sinus / Base” ou “Cine...” sobre timbres carregados.
- [ ] Testar persistência após encerramento/reabertura e importação de pasta.

### FASE 4 — Arranjador Inteligente e detector de acordes
- [ ] Ligar PLAY/PARAR, BPM, TAP, Worship 4/4, Worship 6/8, Pop Worship, Groove/Black Gospel, Pentecostal Moderno e oito seções ao scheduler real.
- [ ] Consolidar notas em fonte única, sem transpose duplicado.
- [ ] Implementar debounce de 45–80 ms e prioridade correta de terça maior/menor e inversões.
- [ ] Exibir LED de beat e acorde com notas (ex.: Cm • C-Eb-G).
- [ ] Ligar - COMP/+ COMP ao loop e DENSIDADE ao motor.
- [ ] Expor pistas SF2 Bateria, Baixo e Harmonia/Levada; corrigir contraste, espaçamento e scroll inferior.
- [ ] Testes de scheduler, detector, compassos e densidade.

### FASE 5 — UI, Safe Area e TM CONFIG em abas
- [ ] Limpar ecrã principal: teclado + CH1–CH8 + MASTER; botão Home abaixo do knob MASTER e segundo atalho.
- [ ] Aplicar WindowInsets.statusBars/displayCutout ou safe-area-inset-top à Biblioteca e modais HOME, PALCO OLED e 2.º TECLADO.
- [ ] Garantir que notificações/Wi-Fi e botões não sejam invadidos/cortados.
- [ ] TM CONFIG em abas independentes TIMBRES | ÁUDIO | MIDI | GERAL, FECHAR visível e lista de dispositivos sem corte lateral.
- [ ] Testar portrait/landscape, recortes e navegação no aparelho.

### FASE 6 — Fecho e prova de build
- [ ] Revisão final de diff e ausência de stub/mock/placeholder/TODO introduzidos.
- [ ] Commit e push na branch melhorias/audio-midi-completo.
- [ ] Executar workflow Android e registrar run_id, estado final success/failure, arquivos alterados e pendências.
- [ ] Não declarar conclusão de teste físico sem evidência do aparelho.

**Status geral:** registrado; execução iniciada pela FASE 1. Nenhuma fase deste pedido está concluída.


## Pedido 044 — Refinar modal HOME • CENTRAL DE CONTROLE — 27/12/2026

### Ajustes implementados
- [x] Substituir superfície lavada por fundo baseado em `palette.background`, borda de acento nítida e elevação; superfícies internas usam `palette.surface` com borda.
- [x] Aplicar safe drawing insets e margem interna superior/lateral para respeitar barras do sistema e recortes.
- [x] Manter STATUS MIDI e TEMAS • 10/10 na mesma linha, com pesos proporcionais e sem espaço vazio excessivo.
- [x] Permitir avançar o tema com toque direto no controle TEMAS e abrir o seletor pelo indicador adjacente.
- [x] Uniformizar os 12 destinos em grade 3x4, com botões compactos de 40–42dp; PANIC é o único destino com destaque de perigo.
- [x] Remover PAUSA como barra isolada; agrupar PAUSA com resumo MIDI/CC64 no rodapé e preservar o X funcional.
- [ ] Confirmar build Debug APK verde no GitHub Actions.
- [ ] Validar visualmente no Android em portrait/landscape, tema claro/escuro, safe area e leitura de STATUS MIDI/CC64.

**Status:** implementação enviada à branch `melhorias/audio-midi-completo`; aguardando build verde e validação visual no aparelho. O build não substitui a inspeção física.


## Pedido 045 — Corrigir layout MÓDULOS / FADERS e impedir canais ocultos — 27/12/2026

### Problemas observados nas capturas do aparelho
- [x] Faders verticais excessivamente altos ocupavam quase toda a tela e deixavam os controles inferiores fora da área visível.
- [x] Organização em rolagem horizontal escondia parcialmente CH 8 e MASTER.
- [x] Tiras com proporção e espaçamento inadequados para portrait e landscape.

### Ajustes implementados
- [x] Trocar a fileira horizontal por grade responsiva: 4 canais por linha em landscape e 2 em portrait.
- [x] Reduzir e limitar a altura do fader, com valor percentual legível ao lado.
- [x] Disponibilizar PAN com slider e leitura L/CENTER/R em cada canal.
- [x] Colocar MUTE, SOLO, FX, TIMBRE e ON/OFF dentro da própria tira.
- [x] Manter cabeçalho OLED do canal e destaque do canal selecionado.
- [x] Colocar MASTER após os oito canais na mesma rolagem vertical, sem corte lateral.
- [x] Confirmar compilação Debug APK verde no GitHub Actions (run #924 e publicação completa no run #925, conclusão success).
- [ ] Validar no aparelho os oito canais, PAN, volume, MUTE, SOLO, FX, biblioteca e MASTER em portrait/landscape.

**Status:** código enviado e compilação Debug APK aprovada no GitHub Actions (run #924); publicação e upload do APK também aprovados no run #925. Validação física ainda pendente. A grade foi implementada, mas não declarar validada antes do build e da inspeção no aparelho.


## Pedido 046 — Controle manual e persistente da orientação da tela — 27/12/2026

### Implementação
- [x] Adicionar no HOME • CENTRAL DE CONTROLE a seção ORIENTAÇÃO DA TELA.
- [x] Opção AUTO: permite rotação automática em todos os sensores.
- [x] Opção VERTICAL: trava em portrait.
- [x] Opção HORIZONTAL ↶: trava em reverse landscape.
- [x] Opção HORIZONTAL ↷: trava em landscape.
- [x] Salvar escolha em SharedPreferences (`tmteclas_display/screen_orientation`).
- [x] Restaurar a orientação escolhida na abertura da MainActivity, antes de montar a interface.
- [x] Confirmar build Debug APK verde no GitHub Actions (run #924 e publicação completa no run #925, conclusão success).
- [ ] Testar no aparelho as quatro opções, persistência após fechar/abrir e comportamento dos modais/teclado.

**Status:** código enviado e compilação Debug APK aprovada no GitHub Actions (run #924); publicação e upload do APK também aprovados no run #925. Validação física ainda pendente. AUTO usa `SCREEN_ORIENTATION_FULL_SENSOR`; as opções horizontais usam landscape e reverseLandscape.


## Pedido 047 — Corrigir atribuição dos presets SF2 nas pistas do Arranjador — 27/12/2026

### Problema identificado
- A seleção de um timbre SF2 na pista atualizava somente o caminho do arquivo (soundFontPath).
- Os campos bank e preset continuavam com os valores anteriores (normalmente zero); em seguida, o efeito de sincronização carregava o arquivo e aplicava esse preset antigo.
- Assim, o nome/caminho do SF2 selecionado não garantia que o banco e o programa escolhidos fossem usados na reprodução.

### Correção aplicada
- [x] Ao selecionar um SF2 na pista, salvar também tone.bank e tone.program em ArrangerTrackSettings.
- [x] Reativar a pista após a atribuição, preservando seu volume e demais configurações.
- [x] Alteração enviada à branch melhorias/audio-midi-completo, commit 601e4e94bb9190805afd79caa27a968ee882fa50.

### Próximas validações e correções
- [x] Tratar falha real de carregamento: o motor não registra caminho SF2 inválido, descarrega o timbre inválido e retorna falha; o app desativa e limpa a atribuição que não carregou e grava diagnóstico com o nome da pista.
- [x] Corrigir limite JNI de carregamento SF2: a ponte rejeitava slots a partir de 10, embora as pistas do Arranjador usem camadas 10–15; agora valida contra `tmt::core::kMaxLayers`.
- [ ] Confirmar que cada pista usa seu próprio canal/camada e seu próprio SF2 sem interferir nas demais.
- [x] Impedir que KIT/BAIXO da seção sobrescrevam banco/programa de uma pista com SF2 explicitamente atribuído; presets de seção continuam como fallback quando a pista não tem arquivo SF2.
- [x] Tratar falha de carregamento do SF2 na pista sem manter seleção visual falsa.
- [x] Confirmar build Debug APK verde no GitHub Actions (run #939, commit 02a0e19bf51f023ded2d48d0b81c4a260ff9c1b8; Build Debug APK, publicação e upload do artifact concluídos com sucesso).
- [x] Revalidar no motor se o SF2 da camada continua realmente carregado antes de confiar no cache Kotlin; se o motor descarregar/recarregar e o SF2 falhar, tentar carregá-lo novamente em vez de manter cache falso.
- [ ] Confirmar build Debug APK verde com a nova consulta JNI de estado SF2 por camada.
- [ ] Testar no aparelho bateria, baixo, pad, guitarra/arp, teclas e percussão com SF2 diferentes, além de troca de preset durante reprodução.

Status: seleção de banco/programa, proteção contra sobrescrita do scheduler, limite JNI e tratamento de falha no carregamento corrigidos. A recarga desnecessária dos SF2 quando volume/ON muda também foi corrigida. Build #939 verde (commit 02a0e19), com compilação Debug APK, publicação e upload concluídos. Após a auditoria, foi adicionada consulta JNI por camada para validar o estado real do SF2 antes de reutilizar o cache Kotlin; a nova alteração ainda aguarda build. A correção do scheduler para permitir eventos de BAIXO sem SF2 próprio, usando o preset fallback da seção quando a pista está habilitada, foi compilada e publicada no build #938 (commit f1a343d), também com todas as etapas concluídas com sucesso. Permanecem pendentes a confirmação de independência das seis camadas/canais e o teste físico no aparelho com seis SF2 diferentes, incluindo troca de preset durante reprodução. Não considerar integração SF2 do Arranjador concluída antes dessas validações.


## Pedido 048 — Eliminar travamentos ao selecionar timbres SF2 na galeria (28/12/2026)

| Item | Status | Evidência |
|---|---|---|
| Seleção SF2 dos canais CH 1–CH 8 em background | ✅ Implementado | A abertura/preparação JNI é executada em `Dispatchers.IO`; callbacks da UI não aguardam a carga. |
| Cancelar seleção anterior e evitar fila de I/O por canal | ✅ Implementado | Job e geração por canal; Mutex serializa a chamada JNI não cancelável e descarta resultados obsoletos. |
| Restauração dos timbres no boot fora da Main thread | ✅ Implementado | Inicialização do engine, restauração dos caminhos e presets executados em `Dispatchers.IO`. |
| Cache persistente de metadados/presets | ✅ Implementado | `context.filesDir/soundfont_library.json`, `AtomicFile`, marcador `presetsCached`; índice normal não faz varredura recursiva. SF2 legados sem cache são analisados uma vez em background. |
| Swap do SF2 sem bloquear callback de áudio | ✅ Reforçado | Loader prepara TSF temporário, publica ponteiro atomicamente e preserva timbre anterior quando a nova carga falha; callback não adquire mutex de carga. |
| Feedback de carregamento por canal | ✅ Implementado | Nome temporário “Carregando CH N” e estado de progresso identificam CH 1–CH 8; resultado antigo não sobrescreve a seleção mais recente. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Confirmar compilação, publicação e upload do artefato após os commits deste pedido. |
| Teste físico de latência/ANR em aparelho | ⬜ Pendente | Requer selecionar rapidamente vários SF2 no aparelho e observar UI/áudio; build verde não substitui teste físico. |


## Pedido 049 — Reduzir demora de ativação e travamento ao trocar timbres (28/12/2026)

| Item | Status | Evidência |
|---|---|---|
| Não recarregar o mesmo SF2 ao trocar apenas o preset | ✅ Implementado | Antes de abrir o arquivo, compara o caminho ativo do canal e consulta `nativeIsLayerSoundFontLoaded`; quando é o mesmo SoundFont, aplica somente banco/programa. |
| Evitar recomputação da galeria em cada recomposição da UI | ✅ Implementado | Snapshot derivado da biblioteca e memoização de filtros, ordenação, agrupamento e listas de presets em `LiveStageUi.kt`. |
| Revalidar ativação rápida no aparelho | ⬜ Pendente | Testar alternância de presets dentro do mesmo SF2 e troca entre SF2 diferentes. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Commit de implementação enviado; aguardar compilação, publicação e upload. |


## Pedido 050 — Cache LRU de SoundFonts e diagnóstico de latência na galeria (28/12/2026)

| Item | Status | Evidência |
|---|---|---|
| Reuso de SF2 parseado por canal (LRU) | ✅ Implementado | Cada canal mantém até 2 instâncias TSF inativas em LRU; cache hit reaproveita o banco parseado, limpa vozes antigas e reaplica taxa de saída. A instância é exclusiva do canal. |
| Arquivo local sem SAF no clique | ✅ Implementado | Seleção usa `internalPath` em `filesDir/tmteclas_library`; valida arquivo local legível e tamanho antes da JNI. SAF permanece apenas no fluxo de importação. |
| Feedback isolado por canal | ✅ Implementado | Estado `toneLoadingStates[CH]` separado de `layers` e `importProgress`; o indicador filho lê somente o estado do canal correspondente. |
| Instrumentação de resolução | ✅ Implementado | Logcat `TMTeclasSF2`: `file_resolve_ms`, validade local e bytes; JNI registra `file_resolve_ms` da conversão do caminho. |
| Instrumentação parse/load e swap | ✅ Implementado | Logcat `TMTeclasSF2`: `cache=hit/miss`, `parse_ms`, `swap_wait_ms`, `load_ms` e `engine_swap_ms`. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Commits de implementação enviados; aguardar build final, publicação e upload do APK. |
| Medição real no aparelho | ⬜ Pendente | Coletar Logcat ao alternar SF2 e verificar valores acima de 30–50 ms; build não substitui teste físico. |


## Pedido 051 — Interface Montage M para o Módulo de Som (28/12/2026)

| Item | Status | Evidência |
|---|---|---|
| Substituir a tela MÓDULOS por interface workstation inspirada no Montage M | ✅ Implementado no código | Cabeçalho PERFORMANCE/BANK, status Launchkey MK4 49, BPM/TAP, HOME/CONFIG, SCENE 1–8, SUPER KNOB, teclado, canais PART 1–8 / CH 1–CH 8 e MASTER. |
| PARTs conectadas aos canais e motor existentes | ✅ Implementado no código | Reutiliza callbacks de CH 1–CH 8, estado `layers`, teclado do palco, Oboe/AudioBridge e PANIC existentes; nenhuma instância adicional de áudio criada. |
| Controles de volume, PAN, MUTE, SOLO, FX, TIMBRE e ON | ✅ Implementado no código | Cada controle chama os callbacks já usados pelo mixer atual; FX abre a tela de efeitos existente. |
| SCENE 1–8 com persistência | ✅ Implementado no código | Pressionar uma cena carrega o snapshot; toque longo grava ON, volume, PAN, transposição e timbre quando disponível em SharedPreferences. |
| Responsividade e safe area | ✅ Implementado no código | Dialog full-screen com safeDrawingPadding; faixas dos canais usam rolagem horizontal e mantêm largura mínima para os controles. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Aguardar compilação após os commits deste pedido. |
| Validação física em landscape e com Launchkey | ⬜ Pendente | Confirmar leitura, toque, troca de timbres, cenas e controles no aparelho/controlador. |

Observação: o SUPER KNOB está ligado ao volume MASTER real (mix geral). Os medidores são indicadores visuais simplificados, pois o motor atual não expõe telemetria RMS por canal à UI. O status Launchkey MK4 49 é identificação visual e não prova conexão física do controlador.


## Pedido 052 — Mixer por canal: FX Send real e base para Super Knob (28/12/2026)

| Item | Status | Evidência |
|---|---|---|
| Expor FX Send por canal na ponte Kotlin/JNI/C++ | 🟡 Em implementação | API `nativeSetLayerFxSend` e setter do motor adicionados; aguarda build. |
| Separar bus dry e retorno de reverb por layer | 🟡 Em implementação | Cada canal envia seu sinal ao bus FX conforme `LayerConfig.reverbSend`; o dry permanece separado. |
| Suavizar mudanças de FX Send sem bloquear o callback | 🟡 Em implementação | `ParamSmoother` por layer, alvo lido do estado atômico do motor no callback; sem mutex ou alocação no callback. |
| Super Knob com macros configuráveis por canal | ⬜ Pendente | Definir estado de macro por canal e conectar controle da UI. |
| Scenes 1–8 com mute/solo/FX Send e transição curta | ⬜ Pendente | Snapshot atual não cobre todos os parâmetros; transição de notas precisa ser integrada. |
| Zonas Layer/Split e KBD CTRL | ⬜ Pendente | Implementar limites de nota e roteamento preservando NoteOff/CC64. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Confirmar compilação após alterações nativas e JNI. |
| Teste físico de áudio/MIDI | ⬜ Pendente | Validar retorno FX por canal, sustain e transições no aparelho/controlador. |

## Pedido 053 — Diagnóstico / Benchmark real da Biblioteca de Timbres (28/12/2026)

| Item | Status | Evidência / observação |
|---|---|---|
| Cronometrar seleção com elapsedRealtimeNanos e canal CH 1–CH 8 | 🟡 Implementado no Kotlin | Registro em memória por seleção, com nome, bytes, canal, resolução, chamada JNI de carga, seleção de preset e tempo total até atualizar o estado do canal. |
| Distinguir cache ativo por canal | 🟡 Parcial | HIT é identificado quando o mesmo SoundFont já está carregado no canal. MISS/RELOAD também pode reutilizar o LRU nativo; a distinção exata do cache LRU vem do Logcat TMTeclasSF2 (cache=hit/miss). |
| Medir parse e espera de swap do engine | 🟡 Log nativo existente | SoundFontLoader.cpp já registra load_ms, cache, parse_ms e swap_wait_ms no Logcat TMTeclasSF2; o relatório exportado identifica que esses campos devem ser coletados no Logcat, sem fabricar valores ou confundir a duração da chamada JNI com o swap interno. |
| Histórico de sessão e controles TESTE ON/OFF, contador, COPIAR RELATÓRIO e LIMPAR | 🟡 Implementado no código | Histórico em memória; copiar usa ClipboardManager Android e exibe Toast. |
| Pré-escuta no primeiro toque e confirmar/fechar no segundo | 🟡 Fluxo existente preservado | Primeiro toque chama applyToneToSlot; segundo toque no mesmo item dentro da janela atual fecha a biblioteca. |
| Build Debug APK verde | ⬜ Aguardando GitHub Actions | Confirmar compilação após as alterações. |
| Medição em aparelho real | ⬜ Pendente | Selecionar e revisitar timbres no aparelho; comparar relatório com Logcat TMTeclasSF2 e verificar áudio/MIDI. |

**Limitação explícita da primeira versão:** load_call_ms mede a chamada JNI completa (inclui o trabalho síncrono de carga e publicação); select_preset_ms mede separadamente a chamada de preset. O relatório não atribui um tempo fictício ao swap. Para separar parse/cache/swap por clique dentro do texto copiado, é necessária uma API nativa de retorno estruturado dos tempos do SoundFontLoader; atualmente esses valores estão disponíveis no Logcat nativo.

## Pedido 054 — Refinamento visual Montage M do Módulo de Som (28/12/2026)

| Item | Status | Evidência / observação |
|---|---|---|
| Safe area no diálogo e encaixe dos painéis | 🟡 Implementado no layout | Dialog full-screen mantém safeDrawingPadding; cabeçalho, cenas e área principal respeitam as bordas seguras. Validar landscape/portrait no aparelho. |
| Cabeçalho PERFORMANCE/BANK, BPM/TAP/HOME/CONFIG e status MIDI | 🟡 Implementado no código | Status do Launchkey usa o estado MIDI atual da tela; indicador não presume conexão quando o controlador está desconectado. |
| SCENE 1–8 e atalho SEGURE P/ SALVAR | ✅ Preservado | Mantidos callbacks de carregar e salvar cena por toque longo. |
| Tiras PART 1–8 / CH 1–8 | 🟡 Refinadas | Oito colunas compactas com nome em linha única, knob de volume, indicador vertical derivado do volume, PAN, MUTE/SOLO/FX, TIMBRE e ON/OFF; todos os comandos continuam ligados aos callbacks originais por índice de canal. |
| SUPER KNOB, teclado, LEVEL/OCTAVE/TRANSPOSE, MASTER e PANIC | 🟡 Preservados/refinados | SUPER KNOB continua ligado ao volume master; teclado e PANIC mantêm callbacks existentes. Medidor por canal é visual derivado do volume, não telemetria RMS do motor. |
| Oboe / FluidLiteBridge, cache filesDir/soundfont_library.json e CC64 | 🟡 Sem alteração intencional | Nenhum código de motor, JNI, persistência de biblioteca ou tratamento CC64 foi alterado neste pedido. Requer build e teste funcional no aparelho. |
| Macro real do SUPER KNOB além do MASTER MIX | ⬜ Pendente | A tela ainda expõe apenas o vínculo real existente com volume master; macros multi-parâmetro não foram inventadas nem simuladas. |
| Build Android verde | ⬜ Aguardando GitHub Actions | Confirmar compilação do commit final deste pedido. |
| Teste físico de layout e paridade MIDI/áudio | ⬜ Pendente | Validar safe areas em portrait/landscape, oito canais, controlador, CC64, PANIC, seleção de timbres e áudio. |


**Correção pós-build #967:** o log identificou erros de compilação no benchmark anterior (elapsedMs declarado após uso em função local e argumento readyMs inexistente no finish). O helper foi movido antes da função que o utiliza no commit 19acf10; a incompatibilidade de `readyMs` foi corrigida em `MainActivity.kt`, commit `febd687848cabc21c9700d5b7da1dd892539687f`. Build Debug APK aprovado no GitHub Actions run **#970** (ID `52363072378`), incluindo compilação, publicação da release e upload do artefato. A validação física do benchmark no aparelho permanece pendente.


## Pedido 055 — Registrar e analisar benchmark físico de timbres (28/12/2026)

**Dispositivo:** Samsung SM-S938B · Android 17 · RAM livre aproximada: 3.613 MB · 11 medições.

**Resultado consolidado:** mediana de seleção **563,734 ms**; média **4.327,919 ms** (fortemente elevada pelos três carregamentos acima de 5 s); 7 de 11 seleções abaixo de 1 s. Os tempos abaixo são os valores reportados pelo app em `TOTAL_MS`; `LOAD_CALL_MS` inclui a chamada JNI e não deve ser confundido com parse puro ou swap isolado.

| Nº | Timbre | Tamanho MB | Canal | Load call ms | Total ms | Resultado |
|---:|---|---:|---|---:|---:|---|
| 1 | AmbGuitarLirakeys | 102,45 | CH 1 | 379,251 | 382,737 | OK |
| 2 | Amber Upright | 611,77 | CH 1 | 2.153,211 | 2.155,471 | OK |
| 3 | C7 Natural Keyskape | 1.355,33 | CH 1 | 22.806,557 | 22.814,353 | OK |
| 4 | Amber Upright | 611,77 | CH 1 | 3,583 | 7,125 | OK |
| 5 | BluGrand studiologi | 1.003,19 | CH 1 | 13.946,269 | 13.968,505 | OK |
| 6 | Drums Yamaha | 2,60 | CH 1 | 497,535 | 516,768 | OK |
| 7 | DX Rubba Roads | 509,21 | CH 1 | 5.488,677 | 5.496,177 | OK |
| 8 | Fantasy 90 | 27,19 | CH 1 | 389,730 | 392,329 | OK |
| 9 | FX Worship | 55,19 | CH 1 | 892,349 | 895,420 | OK |
| 10 | galax 6 camadas | 131,24 | CH 1 | 561,364 | 563,734 | OK |
| 11 | Galaxy DX | 47,97 | CH 1 | 412,601 | 414,488 | OK |

**Leitura técnica:**
- O maior gargalo medido foi C7 Natural Keyskape (22,8 s), seguido de BluGrand studiologi (13,9 s) e DX Rubba Roads (5,49 s).
- Amber Upright caiu de 2.153,211 ms para 3,583 ms na segunda seleção. Como o cache nativo mantém bancos LRU e essa seleção ocorreu após carregar outros arquivos, o resultado é compatível com reutilização LRU; o relatório atual, porém, registra apenas `MISS/RELOAD (ou LRU nativo)` e não prova qual caminho ocorreu.
- Todos os 11 carregamentos reportaram OK. Isso comprova que a seleção terminou sem falha reportada, mas não comprova ausência de estalos, bloqueios perceptíveis ou xruns durante reprodução.
- A RAM livre aproximada foi anotada, mas não há leitura de pico de memória por operação; não atribuir os tempos altos a falta de RAM sem medição.

| Próxima ação | Status |
|---|---|
| Incorporar o relatório físico como baseline de desempenho | ✅ Dados recebidos e registrados |
| Expor ao benchmark Kotlin o resultado nativo real do cache (hit/miss), parse_ms e swap_wait_ms por seleção, sem depender de coleta manual de Logcat | ⬜ Pendente |
| Investigar os carregamentos de 22,8 s / 13,9 s / 5,49 s e reduzir latência sem bloquear callback de áudio nem descartar o timbre anterior em caso de falha | ⬜ Pendente |
| Repetir benchmark após otimização, com os mesmos arquivos e sequência, comparando primeira carga e cache LRU | ⬜ Pendente |
| Validar áudio contínuo, ausência de ANR/estalos/xruns e uso de memória no aparelho | ⬜ Pendente |



## Pedido 056 — Expor diagnóstico nativo real de cache/parse/swap no benchmark (28/12/2026)

**Correção e validação de build (28/12/2026):** o build #981 identificou incompatibilidade na chamada de `ToneSelectionBenchmark.finish` em `MainActivity.kt`; a mensagem de erro estava na posição de `nativeParseMs` (`Double`). Corrigido com argumento nomeado `error = ...` no commit `46a12a84a3f48c918e7d4d4159ceb65d3ebbd7bc`. O build #982 foi cancelado porque um commit posterior iniciou nova execução. **Build #983 (run 52375893722), no commit `2189bf2d2a4b73d1389aed21102a0ac7ab7075e2`, concluiu com sucesso:** job `build`, etapa `Build Debug APK`, publicação e upload do artefato todos verdes.


| Item | Status | Evidência |
|---|---|---|
| Retornar diagnóstico estruturado do SoundFontLoader (cache LRU hit/miss, parse_ms, swap_wait_ms e load_ms com precisão sub-ms) | 🟢 Implementado e compilado | Estrutura nativa protegida pelo mutex do loader; tempos em milissegundos fracionários. |
| Disponibilizar diagnóstico por canal via Oboe/JNI sem executar trabalho no callback de áudio | 🟢 Implementado e compilado | Getter é chamado no thread de seleção após a carga JNI terminar. |
| Incluir cache LRU real, parse_ms e swap_wait_ms no relatório copiado do benchmark | 🟡 Implementado no código; aguardando build | Colunas novas; valor -1.000 indica dado indisponível ou timbre já ativo. |
| Corrigir semântica de swap_wait_ms para medir somente a espera dos leitores de renderização | 🟡 Implementado no código; aguardando build | Medição encerrada imediatamente após o contador renderReaders_ zerar, antes da limpeza/LRU. |
| Build Android verde | 🟢 Build #983 verde | Debug APK, publicação e upload do artefato concluídos com sucesso. |
| Inspecionar logs do novo relatório no aparelho | 🟢 Dados recebidos | Relatório de 10 medições recebido em 28/12/2026; cache real, parse_ms e swap_wait_ms foram analisados. |
| Repetir benchmark físico com os mesmos SF2 e sequência do Pedido 055 | 🟡 Parcial | Novo relatório recebido; sequência/arquivos não são idênticos ao baseline 055, então a comparação direta é limitada. |

**Benchmark físico complementar recebido (28/12/2026):** Samsung SM-S938B · Android 17 · RAM livre aproximada: 1.531 MB · 10 medições. Nove seleções SF2 concluíram OK; uma seleção "Sinus / Base" falhou com "Formato não reproduzível" antes da chamada JNI, porque o item não passou pela verificação de formato SF2. O relatório não informa o formato exato desse item; arquivos WAV podem ser importados, mas a reprodução WAV não está implementada. Entre as nove seleções OK, mediana de TOTAL_MS **552,599 ms**, média **1.073,631 ms**, e 5/9 abaixo de 1 s. O parse representou praticamente todo o LOAD_CALL_MS nas cargas frias; SWAP_WAIT_MS foi 0,000 ms nas medições válidas. Maribumba já ativo no canal teve LOAD_CALL_MS de 0,001 ms, com diagnóstico nativo indisponível (-1.000).

| Nº | Timbre | Cache | Parse ms | Swap wait ms | Load call ms | Total ms | Resultado |
|---:|---|---|---:|---:|---:|---:|---|
| 1 | Sinus / Base | N/D | -1,000 | -1,000 | 0,000 | 0,455 | Falha: formato não reproduzível |
| 2 | AmbGuitarLirakeys | MISS | 497,948 | 0,000 | 498,157 | 504,688 | OK |
| 3 | Black Upright | MISS | 1.111,492 | 0,000 | 1.111,637 | 1.114,962 | OK |
| 4 | Cordas Tchambe | MISS | 549,368 | 0,000 | 549,503 | 552,599 | OK |
| 5 | Black Upright | MISS | 1.084,112 | 0,000 | 1.279,624 | 1.282,449 | OK |
| 6 | Amber Upright | MISS | 2.853,467 | 0,000 | 2.879,949 | 2.884,289 | OK |
| 7 | Drums Yamaha | MISS | 15,745 | 0,000 | 69,047 | 74,152 | OK |
| 8 | DX Rubba Roads | MISS | 3.076,130 | 0,000 | 3.102,371 | 3.107,558 | OK |
| 9 | FM-Growth | MISS | 80,884 | 0,000 | 133,281 | 136,008 | OK |
| 10 | Maribumba | HIT (já ativo) | -1,000 | -1,000 | 0,001 | 5,974 | OK |

**Leitura técnica:** o parse é o gargalo dominante das cargas frias; não há evidência de espera relevante pelos leitores de renderização nesta amostra. Black Upright voltou a ser reportado como MISS após ter sido selecionado anteriormente. A inspeção do fluxo nativo mostrou que um SoundFont cuja transição terminou era promovido ao LRU somente depois da busca da seleção atual, provocando um parse redundante nessa revisita. RAM livre de 1.531 MB é menor que a amostra anterior (3.613 MB), mas não existe medição de pico por operação; não atribuir causalidade à RAM sem telemetria adicional.

## Pedido 057 — Corrigir promoção tardia do cache LRU de SoundFonts (28/12/2026)

| Item | Status | Evidência / observação |
|---|---|---|
| Promover bancos cuja transição já terminou antes de procurar o arquivo solicitado no LRU | 🟢 Implementado e compilado | Evita parse redundante quando o banco solicitado já está em finishedTransitionTsf_; commit b7172b0a8dda8003757a7ea345756308bd122140. |
| Tratar conclusão de transição ocorrida durante uma nova carga | 🟢 Correção adicional compilada | Após renderReaders_ zerar, recolhe uma conclusão tardia e usa previousTransitionPath capturado na transação do writer; commit eb88c9de20b5c3f7a0fefa90eb31c663c0e7d6c7. |
| Preservar segurança de ponteiros e transição de áudio durante a promoção | 🟢 Compilado; estabilidade física pendente | Promoções e descarte ocorrem sob writerMutex_; a coleta tardia espera todos os leitores de renderização saírem. A compilação não comprova estabilidade em execução. |
| Confirmar build Android verde | 🟢 Build #989 aprovado | Run ID 52382147559, commit eb88c9de20b5c3f7a0fefa90eb31c663c0e7d6c7; compilação Debug, publicação da atualização e upload do artefato concluídos. |
| Repetir sequência Black Upright → Cordas Tchambe → Black Upright e verificar HIT (LRU nativo) | ⬜ Pendente | A segunda seleção de Black Upright deve demonstrar o hit se a transição anterior já tiver terminado. |
| Validar áudio sem estalos, interrupções, ANR ou xruns | ⬜ Pendente | Teste físico necessário após instalar a versão compilada. |
| Definir tratamento de timbres WAV / "Sinus / Base" | ⬜ Pendente | Seleção atual recusa formatos diferentes de SF2; o relatório não identifica o formato exato de Sinus / Base. WAV é importável, mas o motor não o reproduz. Tratar em pedido separado sem mascarar a limitação. |



## Pedido 058 — Investigar encerramento do app ao carregar SoundFonts grandes (28/12/2026)

**Relato físico recebido:** no Samsung SM-S938B / Android 17, ao selecionar Black Upright o piano demora e o aplicativo fecha. O fechamento também ocorre com outros timbres, com maior frequência nos bancos grandes (aproximadamente 800 MB a 1 GB ou mais). Alguns bancos menores carregam normalmente. O usuário não consegue confirmar se o relatório anterior é da execução atual ou de uma execução anterior; portanto, esse relatório não será usado como validação deste teste.

| Item | Status | Evidência / observação |
|---|---|---|
| Registrar a falha de encerramento com bancos grandes | 🟡 Relato físico recebido | Falha relatada pelo usuário; ainda sem tombstone/Logcat que identifique a causa exata. |
| Auditar pico de memória durante inspeção, parse e troca de SF2 | 🟡 Parcial | Confirmado que a enumeração de presets via JNI chamava tsf_load_filename() e fazia parse integral só para listar metadados. Substituída por leitura direta do RIFF LIST/pdta/phdr, sem instanciar TinySoundFont nem carregar sample data (commits 7f44e4a e 594ddaa); build e teste de compatibilidade ainda pendentes. SoundFontLoader::inspectFile() também contém parse integral e precisa ser migrada/confirmada sem uso. loadSoundFont() ainda faz parse real e publica o banco novo antes de liberar os anteriores, possível pico de memória. |
| Auditar retenção do cache LRU por canal e orçamento global de memória | ⬜ Pendente | kMaxCachedBanks = 2 é aplicado por instância de SoundFontLoader, não como limite global por app. Com vários canais, bancos grandes podem permanecer retidos simultaneamente. |
| Eliminar parse completo durante importação/listagem de presets | 🟡 Implementado no código; aguardando build | `nativeListSoundFontPresets()` agora lê somente os registros `phdr` do SF2, evitando alocar/decodificar os dados de amostra ao importar, reabrir a biblioteca ou montar a lista de presets. Commits `7f44e4ac72fae5a0f38ed7c83b2d33db5741d6a1` e `594ddaa9286caa10852145704287f95a9e9f1cb9`. |
| Identificar causa exata (OOM/LMK, exceção ou falha nativa) | ⬜ Pendente | Obter Logcat/tombstone ou telemetria de memória; não atribuir definitivamente a OOM sem evidência do sistema. |
| Implementar carregamento seguro para bancos grandes, com orçamento de memória e liberação controlada de cache | ⬜ Pendente | Não reduzir qualidade nem remover o timbre ativo antes de confirmar que o novo banco foi carregado com sucesso. Preservar áudio/callback sem alocação ou mutex no thread de renderização. |
| Build Android verde e teste físico com SF2 de 800 MB–1 GB | ⬜ Pendente | Build verde não substitui teste real; repetir com relatório novo e observar se o app permanece aberto e o áudio funciona. |

**Nota de segurança:** o Pedido 057 permanece com build #989 verde, mas sua validação física está bloqueada pela falha de encerramento relatada. Não marcar o cache LRU como validado até corrigir e testar a estabilidade com bancos grandes.

**Ação técnica iniciada (28/12/2026):** removido o carregamento completo de TinySoundFont do caminho `nativeListSoundFontPresets()`. A listagem/importação agora lê apenas metadados do chunk `phdr` do RIFF SF2. Isso elimina um parse de amostras desnecessário durante a importação e montagem da biblioteca; não altera o parse necessário para tocar o timbre e não comprova, por si só, a correção do encerramento em bancos grandes. Commits: `7f44e4ac72fae5a0f38ed7c83b2d33db5741d6a1` e `594ddaa9286caa10852145704287f95a9e9f1cb9`. Build e teste com SF2 válidos/sem presets/corrompidos aguardando Actions e validação.

## Pedido 059 — Aumentar polifonia SoundFont com reserva adaptativa (28/12/2026)

| Item | Status | Evidência / observação |
|---|---|---|
| Elevar o alvo de polifonia por instância SoundFont de 32 para até 128 vozes | 🟡 Implementado no código; aguardando build | `SoundFontLoader::loadSoundFont()` tenta reservar 128 vozes e aplica o limite também em bancos recuperados do cache. Commit `4dbf711a07b7eb9122005d34d8ffd48ceadaf22f`. |
| Adotar fallback de alocação para evitar falha quando 128 não couber | 🟡 Implementado no código; aguardando build | Tentativas em ordem decrescente: 128 → 96 → 64 → 48 → 32. Se nenhuma reserva funcionar, a nova carga falha de forma controlada e o banco anterior permanece sujeito à lógica de preservação já existente. |
| Expor no diagnóstico o limite de vozes efetivamente reservado por canal | ⬜ Pendente | Necessário para comprovar se cada SoundFont conseguiu 128 ou precisou de fallback. |
| Validar polifonia com acordes, sustain, camadas e 8 PARTS simultâneas no aparelho | ⬜ Pendente | Medir cortes, xruns, latência, CPU e estabilidade; não presumir que 128 por banco equivale a 1.024 notas musicais simples, pois um único Note On pode criar múltiplas vozes por regiões do SF2. |
| Build Android verde e teste físico | ⬜ Pendente | Não marcar como concluído antes do GitHub Actions e teste no Samsung SM-S938B / Android 17. |

**Critério de segurança:** 128 é o alvo máximo inicial por instância SoundFont, não uma garantia de que o aparelho sustentará todas as vozes em todos os timbres. O fallback reduz o limite reservado se a alocação falhar; o teste de áudio real determinará a polifonia sustentável.


## Pedido 060 — Polifonia global de até 512 vozes e troca de timbre respeitando sustain (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Elevar a capacidade-alvo para até 512 vozes SoundFont no conjunto das 8 PARTS | ⬜ Pendente de implementação | Orçamento global compartilhado entre PARTS; não configurar 512 em cada instância. Distribuir dinamicamente a capacidade conforme demanda, priorizando notas pressionadas/sustentadas e evitando alocações no callback de áudio. |
| Instrumentar vozes reservadas, ativas, em release e descartadas por falta de capacidade | ⬜ Pendente | Expor métricas por PART e total; medir CPU, xruns e memória para determinar capacidade sustentável. 512 é teto-alvo, não garantia incondicional em qualquer SF2/carga. |
| Implementar troca de timbre pendente enquanto sustain estiver pressionado | ⬜ Pendente de implementação | Ao selecionar outro timbre com sustain ativo, preservar o som/notas do timbre anterior; novas notas continuam no timbre anterior até soltar o pedal. Ao receber sustain OFF, liberar naturalmente as notas antigas e ativar o novo timbre para as próximas notas, sem corte abrupto. |
| Preservar notas já iniciadas e transições sem bloqueio/alocação no thread de áudio | ⬜ Pendente | Auditar SoundFontLoader, VoiceManager e roteamento das 8 PARTS; não redimensionar pools enquanto o render thread usa as instâncias. |
| Tratar memória/cache antes de ampliar pools | ⬜ Pendente | Dependência do Pedido 058: evitar que 8 PARTS e bancos SF2 grandes retenham memória excessiva ou provoquem encerramento do app. |
| Build Android verde | ⬜ Pendente | Só marcar compilado após GitHub Actions verde na branch melhorias/audio-midi-completo. |
| Teste físico no Samsung SM-S938B / Android 17 | ⬜ Pendente | Testar acordes densos, camadas, sustain, troca de timbre com pedal pressionado, 8 PARTS simultâneas, estabilidade, latência e xruns. |

**Regra de implementação:** 512 representa o teto global desejado para as 8 PARTS, com distribuição adaptativa. Não multiplicar 512 por PART nem prometer 512 vozes efetivas sem telemetria e teste no aparelho. A troca de timbre deve ser adiada até a liberação do sustain, mantendo as notas antigas no timbre de origem.

**Auditoria técnica adicional (28/12/2026):**
- GitHub Actions #998 aprovado (run ID 52403799683; commit 15484f3492a89d5346eaa08b7ab6dcdd46e00d2d). Esse resultado valida apenas a compilação do estado anterior, não os itens deste pedido.
- TinySoundFont já expõe `tsf_active_voice_count(tsf*)` e retorna contagem de vozes internas por instância. Isso permite iniciar telemetria real por PART e total sem inferir polifonia pelo número de teclas MIDI. Próxima etapa: encapsular consulta com proteção de leitor e publicar métricas agregadas fora do callback.
- `tsf_note_on` pode criar múltiplas vozes por nota conforme regiões do preset; limite de voz TSF não equivale a quantidade de notas MIDI.
- A troca de SF2 atualmente publica o banco novo imediatamente e mantém o anterior apenas por fade curto de cerca de 12 ms. Isso não atende ao sustain solicitado. A solução precisa manter a instância antiga viva enquanto o pedal estiver pressionado, encaminhar Note Off/CC64 corretamente e só ativar o banco pendente após Sustain OFF, sem liberar ponteiros usados pelo render thread.
- A alteração do orçamento global depende de telemetria e coordenação entre as instâncias; não basta aumentar `kSoundFontVoiceLimits` para 512 em cada PART.



## Continuação técnica — Pedido 060 (28/12/2026)

- GitHub Actions #999 concluído com sucesso (run ID 52404297156; commit c5bd6cafaf724aeea9c4ff87a798332dcfa07168). O build valida somente a documentação/auditoria daquele commit.
- Implementação inicial de inspeção SF2 por metadados RIFF: `SoundFontLoader::inspectFile()` deixa de instanciar TinySoundFont e contar presets após carregar os samples. Agora lê apenas cabeçalhos RIFF/LIST/pdta/phdr, validando limites e tamanho dos registros phdr.
- Implementada métrica atômica de vozes internas ativas por instância SoundFont: o render thread consulta `tsf_active_voice_count()` enquanto já mantém a proteção de leitor e publica um snapshot atômico; consumidores fora do callback podem ler por `activeVoiceCount()`. A contagem inclui a instância atual e a instância de transição enquanto ambas são efetivamente renderizadas.
- Limite importante: a métrica está disponível por objeto `SoundFontLoader`; a agregação nomeada por PART e o total global das 8 PARTS ainda dependem de localizar/integrar os proprietários dos loaders no motor de áudio. Não representa ainda o orçamento global de 512.
- Próxima etapa: compilar e validar; depois localizar a composição das 8 PARTS para agregar snapshots sem consultar ponteiros TSF fora da proteção de vida útil. Troca de timbre sob sustain e orçamento global permanecem pendentes.


## Telemetria por PART e total das 8 PARTS — Pedido 060 (28/12/2026)

- Integrada a leitura dos snapshots atômicos dos 8 loaders principais no `OboeAudioStream`: `layerSoundFontActiveVoiceCount(slot)` e `mainPartsSoundFontActiveVoiceCount()`.
- Criadas entradas JNI/Kotlin `nativeGetLayerSoundFontActiveVoiceCount(slot)` e `nativeGetMainPartsSoundFontActiveVoiceCount()`, permitindo que a interface de diagnóstico leia contagens sem acessar ponteiros TSF e sem bloquear o callback.
- O total retornado soma as vozes internas TSF dos slots 0 a 7 (SOM 01–08). Não soma Segundo Teclado, pré-escuta ou camadas do Arranger.
- A telemetria está disponível para consulta, mas ainda não há painel visual nem orçamento global que limite a soma a 512. Não confundir contagem observada com capacidade garantida.


## Pedido 061 — Seletor de teto de polifonia separado do buffer Oboe e relatório de carga (28/12/2026)

**Auditoria da branch `melhorias/audio-midi-completo` (commit auditado `39dd7d95827788eb11353454a46336bae20c1b8b`):**

- [x] Confirmar o significado do buffer Oboe: `getActualBufferSizeInFrames()` / JNI `nativeGetBufferSizeInFrames()` retorna frames de buffer de áudio. Em `OboeAudioStream::openStreamLocked()`, o código tenta configurar aproximadamente dois bursts (`setBufferSizeInFrames(burst * 2)`) e registra o tamanho efetivo informado pelo Oboe. Esse valor está relacionado ao processamento/latência, não é contagem de vozes.
- [x] Confirmar a telemetria de vozes atualmente existente: `nativeGetLayerSoundFontActiveVoiceCount()` e `nativeGetMainPartsSoundFontActiveVoiceCount()` consultam snapshots de vozes internas TinySoundFont dos slots 0–7. Não representam um teto global configurável e não são contagem do FluidLiteBridge.
- [x] Registrar que a auditoria da árvore da branch e dos arquivos Kotlin/C++ não localizou uma classe/ponte `FluidLiteBridge`, seletor numérico `256 / 512 / 1024+`, nem configuração AUTO/MÁXIMO conectada a um limite nativo. Portanto, não confirmar como existente uma função que não está presente no código auditado.
- [ ] Criar na interface uma seção independente **Polifonia (vozes)** com opções numéricas 256, 512 e 1024+ (somente os valores que o motor nativo realmente suportar), além de AUTO/MÁXIMO. Não colocar essas opções junto ao controle **Buffer Oboe (frames)**.
- [ ] Identificar o motor de síntese efetivamente usado e sua capacidade real. O teto escolhido deve ser limitado pelo máximo que o motor nativo consegue reservar/gerenciar; AUTO/MÁXIMO deve aplicar `min(teto escolhido, limite nativo real)`, reportando o valor solicitado e o efetivamente aplicado. Não criar pools de 1024+ por PART nem confundir vozes TSF com vozes FluidLite.
- [ ] Instrumentar o relatório de diagnóstico com teto solicitado, teto nativo real, teto efetivamente aplicado, vozes ativas, vozes roubadas/steal e xruns. Contadores devem ser acumulados atomicamente no callback e lidos fora dele; não adicionar locks, alocações ou I/O no thread de áudio.
- [ ] Exibir separadamente buffer Oboe em frames, taxa de amostragem e, se disponível, duração estimada do buffer em ms. O tamanho de buffer não deve alterar nem ser apresentado como polifonia.
- [ ] Adicionar teste automatizado para seleção de cada teto, clamp ao limite nativo, AUTO/MÁXIMO e contadores; validar o relatório no aparelho sob carga real.
- [ ] Build Android verde e teste físico no Samsung SM-S938B / Android 17. O build verde não substitui a medição de vozes roubadas e xruns durante teste real.

**Estado inicial:** auditoria/documentação concluída; seletor e contadores de vozes roubadas/xruns ainda não implementados. O GitHub Actions #1007 (run ID `52405146606`) concluiu com sucesso para o commit `39dd7d95827788eb11353454a46336bae20c1b8b`; esse build não valida este pedido, que foi registrado depois. Não marcar os itens pendentes como implementados.

**Complemento da auditoria técnica (28/12/2026):**
- O alvo `FluidLiteBridge` não foi localizado na árvore de código desta branch. O motor SoundFont observado usa TinySoundFont (`tsf.h`) por instância; os snapshots recentes medem vozes internas TSF nas PARTS 0–7.
- `VoiceManager` é um sintetizador auxiliar separado, com `kMaxVoices = 64` fixo. Quando cheio, `pickSlot()` rouba primeiro uma voz em release; caso contrário, a mais antiga. Atualmente não publica contador de vozes roubadas.
- O caminho Oboe registra frames efetivos do buffer, mas a auditoria não encontrou consulta/publicação de XRunCount nem contador de xruns no relatório atual.
- Portanto, 64 é a capacidade fixa apenas desse `VoiceManager`; não deve ser apresentada como polifonia total SoundFont. Do mesmo modo, a contagem TSF não comprova capacidade de 256/512/1024+ notas MIDI, pois um Note On pode abrir várias vozes por regiões do SF2.
- Próxima implementação deve instrumentar separadamente cada motor real (VoiceManager e TSF), identificar o limite configurável suportado pelo backend efetivamente usado, adicionar contadores de steal e XRunCount do Oboe, e só então conectar o seletor AUTO/MÁXIMO com clamp seguro.



## Pedido 062 — Relatório de auditoria técnica copiável no TM CONFIG (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Adicionar painel de auditoria na seção GERAL do TM CONFIG | 🟡 Implementação inicial | Painel incluído em `LiveStageUi.kt`; aguarda compilação. |
| Gerar relatório em Dispatchers.IO com dados reais do dispositivo, app, RAM, filesDir e Oboe | 🟡 Implementação inicial | Consulta sob demanda; inclui modelo/API/versão, memória, espaço, estado do stream, modo, sample rate, frames e latência estimada. |
| Incluir telemetria nativa, MIDI, biblioteca, Montage M e benchmark | 🟡 Parcial | Inclui dados realmente disponíveis no escopo da tela e identifica explicitamente métricas não expostas; CH 1–8, Scene/SUPER KNOB, portas/evento MIDI, cache LRU global, burst, xruns, steals e teto global ainda precisam de APIs/estado publicados. |
| Botões GERAR RELATÓRIO, COPIAR RELATÓRIO e LIMPAR | 🟡 Implementação inicial | Copiar usa ClipboardManager e Toast; campo monoespaçado permite visualizar/editar o texto. |
| Build Android verde | ⬜ Pendente | Não marcar até GitHub Actions concluir com sucesso. |
| Validar relatório no Samsung SM-S938B / Android 17 | ⬜ Pendente | Confirmar valores reais e cópia no aparelho. |

**Commit inicial:** `56ec0083fb5b133f6df49c880ba37164b69787e7`.

**Limites registrados:** o código atual não expõe XRunCount, burst size, contador de steals, snapshot global do cache LRU, limite global de polifonia, portas MIDI abertas/último evento, nem estado Montage M completo (8 PARTS, Scene e SUPER KNOB) ao painel. O relatório não fabrica esses valores: declara-os indisponíveis. Próxima etapa é publicar essas métricas a partir dos subsistemas proprietários e ampliar o snapshot por canal antes de marcar o pedido como completo.


## Pedido 063 — Remover “Sinus / Base (Interno)” da Biblioteca Local (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Remover a entrada sintética da UI TIMBRES | 🟡 Implementado no código | Removido o card interno fixo; a grade exibe somente itens SF2/WAV importados e estado vazio quando não houver arquivos. |
| Limpar registro legado do JSON da biblioteca | 🟡 Implementado no código | Leitura filtra o ID `internal:sinus-base` e registros equivalentes antigos; regrava o índice sem a entrada removida. |
| Preservar fallback de áudio interno | 🟡 Preservado | A remoção não altera o caminho `tone == null` que limpa a atribuição SF2 no slot e deixa o motor lidar com seu fallback interno. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions. |
| Validar biblioteca vazia e slots sem SF2 no aparelho | ⬜ Pendente | Teste físico necessário. |

**Arquivos alterados:** `LiveStageUi.kt`, `SoundBankLoader.kt`, `PEDIDOS.md`.


## Pedido 064 — Telemetria completa, estado Montage/MIDI e benchmark no TM CONFIG (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Publicar burst size, xruns/underruns, teto global, vozes TSF ativas/roubadas e métricas LRU | 🟡 Parcial | O motor já possui snapshots atômicos de vozes TSF ativas por PART; burst, xruns, steals, teto global e estatísticas LRU ainda não estão publicados. Não apresentar valores simulados. |
| Refletir TinySoundFont e remover referências residuais a FluidLiteBridge | 🟡 Parcial | O relatório já identifica TinySoundFont e registra que FluidLiteBridge não foi localizado. A busca de código nesta branch não encontrou símbolo FluidLiteBridge; revisar também documentação externa/artefatos. |
| Reportar CH 1–8, Scene ativa e SUPER KNOB | 🟡 Implementação enviada | TM CONFIG passa a listar os oito canais com ON/MUTE/SOLO, volume, pan e timbre. Scene e valor do SUPER KNOB passam a ser persistidos em preferências e reportados; a curva é explicitada como linear e o destino como MASTER MIX. FX por canal continua N/D porque o estado de send não está no modelo de UI. |
| Expor portas MIDI abertas e último evento recebido | 🟡 Implementação enviada | O gerenciador MIDI publica snapshot de portas efetivamente abertas e o último evento recebido é encaminhado ao TM CONFIG. Validar no Launchkey MK4 físico. |
| Garantir benchmark após fechar/reabrir modal | ✅ Atendido no fluxo da sessão | ToneSelectionBenchmark é singleton fora do modal e suas entradas não são apagadas ao fechar a tela; o relatório de auditoria já lê o snapshot. Persistência após encerrar o processo do app não está incluída neste critério. |
| Build Android verde e teste físico | ⬜ Pendente | Aguardar GitHub Actions para este commit. Depois validar com Launchkey MK4, alterações de Scene/SUPER KNOB e cliques de teste na biblioteca. |

**Limites importantes:** o modelo LayerUiState não contém FX send por canal; o motor ainda não publica contagem de steals, XRunCount, burst size, teto global de polifonia nem estatísticas LRU. Esses itens permanecem pendentes e não podem ser declarados concluídos por este commit.


## Pedido 065 — Corrigir seleção real de presets SoundFont no TinySoundFont (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Fazer as notas usarem o preset Bank/Program selecionado no canal TSF | 🟡 Implementação enviada | Corrigido o caminho de nota: antes chamava `tsf_note_on(..., preset_index=0)`, ignorando o preset selecionado no canal. Agora chama `tsf_channel_note_on(..., channel=0)`, que respeita `tsf_channel_set_bank_preset`. |
| Validar Bank/Program e impedir fallback silencioso para piano | 🟡 Implementação enviada | O setter valida o retorno de `tsf_channel_set_bank_preset`, publica solicitado/efetivo/status/revisão e não substitui seleção inválida por preset 0. A fila de comandos também retorna falha de enfileiramento. |
| Preservar preset selecionado ao recarregar/reutilizar SoundFont | 🟡 Implementação enviada | Antes de publicar a instância TSF carregada ou retirada do LRU, tenta restaurar o último Bank/Program efetivamente aplicado; seleção explícita posterior é confirmada pelo Kotlin. |
| Sincronizar MIDI Program Change com o estado do canal | 🟡 Implementação enviada | Program Change recebido é aplicado no mesmo slot/canal, inclusive em layer MUTE; Kotlin aguarda confirmação nativa antes de atualizar os campos persistidos. PC B0/P0 espúrio nos primeiros 1,5 s após conexão MIDI ou 1 s após seleção local é ignorado para preservar o preset escolhido. Falhas são registradas em Logcat e AudioBridgeGuard. |
| Mostrar Bank/Program solicitado e efetivo por canal no TM CONFIG | 🟡 Implementação enviada | O relatório consulta o snapshot nativo por CH 1–8 e imprime solicitado, efetivo e status do TSF. |
| Build Android verde | ✅ Aprovado | GitHub Actions #1019, run ID `52412674666`, commit `97ddcf0aedf0248d3a0a85111441bd960adfa66c`; etapas Build Debug APK, publicação e upload do artefato concluídas com sucesso. |

**Correção de compilação (28/12/2026):** o Actions #1017 (run ID `52412250619`, commit `7fc7fcb7d3f1d5e54983b73152f9d88a3628b4a0`) falhou em Kotlin porque o relatório de auditoria foi inserido em `TmTimbresConfigSheet` sem receber os estados `lastMidiEvent`, `midiPortDiagnostics`, `masterVolume`, `layers` e `soloedSlot`. A chamada e a assinatura foram corrigidas para encaminhar esses dados do `TMTeclasStageScreen` sem criar valores artificiais. Commit corretivo: `e505c2a00b101665777262d7c034e8ad1c0ae8b8`. O Actions #1019 (run ID `52412674666`, commit `97ddcf0aedf0248d3a0a85111441bd960adfa66c`) concluiu com sucesso: Build Debug APK, publicação da atualização e upload do artefato passaram. A correção está compilada; a validação de áudio continua pendente.

**Arquivos previstos:** `SoundFontLoader.h/.cpp`, `OboeAudioStream.h/.cpp`, `jni_bridge.cpp`, `MainActivity.kt`, `LiveStageUi.kt` e este `PEDIDOS.md`.


## Pedido 066 — Layout vertical embutido do Módulo de Som (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Remover a janela modal PALCO OLED e embutir o Módulo de Som na tela | 🟡 Implementado no código; aguardando build | A raiz de ModulesAndFadersScreen foi convertida de Dialog fullscreen para Box embutido, mantendo safeDrawingPadding e a ação HOME para sair do módulo. |
| Cabeçalho, BPM/TAP, HOME/CONFIG e SCENE 1–8 | 🟡 Implementado no código | Incluído título TM TECLAS • TECLAS AO SENHOR no cabeçalho PERFORMANCE/BANK; Launchkey MK4, BPM, TAP, HOME e CONFIG permanecem; faixa SCENE e SEGURE P/ SALVAR preservadas. |
| SUPER KNOB e MASTER MIX | 🟡 Implementado no código | Mantido anel/knob SUPER KNOB com persistência local e callback conectado ao mesmo onChangeMasterVolume do MASTER MIX. |
| CH 1–CH 8 em faixa horizontal com controles verticais | 🟡 Implementado no código | Cada faixa tem CH, gatilho circular único com ícone MusicNote para selecionar canal e abrir sua biblioteca, nome curto, Bank/Program/status, knob de volume, PAN, MUTE/SOLO/FX e ON/OFF. Removido botão TIMBRE duplicado. Rolagem horizontal preserva a coluna MASTER à direita. |
| Compartilhamento do estado do motor e preservação de MIDI/áudio | 🟡 Preservado no caminho de UI | Reutilizados callbacks já existentes do TMTeclasStageScreen para volume, pan, mute, solo, seleção de timbre e FX; nenhuma nova instância Oboe/TinySoundFont foi criada. CC64, PANIC e mapeamento Launchkey não foram alterados nesta mudança. |
| Build Android verde | ⬜ Aguardando GitHub Actions | O commit de UI/documentação dispara o workflow Build Teclas ao Senhor APK pelo evento push na branch melhorias/audio-midi-completo. |
| Teste físico | ⬜ Pendente | Verificar orientação retrato/paisagem, safe area, rolagem até CH8 e MASTER, toque no ícone de cada biblioteca, knobs/pan, MUTE/SOLO/FX, CC64, PANIC e Launchkey MK4. |

**Limite de validação:** o SUPER KNOB continua conectado ao estado MASTER MIX já existente; esta alteração não cria uma matriz de modulação independente para múltiplos destinos. Build verde não substitui teste de toque, áudio e MIDI no aparelho.

**Arquivo de interface alterado:** app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt.


## Pedido 067 — Alternador NORMAL / FOCO TECLADO / FOCO COLUNAS no Módulo de Som (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Alternador de três modos na mesma tela | 🟡 Implementado no código | NORMAL permanece padrão; TECLADO amplia a área do teclado e reduz a faixa CH; CANAIS estreita o teclado e amplia as colunas. Estado local do modo permanece na tela durante a troca. |
| Foco TECLADO | 🟡 Implementado no código | Teclado recebe 62% da altura útil e 24 teclas brancas; faixa inferior CH exibe indicador ON/MUTE, timbre e acesso à biblioteca. SUPER KNOB fica compacto. |
| Foco COLUNAS | 🟡 Implementado no código | CH 1–8 ampliadas para 118 dp, com VOLUME, PAN, timbre, MUTE/SOLO/FX e ON; MASTER permanece fixo à direita. Teclado vira faixa estreita. |
| Transição e safe area | 🟡 Implementado no código | `animateContentSize()` anima a reorganização; `safeDrawingPadding()` existente foi preservado. Conferir retrato/paisagem e cortes em aparelho. |
| Motor de áudio, MIDI, CC64 e PANIC | 🟡 Preservado no caminho de UI | Os três modos reutilizam os mesmos composables/callbacks `onTriggerQuickPad`, `onReleaseQuickPad`, controles dos slots e `onPanic`; nenhuma instância Oboe/TinySoundFont nova foi criada e o mapeamento Launchkey não foi alterado. Confirmar notas sustentadas durante alternância no teste físico. |
| Build Android verde | ⬜ Aguardando GitHub Actions | Só marcar após workflow do commit final concluir com sucesso. |
| Teste físico | ⬜ Pendente | Validar troca de modos com nota pressionada, sustain CC64, PANIC, Launchkey MK4, biblioteca por canal, controles CH, MASTER e safe area em retrato/paisagem. |

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e `PEDIDOS.md`.

**Nota de implementação:** a troca de modo altera somente a composição visual; não fecha/reabre o módulo, não recria o stream Oboe nem as instâncias TinySoundFont. A faixa de canais usa rolagem horizontal e mantém MASTER fora dela.

| 025 | 28/12/2026 | Adicionar seletor compacto de foco NORMAL/PIANO/CANAIS na tela principal, com expansão animada do teclado ou dos canais, MASTER acessível e continuidade do motor Oboe/TinySoundFont e MIDI. | Implementação enviada; aguardando build Android no GitHub Actions e validação física de áudio/MIDI. |


## Pedido 068 — Refinar foco visual e incorporar controles OLED aos canais (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Reposicionar e organizar NORMAL / PIANO / CANAIS | 🟡 Implementação enviada | Seletor em painel próprio com título, espaçamento, estados selecionados e botões maiores; aguardando build e conferência visual no aparelho. |
| Dar destaque visual ao foco PIANO | 🟡 Implementação enviada | Painel com fundo em gradiente escuro azulado, borda de destaque, título e subtítulo; teclado permanece no mesmo composable e callbacks de nota. |
| Dar destaque visual ao foco CANAIS | 🟡 Implementação enviada | Painel de mixer em gradiente verde-azulado, título e indicação dos controles. |
| Incorporar funções do OLED diretamente nos canais CH 1–8 | 🟡 Implementação enviada | Removida a abertura do diálogo OLED expandido; os cartões passam a mostrar nome do timbre, volume, PAN, ON/MUTE e SOLO inline, sem repetir o painel OLED. |
| Preservar áudio/MIDI e estado dos canais | 🟡 Preservado no caminho de UI | Reutilizados os callbacks já existentes de volume, pan, mute, solo e seleção. Não foi alterado o motor Oboe/TinySoundFont nem o caminho de MIDI. Validar fisicamente. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico no aparelho | ⬜ Pendente | Conferir legibilidade, encaixe em retrato/paisagem, controles CH 1–8, MASTER, áudio, CC64, PANIC e Launchkey MK4. |

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e `PEDIDOS.md`.

**Observação:** o acesso ao timbre continua pelo fluxo de biblioteca já existente; a tela OLED expandida não deve mais abrir ao tocar no cartão do canal. O menu geral FADERS permanece separado por ser uma ferramenta distinta, não o OLED do canal.

## Pedido 069 — Seletor OLED visual de timbres em todos os canais (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Abrir seletor OLED ao tocar no nome/timbre de cada CH 1–CH 8 no palco | 🟡 Implementação enviada | O toque seleciona o canal e abre o seletor OLED dedicado, sem encaminhar para a tela geral TIMBRES. |
| Criar apresentação visual de instrumento e timbre atual | 🟡 Implementação enviada | Painel OLED com cabeçalho TM SOUND, identificação do canal, ilustração por família de instrumento, nome do timbre atual e biblioteca em cartões visuais. A arte usa glifos/ilustrações locais; não depende de rede. |
| Permitir escolher preset para o canal aberto | 🟡 Implementação enviada | Cada item da biblioteca mantém o callback existente `onSelectToneForSlot(slot, tone)`; a escolha fecha o seletor e atualiza somente o canal correspondente. |
| Aplicar o mesmo seletor na tela MÓDULOS | 🟡 Implementação enviada | O seletor simples anterior foi substituído pelo mesmo componente OLED, mantendo a seleção individual por PART. |
| Preservar motor de áudio, estado e MIDI | 🟡 Preservado no caminho de UI | A mudança altera apenas apresentação e ponto de entrada do seletor; usa o callback existente. Confirmar troca de preset e áudio real no aparelho. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico | ⬜ Pendente | Testar abertura e seleção nos oito canais, conferir artwork, rolagem da biblioteca, retorno ao palco e áudio após trocar timbres. |

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e este `PEDIDOS.md`.

**Limite conhecido:** as imagens são ilustrações locais por família de instrumento (sem download de fotos individuais). O seletor mantém o filtro SF2 que já existia no fluxo de escolha dos MÓDULOS; não amplia formatos nem altera suporte do motor.

## Pedido 070 — Compactar controles de foco e camadas no MASTER (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Remover painel superior grande de FOCO DO PALCO | 🟡 Implementação enviada | Seletor NORMAL / PIANO / CANAIS removido da faixa superior. |
| Mover NORMAL / PIANO / CANAIS para junto do MASTER | 🟡 Implementação enviada | Três botões compactos dentro da coluna MASTER; o selecionado recebe destaque visual e mantém a alteração de foco existente. Largura, altura e espaçamento foram ajustados para retrato e paisagem. |
| Reduzir CAMADAS a um botão simples | 🟡 Implementação enviada | Botão CAMADAS junto ao MASTER, sem texto LIGADO/DESLIGADO; cor indica ativo/inativo e o toque mantém o callback `onToggleLayerMode`. Os controles foram compactados para caber na altura do painel. |
| Preservar as funções dos controles | 🟡 Aguardando build | Foco e modo de camadas continuam usando os estados/callbacks existentes; sem alteração no motor de áudio. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico | ⬜ Pendente | Conferir espaço no MASTER, legibilidade dos quatro botões e alternância CAMADAS ligada/desligada no aparelho. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e este `PEDIDOS.md`.


## Pedido 071 — Remover títulos externos e liberar espaço no palco (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Remover títulos externos do foco PIANO | 🟡 Implementação enviada | Removidos “PIANO • FOCO” e “TECLADO PRINCIPAL”; o teclado permanece como elemento visual principal. |
| Remover títulos externos do foco CANAIS | 🟡 Implementação enviada | Removidos “MIXER • 8 CANAIS” e a linha “VOLUME • PAN • MUTE • SOLO”; controles e identificação de cada CH permanecem nos próprios cartões. |
| Reduzir espaços vazios dos painéis | 🟡 Implementação enviada | Padding e espaçamento internos dos dois painéis reduzidos para aproveitar a área liberada. |
| Preservar controles, áudio e MIDI | 🟡 Aguardando build | Alteração somente de apresentação; nenhum callback, estado de canal ou motor foi alterado. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico | ⬜ Pendente | Conferir retrato/paisagem, espaço ganho e legibilidade dos cartões CH 1–8. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.


## Pedido 072 — OLED individual integrado aos canais do mixer (28/12/2026)

| Item | Status | Evidência / critério |
|---|---|---|
| Mostrar uma mini tela OLED dentro de cada canal CH 1–CH 8 | 🟡 Implementação enviada | Painel OLED integrado ao cartão de cada canal, sem abrir a galeria para visualizar o timbre atual. |
| Exibir instrumento atualmente atribuído ao canal | 🟡 Implementação enviada | Nome do timbre, glifo por família de instrumento, banco/programa e estado ON/MUTE são derivados de `LayerUiState`. |
| Atualizar OLED ao trocar o timbre do canal | 🟡 Implementação enviada | O painel lê `layer.soundName`, `presetBank`, `presetProgram` e `isEnabled`; seleção abre o seletor existente daquele canal. |
| Preservar controles do mixer | 🟡 Aguardando build | VOL, PAN, MUTE, SOLO e FX permanecem com seus callbacks originais. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico | ⬜ Pendente | Verificar leitura dos nomes, visual OLED e operação dos oito canais em retrato/paisagem. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.


## Pedido 073 — Posicionar OLED dos timbres na tela inicial do PALCO (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Exibir mini OLED nos canais CH 1–CH 8 da tela inicial | 🟡 Implementação enviada | O cabeçalho simples de cada canal na tela inicial foi substituído por uma mini tela OLED com identificação do CH, glifo do instrumento, nome do timbre, banco/programa e estado ON/MUTE. |
| Abrir seletor OLED ao tocar na tela do canal | 🟡 Implementação enviada | O toque no OLED da tela inicial seleciona o canal correspondente e abre a galeria para trocar somente aquele timbre, usando o callback existente. |
| Manter o OLED já existente em MÓDULOS | 🟡 Preservado | O painel OLED da área MÓDULOS não foi removido nem alterado; os dois locais permanecem disponíveis. |
| Preservar controles e motor de áudio/MIDI | 🟡 Preservado no caminho de UI | A alteração substitui somente o cabeçalho visual e reutiliza os callbacks de seleção existentes; knobs, MUTE, SOLO, MASTER, Oboe/TinySoundFont e MIDI não foram alterados. |
| Build Android verde | ⬜ Pendente | Aguardar GitHub Actions do commit final. |
| Teste físico | ⬜ Pendente | Conferir os oito OLEDs na tela inicial, legibilidade em retrato/paisagem e seleção/troca de timbre por canal. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

## Pedido 074 — Biblioteca de timbres em grade de mini OLEDs (28/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Abrir biblioteca ocupando a tela disponível | 🟡 Implementação enviada | A biblioteca já é exibida em painel de tela inteira; a área da lista permanece com peso para ocupar o espaço restante. |
| Organizar timbres lado a lado | 🟡 Implementação enviada | Grade adaptável com cartões compactos em múltiplas colunas, ajustando a quantidade à largura do aparelho em retrato e paisagem. |
| Exibir cada timbre como mini tela | 🟡 Implementação enviada | Cartões OLED com família/ícone, nome em até duas linhas, formato SF2/WAV, banco/programa e destaque do timbre ativo. |
| Agrupar arquivos SF2 com vários presets em pastas | 🟡 Implementação enviada | Pastas diferenciadas visualmente exibem quantidade de timbres e abrem a lista interna ao tocar; retorno continua pelo cartão de voltar já existente. |
| Preservar seleção e reprodução | 🟡 Preservado no caminho de UI | A seleção SF2 continua usando o mesmo callback e a confirmação por toque duplo para fechar; WAV continua identificado como arquivado, sem prometer reprodução. |
| Build Android verde | ✅ Concluído | GitHub Actions #1056 (`52427207375`) compilou o APK, preparou a atualização pública, publicou a release e enviou o artefato com sucesso. |
| Teste físico | ⬜ Pendente | Conferir quantidade de colunas, legibilidade dos nomes, navegação nas pastas e seleção em retrato/paisagem. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

**Registro de validação (29/12/2026):** a execução #1054 falhou durante `Build Debug APK`. O log apontou uma abertura duplicada de bloco (`) {{`) na grade `LazyVerticalGrid` em `LiveStageUi.kt:1615`, gerando erros de parser em cascata e referências não resolvidas. Correção enviada no commit `2ff53efb72e20a9b95f2f746340ed158bd1a40ba` (substituição por `) {`). Aguardar nova execução do GitHub Actions; não marcar build como concluído até resultado verde. Teste físico continua pendente.


## Pedido 075 — Galeria única de timbres OLED em todo o app (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Componente compartilhado de galeria OLED | 🟡 Implementado no código | Novo componente `OledToneGallery.kt`; grade adaptável e cards OLED com SF2/WAV, favorito, glifo, nome, BANK/PRESET, categoria, arquivo/pacote e ação Atribuir. |
| TM CONFIG → TIMBRES e seleção nos OLEDs CH 1–CH 8 | 🟡 Encaminhados à galeria única | TM CONFIG abre a galeria em tela cheia; seletor dos canais reutiliza o mesmo componente e mantém o índice do canal de origem. |
| Módulo de Som e Segundo Teclado | 🟡 Encaminhados à galeria única | Removida a lista SF2 própria do Segundo Teclado; seletor de timbres do Módulo reutiliza o seletor comum. |
| Arranjador | 🟡 Encaminhado à galeria única | A escolha de SF2 da pista abre a galeria comum e devolve o preset à pista solicitante. |
| Barra superior compacta, chips, busca e grade sem rodapé | 🟡 Implementado no componente | Cabeçalho compacto, abas TODOS/CATEGORIAS, importação SF2/WAV e pasta, busca, chips horizontais e grade sem painel inferior de diagnóstico. |
| Auto-classificação e override manual por preset | 🟡 Implementado parcialmente | Classificação considera nome, banco e programa; B0/P4 vai para FX e B0/P6 para Pads. Toque no rótulo de categoria percorre categorias e salva override/favoritos/recentes no registro de metadados de `filesDir/soundfont_library.json`. Revisar a taxonomia com bancos reais. |
| Troca real de preset TinySoundFont sem fallback silencioso | 🟡 Fluxo existente preservado | O callback `applyToneToSlot` carrega o arquivo e envia bank/program reais ao Oboe/TinySoundFont; exige confirmação de estado do motor e mantém o timbre anterior se falhar. |
| Não duplicar SF2/WAV no disco | 🟡 Preservado | Importador existente mantém deduplicação por SHA-256; classificação e favoritos operam sobre metadados por preset, sem copiar arquivos de áudio. |
| Build Android no GitHub Actions | ⬜ Aguardando | Aguardar conclusão do workflow acionado pelos commits desta alteração; registrar run_id e validar todos os jobs. |
| Teste físico | ⬜ Pendente | Conferir a galeria nos quatro caminhos, orientação retrato/paisagem, favoritos/recentes/overrides e troca real de presets em canais e pista do Arranjador. |

**Arquivos alterados:**
- `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt` (novo)
- `app/src/main/java/com/tmteclas/app/timbres/SoundBankLoader.kt`
- `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`
- `PEDIDOS.md`


## Pedido 076 — Biblioteca oficial única com cabeçalho compacto (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Usar a biblioteca oficial de pastas e arquivos em todos os seletores | 🟡 Implementado no componente compartilhado | A tela compartilhada foi ajustada para exibir a organização por arquivo SF2/pasta e abrir a pasta para listar seus presets; continua sendo usada pelo TM CONFIG, canais, Módulos, Segundo Teclado e Arranjador. |
| Preservar a organização da biblioteca oficial | 🟡 Implementado no código | Pastas SF2 agrupam presets pelo caminho original, sem duplicar arquivos; a navegação oferece cartão de retorno e lista os presets da pasta. WAV permanece listado como arquivado, sem afirmar que o motor o reproduz. |
| Compactar os nomes e controles do topo | 🟡 Implementado no código | Cabeçalho em uma única faixa: BIBLIOTECA, atalhos simbólicos de visualização, +SF2, +DIR, busca e fechar; chips de categoria em uma linha horizontal com fonte e espaçamento menores. |
| Dar mais espaço vertical à grade | 🟡 Implementado no código | Cards compactados de 124 dp e sem rodapé de relatório/diagnóstico; grade adaptável em retrato e paisagem. |
| Manter atribuição real, favoritos, recentes e categorias | 🟡 Fluxo preservado | Presets SF2 continuam chamando o callback de atribuição do canal/módulo que abriu a biblioteca; favoritos, recentes e overrides continuam em `soundfont_library.json`. |
| Build Android / GitHub Actions | ⬜ Aguardando | Compilar o commit desta correção e verificar o resultado completo do workflow. |
| Teste físico | ⬜ Pendente | Confirmar que a primeira tela de timbres é a biblioteca com pastas, que todos os atalhos abrem o mesmo layout e que os nomes compactos liberam espaço sem prejudicar leitura. |

**Arquivos alterados neste pedido:**
- `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt`
- `PEDIDOS.md`



## Pedido 077 — PAN por botão compacto de três posições (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Substituir o knob/slider de PAN no mixer | 🟡 Implementado no código | Controle substituído por botão compacto que alterna CENTRO → ESQUERDA → DIREITA → CENTRO. |
| Substituir o knob de PAN nos canais do PALCO | 🟡 Implementado no código | Cada canal mostra ● CENTRO, ◀ ESQ ou DIR ▶; um toque avança para a próxima posição. |
| Manter volume e demais controles | 🟡 Preservado | Knobs de VOL, MUTE, SOLO, FX e demais funções não foram alterados. |
| Posição padrão | 🟡 Validar | O botão representa valores centralizados como CENTRO; confirmar no aparelho que os canais iniciam em 0 (centro) e que a posição salva é respeitada. |
| Build Android / GitHub Actions | ✅ Concluído | GitHub Actions #1070 (run_id 52430377919), commit `444f651ceda146fdc8fec0a24ef88b1823c0e6af`: Build Debug APK, preparação da atualização pública, publicação da release e upload do artefato concluídos com sucesso. |
| Teste físico | ⬜ Pendente | Testar os três estados em cada canal e no mixer, inclusive toque repetido e persistência da posição. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

**Ciclo do botão:** CENTRO → ESQUERDA → DIREITA → CENTRO.


## Pedido 078 — Seletor cíclico OLED para NORMAL / PIANO / CANAIS (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Unificar os três controles de foco do Módulo de Som | 🟡 Implementado no código | Um único botão OLED mostra o modo atual e alterna NORMAL → PIANO → CANAIS → NORMAL. NORMAL continua sendo o padrão inicial. |
| Unificar os três controles de foco do PALCO/MASTER | 🟡 Implementado no código | Um único botão OLED substitui os três botões separados; mantém os valores NORMAL/PIANO/CANAIS e a persistência existente em `uiSessionPrefs`. |
| Criar componente reutilizável para o botão cíclico | 🟡 Implementado no código | `OledModeCycleButton` usa fundo escuro, contorno luminoso, indicador LED, rótulo do estado e símbolo de ciclo. |
| Preservar redimensionamento e comportamento dos modos | 🟡 Aguardando build | O clique atualiza os mesmos estados já usados pelos layouts; nenhuma lógica de teclado, canais, áudio ou MIDI foi substituída. |
| Build Android / GitHub Actions | ⬜ Aguardando | Validar o commit `ce5856fe7e38772eb7999424564d9a53b0aef047` e os workflows posteriores. |
| Teste físico | ⬜ Pendente | Confirmar ciclo nos dois locais, NORMAL no primeiro acesso, persistência do PALCO, legibilidade e dimensões em retrato/paisagem. |

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.

## Pedido 079 — Identidade visual OLED/LED premium em todo o TM Teclas (29/12/2026)

| Área | Diretriz visual e funcional | Status |
|---|---|---|
| Sistema visual compartilhado | Criar componentes reutilizáveis de mini displays, cards ilustrados, botões cíclicos, menus expansíveis, indicadores LED, medidores e estados selecionados. | ⬜ Planejado |
| Biblioteca de Timbres | Cards visuais por família de instrumento, pastas e presets; IMPORTAR abre opções para importar um timbre ou uma pasta; filtros e organização sob demanda. | ⬜ Planejado |
| PALCO e Mixer | Displays OLED por canal, medidores de sinal, estados luminosos, controles essenciais visíveis e opções secundárias em painéis compactos. | ⬜ Planejado |
| Módulo de Som e Segundo Teclado | Painéis visuais para timbres, bancos, programas, camadas, oitavas e seleção de instrumentos. | ⬜ Planejado |
| Arranjador e Bateria | Cards ilustrados de estilos e instrumentos, sequenciador e estados de reprodução com indicadores LED. | ⬜ Planejado |
| MIDI e Áudio | Painéis de conexão, dispositivos, mapeamento, latência, buffer, saída e medidores. | ⬜ Planejado |
| Efeitos e Gravação | Cards de efeitos, controles gráficos, waveform e indicadores REC/PLAY. | ⬜ Planejado |
| Configurações, arquivos, atualização e ajuda | Categorias visuais, menus OLED expansíveis, progresso de atualização e tutoriais ilustrados. | ⬜ Planejado |
| Desempenho e acessibilidade | Priorizar arte vetorial/local e componentes Compose leves; imagens decorativas nunca substituem controles reais, rótulos legíveis ou feedback funcional. | ⬜ Planejado |
| Preservação funcional | Não remover funções existentes nem alterar Oboe/TinySoundFont/MIDI sem pedido específico; validar cada etapa com build e teste físico. | ⬜ Regra permanente |

**Direção de arte:** fundo OLED preto/grafite, superfícies profundas, ciano/azul elétrico como identidade principal, verde para atividade, violeta para timbres/efeitos e âmbar para alertas. Usar brilhos suaves, bordas luminosas, ilustrações de instrumentos e mini displays detalhados, sem poluir a tela nem sacrificar desempenho.

**Ordem inicial de execução:** Biblioteca de Timbres → PALCO/Mixer → Módulos → Arranjador/Bateria → MIDI/Áudio → Efeitos/Gravação → Configurações e ferramentas.

**Regra de validação:** cada etapa será registrada separadamente; só marcar build concluído após GitHub Actions verde e manter teste físico pendente até confirmação no aparelho.


## Pedido 025 — ON/OFF automático pelo volume — 29/12/2026

- Regra global: volume em zero (limiar técnico <= 0,001) significa OFF; qualquer volume acima desse limiar significa ON.
- SLOTs 01–08: o ajuste de volume atualiza também `isEnabled` e chama `nativeSetLayerEnabled` antes de aplicar o ganho; vale também para mapeamento MIDI Learn de SLOT_VOL.
- Segundo teclado: volume zero desativa o canal de áudio 09; volume acima de zero ativa e aplica o ganho.
- Arranjador: slider de volume e CC7/CC11 recebidos atualizam volume e estado enabled juntos; CC80 continua sendo comando MIDI explícito de liga/desliga.
- MASTER: volume zero mantém o master em silêncio e qualquer valor acima de zero restaura o nível normalmente; não existe estado enabled separado no motor master.
- MUTE e SOLO permanecem controles independentes e preservados.
- Estado: implementação enviada para revisão; build do GitHub Actions ainda não consultado nesta alteração. Não declarar concluído até build verde e teste físico.


## Pedido 080 — Confirmação antes de remover canais e zerar a grade (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Confirmar remoção individual de canal | 🟡 Implementado no código | Cada canal do MÓDULOS agora tem ação de remoção com diálogo OLED: “Remover CH X (nome do timbre)?”, CANCELAR e APAGAR. Cancelar não altera o canal. |
| Confirmar limpeza de todos os canais visíveis | 🟡 Implementado no código | A ação “0 CANAIS” abre “Remover todos os canais visíveis?” com CANCELAR e ZERAR; somente a confirmação limpa os timbres dos oito canais. |
| Preservar áudio e MIDI dos demais canais | 🟡 Implementado no código | Ao confirmar, são enviados Note Off somente às notas rastreadas para o SLOT removido; não é chamado All Notes Off global, CC64/Sustain não é alterado e o SLOT 8 (2º teclado) não é incluído. |
| Build Android / GitHub Actions | ⬜ Aguardando | Verificar o workflow disparado pelo push e registrar run_id e resultado. |
| Teste físico | ⬜ Pendente | Conferir CANCELAR/APAGAR/ZERAR, sustain pressionado, notas simultâneas em outros canais e segundo teclado com Launchkey MK4 conectado. |

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`, `app/src/main/java/com/tmteclas/app/MainActivity.kt` e `PEDIDOS.md`.

**Nota:** “remover canal” limpa o timbre atribuído ao canal, mantendo o slot/canal e seus controles; não renumera nem remove a estrutura fixa dos oito canais.


**Correção de build (29/12/2026):** o primeiro build #1104 falhou por referência inexistente a `midiManager` dentro de `applyToneToSlot`. Removidas essas duas chamadas; a liberação específica continua sendo feita por `AudioBridge.nativeNoteOff(slotIndex, note)`, sem All Notes Off global e sem alteração de CC64. Commit corretivo: `da0b2c10a36cdbebd5b466110b1a39e603b95bfb`. Novo build acionado pelo push; aguardar resultado.

## Pedido 081 — Quantidade dinâmica de canais visíveis por cena (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Quantidade dinâmica de 0 a 8 canais | 🟡 Implementado no código | Controles −/+ atualizam a grade entre zero e oito canais; o botão × oculta um canal específico e + restaura o primeiro slot oculto. |
| Grade limpa e MASTER fixo | 🟡 Implementado no código | Com zero canais, a área central exibe estado limpo; as colunas restantes usam largura adaptável e o bloco MASTER permanece à direita. Safe area continua aplicada no contêiner do módulo. |
| Preservar índices do motor e segundo teclado | 🟡 Implementado no código | A grade filtra apenas os slots visíveis; os índices 0–7 do Oboe/TinySoundFont não são renumerados. O segundo teclado permanece fora da lista de canais visíveis. |
| Liberar notas apenas dos canais ocultados | 🟡 Implementado no código | O callback libera Note Off somente das notas rastreadas no SLOT ocultado, preservando os destinos restantes da mesma nota; não chama All Notes Off global nem altera CC64. |
| Persistência por cena/performance | 🟡 Implementado no código | Cada cena salva a lista/quantidade de slots visíveis em SharedPreferences; carregar uma cena restaura a grade e libera notas dos slots que deixam de ficar visíveis. |
| Build Android / GitHub Actions | ⬜ Aguardando | Aguardar execução disparada pelos commits e validar todos os jobs. |
| Teste físico | ⬜ Pendente | Testar 0–8 canais, remoção/restauração individual, troca de cenas, notas simultâneas, sustain, PANIC e segundo teclado/Launchkey MK4 em retrato e paisagem. |

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`, `app/src/main/java/com/tmteclas/app/MainActivity.kt` e `PEDIDOS.md`.

**Nota técnica:** ocultar um canal não apaga o timbre nem desativa o slot no motor; mantém a atribuição e o índice fixo, removendo apenas sua coluna da grade e liberando as notas rastreadas desse slot.

## Pedido 082 — Gerenciar timbres diretamente na tela inicial PALCO (29/12/2026)

- Disponibilizar na tela inicial, junto à grade dos canais CH 1–CH 8, os comandos para adicionar/importar timbres e apagar o timbre atribuído ao canal.
- O gerenciamento deve estar acessível na própria área dos canais/timbres ao iniciar o aplicativo, sem obrigar o usuário a entrar em MÓDULOS.
- Manter também o gerenciamento já existente em MÓDULOS; não mover nem remover essa opção.
- A ação de adicionar deve abrir a biblioteca oficial de timbres e preservar importação de arquivo SF2/WAV e pasta.
- A ação de apagar deve limpar somente o timbre do canal escolhido, com confirmação antes de apagar; não excluir arquivos compartilhados nem afetar outros canais que usam o mesmo SoundFont.
- Preservar áudio/MIDI, índices fixos dos canais, segundo teclado (canal 09), cenas, favoritos, recentes e demais metadados da biblioteca.
- Estado: pedido registrado; implementação e build ainda não validados. Teste físico pendente.

## Pedido 083 — Inventário e gerenciador seguro de abas/rotas (29/12/2026)

| Item | Status | Evidência / pendência |
|---|---|---|
| Registro de menus e seções TM CONFIG | 🟡 Implementado no código | Registro central com nome, ID, destino, arquivo de origem, tipo, visibilidade e proteção. |
| Inventário de funções principais | 🟡 Protegidas | Oboe/TinySoundFont, MIDI/Launchkey MK4, CC64, PANIC, VS, Galeria OLED e TM CONFIG aparecem como funções fixas; gravação/vídeo permanece intocada. |
| Desativar temporariamente atalhos candidatos | 🟡 Implementado no código | FADERS e CIFRAS podem ser ocultados do menu, sem exclusão de código; podem ser reativados. Exclusão definitiva depende de autorização posterior. |
| Persistência e restauração | 🟡 Implementado no código | `filesDir/tabs_config.json`, AtomicFile, filtro de IDs permitidos e restauração dos padrões. |
| Relatório técnico | 🟡 Implementado no código | Copia inventário, origem, destino, status e proteção para a área de transferência. |
| Build Android / GitHub Actions | ⬜ Aguardando | Validar workflow do commit final e registrar run_id. |
| Teste físico do usuário | ⬜ Pendente | Testar ocultar e reativar FADERS/CIFRAS; confirmar acesso à tela inicial, CH1–CH8, teclado principal, segundo teclado, Arranjador, áudio, MIDI, CC64, PANIC, VS, gravação/vídeo e galeria. Não excluir nada nesta fase. |

**Arquivos previstos:** `app/src/main/java/com/tmteclas/app/TabRegistry.kt`, `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e `PEDIDOS.md`.

**Regra de duas fases (confirmada pelo usuário):** nesta primeira fase, o gerenciador somente desativa/oculta temporariamente atalhos selecionados. Nenhum arquivo, classe, módulo, serviço, ViewModel ou callback pode ser apagado. O usuário instalará e testará o aplicativo; só após confirmação explícita será considerada qualquer exclusão permanente.

**Proteções obrigatórias:** tela inicial/Palco principal, canais CH1–CH8, teclado principal, segundo teclado e Arranjador ficam sempre visíveis e não podem ser desativados pelo gerenciador. Também permanecem intactos Oboe/TinySoundFont, MIDI/Launchkey MK4, CC64, PANIC, gravação/vídeo, VS, Galeria OLED e TM CONFIG.

**Candidatas atuais:** FADERS e CIFRAS aparecem como opções de ocultação temporária, não como itens aprovados para exclusão. Se o teste mostrar falta de acesso ou perda de fluxo, reativar imediatamente.


**Atualização de 29/12/2026 — fluxo de desativação antes de exclusão:** o usuário confirmou que deseja testar as duplicidades ocultadas temporariamente antes de decidir qualquer remoção definitiva. A exclusão está bloqueada até autorização expressa após o teste físico. Foram adicionados registros fixos para tela inicial, canais CH1–CH8, teclado principal, segundo teclado e Arranjador.


## Auditoria de continuidade — 29/12/2026 (run 1116)

- Branch: `melhorias/audio-midi-completo`.
- HEAD auditado: `0f309e92cbdc982d37197250dbf0e4013c37dafb` — “Torna a limpeza de abas temporária e reversível”.
- GitHub Actions: run **52542322812** (#1116), conclusão **success**. Job `build` e etapas de compilação, publicação e upload do APK concluídas com sucesso.
- Pedido 083: inventário/gerenciador de abas e ocultação temporária compilados. Somente FADERS e CIFRAS são candidatos à ocultação; registros de tela inicial, CH1–CH8, teclado principal, segundo teclado, Arranjador, Oboe/TinySoundFont, MIDI/CC64, PANIC, VS, Galeria OLED e TM CONFIG permanecem protegidos.
- Persistência de abas usa `filesDir/tabs_config.json`, gravação atômica e whitelist de IDs removíveis. A interface aplica a alteração após confirmação e oferece restauração dos padrões.
- Nenhuma exclusão permanente foi realizada. O teste físico de ocultar/reativar FADERS/CIFRAS e conferir todos os fluxos protegidos permanece pendente do usuário.
- Pedidos 081 e 082 também estão presentes no código que compôs o run 1116; o build comprova compilação, não o comportamento físico nem a experiência visual.
- Pedido 025 (volume zero = OFF; acima de zero = ON) permanece sujeito à validação física de cada destino, mesmo com builds posteriores verdes.

**Próxima etapa dependente do aparelho:** testar o gerenciador com FADERS/CIFRAS ocultados e restaurados; confirmar acesso à tela inicial, CH1–CH8, teclado principal, segundo teclado, Arranjador, áudio, MIDI, sustain/CC64, PANIC, VS, gravação/vídeo e Galeria OLED. Só após esse teste e autorização expressa considerar qualquer exclusão definitiva.


## Pedido 084 — Ocultar a aba MÓDULO DE SOM, preservando as funções (29/12/2026)

- Solicitação confirmada pelo usuário: retirar visualmente a aba/tela MÓDULOS (ModulesAndFadersScreen), identificada como Módulo de Som.
- Primeira fase: ocultar a entrada MÓDULOS no menu e impedir que a tela ModulesAndFadersScreen seja exibida como tela inicial/rota ativa; não excluir arquivo, composable, callbacks, ViewModels, motor ou lógica.
- Preservar o acesso às funções que já existem no PALCO, principalmente canais CH1–CH8, seleção de timbres, controles de volume/ON-OFF, teclado principal, segundo teclado/canal 09 e Arranjador. Atalhos independentes de FADERS permanecem separados.
- O registro `menu_modules` passa a ser candidato à ocultação temporária no TM CONFIG → ABAS. A configuração v1 migra ocultando MÓDULOS; a versão v2 permite reativar explicitamente o atalho pelo gerenciador.
- O botão “RESTAURAR PADRÕES” grava configuração v2 vazia e reativa todos os atalhos, inclusive MÓDULOS.
- Arquivos alterados: `TabRegistry.kt` e `palco/LiveStageUi.kt`.
- Estado: alterações enviadas; aguardar GitHub Actions. Teste físico pendente para confirmar que a aba desapareceu e que os controles necessários continuam acessíveis no PALCO.
- Regra permanente: nenhuma exclusão definitiva será feita sem novo pedido explícito após o teste físico.


## Pedido 085 — Ocultar VS e CIFRAS do menu (29/12/2026)

- Ocultar os atalhos VS e CIFRAS da barra/menu principal.
- A ocultação é temporária e reversível pelo TM CONFIG → ABAS; não excluir arquivos, composables, callbacks, serviços nem a lógica de VS/CIFRAS.
- Preservar o registro da função VS e o componente de cifras no código; somente os atalhos de navegação ficam ocultos.
- Configuração v3 migra instalações existentes para ocultar VS e CIFRAS, mantendo também a ocultação anterior de MÓDULOS e os estados já salvos de FADERS.
- Novas instalações iniciam com MÓDULOS, VS e CIFRAS ocultos.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/TabRegistry.kt`.
- Estado: commit enviado; build Android/GitHub Actions e teste físico ainda pendentes. Não declarar concluído até build verde; usuário deve validar a ausência dos atalhos e a preservação das demais funções.


## Pedido 086 — Organizar atalhos do botão HOME e centralizar MIDI (29/12/2026)

- Retirar do menu aberto pelo botão HOME os atalhos PALCO, FADERS e TIMBRES, pois essas funções já estão disponíveis na tela inicial.
- Retirar também o atalho MIDI independente do HOME; o acesso MIDI permanece dentro de TM CONFIG, na seção ConfigSection.MIDI.
- Renomear o atalho AJUSTES para TM CONFIG, mantendo a abertura da configuração na seção MIDI.
- Preservar os módulos, telas, rotas internas, funções e estado de áudio; esta alteração reorganiza somente os atalhos do HOME.
- Arquivos alterados: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt` e `app/src/main/java/com/tmteclas/app/TabRegistry.kt`.
- Estado: commits enviados; build Android e validação no aparelho pendentes.


## Pedido 087 — HOME enxuto e botão único de rotação da tela (29/12/2026)

- Remover do menu HOME os atalhos repetidos de 2º TECLADO e ARRANJADOR, pois já estão acessíveis diretamente na tela inicial.
- Manter no HOME somente ações sem duplicidade: PANIC, TM CONFIG e ATUALIZAR APP; MÓDULOS continua sujeito à ocultação reversível já configurada.
- Substituir os quatro seletores separados de orientação por um único botão cíclico “GIRAR TELA”.
- Cada toque avança e aplica a orientação fixa: VERTICAL → HORIZONTAL DIREITA → HORIZONTAL ESQUERDA → VERTICAL.
- Persistir a orientação escolhida em `tmteclas_display/screen_orientation`, preservando a restauração já existente ao abrir o aplicativo.
- Não usar AUTO no ciclo manual; a configuração AUTO antiga é tratada como ponto inicial e o primeiro toque seleciona VERTICAL.
- Preservar as rotas e funções de segundo teclado, Arranjador, áudio, MIDI e demais componentes; a alteração é somente de navegação e controle de orientação.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
- Estado: código enviado; build Android/GitHub Actions e teste físico pendentes. Confirmar no aparelho o ciclo nos dois sentidos e a persistência após fechar/reabrir o app.


## Pedido 088 — Mover PANIC para o painel MASTER (29/12/2026)

- Remover o atalho PANIC do menu HOME para evitar duplicidade.
- Adicionar um botão PANIC compacto, destacado em cor de alerta, imediatamente acima do controle de volume GERAL no painel MASTER da tela principal.
- O botão chama a mesma ação `onPanic` existente, sem alterar a lógica de liberação de notas nem o motor de áudio.
- Manter o botão PANIC já existente em TM CONFIG (AÇÕES DO SISTEMA).
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
- Estado: código enviado; build Android e teste no aparelho pendentes.


## Pedido 089 — Reorganizar coluna MASTER e confirmar redução de canais (29/12/2026)

- Reordenar os controles da coluna MASTER da tela principal, de cima para baixo: HOME; 2º TECLADO; CAMADAS; MODO • estado atual; PANIC; knob GERAL.
- Substituir o símbolo de nota do atalho 2º TECLADO por um ícone visual de teclado/piano.
- Aplicar cantos mais arredondados aos botões HOME, 2º TECLADO, CAMADAS, MODO e PANIC, preservando tema escuro, estados ativos e alerta vermelho.
- Manter PANIC imediatamente acima do knob GERAL, com espaçamento para reduzir toque acidental; knob GERAL permanece como último controle na base da coluna.
- No controle de quantidade de canais do MÓDULO, o botão − abre a confirmação existente em vez de ocultar o canal imediatamente. A confirmação informa que o canal sairá da grade, mas timbre, volume e PAN serão preservados; CANCELAR não altera a grade e APAGAR confirma a ocultação.
- A ação × individual do canal continua usando o mesmo diálogo de confirmação. O botão + continua restaurando o primeiro slot oculto, com limite de oito canais; o estado de grade vazia permanece permitido.
- Preservar índices fixos 0–7 do motor, roteamento MIDI/áudio, segundo teclado, cenas e configurações dos canais. Ocultar um canal libera somente as notas rastreadas daquele slot; não apaga o timbre nem renumera os demais.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
- Estado: código enviado; build Android/GitHub Actions e teste físico ainda precisam ser verificados.


## Pedido 090 — Biblioteca de timbres OLED responsiva (29/12/2026)

- Biblioteca SF2/WAV em diálogo edge-to-edge, usando a área total disponível, sem safeDrawingPadding interno ou moldura com margem que criava faixas vazias.
- Fundo OLED preto/grafite, bordas finas, busca compacta e filtros horizontais; cabeçalho inclui retorno contextual: fecha a biblioteca na raiz e retorna da pasta SF2 para a lista.
- Grade adaptativa compacta: cartões menores, com mais colunas em paisagem e retrato, mantendo rolagem e seleção inicial do timbre preferido.
- Removido o cartão VOLTAR da grade; navegação de pasta fica no botão superior e breadcrumb com nome do SF2.
- Removida a repetição do nome de origem como subtítulo dentro do card. Identificação do formato e banco/programa permanecem compactos.
- Favoritos continuam disponíveis por estrela; status luminoso ATIVO · CH N aparece somente no timbre efetivamente selecionado.
- Toque simples seleciona/ativa SF2; duplo toque seleciona e retorna ao palco. Toque longo abre opções para favoritar, renomear, mover entre categorias ou ocultar da biblioteca. Renomeações, categorias e ocultações são metadados locais; ocultar não apaga o arquivo SF2/WAV do armazenamento.
- Categorias incluem Pianos, EP, Pads, Strings, Synth, Órgãos, Guitarra, Baixo, FX, Favoritos e Recentes.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt`.
- Estado: código enviado; build Android/GitHub Actions e teste físico pendentes.

## Pedido 091 — Ajustar ocupação lateral da Biblioteca de Timbres OLED (29/12/2026)

- Remover o padding externo horizontal e vertical da coluna raiz da biblioteca para que cabeçalho, filtros e grade aproveitem toda a área do diálogo edge-to-edge.
- Manter a grade adaptativa, espaçamento interno entre cards, rolagem, seleção, favoritos e demais interações.
- Não alterar o motor de áudio, formatos suportados, importação nem metadados.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt`.
- Estado: ajuste enviado ao branch; build Android/GitHub Actions e conferência visual no aparelho pendentes.

## Pedido 092 — Encaixar Segundo Teclado em tela cheia (29/12/2026)

- Aplicar ao modal do Segundo Teclado o mesmo comportamento edge-to-edge da Biblioteca de Timbres, com `decorFitsSystemWindows = false` e largura/altura totais.
- Remover o recuo externo e os cantos arredondados do contêiner raiz que deixavam o painel visualmente deslocado ou com folgas irregulares nas bordas.
- Manter uma margem interna pequena e uniforme para os controles, sem deixar conteúdo escapar pelas laterais.
- Preservar controles, timbres, volume, sustain, pitch bend, transpose, oitavas, teclas, posição configurável e roteamento independente do canal 09.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
- Estado: ajuste enviado; build Android/GitHub Actions e conferência visual em retrato e paisagem pendentes.


## Pedido 093 — Priorizar a polifonia máxima real disponível (30/12/2026)

- Elevar a reserva padrão do TinySoundFont para até 1024 vozes por instância SF2, tentando em ordem decrescente e usando o maior pool que a memória conseguir reservar; os valores menores permanecem somente como fallback de alocação.
- Expandir o pool do VoiceManager interno de 64 para 512 vozes, mantendo o seletor limitado ao máximo realmente alocado.
- Não confundir reserva de vozes com polifonia efetivamente tocada: a capacidade real depende das regiões SF2 acionadas por cada nota, quantidade de camadas simultâneas e carga de CPU.
- Preservar Oboe, 48 kHz/192 frames como referência, MIDI, sustain, segundo teclado e Arranjador.
- Próxima etapa obrigatória: instrumentar o limite efetivamente reservado por SF2, medir vozes ativas e rejeições/roubo de vozes, e executar teste de acordes/camadas sob carga. Não declarar validação física sem teste no aparelho.
- Arquivos alterados: `app/src/main/cpp/soundfont/SoundFontLoader.cpp`, `app/src/main/cpp/voices/VoiceManager.h`.
- Estado: alterações enviadas; build Android/GitHub Actions e teste físico pendentes.


## Pedido 094 — Robustez de notas repetidas, fila MIDI e buffers Oboe (30/12/2026)

### Auditoria confirmada
- O rastreador MIDI mantinha apenas um conjunto de notas por canal. Repetições da mesma altura antes do Note Off eram colapsadas em um único registro; desconexão e CC120/CC123 podiam emitir menos Note Offs do que os Note Ons recebidos, deixando vozes presas.
- A fila lock-free de comandos tinha 512 posições e qualquer overflow acionava PANIC global. Isso era seguro contra notas presas, mas podia interromper todas as camadas quando a fila saturasse.
- O callback Oboe retornava o bloco inteiro em silêncio quando o tamanho recebido excedia a capacidade reservada de scratch; o guard também não verificava explicitamente o buffer de FX.

### Correções enviadas
- [x] Substituir conjunto de notas por contadores por canal/nota, preservando múltiplos Note Ons da mesma altura.
- [x] No Note Off, CC120/CC123 e desconexão, liberar a quantidade correspondente de instâncias da nota, sem colapsar repetições.
- [x] Corrigir VoiceManager do fallback para não sobrescrever uma voz ativa ao receber Note On repetido da mesma altura/camada; cada Note Off libera somente a instância pressionada mais antiga.
- [x] Ampliar a fila lock-free de comandos de 512 para 2048 posições (potência de dois preservada).
- [x] Reservar buffers de áudio para pelo menos 8192 frames fora do callback e validar explicitamente scratch de síntese, SF2 e FX.
- [x] Adicionar contadores nativos consultáveis para overflow da fila e callback acima da capacidade reservada.
- [x] Corrigir o seletor legado: agora identifica explicitamente o limite do motor auxiliar sem SF2, oferece até 512 vozes e migra o antigo valor padrão 64 para 512; os bancos SF2 mantêm pool independente de até 1024.
- [ ] Expor os contadores no painel de diagnóstico da aplicação.
- [ ] Confirmar build Android e testar notas repetidas, acordes longos, sustain, desconexão, CC120/123 e carga de 8 PARTs.

**Estado:** correções de código enviadas; build e teste físico pendentes.


## Pedido 095 — Preservar roteamento de notas MIDI repetidas na interface (30/12/2026)

### Falha encontrada
- O receptor MIDI já contava Note Ons repetidos por canal/nota, mas a tela principal guardava apenas uma lista de SLOTs por combinação. O segundo Note On sobrescrevia o primeiro; no primeiro Note Off, o mapeamento era removido e os Note Offs restantes podiam deixar vozes SF2 presas em CAMADAS.
- O indicador visual usava um Set sem contagem: o primeiro Note Off apagava a tecla mesmo quando outra execução da mesma nota continuava pressionada.
- Ao ocultar ou descarregar um SLOT, a limpeza também liberava no máximo uma instância por combinação canal/nota.

### Correções enviadas
- [x] Manter uma fila de roteamentos, um por Note On recebido, para cada combinação canal/nota.
- [x] Consumir apenas o roteamento mais antigo em cada Note Off.
- [x] Ao ocultar/descarregar um SLOT, emitir um Note Off para cada instância ainda roteada a esse SLOT e preservar os demais SLOTs.
- [x] Contabilizar pressões repetidas no indicador visual e apagar a tecla somente após o último Note Off.
- [x] Limpar fila e contadores visuais no PANIC.
- [ ] Compilar e testar notas repetidas em modo individual e CAMADAS, incluindo Note Off, Note On com velocidade zero, CC120/123, desconexão USB, troca/ocultação de timbre e sustain.

**Estado:** correção de roteamento enviada; build e teste físico pendentes.


## Complemento do Pedido 095 — Limite de trabalho por callback e PANIC seguro (30/12/2026)

- [x] Limitar a 128 comandos processados por callback para impedir que uma fila continuamente alimentada consuma todo o orçamento de tempo real do Oboe.
- [x] Quando o overflow é detectado, descartar comandos pendentes antes de aplicar PANIC; assim um Note On antigo que estava atrás na fila não é reproduzido depois da limpeza.
- [ ] Validar sob rajadas MIDI intensas a latência da fila, ausência de notas presas e ausência de xruns.


## Pedido 096 — Telemetria real de vozes SF2 aceitas, roubadas e descartadas (30/12/2026)

### Falha identificada
- O TinySoundFont pode não encontrar voz livre nem voz em release para roubar; nesse caso ignora a região com `continue`, mas a chamada de nota pode continuar retornando sucesso. A contagem de notas MIDI recebidas não detecta esse corte.
- O crescimento dinâmico do pool no modo sem limite incrementava `voiceNum` antes de confirmar o sucesso do realloc; em falha de memória, o estado interno poderia ficar inconsistente.

### Correções enviadas
- [x] Contabilizar dentro do TinySoundFont cada voz descartada por falta de slot e cada voz em release roubada.
- [x] Expor o limite pré-alocado real por instância SF2.
- [x] Publicar snapshots atômicos de limite, vozes ativas, roubos e descartes por PART, sem consultar ponteiros TSF pela interface.
- [x] Corrigir o crescimento dinâmico para atualizar `voiceNum` somente depois de realloc bem-sucedido.
- [x] Reiniciar contadores ao resetar o banco e ao descarregar a instância.
- [x] Exibir pool, vozes ativas, roubadas e descartadas por PART no relatório de auditoria técnica, com somatórios identificados como soma (não teto global).
- [ ] Validar em hardware com acordes, camadas, sustain e SF2 de diferentes tamanhos.

### Verificação após o build 1168 — 30/12/2026
- [x] Confirmar que o run `52810953125` compilou o commit atual `f4c58b7a21cc28b94491341444565cc3da9c2352` e concluiu todas as etapas com sucesso.
- [x] Confirmar publicação da release `tmteclas-build-1168` e do APK `TMTeclas.apk`.
- [x] Revisar estaticamente o caminho SF2 de sustain: CC64 é aplicado ao banco atual e ao banco em transição; Note Off também é encaminhado a ambos, preservando a cauda das notas antigas durante a troca.
- [ ] Validar em hardware com acordes, camadas, sustain e SF2 de diferentes tamanhos; conferir se descartes/roubos permanecem coerentes durante a execução.

**Estado:** instrumentação compilada e publicada no build 1168; validação acústica e de polifonia real no aparelho permanece pendente.

## Pedido 097 — Mixer com mínimo seguro e foco automático de volume (30/12/2026)

- Adicionar/retomar canais no mixer por +1, respeitando o limite físico de oito slots e preservando os índices fixos CH1–CH8.
- A remoção individual continua exigindo confirmação explícita, identificando CH e timbre; cancelar não altera o mixer. A remoção visual libera as notas rastreadas do slot e preserva timbre, volume e PAN armazenados.
- Impedir que a grade do mixer fique com zero canais: instalações com configuração salva vazia recuperam CH1; remover individualmente exige manter pelo menos um canal; a ação coletiva passa a manter um canal e ocultar os demais.
- Adicionar alternador persistente ZOOM ON/OFF no mixer. Quando ligado, mudanças de volume identificadas no estado dos canais (incluindo atualizações recebidas via MIDI) focam o canal alterado com escala suave, destaque e pequeno deslocamento; mudanças repetidas reiniciam o temporizador e o foco retorna ao normal após 2 segundos sem alteração.
- O zoom não altera volume, roteamento MIDI, estado ON/MUTE, timbre, PAN, polifonia nem motor de áudio.
- Arquivo alterado: `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
- Estado: commits enviados; compilação GitHub Actions e teste visual/funcional no aparelho ainda pendentes. Verificar especialmente ajuste contínuo pelo Launchkey, troca de canal durante ajuste, desligar zoom durante foco e exclusão do último canal.

## Pedido 098 — Relatório automático de falhas, travamentos e encerramentos (30/12/2026)

- Na inicialização, consultar o encerramento anterior por meio de `ApplicationExitInfo` (Android 11+), identificando encerramentos por crash Java/Kotlin, crash nativo C/C++, ANR, falta de memória e uso excessivo de recursos.
- Capturar exceções não tratadas em todas as threads e persistir relatório local em `filesDir/tmteclas_crash.txt`, com gravação temporária/renomeação para reduzir risco de arquivo parcial.
- Adicionar watchdog da thread principal: se a UI ficar sem heartbeat por pelo menos 8 segundos, registrar possível ANR e stack da thread principal para aparecer na próxima abertura.
- Registrar falhas capturadas pelo AudioBridgeGuard e exceções do wrapper de áudio, incluindo stack trace e cadeia de causas.
- Relatório inclui data/hora, origem, versão/build, fabricante/modelo, versão/API do Android, PID, motivo reportado pelo Android, memória/status quando disponíveis e stack/rastro quando o sistema disponibilizar.
- Ao encontrar relatório pendente, mostrar diálogo de diagnóstico com explicação e ações COPIAR, COMPARTILHAR e LIMPAR; o compartilhamento usa o menu nativo do Android e somente ocorre após ação do usuário. Nenhum dado é enviado automaticamente.
- Removido o handler Java duplicado anterior, que podia sobrescrever o relatório detalhado do AppCrashHandler com um stack trace simples.
- Limitação documentada: Android 11+ fornece motivos históricos de saída; em versões anteriores há captura de exceções Java/Kotlin e watchdog, mas não há API equivalente confiável para classificar todos os encerramentos nativos/forçados. Falhas nativas e ANR dependem dos dados que o Android disponibilizar.
- Arquivos alterados: `MainActivity.kt`, `core/CoreGuardsBundle.kt`.
- Estado: aguardando compilação GitHub Actions; validar em aparelho com teste controlado de exceção, bloqueio temporário da thread principal, encerramento nativo simulado somente em ambiente de teste e fluxo copiar/compartilhar.

## Correção — Crash do ConsoleKnob por raio inválido (30/12/2026)
- Relatório do aparelho identificou `IllegalArgumentException: ending radius must be > 0` em `LiveStageUi.kt`, dentro do desenho do `ConsoleKnob` (linha próxima da 339), ao construir `Brush.radialGradient` com raio calculado a partir do tamanho do Canvas menos a espessura do arco.
- Corrigido o raio do círculo com piso de 0,5 px e criado `gradientRadius` separado, também garantido estritamente positivo, evitando que medidas transitórias pequenas/zero durante layout ou recomposição provoquem exceção nativa do Android.
- Mantido o desenho e as proporções normais dos knobs; alteração defensiva somente para dimensões degeneradas.
- Commit da correção visual: `7d30e6a9898d8fb0063d0cd56e938104d8ca12de`.
- Validação em aparelho e compilação GitHub Actions pendentes nesta etapa.


## Pedido 099 — Exportação e importação de cena completa (30/12/2026)

### Objetivo
Criar uma cópia externa da configuração atual antes de limpar os canais para testar a troca de SoundFonts grandes. A cena exportada deve poder ser importada depois e reconstruir a configuração sem depender de recriar os timbres manualmente.

### Implementação enviada
- [x] Criar formato versionado `.tmteclas-scene.json` com nome e data da exportação.
- [x] Exportar as preferências de sessão dos canais CH1–CH8: nome/caminho do SoundFont, banco, preset, ON/OFF, volume, PAN, transposição, canal selecionado, MASTER e modo de camadas.
- [x] Incluir as oito cenas Montage, a cena ativa e a lista de canais visíveis.
- [x] Incluir parâmetros do Segundo Teclado: timbre/preset, volume, release, transposição, oitavas, quantidade/formato de teclas, posição e nota fixa.
- [x] Incluir configurações do Arranjador e suas pistas, além de estado de interface, orientação e tema.
- [x] Adicionar ações EXPORTAR CENA e IMPORTAR CENA no palco; exportação solicita nome e destino pelo seletor nativo do Android.
- [x] Validar formato/versão antes da importação, restaurar as preferências e recriar a Activity para reabrir a interface e o motor com a configuração importada.
- [ ] Compilar no GitHub Actions e corrigir eventuais erros.
- [ ] Testar no aparelho: exportar a cena atual antes de apagar canais, conferir o arquivo no armazenamento, limpar os canais, importar a cena e confirmar a restauração dos timbres, presets, volumes, PAN, canais visíveis, Segundo Teclado e Arranjador.
- [ ] Confirmar comportamento quando algum arquivo SF2 referenciado não estiver mais presente na Biblioteca.

### Limite intencional do pacote
O arquivo de cena guarda as referências aos SF2 e seus presets, mas não duplica os arquivos de áudio. Os bancos SF2 permanecem na Biblioteca local do aparelho, evitando criar cópias potencialmente gigantes de arquivos que já ocupam vários GB. Para restaurar no mesmo aparelho, não apagar nem remover da Biblioteca os arquivos SF2 usados pela cena.

**Arquivos alterados:** `app/src/main/java/com/tmteclas/app/SceneBackup.kt`, `app/src/main/java/com/tmteclas/app/MainActivity.kt`.

**Estado:** implementação enviada; build e validação física pendentes.

## Pedido 100 — Preservar integralmente a cauda de áudio durante troca de SF2 (30/12/2026)

### Regra de áudio
- Uma troca de timbre não pode cortar notas do banco anterior enquanto ainda houver vozes audíveis.
- Se o pedal sustain (CC64) estiver pressionado, as notas antigas continuam sendo renderizadas no banco anterior até o pedal ser solto e os envelopes SF2 concluírem o release.
- Soltar o sustain permite que as notas antigas terminem pelo release natural do preset; não aplicar corte ou PANIC artificial.
- O crossfade inicial passa a inserir o novo timbre gradualmente sem aplicar fade-out forçado no banco antigo. A cauda do banco anterior permanece em ganho integral até as vozes terminarem.
- Se uma nova troca for solicitada enquanto ainda existir uma transição com vozes ativas, a solicitação é recusada sem substituir/destruir o banco que ainda está tocando. O usuário pode repetir a seleção após a cauda terminar.
- Ampliar o scratch de transição para 8192 frames estéreo, sem alocação no callback.

### Preservação de memória
- Manter o cache LRU atual nesta etapa; não apagar bancos ainda necessários à reprodução.
- A otimização de armazenamento PCM16 e a política global de memória serão tratadas em etapa separada, com testes de CPU/áudio antes de adoção.

### Arquivos alterados
- `app/src/main/cpp/soundfont/SoundFontLoader.cpp`
- `app/src/main/cpp/soundfont/SoundFontLoader.h`

### Validação obrigatória
- [ ] Build Android/GitHub Actions verde.
- [ ] Segurar sustain, tocar acorde, trocar SF2 e confirmar que o acorde antigo continua audível.
- [ ] Soltar sustain e confirmar release natural, sem corte.
- [ ] Testar troca sem sustain, notas repetidas, CC64, CC120/123, PANIC e desconexão MIDI.
- [ ] Testar tentativa de segunda troca enquanto a primeira cauda ainda toca; confirmar que a voz antiga não é cortada.
- [ ] Verificar transições em callback de 192, 1024, 4096 e até 8192 frames, sem underrun/pop.
- [ ] Repetir testes com 1 e 8 PARTs, incluindo SF2 grande; validar memória, polifonia, CPU e estabilidade no aparelho.

**Estado:** correção de preservação de cauda implementada no código; build e testes físicos pendentes.

## Pedido 101 — Compactar ações e informações no primeiro knob do palco (30/12/2026)

### Ajuste de layout
- Remover a faixa intermediária de título/controles "CANAIS" e "ZOOM AUTO" entre teclado e knobs, liberando altura útil para o teclado.
- Recolocar essas informações e ações em um menu compacto (ícone ⋯) junto ao rótulo VOL do primeiro canal visível, sem alterar a posição do knob.
- O menu concentra: quantidade de canais, adicionar/remover canal, estado do zoom automático, Exportar cena e Importar cena.
- Remover completamente os botões flutuantes EXPORTAR CENA / IMPORTAR CENA do topo da tela; eles não podem mais cobrir as teclas.
- As ações de exportação/importação continuam usando os mesmos launchers e o mesmo formato de backup; nenhuma função é removida.

### Arquivos alterados
- `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`
- `app/src/main/java/com/tmteclas/app/MainActivity.kt`

### Validação
- [ ] Build Android/GitHub Actions verde.
- [ ] Confirmar visualmente que a altura/posição do knob não mudou.
- [ ] Confirmar que o teclado não recebe mais sobreposição dos botões de cena.
- [ ] Abrir o menu do primeiro knob e testar quantidade de canais, zoom, exportação e importação de cena.
- [ ] Conferir orientação retrato/paisagem e grade com 1–8 canais.

**Estado:** alterações de layout enviadas; build e validação visual no aparelho pendentes.

## Pedido 102 — Volume zero como OFF real e consolidação dos controles MASTER (30/12/2026)

### Correção de áudio
- Volume zero deve impedir Note On local e MIDI de disparar som no SLOT correspondente, inclusive no teclado principal e no modo CAMADAS.
- Remover qualquer reativação automática de SLOT ou restauração automática de volume quando uma nota é tocada.
- Um SLOT só recebe notas quando estiver habilitado e com volume acima de zero; volume acima de zero reativa pelo controle de volume, não por Note On.
- Note Off deve liberar somente os SLOTs que receberam o Note On correspondente, sem fallback que dispare liberação em canal que não tocou.

### Organização da interface
- Mover o controle MASTER e a ação PANIC da coluna lateral para o primeiro knob.
- Adicionar o botão **＋ CONFIG** junto ao primeiro knob; abrir painel com volume MASTER, MIDI Learn do MASTER e PANIC / All Notes Off.
- Manter o knob MIX/SUPER KNOB e seu mapeamento atual, sem remover funções.

### Arquivos alterados
- `app/src/main/java/com/tmteclas/app/MainActivity.kt`
- `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`

### Validação obrigatória
- [ ] Build Android/GitHub Actions verde.
- [ ] Volume 0 no canal selecionado: teclado principal, MIDI IN e CAMADAS não podem produzir áudio nesse canal.
- [ ] Volume acima de 0: áudio volta imediatamente sem reiniciar o app.
- [ ] Testar MUTE manual, SOLO, sustain, Note On/Off repetidos e PANIC sem notas presas.
- [ ] Confirmar que MASTER, MIDI Learn e PANIC funcionam no painel ＋ CONFIG e que a coluna lateral ficou mais livre.
- [ ] Testar em retrato/paisagem e validar áudio em equipamento real.

**Estado:** correção e reorganização enviadas para a branch; build e validação física pendentes. Não considerar concluído até build verde e teste no aparelho.

## Pedido 103 — Ocultar temporariamente o Segundo Teclado (30/12/2026)

- Remover o atalho visual do Segundo Teclado na coluna lateral do PALCO.
- Retirar a ação de abertura do Segundo Teclado do menu Home.
- Preservar o componente, código de áudio, preferências e configurações do Segundo Teclado; não excluir o módulo permanentemente.
- Manter teclado principal, CH1–CH8, MIDI, Arranjador e demais controles sem alteração.

**Estado:** acesso visual removido e módulo preservado. Aguardar build verde e validar que não há atalhos restantes na interface.

## Pedido 104 — Ações de mapear e remover mapeamento MIDI pela pressão longa (30/12/2026)

- Ao pressionar e segurar os controles de volume MIDI dos canais/SLOTs e o volume MASTER, abrir um menu contextual.
- Exibir a ação **MAPEAR** para iniciar o MIDI Learn do controle selecionado.
- Quando já houver associação para aquele controle lógico, exibir também **REMOVER MAPEAMENTO**.
- A remoção deve apagar somente as regras vinculadas à ação e ao SLOT selecionados, persistindo a alteração na biblioteca de mapeamentos MIDI.
- Exibir **CANCELAR** sem alterar configurações.
- Não apagar mapeamentos de outros canais/controles e não alterar o processamento de áudio, MIDI geral, sustain ou roteamento.

## Pedido 105 — Consolidar MASTER, PANIC e atalhos no primeiro canal (30/12/2026)

### Organização do palco
- Mover o knob MASTER para junto do controle VOL do primeiro canal visível, em tamanho compacto e discreto.
- Colocar o botão PANIC ao lado do MASTER, mantendo acesso imediato a All Notes Off.
- Retirar a coluna lateral dedicada a HOME, CAMADAS, MODO, PANIC e MASTER, liberando largura para o mixer.
- Concentrar HOME, alternância CAMADAS e ciclo NORMAL/PIANO/CANAIS no menu de três pontos ao lado de VOL do primeiro canal.
- Preservar no mesmo menu as ações existentes de quantidade de canais, zoom automático, exportação e importação de cena.
- Preservar o MIDI Learn do MASTER por pressão longa no knob e manter o controle de volume geral funcional.
- Não alterar motor de áudio, roteamento MIDI, canais, timbres, PAN, sustain ou Arranjador.

### Validação
- [ ] Build Android/GitHub Actions verde.
- [ ] Confirmar MASTER compacto ao lado do VOL do primeiro canal visível e ajuste de volume sem saltos.
- [ ] Confirmar PANIC no novo local e testar All Notes Off com notas sustentadas.
- [ ] Abrir menu ⋯ e testar HOME, CAMADAS, modos, canais, zoom, exportar e importar cena.
- [ ] Confirmar layout em retrato/paisagem e com 1–8 canais.
- [ ] Testar MIDI Learn do MASTER por pressão longa.

**Estado:** reorganização enviada para compilação; validação visual e funcional no aparelho pendente.

## Pedido 106 — Zoom central ampliado acionado imediatamente pelo toque (30/12/2026)

### Comportamento
- Manter o zoom atual de foco no canal como modo selecionável.
- Adicionar o modo **ZOOM CENTRAL • 60%**, com painel ampliado centralizado sobre o palco, mantendo os demais knobs/canais visíveis ao fundo e escurecidos.
- O painel central destaca CH, nome do timbre, knob de volume ampliado, percentual, estado ON/MUTE e PAN.
- O painel ocupa aproximadamente 60% da largura e 60% da altura disponíveis, adaptando-se ao espaço seguro do aparelho.
- Ao tocar no knob ou na área do controle de volume, abrir o zoom imediatamente, sem exigir arraste.
- O modo de foco atual também deve destacar o canal imediatamente ao toque.
- Mudanças de volume recebidas por MIDI também devem abrir/destacar o canal conforme o modo escolhido.
- Manter o tempo de permanência de aproximadamente 2 segundos após o último toque/ajuste; novos ajustes reiniciam o temporizador.
- Adicionar no menu ⋯ do primeiro canal a opção persistente **Tipo de zoom**, alternando entre **FOCO NO CANAL** e **CENTRAL • 60%**, além do liga/desliga já existente.
- Fechar o painel central ao tocar fora ou no botão de fechar.

### Preservação
- Não alterar valor do volume por abrir o zoom.
- Não alterar ON/MUTE, timbre, PAN, MIDI Learn, roteamento, sustain, polifonia ou motor de áudio.
- Preservar o modo de zoom atual como padrão/migração para instalações existentes.

### Validação
- [ ] Build Android/GitHub Actions verde.
- [ ] Testar toque simples no knob e na área do volume, sem arraste.
- [ ] Testar ajuste contínuo por toque/arraste e fechamento após 2 segundos sem interação.
- [ ] Testar atualização de volume via Launchkey/MIDI nos dois modos.
- [ ] Testar alternância persistente entre foco e zoom central, além de desligar/ligar zoom.
- [ ] Conferir painel central com 1–8 canais, em retrato e paisagem, sem cortar controles.
- [ ] Confirmar que tocar fora/fechar encerra o painel sem modificar o volume.

**Estado:** implementação enviada; aguardando compilação GitHub Actions e validação visual/funcional no aparelho.

## Pedido 107 — Zoom central com tela completa do canal
- [x] Substituir o painel simplificado do zoom central por uma visualização ampliada da tela completa do canal.
- [x] Exibir painel OLED do timbre, nome, banco/programa e indicador visual de nível/estado.
- [x] Manter knob de volume ampliado e permitir MIDI Learn por pressão longa.
- [x] Exibir configuração PAN com ciclo Centro/Esquerda/Direita e MIDI Learn por pressão longa.
- [x] Exibir controles ON/MUTE e SOLO.
- [x] No primeiro canal visível, incluir também MASTER e PANIC.
- [x] Permitir abrir a galeria de timbres tocando no painel OLED.
- [x] Ampliar a janela central para 88% da largura e altura disponíveis, com rolagem interna para não cortar controles.
- [ ] Validar compilação no GitHub Actions e testar interação no aparelho.
- Implementação enviada no commit `d0fc7636df7c93651d1c58c31c66a58f1223cca9`.
- Estado: aguardando validação do build e teste físico.


## Pedido 108 — Acabamento premium do zoom central OLED
- [x] Reduzir a largura do painel e limitar a largura máxima para manter proporção compacta e elegante.
- [x] Aplicar acabamento visual de workstation: preto OLED, gradientes profundos, bordas luminosas, superfícies elevadas e cantos refinados.
- [x] Reorganizar a tela OLED do timbre em destaque horizontal, com arte, nome, banco/programa e medidor visual.
- [x] Adicionar animação de entrada e pulsação suave de brilho no painel/indicadores.
- [x] Refinar área de volume e controles PAN, POWER, SOLO, MASTER e PANIC com estados visuais de alto contraste.
- [ ] Validar compilação no GitHub Actions e testar fluidez, legibilidade e resposta no aparelho.
- Implementação refinada e corrigida no commit `5683feee08acdfc99a433975d173cbfb00be8ff6` (restaurado o escopo completo do palco e aplicado o painel premium no diálogo correto).
- Estado: aguardando build e teste físico. A tentativa anterior #1216 falhou por erro de escopo na edição inicial; correção aplicada no commit acima.

## Pedido 109 — Central TM CONFIG com acabamento OLED premium e arte de instrumentos

### Central de configurações
- [x] Substituir o visual simples da janela TM CONFIG por uma superfície OLED preta, com gradiente profundo, cantos refinados, borda luminosa em ciano/azul/violeta e elevação 3D.
- [x] Refinar cabeçalho, identificação SOUND CONTROL • OLED, navegação por seções e botão fechar, mantendo as ações e estados existentes.
- [x] Aplicar transição de conteúdo suave sem alterar lógica de áudio, MIDI, biblioteca ou configurações.

### Arte dos instrumentos
- [ ] Substituir os emojis/glifos genéricos por imagens específicas e realistas, coerentes com o nome/tipo de cada instrumento.
- [ ] Centralizar o mapeamento visual para reutilizar a mesma arte na biblioteca, galeria OLED, mini displays dos canais e Segundo Teclado.
- [ ] Incluir fallback para timbres desconhecidos e manter carregamento leve/offline.

**Estado:** acabamento OLED da janela TM CONFIG enviado ao branch; imagens realistas ainda pendentes de criação/integração dos arquivos de imagem. O repositório atualmente usa emojis/glifos e não possui uma biblioteca de fotografias de instrumentos.

## Pedido 110 — Galeria OLED premium e centralização de configurações no primeiro canal

### Galeria de timbres
- [x] Aplicar moldura OLED com borda luminosa em gradiente, superfície preta profunda e sombra 3D.
- [x] Refinar cabeçalho, busca, botões de importação, filtros e cartões de timbre com gradientes e estados visuais ativos.
- [x] Preservar pesquisa, filtros, favoritos, recentes, renomeação, categorias, importação, seleção simples/duplo toque e remoção lógica da biblioteca.

### Primeiro canal / central Home
- [x] Trocar o menu com várias entradas no primeiro canal por um único botão de configurações que abre a central unificada.
- [x] Reunir na central as opções que antes ficavam no menu Home e no menu compacto: gerenciamento de canais, zoom automático e estilo de zoom, camadas, foco do palco, importar/exportar cenas, tema, formato/tamanho/oitava do teclado, orientação da tela, módulos, TM CONFIG, atualização, pausa e status MIDI.
- [x] Aplicar o acabamento OLED 3D à central Home.
- [x] Preservar as ações originais e a confirmação antes de remover canal.

**Estado:** alterações de código enviadas à branch melhorias/audio-midi-completo; aguardando GitHub Actions verde e teste no aparelho. A substituição dos glifos por imagens realistas dos instrumentos continua sendo uma tarefa separada, pois depende da definição do estilo visual das imagens.

## Pedido 111 — Alinhamento da Galeria OLED e fechamento rápido

### Galeria de timbres
- [x] Reorganizar o cabeçalho em linhas consistentes: navegação/título/fechar e, abaixo, importação de SF2/pasta e busca.
- [x] Padronizar espaçamentos, alturas, alinhamento e legibilidade dos controles superiores.
- [x] Adicionar botão explícito FECHAR no cabeçalho da galeria.
- [x] Manter toque simples para selecionar/ativar e duplo toque para selecionar e fechar a galeria.
- [x] Exibir uma indicação curta do gesto de um e dois toques.
- [x] Duplo toque em pasta continua abrindo a pasta; duplo toque em item fecha a galeria, atribuindo o preset quando suportado.

### Central de configurações
- [x] Adicionar botão textual FECHAR com ícone na Central Home, mantendo o fechamento pelo mesmo callback e sem alterar as configurações.

### Validação
- [ ] Build GitHub Actions verde.
- [ ] Testar alinhamento em retrato e paisagem, com busca, filtros e botões de importação.
- [ ] Confirmar toque simples, duplo toque, abertura de pastas e fechamento explícito da galeria.
- [ ] Confirmar botão FECHAR da Central Home e preservar todos os controles existentes.

**Estado:** alterações enviadas para a branch `melhorias/audio-midi-completo`; aguardando compilação e teste no aparelho.


## Pedido 112 — Correção responsiva e refinamento da Galeria OLED (30/12/2026)

### Prioridade 1 — Enquadramento
- [x] Ajustar a janela da galeria para respeitar as áreas seguras do Android e evitar conteúdo sob as barras do sistema.
- [x] Separar a busca em uma linha própria, ocupando toda a largura disponível.
- [x] Manter os botões de importação em uma linha independente.
- [x] Conter os filtros em uma faixa horizontal com recorte e rolagem próprios.
- [ ] Validar no aparelho em retrato/paisagem e diferentes resoluções; confirmar que FECHAR e todos os cartões permanecem totalmente visíveis.

### Cartões e identificação
- [x] Aumentar o tamanho mínimo dos cartões e a legibilidade dos nomes.
- [x] Ampliar o nome dos timbres e manter até duas linhas centralizadas.
- [x] Preservar diferenciação visual entre pastas SF2 e arquivos individuais.
- [x] Manter destaque visual do timbre ativo e identificação do canal.
- [x] Preservar banco/programa e controles de favorito existentes.

### Proteção de escopo
- Não alterar motor Oboe/TinySoundFont, carregamento SF2, cache de áudio, roteamento MIDI, canais, sustain, Segundo Teclado ou Arranjador.
- Ordenação avançada, tamanho configurável dos cartões, pré-escuta sem atribuição e progresso real de importação ficam para etapas posteriores, após validar a correção responsiva.

**Arquivo alterado:** `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt`.

**Commit da interface:** `be2f7a1fc5c7ca674174facff1652155ae3a06d7`.

**Estado:** alterações de interface enviadas à branch; aguardar GitHub Actions verde e validação visual no aparelho. Não marcar como finalizada antes desses testes.


## Pedido 113 — Correção definitiva do enquadramento da Galeria OLED (30/12/2026)

### Ajuste da janela
- [x] Envolver a galeria em uma área que aplica os insets de tela segura do Android e margem interna, impedindo que a moldura ultrapasse a área útil.
- [x] Aumentar a área de toque do botão FECHAR e sua legibilidade.
- [ ] Validar em aparelho real, retrato e paisagem; confirmar que o botão FECHAR e as bordas da galeria aparecem integralmente.
- [ ] Confirmar que a grade continua ocupando apenas o espaço restante, sem encobrir os controles superiores.

### Escopo protegido
- Alteração restrita ao layout da janela e ao botão FECHAR em `OledToneGallery.kt`.
- Não modificar motor de áudio, SF2, MIDI, canais, sustain, Segundo Teclado ou Arranjador.

**Commit da correção:** `30e92be87359a1763093ffc5f6b953ae8458d8a2`.

**Estado:** aguardando GitHub Actions verde e validação visual no aparelho; não considerar concluído antes dos testes.


## Pedido 114 — Igualar o enquadramento da Galeria OLED ao palco principal (30/12/2026)

- [x] Abandonar o dimensionamento anterior baseado em uma caixa interna independente.
- [x] Usar a mesma política de janela Compose aplicada aos diálogos do palco: `usePlatformDefaultWidth = false`, `decorFitsSystemWindows = false` e `safeDrawingPadding()`.
- [x] Aplicar as mesmas margens-base da tela principal: 8 dp horizontal / 6 dp vertical em retrato e 4 dp horizontal / 3 dp vertical em paisagem.
- [x] Manter o cartão da galeria limitado à área útil resultante, preservando a grade com peso para ocupar o espaço restante.
- [ ] Confirmar em aparelho real que a moldura não ultrapassa a tela e que FECHAR aparece inteiro, em retrato e paisagem.

**Arquivo:** `app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt`.
**Commit:** `0c39b8dde3a7567facd0c37383587dcc051d2f8b`.
**Escopo:** somente enquadramento da janela; sem alterações no motor de áudio, SF2, MIDI ou canais.
**Estado:** aguardando GitHub Actions e teste visual no aparelho.


## Pedido 115 — Reorganização completa da Galeria OLED (31/12/2026)

### Correção visual aplicada
- [x] Remover o recuo assimétrico de `safeDrawingPadding()` da janela da galeria e usar margens externas uniformes.
- [x] Compactar o cabeçalho e o botão FECHAR para liberar área útil.
- [x] Colocar Importar SF2, Importar Pasta e Pesquisa na mesma linha.
- [x] Remover a faixa de instrução fixa que consumia altura da área de timbres.
- [x] Grade com 6 colunas em paisagem e 3 em retrato.
- [x] Cartões mais compactos para exibir mais timbres por tela.
- [x] Preservar rolagem vertical, filtros, favoritos, pastas SF2, seleção por toque/duplo toque e menu contextual.
- [ ] Validar visualmente no aparelho real, nas orientações retrato e paisagem.
- [ ] Confirmar encaixe integral da janela e legibilidade dos nomes em todos os tamanhos de tela.

### Proteção de escopo
- Alteração restrita à apresentação de `OledToneGallery.kt`.
- Não alterar importação/carregamento SF2, motor Oboe/TinySoundFont, MIDI, canais, sustain, Segundo Teclado ou Arranjador.

**Estado:** nova reorganização enviada para build; aguardando GitHub Actions verde e validação visual no aparelho. Não considerar concluído antes dessas verificações.


## Pedido 116 — Centralizar modos de FOCO e ocultar teclado no botão único (02/01/2027)

### Interface do PALCO
- Substituir os botões separados NORMAL, PIANO e CANAIS por um único botão **FOCO**.
- Abrir no botão FOCO um menu com NORMAL, PIANO e CANAIS.
- Incluir no mesmo menu **OCULTAR TECLADO / MOSTRAR TECLADO** e **ZERAR GRADE DE CANAIS**, preservando a confirmação já existente antes de zerar.
- Mostrar no rótulo do botão quando o teclado estiver oculto.
- Ao ocultar o teclado, retirar sua composição da tela e transferir a altura liberada para a grade CH1–CH8; ao mostrar novamente, restaurar o teclado e o layout do modo de foco selecionado.
- Persistir a visibilidade do teclado entre reinicializações do app.

### Proteção de escopo
- Não alterar áudio, MIDI, sustain, roteamento, timbres, MASTER, PANIC, Segundo Teclado ou Arranjador.
- Preservar as funções dos modos NORMAL, PIANO e CANAIS.
- Não excluir canais, timbres ou configurações ao ocultar o teclado.

### Validação
- [ ] Build Android/GitHub Actions verde.
- [ ] Testar NORMAL, PIANO e CANAIS pelo menu único.
- [ ] Ocultar e mostrar teclado; confirmar que CH1–CH8 aproveitam a altura liberada.
- [ ] Fechar e reabrir o app; confirmar que a opção de visibilidade é restaurada.
- [ ] Confirmar que ZERAR GRADE continua exigindo confirmação.
- [ ] Conferir retrato/paisagem e confirmar que áudio, MIDI, MASTER, PANIC e Arranjador permanecem intactos.

**Estado:** implementação enviada; aguardando build verde e validação visual/funcional no aparelho.

## Pedido 117 — Identificar a tela inicial como Tela Principal (02/01/2027)

- [x] Alterar somente o rótulo do registro central da tela inicial de "TELA INICIAL • PALCO PRINCIPAL" para "TELA PRINCIPAL".
- [x] Atualizar o tipo de identificação desse registro para "TELA PRINCIPAL".
- [x] Preservar destino, navegação, layout, botões e todas as funcionalidades existentes.
- [ ] Confirmar GitHub Actions verde.

**Arquivo:** `app/src/main/java/com/tmteclas/app/TabRegistry.kt`.
**Estado:** alteração enviada à branch; aguardando validação do build.

## Pedido 118 — Melhorar leitura dos instrumentos na Tela Principal (02/01/2027)

- [x] Aumentar o símbolo visual do instrumento no mini display OLED de cada canal (17sp para 25sp).
- [x] Aumentar o nome do timbre para leitura mais fácil (6sp para 9sp), mantendo até duas linhas e reticências.
- [x] Preservar seleção do timbre, canais, controles, navegação e funcionamento do áudio.
- [ ] Confirmar GitHub Actions verde e validar legibilidade no aparelho.

**Arquivo:** `app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt`.
**Estado:** alteração enviada à branch; aguardando validação do build e teste visual no aparelho.


## Pedido 119 — Refinar leitura e busca na Galeria OLED de Timbres (02/01/2027)

### Interface da biblioteca
- [x] Aumentar a altura dos cartões para acomodar nomes de presets longos.
- [x] Permitir nomes de instrumentos em até duas linhas, com leitura centralizada.
- [x] Ampliar os símbolos de instrumentos e ícones de pastas.
- [x] Permitir localizar também o nome personalizado/renomeado na busca.
- [ ] Implementar fluxo de pré-escuta sem atribuição definitiva, sem interromper ou alterar o timbre ativo do canal.
- [ ] Melhorar indicação visual de carregamento e resultado de falha ao atribuir SF2.

### Proteção de escopo
- Preservar layout geral, enquadramento, filtros, favoritos, pastas, importação, gestos e fechamento da galeria.
- Não alterar motor Oboe/TinySoundFont, MIDI, sustain, canais, MASTER, PANIC, Segundo Teclado ou Arranjador nesta etapa visual.
- Validar SF2 grandes e importação em aparelho real; não declarar estabilidade sem teste.

**Arquivo alterado:** app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt.
**Commit da interface:** fdbb20bea13fda51a9f629dea55bdae5873180fc.
**Estado:** melhoria visual e de busca enviada à branch; aguardando GitHub Actions verde e teste visual no aparelho. Os itens de pré-escuta e feedback de carregamento continuam pendentes.
