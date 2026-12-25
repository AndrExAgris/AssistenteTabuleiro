# Assistente de Tabuleiro

App Android, offline e só em português, para usar durante jogos físicos de tabuleiro, de cartas e de galera. Ele acompanha o estado do jogo e faz as contas chatas, mas nunca substitui as peças: dados, dinheiro e cartas continuam na mão.

| Grupo | Ferramentas |
|---|---|
| Magic | Contador de vida (2 a 6 jogadores, 60 cartas ou Commander), com tempo de turno e de partida, monarca e iniciativa opcionais |
| Jogos | 7 Wonders (sorteio de maravilhas e pontuação por categoria, com as expansões Leaders, Cities, Armada e Edifice), gerador de tabuleiro de Catan (base ou 5 e 6 jogadores, equilibrado, com portos) e ficha do Detetive (Detetive e Clue) |
| Placares | Placar por rodadas, placar de truco (paulista ou mineiro), contadores livres; todos com modo mesa, cada metade virada para um lado |
| Mesa | Turno e rodada, ampulheta (também a "de verdade", que vira com o celular em pé ou deitado), relógio de xadrez (com os nomes dos jogadores), escolher pelo dedo (um jogador ou equipes), votação anônima |
| Sorteios | Sorteios diversos (número, cor, letra, lista, país, data e roleta), cartas (padrão, espanhol e tarô), cara ou coroa (quatro moedas) e Stop |
| Dados | Dados comuns (d2 a d100 e dN, expressões como 3d6+2, descarte) e World of Darkness (com ou sem o 10 rolar de novo) |
| RPG | Ordem de iniciativa, gerador de nomes, mapas de masmorra, caverna, vila e cidade (com um código que gera o mesmo mapa de novo) e ideias rápidas |
| Utilitários | Bloco de notas, quadro branco, calculadora |

Tudo é salvo a cada mudança: sair no meio de uma partida e voltar depois retoma de onde parou. A tela não apaga enquanto o app está aberto e na frente. O app não pede internet. A lista de jogadores vale em todas as ferramentas e pode ser salva em grupos, e em Configurações dá para exportar e importar todos os dados num arquivo.

## Instalar no celular (Obtainium)

O APK assinado sai nas [Releases do GitHub](https://github.com/AndrExAgris/AssistenteTabuleiro/releases). O jeito mais fácil de instalar e receber as atualizações é o [Obtainium](https://github.com/ImranR98/Obtainium):

1. Instale o Obtainium.
2. Toque em **Adicionar app** e cole `https://github.com/AndrExAgris/AssistenteTabuleiro`.
3. Toque em **Instalar**. O Obtainium avisa quando sair uma versão nova.

Também dá para baixar o arquivo `assistentetabuleiro-vX.Y.Z.apk` da release e abrir no celular (é preciso permitir a instalação de apps desconhecidos).

Funciona no Galaxy S20 FE (Android 13) e no Galaxy A24 (Android 14 ou mais novo). O mínimo é Android 13.

## Compilar

Requisitos: JDK 17 (o Gradle baixa sozinho se faltar) e o Android SDK com a plataforma 37 (`local.properties` com `sdk.dir=...`, ou a variável `ANDROID_HOME`).

```bash
./gradlew assembleDebug                      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest                  # testes da lógica (7 Wonders, truco, sorteios, calculadora, Magic…)
./gradlew assembleDebug testDebugUnitTest lintDebug   # o mesmo que o CI roda
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

O build de debug instala como `io.github.andrexagris.assistentetabuleiro.debug`, ao lado da versão da release. Para abrir uma ferramenta direto:

```bash
adb shell am start -n io.github.andrexagris.assistentetabuleiro.debug/io.github.andrexagris.assistentetabuleiro.MainActivity --es ferramenta magic.vida
```

### Release assinada

A chave de assinatura fica fora do repositório, em `~/.android-chaves/assistentetabuleiro-release.jks` (a senha está no `.txt` ao lado). Faça backup dos dois: sem a mesma chave, o celular não aceita as atualizações e é preciso desinstalar o app.

- **Primeira vez em um computador:** `bash ferramentas/criar_chave.sh`. O script cria a chave (ou reaproveita a que existe), cadastra os segredos `AT_KEYSTORE_BASE64`, `AT_KEYSTORE_SENHA`, `AT_CHAVE_ALIAS` e `AT_CHAVE_SENHA` no GitHub e escreve o `keystore.properties` local, que o git ignora.
- **APK assinado local:** `./gradlew assembleRelease -PversaoNome=0.1.0` gera `app/build/outputs/apk/release/app-release.apk`.
- **Publicar:** escreva `docs/versoes/vX.Y.Z.md`, faça o commit e rode `git tag vX.Y.Z && git push origin vX.Y.Z`. O workflow `release.yml` roda os testes, gera o APK assinado (`assistentetabuleiro-vX.Y.Z.apk`) e cria a release com essas notas.

A versão vem da tag: `versionName` = X.Y.Z e `versionCode` = X·10000 + Y·100 + Z, sempre crescente para o Obtainium.

## Design

O visual vem do **Open Design**, o design system do André, do repositório [AndrExAgris/OpenDesign](https://github.com/AndrExAgris/OpenDesign). O módulo `opendesign/` é uma cópia do módulo Jetpack Compose de lá; a versão e o commit de origem estão em [`opendesign/OPEN-DESIGN.md`](opendesign/OPEN-DESIGN.md). Não edite a cópia: as mudanças são feitas no OpenDesign e trazidas com o instalador dele (`python3 ferramentas/instalar.py android ../AssistenteTabuleiro/opendesign`, na raiz do OpenDesign). Os ícones são da Tabler; para usar um novo, escreva `AtIcones.NomeEmPascalCase` no código e rode `python3 ferramentas/gerar_icones.py`.

## Artes

- Tarô Rider-Waite-Smith (1909), em domínio público, na restauração de Steve P. distribuída pelo repositório mixvlad/TarotCards (`ferramentas/gerar_taro.py`).
- Baralho espanhol de Basquetteur e Germarquezm, vetorizado por gjenkins20 (CC BY-SA 3.0), com as moedas de ouros redesenhadas no estilo do truco (`ferramentas/gerar_cartas_espanholas.py`).
- Baralho padrão: Public Domain and CC0 Playing Cards, de AustinGabriel, CC0 (`ferramentas/gerar_cartas_padrao.py`).
- Moedas: a comemorativa do imperador Hongxian (Yuan Shikai), de 1916, em domínio público; e 2000 réis de D. Pedro II, de 1889, foto de Windrain (CC BY-SA 4.0). A de R$ 1 é a imagem do Banco Central, de 1998, em domínio público. As três estão em `arte/` e são recortadas por `ferramentas/recortar_moeda.py`. A de pixel art vem do ícone CC0 de 7Soul1 (`ferramentas/gerar_moeda_pixel.py`).
- Dados: desenhos próprios, no estilo do Jogos Abertos.
- Mapas, listas de nomes e textos do grupo RPG: algoritmos e conteúdo escritos do zero para o app.
- Terrenos do gerador de tabuleiro de Catan: arte própria, desenhada por `ferramentas/gerar_terrenos.py`. Catan é marca da Catan GmbH; o gerador não é oficial.
- Símbolos do contador de vida (mana, guildas, escolas, famílias, clãs e cinco cores): marcas d'água do [mtg-vectors](https://github.com/Investigamer/mtg-vectors), de Investigamer (MPL 2.0). Os SVGs originais ficam intactos em `arte/simbolos/`; `ferramentas/gerar_simbolos.py` valida e gera o índice `assets/simbolos.json`. Os símbolos são da Wizards of the Coast; o app não é oficial.
- Fundos do contador de vida: mapas em tons de cinza gerados por `ferramentas/gerar_fundos.py` (ruído com domain warping, névoa, Voronoi) e pintados no celular com as cores do deck.

Os créditos completos estão em Configurações > Sobre o app > Licenças de código aberto.

## Autoria

- **Idealização e design:** André.
- **Programação:** Claude (Claude Code), a partir das instruções do André.

O Assistente de Tabuleiro é um projeto do André: ele decide o conteúdo, tem as ideias, desenha, define como cada ferramenta deve funcionar e testa tudo no celular. A programação é feita pelo Claude (Claude Code), a partir dessas instruções. Os mesmos créditos aparecem no app, em Configurações > Sobre o app > Licenças de código aberto.

## Licença

O projeto é de código aberto, sob a GNU GPL 3.0: você pode usar, estudar, modificar e redistribuir o app, desde que as versões modificadas sigam a mesma licença. Veja [`LICENSE`](LICENSE).
