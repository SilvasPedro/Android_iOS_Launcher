# Glass Launcher

Launcher para Android (uso pessoal) com visual inspirado no iOS 26 / Liquid Glass.
Feito em Kotlin + Jetpack Compose.

## Como instalar
1. Abra a aba **Actions** do repositório, entre no último build "Build APK" e baixe o artefato `ios-launcher-debug`.
2. Instale o APK no celular (permita "instalar apps desconhecidos").
3. Aperte o botão Home e escolha **Glass Launcher** como padrão (ou em Configurações → Apps → Apps padrão → App de início).

## Fase 1 (atual)
- Grade 4×6 com várias páginas e indicador de páginas em vidro
- Dock em Liquid Glass (wallpaper desfocado de verdade no Android 12+)
- Ícones em squircle (superelipse), inclusive para ícones adaptativos
- Segurar um ícone → modo de edição: ícones tremendo, botão "–", arrastar para reorganizar,
  mover entre Dock e páginas, segurar na borda para trocar de página
- Botão Home volta para a primeira página / sai do modo de edição

## Próximas fases
- Fase 2: Biblioteca de Apps, Busca (Spotlight), pastas, menu de contexto, badges, widgets
- Fase 3: Central de Controle, Central de Notificações, Dynamic Island
- Fase 4: pacotes de ícones, animações, performance
