# Assistente Tabuleiro: planejamento

## Visão geral

O Assistente Tabuleiro é um app Android, offline e só em português, para usar durante jogos físicos de tabuleiro, de cartas e de galera. Ele é para uso pessoal do André e dos amigos na mesa.

Princípio que decide o que entra: o app ajuda a acompanhar o estado do jogo e a fazer contas chatas, mas nunca substitui as peças. Rolar os dados, mexer no dinheiro e passar as cartas continua na mão, porque isso é parte da diversão. Uma calculadora de jogo só entra quando há conta de verdade (fórmulas, potências, multiplicadores), e não quando basta olhar o tabuleiro e somar.

O app é organizado em seis grupos:

| Grupo | Ferramentas |
|---|---|
| Magic | Contador de vida |
| Calculadoras | 7 Wonders (com sorteio de maravilhas) |
| Placares | Placar por rodadas, placar de truco, contadores livres |
| Mesa | Contador de turno e rodada, ampulheta, relógio de xadrez, escolher pelo dedo, votação anônima |
| Sorteios | Dados, cara ou coroa, cartas, sorteios genéricos |
| Utilitários | Bloco de notas, quadro branco, calculadora |

## Decisões técnicas

O app segue as mesmas decisões do Ferramentas, para reaproveitar código e aparência.

| Item | Decisão |
|---|---|
| Plataforma | Android nativo, Kotlin + Jetpack Compose (o nativo dá controle de bateria e de tela para o contador de vida) |
| Aparelhos | Precisa funcionar no Galaxy S20 FE e no Galaxy A24 |
| Design | Open Design, via exportação tokens.json para Compose; tema escuro por padrão; primeiro item das configurações é sempre "Aparência" |
| Idioma | Só português |
| Rede | Nenhuma; tudo funciona offline, sem permissão de internet |
| Licença | GPL-3.0 |
| Distribuição | APK nas releases do GitHub, instalado e atualizado pelo Obtainium |
| Dados | Estado de cada ferramenta salvo localmente a cada mudança (DataStore ou Room), para nada se perder se o Android fechar o app |
| Pastas | `code/` com o Open Design (zip e descompactado) e a pasta do repositório do app ao lado, onde roda o Claude Code; o Open Design é lido de um nível acima |

O fluxo de trabalho é o mesmo dos outros apps: uma versão base com todas as ferramentas, testes no celular por um tempo, e depois rodadas de correção.

## Estrutura e navegação

A tela inicial mostra os seis grupos. Tocar num grupo abre a lista das ferramentas dele, como no Ferramentas.

- **Configurações:** ícone de engrenagem no canto superior direito. O primeiro item é "Aparência" (cor de destaque, tema claro/escuro, densidade).
- **Tela sempre ligada:** enquanto o app estiver aberto e em primeiro plano, a tela não apaga, como num vídeo. Usa o modo "manter tela ligada" da janela, sem wakelock. O brilho é sempre o do sistema; o app não controla brilho e não escurece a tela.
- **Lista de jogadores da partida:** compartilhada entre as ferramentas. Cada jogador tem nome e cor. É cadastrada uma vez e usada pelo 7 Wonders, pelos placares, pela votação, pelo contador de turnos e pelo relógio de xadrez, que também permitem editar a lista na hora. O contador de vida de Magic tem os perfis próprios (nome e cores do deck), mas pode puxar os nomes dessa lista.
- **Voltar sem perder nada:** cada ferramenta guarda o próprio estado. Sair de uma partida no meio e voltar depois retoma de onde parou, até alguém tocar em "nova partida" ou "limpar".
- **Sem animações desnecessárias:** só as que têm função (dados, moeda, ampulheta). Telas paradas não redesenham nada.

## Contador de vida de Magic

A referência de interface é o contador de vida do app oficial Magic Companion, com as melhorias abaixo. Ele tem que aguentar sessões de até 6 horas gastando o mínimo de bateria.

### Nova partida

- Formato: 60 cartas (vida inicial 20) ou 100 cartas/Commander (vida inicial 40).
- Jogadores: de 2 a 6.
- No formato de 60 cartas, dano e taxa de comandante ficam escondidos, deixando o 1v1 limpo.

### Layout

- Cada jogador tem um bloco virado para o seu lugar na mesa: em 2 jogadores, frente a frente; em 4, dois de cada lado; em 3, 5 e 6, distribuição equivalente.
- O bloco inteiro fica na cor do deck do jogador (sem fundo preto, sem imagem).
- O botão central fica exatamente no centro da tela, entre os blocos, em qualquer número de jogadores.

### Bloco de cada jogador

- Nome do jogador.
- Vida grande na parte de baixo, com "−" à esquerda e "+" à direita:
  - toque: ±1;
  - segurar: ±10 de uma vez e, mantendo o dedo, mais 10 a cada meio segundo;
  - mostra a variação acumulada por alguns segundos (ex.: "−7") e depois some.
- Lado esquerdo: taxa de comandante e dano de comandante.
  - Taxa: conta quantas vezes o comandante foi lançado e mostra a taxa (2 por lançamento anterior).
  - Dano: abre um painel com o dano recebido de cada oponente, com um botão "Voltar ao jogo" na parte de baixo.
  - Toggle de partner na parte de baixo do painel, que divide o dano daquele oponente em dois contadores.
  - O dano de comandante desconta da vida automaticamente.
- Lado direito: contadores de monarca, iniciativa, ascensão, energia, veneno, experiência, o Anel e storm.
  - Só os contadores com valor aparecem como ícone no bloco. Com 2 de energia e 1 de veneno, aparecem só esses dois.
  - Monarca e iniciativa são únicos na mesa: dar a outro jogador tira de quem tinha.
- Alertas: 21 de dano de um mesmo comandante, 10 de veneno ou vida 0 marcam o jogador como derrotado (com opção de desfazer).

### Botão central (opções da partida)

- Perfis dos jogadores (nome e cores do deck).
- Rolar dados: d4, d6, d8, d10, d12, d20, vários de cada, só com o número aparecendo (sem animação 3D).
- Jogar uma moeda.
- Sortear quem começa.
- Contador de mana único para a mesa (W, U, B, R, G, C), não um por jogador.
- Reiniciar partida (mesmos jogadores e formato).
- Nova partida (muda formato e número de jogadores).
- Voltar ao início do app.

### Cores do deck

O jogador marca os símbolos que o deck usa (W branco, U azul, B preto, R vermelho, G verde, C incolor) e o app reconhece o nome da combinação e aplica o padrão.

| Combinação | Nomes | Padrão visual |
|---|---|---|
| Uma cor | Mono branco, azul, preto, vermelho, verde | Cor chapada |
| Duas cores | Azorius (WU), Dimir (UB), Rakdos (BR), Gruul (RG), Selesnya (GW), Orzhov (WB), Izzet (UR), Golgari (BG), Boros (RW), Simic (GU) | Faixas chapadas ou degradê (opção nas configurações) |
| Três cores | Bant, Esper, Grixis, Jund, Naya, Abzan, Jeskai, Sultai, Mardu, Temur | Três faixas ou degradê |
| Quatro cores | Sem o branco, sem o azul, sem o preto, sem o vermelho, sem o verde | Quatro faixas ou degradê |
| Cinco cores | Cinco cores | Cinco faixas ou degradê |
| Incolor | Incolor/Eldrazi | Cinza |

O preto do Magic deve ser um cinza bem escuro ou roxo escuro, para não sumir. O número da vida precisa ter contraste suficiente em qualquer cor de fundo.

### Tela e bateria

- Tela sempre ligada enquanto o contador estiver aberto; brilho do sistema; sem escurecimento e sem deslocamento de pixels (risco baixo de burn-in aceito).
- Pedir 60 Hz nessa tela com `Surface.setFrameRate()` (ou `preferredDisplayModeId`), em vez dos 120 Hz do S20 FE. Se o sistema ignorar o pedido, o app funciona normalmente.
- Nenhuma animação: a tela só redesenha quando alguém toca.
- Nada rodando em segundo plano: sem rede, sem sensores, sem outras ferramentas ativas.
- Estado da partida salvo a cada mudança.

## Calculadora do 7 Wonders

A calculadora faz toda a conta de fim de jogo do 7 Wonders base e mostra quem venceu no total e em cada categoria. Expansões ficam fora da v1.

### Jogadores e maravilhas

1. Adicionar jogador: nome e, opcionalmente, a maravilha e o lado (A/B), para quando o sorteio foi feito fora do app. Aceita puxar da lista de jogadores da partida.
2. Sortear maravilhas: sorteia para quem ainda não tem, sem repetir, entre Alexandria, Babilônia, Éfeso, Gizé, Halicarnasso, Olímpia e Rodes. Sorteia também o lado A/B, ou usa um lado fixo escolhido antes.
3. A ordem da lista é a ordem em que os jogadores estão sentados.

### Tabela de fim de jogo

Uma linha por jogador. O app calcula o total a cada número digitado.

| Coluna | O que o jogador digita | O que o app faz |
|---|---|---|
| Militar | Soma das fichas (pode ser negativa) | Usa o valor direto |
| Moedas | Total de moedas | 1 ponto a cada 3 moedas, arredondando para baixo |
| Maravilha | Pontos das etapas construídas | Usa o valor direto |
| Civis (azul) | Pontos | Usa o valor direto |
| Comércio (amarelo) | Pontos | Usa o valor direto |
| Guildas (roxo) | Pontos | Usa o valor direto |
| Ciência | Quantidade de tábuas, compassos e engrenagens, mais o número de curingas | Fórmula abaixo, testando onde cada curinga rende mais |

Pontos de ciência, sendo T, C e E as quantidades de cada símbolo:

$$\text{Ciência} = T^2 + C^2 + E^2 + 7 \times \min(T, C, E)$$

Os curingas (da Babilônia e da Guilda dos Cientistas) são distribuídos testando todas as combinações e ficando com a de maior pontuação.

### Tela de resultado

- Ranking com o vencedor em destaque.
- Empate no total: vence quem tem mais moedas; se as moedas também empatarem, a vitória é dividida.
- Destaque de quem ganhou cada categoria (militar, moedas, maravilha, civis, comércio, guildas, ciência).
- Cada número tem uma bolinha de "como foi calculado". Exemplo: "Ciência: 3² + 2² + 1² + 7 × 1 = 21".
- Botões de nova partida (mesmos jogadores) e de editar os valores.

## Placares

### Placar por rodadas

Serve para canastra, buraco, pife, cacheta, Lords of Scotland e qualquer jogo de somar pontos por rodada.

- Jogadores ou duplas, da lista da partida ou digitados na hora.
- Tabela com uma coluna por jogador e uma linha por rodada; total sempre visível.
- Configurações: meta de pontos (opcional) e se vence quem tem mais ou menos pontos.
- Modo vidas: cada jogador começa com N vidas e perde conforme as rodadas; quem zera é eliminado (para a cacheta).
- Desfazer, editar uma rodada já lançada e nova partida.

### Placar de truco

- Duas duplas com nome; placar de 1 a 12.
- Botões: +1 (rodada normal), truco (3), seis (6), nove (9) e doze (12).
- Contagem de partidas vencidas (melhor de 3).
- Indicador de quem dá as cartas, que avança a cada mão.
- Desfazer.

### Contadores livres por jogador

- Quantos contadores quiser, cada um com nome, ícone e cor.
- Contadores por jogador e contadores da mesa inteira.
- Toque ±1; segurar ±10 (como no contador de vida).
- Valor inicial e, se quiser, mínimo e máximo.
- Zerar tudo ou só um contador.

## Mesa

### Contador de turno e rodada

- Jogadores da lista da partida, mostrados em círculo como se estivessem sentados à mesa.
- O jogador da vez fica aceso na cor dele. Tocar em qualquer lugar da tela passa para o próximo.
- Quando a vez volta ao primeiro jogador, a rodada sobe 1.
- Modo só rodada: sem círculo, só um contador grande de rodadas.
- Extras: desfazer, inverter o sentido, pular (eliminar) um jogador.
- Opcional: integrar com a ampulheta, que reinicia a cada troca de vez.

### Ampulheta

- Desenho de ampulheta com a areia descendo; também serve como temporizador de decisão.
- Presets de 30 s, 1, 2 e 3 min, e tempo personalizado.
- Vibra e toca um som no fim. Tocar reinicia; dar pausa e retomar.
- Opcional: virar o celular de cabeça para baixo reinicia, como uma ampulheta real (só usa o acelerômetro enquanto essa tela está aberta).
- A animação só roda enquanto o tempo corre.

### Relógio de xadrez (2 jogadores)

- Tela dividida, cada metade virada para um jogador.
- Tocar na própria metade encerra a vez e liga o relógio do outro.
- Tempo inicial configurável e acréscimo por jogada opcional.
- Pausa, reinício e aviso quando o tempo de alguém acaba.

### Escolher quem começa pelo dedo

- Todo mundo encosta um dedo na tela (multitoque, até 10 dedos).
- Depois de uns segundos com os dedos parados, o app destaca um dedo sorteado.
- Modo times: divide os dedos em 2 ou mais times por cor.

### Votação anônima

1. Cadastrar os participantes (ou puxar da lista da partida) e escolher o tipo: votar em uma pessoa (com opção de permitir ou não votar em si mesmo), sim/não ou opções personalizadas.
2. O app mostra "Passe para Fulano". Fulano toca, vota e vê uma tela de confirmação sempre igual, para ninguém deduzir o voto espiando.
3. Depois do último voto, a revelação mostra a contagem. Empate: nova votação só entre os empatados ou sorteio.
4. Configurável: mostrar ou não quem votou em quem.

## Sorteios

### Rolador de dados

- Dados d2, d3, d4, d6, d8, d10, d12, d20, d100 e dN personalizado; vários dados de uma vez, misturando tipos.
- Mostra cada resultado e a soma; histórico das últimas rolagens.
- Animação de dado rolando. Os dados do Jogos Abertos são web e não dão para usar direto em Compose: refazer a animação em Compose (rotação com `graphicsLayer` e faces desenhadas), mantendo o mesmo visual dos dados de lá. Evitar motor 3D pesado.

### Cara ou coroa

- Moeda com dragão na cara e imperador na coroa, com animação de giro (rotação no eixo Y alternando as duas faces).
- Opção de jogar várias moedas de uma vez; contador de sequência.
- Arte: o dragão pode partir do SVG "olddragoncoin" em domínio público (CC0) do FreeSVG. O imperador ainda não tem arte livre pronta: desenhar em SVG no mesmo estilo.

### Sorteio de cartas

- Três baralhos: francês (52 cartas, com ou sem coringas), espanhol (40 cartas) e tarô (78 cartas).
- Dois modos: sempre do baralho completo ou sem repetir (tira as já sorteadas até acabar o monte, depois oferece reembaralhar).
- Sortear uma ou várias cartas; histórico do que já saiu.
- Tarô: opção de carta invertida.
- Arte: tarô Rider-Waite-Smith de 1909, em domínio público, com o baralho completo escaneado na Wikimedia Commons; comprimir em WebP. Francês: reaproveitar as cartas da paciência do Jogos Abertos, conferindo a licença. Espanhol: buscar um baralho em domínio público ou licença livre na Wikimedia Commons.

### Sorteios genéricos

- Número: intervalo mínimo/máximo, quantos por sorteio, e dois modos: com repetição (sempre o conjunto completo) e sem repetição (tira os já sorteados até esvaziar). Exemplo: de 1 a 4 sem repetir, se saiu 3, o próximo só pode dar 1, 2 ou 4.
- Cor: amostra grande, com código hex e nome.
- Letra: alfabeto português, com opção de excluir K, W, Y, X e Q.
- Lista personalizada: listas salvas; sortear um item, embaralhar a ordem ou dividir em times.
- País: com bandeira e filtro por continente.
- Data e horário: dentro de um intervalo escolhido.
- Todos guardam um histórico curto e têm o modo sem repetição quando faz sentido.

## Utilitários

Os utilitários ficam no próprio grupo e também num atalho rápido dentro das ferramentas de partida, para não precisar sair delas.

### Bloco de notas

- Um único texto, sem arquivos nem lista de notas.
- Salvo automaticamente a cada letra; continua lá mesmo se o app fechar.
- Um botão de limpar.

### Quadro branco

- Fundo escuro; branco como cor principal e mais 4 cores vivas (vermelho, amarelo, verde, azul).
- Duas espessuras de traço, borracha, desfazer e limpar.
- Funciona em retrato e paisagem, ocupando a tela toda (útil no Imagem & Ação).
- O desenho fica salvo até alguém limpar.

### Calculadora

- Mais simples que uma científica, mais completa que uma básica.
- Operações: soma, subtração, multiplicação, divisão, potência, raiz, parênteses e porcentagem.
- Divisão arredondando para baixo, a conta mais comum em jogos (por exemplo, moedas ÷ 3).
- Mostra a expressão inteira enquanto digita; histórico da sessão; botão para reaproveitar o último resultado.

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
