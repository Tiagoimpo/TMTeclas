# Teclas ao Senhor

**Teclas ao Senhor** é um aplicativo Android de teclado musical, palco e controle MIDI.

## Identidade do aplicativo

- Nome exibido: **Teclas ao Senhor**
- Android applicationId: `com.tmteclas.app`
- Android namespace: `com.tmteclas.app`
- Projeto Gradle: `TeclasAoSenhor`

O identificador Android foi mantido intencionalmente para que as versões novas possam atualizar a instalação existente, sem exigir desinstalação e sem criar um segundo aplicativo.

## Atualizações

As builds públicas continuam sendo publicadas automaticamente pelo GitHub Actions na branch `melhorias/audio-midi-completo`. O identificador técnico das tags e o nome legado do APK publicado são mantidos para compatibilidade com o atualizador das versões anteriores.

## Desenvolvimento

- Build Android: `./gradlew assembleDebug`
- Workflow: **Build Teclas ao Senhor APK**
- Registro cumulativo de solicitações: [PEDIDOS.md](PEDIDOS.md)

> A compilação bem-sucedida não substitui os testes no aparelho, especialmente áudio, MIDI, instalação por cima e atualização.
