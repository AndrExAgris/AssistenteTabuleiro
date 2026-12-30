# Assistente de Tabuleiro

App Android nativo (Kotlin + Jetpack Compose) para jogos físicos de mesa: 28 ferramentas em oito grupos. O grupo Calculadoras se chama "Jogos" na tela desde a v0.10.0 (id `calculadoras` mantido): 7 Wonders, Gerador de tabuleiro de Catan e Ficha do Detetive, pedidos pelo André apesar da tabela de fora do escopo. No grupo Sorteios ficam Sorteios diversos (a ferramenta `sorteio.generico`, que desde a v0.17.0 tem também a roleta), Cartas, Cara ou coroa e Stop (veio do Minijogos na v0.14.0). O grupo RPG é da v0.17.0. Ideias que ficaram fora estão em `PENDENCIAS.md`. O nome do app é **Assistente de Tabuleiro**. O pacote (`io.github.andrexagris.assistentetabuleiro`), o repositório e os arquivos continuam "AssistenteTabuleiro" (trocar o pacote quebraria as atualizações pelo Obtainium).

## Antes de qualquer tarefa: versão do Open Design

O projeto usa o Open Design ([AndrExAgris/OpenDesign](https://github.com/AndrExAgris/OpenDesign), clone em `../OpenDesign`) na versão gravada em `OPEN-DESIGN-VERSAO`, na raiz (hoje `2.2.0`). Regra permanente, no início de **qualquer** tarefa neste projeto, antes do que foi pedido:

1. Atualize o clone (`git -C ../OpenDesign pull --ff-only`, se houver rede) e compare `OPEN-DESIGN-VERSAO` com `../OpenDesign/VERSION` (versionamento semântico).
2. Se a do projeto for mais antiga, leia o `../OpenDesign/CHANGELOG.md` de todas as versões depois dela e atualize:
   - reinstale a cópia, na raiz do OpenDesign: `python3 ferramentas/instalar.py android ../AssistenteTabuleiro/opendesign`
   - faça o que a seção "Nos projetos" de cada versão pede, da mais antiga para a mais nova;
   - confira: `./gradlew assembleDebug testDebugUnitTest lintDebug`;
   - grave a versão nova em `OPEN-DESIGN-VERSAO`.
3. Só depois siga com a tarefa pedida, e conte na resposta que o Open Design foi atualizado (de qual para qual versão).

## Resumo

- **Aparelhos-alvo:** Galaxy S20 FE (Android 13, `minSdk` 33) e Galaxy A24 (Android 14+). APIs mais novas atrás de `Build.VERSION.SDK_INT`.
- **Offline:** sem permissão de internet. Só `VIBRATE`.
- **Tela ligada:** `FLAG_KEEP_SCREEN_ON` na janela (`MainActivity`), sem wakelock e sem mexer no brilho.
- **Princípio:** o app acompanha o estado do jogo e faz as contas chatas, mas nunca substitui as peças (rolar dados, mexer no dinheiro e passar cartas continua na mão). Calculadora de jogo só quando há conta de verdade.
- **Sem animações desnecessárias:** só as que têm função (dados, moeda, ampulheta, roleta). Telas paradas não redesenham nada.
- **Fora do escopo:** a tabela no fim deste arquivo. Não adicione nada dela.
- **Interface em português do Brasil. Licença GPL-3.0.** Distribuição pelas Releases do GitHub, com o Obtainium.

## Estrutura

```
app/src/main/kotlin/io/github/andrexagris/assistentetabuleiro/
  MainActivity.kt          tema do Open Design, tela ligada, --es ferramenta <id> abre direto
  AssistenteApp.kt         RegistroErros.instalar (grava o erro que fechou o app; a tela inicial oferece copiar) e Armazem.iniciar
  catalogo/Catalogo.kt     Grupo (8, abreDireto no Magic) e Ferramenta (28): id, nome, ícone, telaCheia, partida; idAtual traduz os ids antigos (mesa.equipes, roleta)
  dados/Armazem.kt         estado de cada ferramenta em JSON no DataStore; Armazem.estado(chave) { padrão } é um MutableState único por chave
  dados/Jogadores.kt       lista de jogadores da partida (nome + cor = índice de CORES_JOGADOR, em ui/kit/Kit.kt; foto opcional em files/fotos, FotosJogadores.kt) e grupos salvos
  dados/CopiaDados.kt      exportar e importar: ZIP com dados.json (formato 1), fundos/ e fotos/
  logica/                  código puro, testado: Magic, Ampulheta (areia de verdade), Roleta, SeteWonders, Truco, PlacarRodadas, Turnos, Votacao, Sorteio, Calculadora, Dados (expressão e WoD), Baralhos, Paises, NomesCores, PinturaFundo (pinta os mapas dos fundos do Magic), Catan (tabuleiro equilibrado e custos), Detetive (edições e ficha), Stop (categorias e sorteio de letra), RelogioMagic
  logica/rpg/              Mapa (sorte própria, código, geometria), Masmorra, Caverna, Vila, Cidade, Nomes (Markov), Iniciativa, Ideias
  ui/App.kt                NavHost: inicio → grupo/{id} → ferramenta/{id}; configuracoes, jogadores, licencas
  ui/kit/                  Kit.kt (toqueSegurar, girado, SemBarrasDoSistema, AtLinhaContador, AtPainel…), Jogadores.kt (editor e folha da lista), Cartoes.kt (AtQuadroIcone, AtCartaoGrade, AtGrade2: repassam para os cartões de atalho do Open Design)
  ui/telas/                Início (usadas por último e grupos em grade de 2 colunas), Grupo (grade), Ferramenta (barra + atalho de utilitários; guarda as recentes), Configurações, Licenças
  ui/ferramentas/Registro.kt   id → TelaDeFerramenta(acoes, conteudo)
  ui/ferramentas/<grupo>/  magic, calculadoras, placares, mesa, sorteios, dados, rpg, utilitarios
app/src/main/assets/       cartas/ (francês, espanhol e tarô em WebP), fundos/ (mapas em tons de cinza dos fundos do Magic), simbolos.json (índice dos símbolos de fundo, com o caminho de cada um), licencas/
arte/                      fotos das moedas de 1916 e de 1889 (origem dos recortes); simbolos/ com os SVGs originais dos símbolos (mtg-vectors, MPL 2.0, sem modificação)
opendesign/                cópia do módulo Compose do Open Design (versão em OPEN-DESIGN-VERSAO; origem em opendesign/OPEN-DESIGN.md; não editar)
ferramentas/               gerar_fundos.py (mapas dos fundos; numpy, scipy e Pillow), gerar_simbolos.py (valida os SVGs e gera assets/simbolos.json), gerar_icones.py, gerar_terrenos.py (arte própria dos terrenos do Catan, assets/catan; numpy e Pillow), criar_chave.sh, recortar_moeda.py, gerar_moeda_pixel.py, gerar_cartas_padrao.py, gerar_cartas_espanholas.py, gerar_taro.py (as cartas baixam as fontes para build/arte; precisam de Pillow e, as padrão e espanholas, de cairosvg; as espanholas também de numpy e scipy)
```

## Como adicionar ou mudar uma ferramenta

1. Entrada em `Catalogo.kt` e uma linha em `Registro.kt`.
2. Estado em uma `@Serializable data class`, lido com `remember { Armazem.estado("id") { Padrao() } }`. Toda mudança é salva na hora. Mudou o formato? Campos novos com valor padrão; o que não der para ler volta ao padrão.
3. Conta ou regra de jogo vai para `logica/`, com teste em `app/src/test`.
4. Os testes conferem que toda ferramenta do catálogo tem tela, a contagem por grupo, as artes das cartas e os países.

## Contador de vida (prioridade)

- Aguenta sessões de até 6 horas gastando o mínimo de bateria. Toque ±1, segurar ±10 e mais 10 a cada meio segundo; a variação acumulada aparece por alguns segundos. Ajustes da v0.2.0: jogador 1 embaixo à esquerda e os outros em sentido horário (`lugares(n)`); vida no centro do bloco com "−" e "+" ao lado (as metades inteiras são tocáveis); nome centralizado no topo, descendo quando o botão central cai no meio da borda (`Lugar.botaoNoTopo`); taxa e dano compactos, no meio da altura à esquerda; à direita, os marcadores com valor, a mana do pool e o "+".
- Perfil, marcadores, mana e dano de comandante abrem pop-ups grandes no centro (`PopupsMagic.kt`). Marcadores, mana e dano giram para o lado de quem tocou (`PopupMesa(graus = lugar.graus)`): dos lados ficam em paisagem. A mesa do dano é desenhada como o jogador a vê (`Lugar.vistoDe`), e o lugar do próprio jogador também conta (comandante roubado).
- Mana é de cada jogador (`JogadorMagic.mana`), não da mesa. Dados e moeda do menu central usam as mesmas animações e a moeda escolhida na ferramenta. O perfil fica de pé, porque o teclado do Android não gira.
- Aparência por jogador (`AparenciaMagic`, no perfil, nesta ordem): Liso (o nome salvo continua "Chapada"), Tinta marmorizada, Atmosférico, Fluido, Vitral e Imagem (sempre por último; o arquivo fica em `files/fundos`, `ImagensFundo.kt`). Neon e texturizada saíram na v0.7.0 (o salvo cai no padrão, Fluido).
- Cores (`corMana`, principal, e `corApoio`, tom claro): a paleta que o André passou, a dos símbolos de mana (principal W F9FAF4, U 0E68AB, B 150B00, R D3202A, G 00733E, C C6C5C5; apoio W F8E7B9, U B3CEEA, B A69F9D, R EB9F82, G C4D3CA, C CAC5C0, o do incolor tirado da fonte Mana).
- Liso: uma cor = a cor principal no bloco todo; várias = degradê diagonal das principais, direção sorteada por jogador a cada vez que a tela abre (`LocalDirecoesLiso`).
- Marmorizada, Atmosférico, Fluido e Vitral vêm de mapas em tons de cinza gerados no build (`ferramentas/gerar_fundos.py`, assets/fundos), pintados uma vez com as cores do deck por `logica/PinturaFundo` e guardados (`rememberFundo`, `FundosMagic`, LRU em memória). Nada de shader nem de ruído no celular.
- Estilos dos mapas: Tinta marmorizada (v0.9.0) = cada cor na sua região, divisas onduladas com leve invasão, camadas de tom, sem veios (o André pode tirar o estilo se não agradar); Atmosférico (v0.9.0) = nuvens de fumaça por cor ocupando o bloco todo, billow iluminado, sem borda preta; Vitral (aprovado, não mexer) = peças irregulares de tamanhos variados, chumbo uniforme, cores em zonas de degradê e tom próprio por peça. O Fluido o André aprovou: não mexer.
- Cor do texto: o jogador escolhe no perfil (`JogadorMagic.textoPreto`). Branco = vida, nome e botões brancos e o símbolo de fundo preto; preto = o contrário. O contraste automático da v0.7.0 saiu.
- Símbolo de fundo (`JogadorMagic.simbolo`, `Simbolos.kt`): independente das cores e do estilo, escolhido no botão "Símbolo" do perfil (no lugar do incolor, que deixou de ser opção: nenhuma cor = incolor). null = automático (`simboloEfetivo`: o de mana no Liso de uma cor), "nenhum" = sem símbolo. Os grupos de quatro cores não têm símbolo oficial: são compostos dos quatro de mana.
- O pop-up do perfil mostra uma prévia do bloco (`EditorPerfil(previa = true)`); a lista de jogadores do menu central não.
- Vida: só um círculo em volta do "−" e do "+" muda a vida (`CirculoVida`, `toqueSegurar(circulo = true)`), centrado no sinal medido depois do layout; os botões dos lados ficam por cima. Antes eram as metades do bloco, e um toque perto da taxa mudava a vida.
- Contorno no tom oposto ao do texto (`corContorno`, `Contorno.kt`: `TextoContornado` e `IconeContornado`) em vida, sinais, variação, nome, botões dos lados e mana; o símbolo de fundo (que já é do tom oposto) tem contorno de 1 dp na cor do texto.
- Sem borda nos blocos (testada na v0.11.0, o André não gostou).
- Ícones dos lados de 38 dp; espada do dano 28 dp (`ICONE_DANO`, a largura de um "11") e taxa 22 dp (`ICONE_TAXA`); 12 dp entre os botões de cada lado (`AFASTAMENTO_LADO`). Contorno de 1,25 dp (vida 2,25 dp). Taxa e dano de comandante com número de 32 sp (`TAMANHO_NUMERO_COMANDANTE`), o da taxa em cima do ícone. O tamanho da vida está aprovado: não mexer (`LARGURA_LADO` entra na conta).
- Embaixo da vida: a variação, colada no desenho dos algarismos (0,4 do tamanho da vida abaixo do centro), e, na borda de baixo, os marcadores com valor numa linha centralizada (`Marcador`). À direita ficam só a mana e o "+".
- Extras da partida (v0.17.0, `ExtrasMagic`, escolhidos em Nova partida, desligados por padrão e lembrados): tempo de turno, tempo de partida, monarca, iniciativa e quais marcadores aparecem. Monarca e iniciativa são da mesa (`PartidaMagic.monarca`, `iniciativa`), um dono só. O relógio (`RelogioMagic`, chave `magic.relogio`) só existe com um dos tempos ligado: conta por diferença de hora e acorda uma vez por segundo.
- Marcadores numéricos de cada jogador: energia, veneno, experiência, o Anel, storm (`ContadorMagic.ativos`). A ascensão saiu na v0.12.0; `Ascensao` continua no enum (`removido`) só para ler partidas antigas.
- "Sortear um jogador" no menu central: a cada sorteio o nome some e aparecem reticências por menos de 1 s (pedido do André, para ver que houve outro sorteio).
- **Nenhuma animação** em nenhuma aparência (o André pediu: gasta bateria). Nada rodando parado: `toqueSegurar` só trabalha com o dedo na tela; a variação some com um único `delay`.
- Mudanças sempre pela forma funcional `mudar { it.mudarVida(i, d) }`, para dois toques simultâneos não se atropelarem.
- `Pedir60Hz()` escolhe o modo de tela mais perto de 60 Hz enquanto a tela está aberta.
- No pop-up de dano, cada lugar usa o contorno do jogador (`corContorno`): nome, números e os botões − e + (aro na cor do texto entre dois fios do contorno).
- Pop-ups de dano e de mana são compactos (`PopupMesa(compacto = true)`, uns 60% da tela). O partner é uma coluna de botões, sem marca (`AtChip(marca = false)`).

## Open Design

- **Origem:** o design system vem do repositório [AndrExAgris/OpenDesign](https://github.com/AndrExAgris/OpenDesign) (clone local em `../OpenDesign`). `opendesign/` é uma cópia do módulo Compose de lá, feita pelo instalador; `opendesign/OPEN-DESIGN.md` registra a tag, o commit e o hash de cada arquivo.
- **Não edite `opendesign/`.** Componente que falta ou ajuste do design system: faça no OpenDesign (gere o Kotlin com `android/ferramentas/gerar_compose.py`, commit e tag nova) e atualize a cópia, na raiz do OpenDesign, com `python3 ferramentas/instalar.py android ../AssistenteTabuleiro/opendesign`. O instalador para se algum arquivo da cópia tiver sido editado aqui.
- **Migração para a 2.0 (13/12/2026):** só tema escuro, com OLED opcional; Aparência da 2.0 (cor de destaque, OLED, profundidade ao toque, animações, densidade). As cores dos jogadores continuam salvas como índice da lista antiga de 10 cores; `CORES_JOGADOR` traduz cada índice para a família 2.0 equivalente (Índigo → Azul abissal, Malva → Ameixa, Lima → Esmeralda, Fúcsia → Vinho, Oliva → Samambaia, Bronze → Cobre). Cores de grupo e do 7 Wonders por nome (`OdCor.X.ordinal`), nunca por posição.
- **Open Design 2.1 (14/12/2026, v0.14.0):** fundo Cinza, Ardósia (cinza azulado) ou OLED, escolhido na Aparência do Open Design (`OdPreferencias.fundo`).
- **Toque antes de navegar** (Open Design 2.0.4, especificação 6.3): o que leva a outra tela mostra o pressionado e só navega depois dele. Cartões de atalho, `OdLinhaValor` e o Voltar da `OdTelaApp` já fazem isso; no resto marque `navega = true` (`OdBotao`, `OdBotaoIcone`, `OdItemFolha`, `Modifier.odClicavel`). Vale também para o que troca a "tela" dentro de uma ferramenta (Ir para a pontuação, Contabilizar, Começar, itens do menu central do Magic).
- Stop (`sorteio.stop`, `sorteios/Stop.kt`, estado em "stop"): as 90 categorias do Minijogos, em quatro grupos da mais usada para a menos usada (`logica/Stop.kt`), que o grupo marca para a rodada (as escolhidas aparecem juntas no fim da lista, para não empurrar a lista a cada toque); e o sorteio de letra com letras excluídas (K, W, Y, X e Q por padrão), sem repetir até todas as que valem saírem.
- Com ação no toast, passe `aoAgir = { … }` com nome (a lambda solta cai no parâmetro `duracaoMs`).
- Regras: só `OdTema.cores/tipografia/densidade` e `OdEspacos/OdRaios/OdMedidas`, componentes `Od*`, ícones Tabler (`AtIcones`, gerados). Componente próprio do app tem prefixo `At`. Estado nunca só por cor. Toque de 48 dp.
- Exceções de cor: manas e fundos do Magic, peças e objetos desenhados (dados, seta da roleta, mapas do RPG, madeira e areia da ampulheta) e a cor sorteada.
- O baralho "Padrão" do app é o `Baralho.Frances` no código (o nome do enum fica, porque está salvo).
- 7 Wonders: pontuação em páginas (`PontuacaoSeteWonders.kt`), uma por categoria na ordem da folha (militar, tesouro, maravilha, civil, comércio, guildas, ciência) e o total; selos com forma própria, campos no formato do símbolo, "Como pontuar ?" por categoria e "Contabilizar" para o resultado (com "Melhor em cada categoria").
- Catan (`jogo.catan`): 6 e 8 nunca vizinhos, números iguais nunca vizinhos, nenhum vértice acima de 11 pontinhos; nota para terrenos iguais juntos, 2 e 12 juntos e recursos desequilibrados. Custo de construção como referência (regras não têm direito autoral; o nome Catan é marca, aviso de não oficial na tela).
- Ficha do Detetive (`jogo.detetive`): edições Detetive atual (8/8/11), clássico (6/6/9) e Clue em inglês; as listas atuais conferem com guias de lojas (Buscapé, Ri Happy) e com a caixa (27 cartas = 8 suspeitos, 8 armas e 11 locais; conferido em 22/12/2026); o manual oficial não está na internet, por isso os nomes continuam editáveis. A ficha é secreta: uma só, de quem está com o celular (sem colunas de jogadores, v0.11.0); ✕ descartada, ✓ no envelope, ? suspeita, e a última do grupo sem ✕ fica em destaque.
- World of Darkness: tipo de rolagem Ação (10 rola de novo, 1 tira sucesso) ou Dano ou absorção (os dois desligados, sem falha crítica); as opções podem ser trocadas uma a uma. O livro só diz que dano e absorção não têm falha crítica; o 1 não tirar sucesso nelas é o costume mais comum.
- 7 Wonders, expansões (v0.17.0, `ExpansaoSW`): Leaders, Cities, Armada e Edifice da 2ª edição, um botão cada, desligados por padrão. Desligar esconde e guarda os pontos. Frota azul fica na página Civil e dívidas na do Tesouro, como na folha oficial. Fonte: manuais da Repos Production (2ª edição).
- Catan, portos (v0.17.0, `PortosCatan`): 9 no base e 11 no de 5 e 6 jogadores, tipos embaralhados nos lugares fixos da moldura; sorteados sempre e mostrados com o botão ligado.
- Modo mesa dos placares (`placares/ModoMesa.kt`, destino `mesa/{id}`): as duas metades da tela viradas uma para cada lado.
- RPG, mapas: o código (`PedidoMapa`) tem versão, tipo, tamanho, opções e semente. `MapasTest.codigosAntigosDaoOMesmoMapa` congela o resultado: qualquer mudança nos geradores muda os mapas guardados pelas pessoas, então suba a `VERSAO` do código e mantenha o gerador antigo para os códigos antigos. Nada de `Random` do Kotlin nem de `Math.sin` neles (`Sorte` e `StrictMath`). Desenho único para a tela e o PNG (`rpg/DesenhoMapa.kt`), em papel claro para poder imprimir. Com o dedo mexendo, a tela mostra uma imagem pronta do mapa (`rascunho`) e volta aos traços ao soltar.
- RPG, textos e listas: escritos do zero, sem sistema de regras e sem nomes de jogos. donjon, Kassoon e Watabou são só referência do que existe; nunca copiar. Mapa de mundo ou continente fica fora.
- Compartilhar imagem usa o `FileProvider` com a pasta `cache/compartilhar`, sem permissão.
- Telas deitadas na mesa ou que usam o sensor de posição travam em retrato (`TravarRetrato`): contador de vida, relógio de xadrez, dedo e a ampulheta quando usa o sensor.
- Ampulheta de verdade: em pé (padrão) ou deitada (`EstadoAmpulheta.deitado`: tela para cima ou para baixo, pelo sensor de gravidade). Deitada, o sentido só muda depois de o celular ficar parado no lado novo por 0,6 s (`FiltroDeitado`, em `logica/Ampulheta.kt`).
- O fim da ampulheta é avisado pela `VigiaAmpulheta` (em `App.kt`), que vale para qualquer tela; som e vibração seguem `AjustesAviso` (Configurações).
- O Desfazer do Magic é gravado em `magic.desfazer` (últimas mudanças) ao sair da tela; por isso a imagem de fundo trocada não é apagada na hora.
- Armazém: arquivo de estado estragado vira uma cópia `estado.corrompido-<hora>` ao lado e o app abre do zero. O JSON é montado na hora de gravar, fora da linha da interface; os valores salvos precisam ser imutáveis (data classes com `copy`).
- Roleta (um tipo de Sorteios diversos, `sorteios/Roleta.kt` e `JanelaRoleta.kt`, estado em "roleta"; também no "Sortear quem começa" do Turno e rodada): o anel fica parado e a seta do centro gira. O resultado é sorteado antes e a animação leva até o meio do arco (`Roleta.anguloFinal`); mais de 8 itens escondem os círculos, mais de 16 também as etiquetas; balançar sorteia de novo (`DetectorBalanco`, dá para desligar); o "tec" é um WAV curto gerado na hora e tocado pelo SoundPool, uma vez a cada divisória por onde a seta passa, com uma vibração curta. O efeito que toca lê o som por `rememberUpdatedState`: até a v0.13.0 ele guardava o `null` da primeira composição (o SoundPool nasce depois, no `DisposableEffect`) e a roleta girava muda. O quadro branco usa as cores de estado do tema escuro.

## Código

- Nomes em português (`aoClicar`, `estado`). Composables de tela começam com `Tela`.
- Versões em `gradle/libs.versions.toml` (as mesmas do Ferramentas): AGP 9.5, Kotlin 2.5, Compose BOM 2026.12, DataStore 1.3, kotlinx.serialization 1.13, `compileSdk` 37.2, `targetSdk` 37, JDK 17.
- Release com R8 (`isMinifyEnabled`). As classes salvas são `@Serializable`, e o plugin traz as regras do R8.
- Testes de tela sem emulador (Robolectric e Roborazzi): herdam de `BaseTelas`. Para ver as telas: `./gradlew testDebugUnitTest --tests '*FotosTest*' -Pfotos=/pasta`. `ApertadasTest` cobre tela pequena com letra grande e celular deitado.
- Tela com campo de texto usa `acimaDoTeclado(padding)` (`AtColuna` já usa). Ferramenta de sortear ou rolar usa `AtColunaComAcao`: o botão fica preso embaixo.
- Diálogo com formulário usa `AtDialogo` (rola); `OdDialogo` direto só para perguntas curtas.
- Ação que apaga a partida confirma ou entra no Desfazer. Onde não há histórico (contadores, 7 Wonders), o aviso de baixo traz o Desfazer (`LocalToasts`).
- Antes de commitar: `./gradlew assembleDebug testDebugUnitTest lintDebug` (o mesmo do CI).

## Releases

- Notas em `docs/versoes/vX.Y.Z.md`, depois `git tag vX.Y.Z && git push origin vX.Y.Z`. O `release.yml` testa, assina e publica `assistentetabuleiro-vX.Y.Z.apk`.
- Chave em `~/.android-chaves/assistentetabuleiro-release.jks` (senha no `.txt` ao lado) e nos segredos `AT_*`. Trocar a chave quebra as atualizações.
- Fluxo combinado: uma versão base com tudo, testes no celular e rodadas de correção.

## Navegação

- Tocar em Magic abre o contador direto (`Grupo.abreDireto`). Jogos (o grupo Calculadoras) continua com a lista.
- Listas com os cartões de atalho do Open Design: grade de 2 colunas com o quadro do ícone no container da família do grupo (`corGrupo`), e "Usadas por último" no início (`Recentes`, chave "recentes").
- `Navegacao.abrir` não usa `launchSingleTop`: todas as ferramentas são o mesmo destino `ferramenta/{id}`, e ele trocava a de cima em vez de empilhar.

## Teste

- v0.17.0: sem emulador nem celular. 253 testes automáticos e imagens das telas (`-Pfotos=/pasta`), em tamanho normal, pequeno com letra grande e deitado. Som, vibração, sensores, pinça e bateria ficaram para o André testar.
- Emulador: `~/Android/Sdk/emulator/emulator -avd ft35 -no-window -no-audio` (ou `ft33`); `adb` em `~/Android/Sdk/platform-tools/adb`.
- v0.1.0: as 17 telas abriram sem travar no Android 15 (debug e release com R8) e no Android 13 (release). Testados no emulador: layouts do contador de 2 a 6 jogadores, perfis e cores do deck, contadores, dano de comandante até a derrota e o desfazer, o fluxo do 7 Wonders, dados, moeda, tarô e quadro branco.
- v0.3.0: no emulador Android 15, conferidos a mana por jogador, o dano do próprio comandante, dados e moeda animados no menu, as quatro moedas, as cartas francesas, a grade de sorteios, o grupo Dados e a ampulheta de verdade (virando pelo sensor simulado: `adb emu sensor set acceleration 0:-9.8:0`); e as quatro aparências, as cinco cores em faixas, o perfil no centro e os pop-ups de dano e de marcadores girados para os jogadores da esquerda e da direita.
- v0.2.0: no emulador Android 15, conferidos o contador com 2, 4 e 5 jogadores (tinta, nomes, pop-ups de dano e marcadores), Magic abrindo direto, dados, moeda, ampulheta e World of Darkness.

## Fora do escopo

O que não entra no Assistente Tabuleiro, para o Claude Code não adicionar por conta própria:

| Item | Destino |
|---|---|
| Stop/Adedanha, Impostor, Mímica/Imagem & Ação | Jogos Abertos (já implementado) |
| Analisador de probabilidade de dados e moedas, probabilidade de compra de cartas, letreiro, contador de cliques | Ferramentas (já implementado) |
| Acerto de contas da noite | Futuro app de racha (ou Ferramentas) |
| Narrador de Cidade Dorme | Pausado |
| Calculadoras de outros jogos (Carcassonne, Ticket to Ride, Wingspan etc.) | Fora; só jogos com conta de verdade, pedidos um a um no futuro |
| Substitutos de peças (dado justo do Catan, banco do Monopoly, calculadora de batalha do War) | Fora, por princípio |
| Pôquer, sorteio de montagem de partida, histórico e estatísticas de partidas | Fora (histórico fica com a Ludopedia) |
| Controle de brilho, escurecimento, deslocamento de pixels | Fora, por decisão de uso |
