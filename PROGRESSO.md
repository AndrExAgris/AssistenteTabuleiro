# Rodada de dezembro de 2026 (v0.17.0)

Início: 25/12/2026. Tag local para voltar: `antes-rodada-dez-2026` (igual à v0.16.0). Pedido do André: Magic com extras,
portos no Catan, expansões do 7 Wonders, grupos de jogadores, placares em modo mesa, exportar e importar, juntar dedo e
equipes, roleta dentro de Sorteios diversos com aparência nova, e o grupo RPG. Depois, cinco rodadas de autocrítica e a
publicação da v0.17.0.

## Situação dos itens

| Item | Situação |
|---|---|
| Magic: relógios, monarca, iniciativa e marcadores à escolha | feito |
| Catan: portos | feito |
| 7 Wonders: Leaders, Cities, Armada e Edifice | feito |
| Grupos de jogadores (também no Magic, votação e xadrez) | feito |
| Placares em modo mesa | feito |
| Exportar e importar | feito |
| Dedo e equipes numa ferramenta só | feito |
| Roleta em Sorteios diversos, com a aparência nova | feito |
| RPG: iniciativa, nomes, mapas (4), ideias rápidas | feito |
| Rodadas de autocrítica 1 a 5 | feito |
| Entrega (documentos, versão, release) | documentos e commits prontos; o envio da main e da tag v0.17.0 foi negado pela checagem de permissões e espera o André |

## Fontes das regras (conferidas em 25/12/2026)

- Catan, regras de 2020 (catan-25th-rules, PDF da Catan Studio): 9 portos no jogo base (um 2:1 de cada recurso, os outros
  3:1) e mais 2 na expansão de 5 e 6 jogadores (um 2:1 de lã e um 3:1), 11 ao todo. As peças de porto são embaralhadas e
  postas nos lugares fixos da moldura (ilustrações R e C do mesmo PDF, de onde saíram as posições).
- 7 Wonders, manuais da Repos Production (2ª edição): Leaders (Roma e Abu Simbel, linha dos líderes), Cities (Bizâncio e
  Petra, linha das cartas pretas; dívidas contam na linha das moedas), Armada (Siracusa, linhas dos conflitos navais e das
  ilhas; a frota azul soma na linha azul e cada guilda vale no máximo 10), Edifice (Ur e Cartago, uma linha com peças de
  participação e dívidas, que pode ser negativa).

## Decisões

- Relógio do Magic numa chave própria (`magic.relogio`), que só existe com um dos tempos ligado; conta por diferença de
  hora e acorda uma vez por segundo só com a tela à vista. Ausência de até 30 minutos conta; mais que isso, não.
- 7 Wonders: desligar uma expansão devolve a maravilha dela e guarda (sem contar) os pontos digitados. Frota azul e
  dívidas são campos nas páginas Civil e Tesouro, porque a folha oficial os soma nessas linhas.
- Portos do Catan sorteados sempre junto com o tabuleiro e só mostrados com o botão ligado: ligar no meio não muda o resto.
- Carregar um grupo troca a lista da partida; só pergunta se a lista atual não estiver salva em nenhum grupo.
- Foto do jogador opcional, pelo seletor do Android (sem permissão), reduzida a 256 px na pasta do app.
- Ids antigos (`mesa.equipes` e `roleta`) valem por `Catalogo.idAtual`.
- Mapas do RPG em papel claro, iguais na tela e na imagem, para dar para imprimir. A imagem leva o título, o código e a legenda.
- Código do mapa: versão, tipo, tamanho, opções, semente e conferência em nove letras e números. O de outro tipo de mapa
  abre a ferramenta certa. `MapasTest` congela o resultado dos geradores.
- Valor de iniciativa digitado, não rolado: os dados ficam na mesa.

## Rodadas de autocrítica

### Rodada 1: pedido e regras

Item por item com a seção 3.3, regras de Catan e 7 Wonders relidas nas fontes acima. Achado e corrigido:

- Masmorra pequena saía com poucas salas; a cidade podia encostar na beira do mapa e ficar cortada; a boca da caverna
  estava fechada por uma parede; cais se cruzavam nas quinas da costa.
- Nomes da roleta abreviados sem precisar com 4 ou 8 jogadores: agora o círculo diminui antes.
- Iniciativa: a condição escrita e não confirmada se perdia ao salvar, e Cancelar não desfazia as marcadas.
- "Personagem" em Ideias rápidas virou "NPC", como no pedido. Título "Contadores livres" cortado na barra.
- 245 testes, build e lint passando.

### Rodada 2: erros e dados

Testes novos (`ErrosTest`): dados da v0.16.0 (jogadores, Magic, roleta, equipes, recentes, Catan, sorteios) importados e
todas as 28 telas abertas; valores estranhos ou de tipo errado em cada chave; vez de quem não está mais na lista; lista
de 20 mil nomes colada; código de mapa com lixo. Arquivo inválido, cortado, de versão mais nova e com caminho fora da
pasta já eram cobertos por `CopiaDadosTest`. Girar a tela não recria a atividade (`configChanges`). Achado e corrigido:

- O primeiro mapa de cada tipo não ficava salvo: fechar e abrir de novo mostrava outro.
- O histórico do Desfazer da iniciativa guardava 60 instantes; 30 bastam e o arquivo salvo fica menor.
- Nos testes, os dados importados num vazavam para o seguinte.
- 251 testes, build e lint passando.

### Rodada 3: uso e aparência

Imagens vistas das telas novas e alteradas: normal (A24), pequena com letra 1,3 e deitada. A auditoria automática (texto
cortado e toque menor que 48 dp) passa nas 28 ferramentas. Achado e corrigido:

- Iniciativa: com muita gente, quem está na vez podia ficar fora da tela. "Rodada" e "Vez de" ficam presos embaixo.
- O leitor de tela dizia só "É a vez", sem o nome do combatente. Agora diz os dois e anuncia cada troca de vez.
- Mapa deitado: os números cobriam as casas; agora diminuem com o mapa e crescem com o zoom.
- "A vida é opcional" escrito na tela vazia da iniciativa.
- 253 testes, build e lint passando.

### Rodada 4: desempenho

- Mapa grande: a cidade redesenhava quase mil traços a cada movimento do dedo (24 a 32 ms no servidor). Agora, com o dedo
  mexendo, aparece uma imagem pronta do mapa, e os traços nítidos voltam ao soltar.
- Tempos no servidor, maior tamanho: masmorra, caverna e vila até 5 ms; cidade 12 ms; PNG de 1800 px em 0,5 s, fora da tela
  principal. Um celular é mais lento; não foi medido em aparelho.
- Memória: a imagem do PNG ocupa cerca de 20 MB e é liberada ao terminar; a do zoom, até cerca de 15 MB, enquanto a tela
  está aberta.
- Bateria: o tempo do Magic acorda uma vez por segundo só se ligado e à vista; o sensor da roleta só com ela aberta.
- APK de release: 22.422.169 bytes, contra 22.175.949 da v0.16.0 (mais 1,1%).
- 253 testes, build e lint passando (sobram só dois avisos antigos de versão nova de biblioteca).

### Rodada 5: revisão final

- Código morto: saíram um campo do mapa que ninguém lia, uma lista repetida do modo mesa e 38 imports sem uso.
- O último travessão da interface (lado da maravilha não escolhido, no 7 Wonders) virou "Sem".
- Lidos de novo: README, CLAUDE.md, PENDENCIAS.md, notas da versão e créditos ("Idealização e design: André").
- Percurso de pessoa nova feito pelas imagens das telas, não num aparelho: nada novo a corrigir.
- 253 testes, build e lint passando.

---

# Sessão autônoma de melhorias

Início: 24/12/2026 17:31 UTC. Tag para voltar: `pre-melhorias` (igual à v0.15.0).

Pedido: ciclos de criticar, pesquisar, implementar, verificar e commit com push, passando por todas as áreas antes de
repetir uma. Parar quando todas tiverem duas rodadas e três ciclos seguidos só acharem coisas muito pequenas. Nada de
mudança drástica, dados salvos não se perdem, sem perguntar nada. No fim: subir o número do meio (v0.16.0), release,
conferir o APK e mandar o resumo no chat (horários, melhorias, bugs, desfeito, sugestões grandes, o que testar).

Como ver as telas: `./gradlew testDebugUnitTest --tests '*FotosTest*' -Pfotos=/pasta` (Robolectric + Roborazzi, tamanho do A24).

## Áreas (rodada 1 / rodada 2)

| Área | 1 | 2 |
|---|---|---|
| Magic | feita | feita |
| 7 Wonders | feita | feita |
| Placares (rodadas, contadores) | feita | feita |
| Truco | feita | feita |
| Sorteios (diversos, moeda, roleta, Stop) e dados | feita | feita |
| Ampulheta e mesa (xadrez, turnos, dedo, votação) | feita | feita |
| Tarô e cartas | feita | feita |
| Tela inicial e navegação | feita | feita |
| Configurações | feita | feita |
| Catan, Detetive, utilitários | feita | feita |

## O que mudou

**Ciclo 1, toque e teclado (todas as ferramentas)**
- Bug: bater nos botões com dois dedos alternados perdia toques. Cada dedo agora é acompanhado sozinho.
- Bug: o teclado cobria os campos de baixo (o app desenha até a borda da tela). As telas encolhem com ele.

**Ciclo 2, truco, placar por rodadas e 7 Wonders**
- Truco: regras paulista ou mineiro, avisos de mão de onze (ou dez) e de ferro, tocar no número marca a mão simples,
  zerar pode ser desfeito, tocar em "Dá as cartas" acerta quem dá.
- Rodadas: totais presos em cima e lançamento preso embaixo; o teclado passa de um jogador ao outro e lança; botão +/−;
  até 6 jogadores sem rolar de lado; números não colam mais; nova partida pode ser desfeita; trocar participantes mantém
  os pontos de quem fica.
- 7 Wonders: "Nova partida" apagava tudo sem perguntar; o teclado passa de jogador e de categoria; +/− no militar.

**Ciclos 3 a 6, Magic, mesa, sorteios, cartas, dados, Catan e navegação**
- Magic: Desfazer no menu central (qualquer jogador, várias vezes, dizendo o que volta), também depois de Reiniciar ou de
  Nova partida; "Segue no jogo" na derrota; vibração curta a cada passo do segurar; botão Símbolo não corta mais.
- Xadrez: vale no encostar; confirma o reiniciar; décimos nos últimos 20 s; pausa ao sair da tela ou do app.
- Dedo e equipes: o resultado fica na tela depois de tirar os dedos. Turnos: sortear quem começa, recomeçar se desfaz.
- Votação: a tela "Voto registrado" nunca aparecia, e quem votava por último via o resultado antes; agora há "Revelar".
- Ampulheta: 5 min, número maior, cor no fim, o aviso não toca atrasado.
- Cartas: nome embaixo de cada carta, tocar amplia. Cartas, moeda, dados e WoD com o botão preso embaixo. Dados com +1/−1.
- Catan: guarda o tabuleiro anterior. Quadro branco: só o primeiro dedo risca.
- Navegação: a troca de tela caiu de 700 ms para 160 ms.

**Ciclo 7 (segunda rodada, código e telas apertadas)**
- Magic: desfazer a derrota voltava também o que os outros fizeram depois; o Desfazer sumia ao abrir um utilitário.
- Tela pequena com letra grande: o "11" do truco quebrava em duas linhas; textos cortados em cartas, dados e rodadas.
- Deitado: a calculadora perdia as teclas de baixo; na roda dos turnos os nomes cobriam o meio; dados gigantes.
- Sorteios: apagar uma lista pede um segundo toque; país e cor com espaço reservado. Conta comprida na calculadora.

**Ciclo 8 (terceira rodada, telas com o jogo andando em celular pequeno, `EstadosTest`)**
- Diálogos compridos escondiam Salvar e Cancelar em tela pequena: `AtDialogo` rola o conteúdo.
- "Segue no jogo" cortado com 5 e 6 jogadores; "Vence quem tem mais/menos" cortado igual nas duas opções.
- Nomes pelo teclado (Concluir adiciona) em rodadas, 7 Wonders e votação; nomes repetidos não dobram pontos.
- "+1" nos dados não apaga uma expressão incompleta; contador de 4 dígitos não encosta nos botões.

**Ciclo 9 (regras, perda de dados e busca de travamentos, `MacacoTest`)**
- Travamento: um número enorme na expressão dos dados (`d99999999999`) fechava o app. Confirmado com o código antigo.
- O 101º toque no mesmo dado apagava a expressão. 7 Wonders: remover jogador com pontos pede confirmação.
- Conferidas e certas: ciência e desempate do 7 Wonders, WoD, monte sem repetir, Catan, votação, turnos.
- Busca ao acaso com 6 sementes em todas as ferramentas: achou mais um, no 7 Wonders (escolher a maravilha de quem
  acabou de ser removido). Corrigido.

**Ciclo 10 (auditoria automática de textos cortados e alvos de toque, `AuditoriaTest` e `EstadosTest`)**
- Magic com 5 e 6 jogadores: o nome virava "Joga…"; em bloco estreito usa letra menor e aparece inteiro. Vida e ícones iguais.
- Magic em celular menor que o A24: o dano de comandante saía pela borda do bloco.
- Textos cortados com letra grande em 7 Wonders, Catan, Detetive, Moeda, Dados e WoD; "=" da calculadora; Mínimo/Máximo dos contadores.
- Alvos de toque: nenhum menor que 48 dp na tela inicial de cada ferramenta nem nas telas em jogo testadas.

**Ciclo 11 (gravação e painéis do Magic)**
- Regressão minha do ciclo 1, nunca lançada: nos painéis do Magic (mana, marcadores, dano) os botões não respondiam ao
  dedo, porque o fundo clicável do painel consumia o toque. Corrigida, com teste de toque de verdade em cada painel.
- Leitor de tela: os botões dentro dos painéis apareciam como um bloco só.
- Gravação: se falhar (memória cheia), tenta de novo com o último valor, em vez de fechar o app (`GravarFilaTest`).
- Painel de mana em tela pequena: nomes das cores viravam letras empilhadas; ficam os símbolos e as seis cores à vista.
- Conferidos sem mudança: Stop, roleta com lista, notas, quadro, aparência, sobre.
- Travamento antigo no Detetive: trocar de edição editando nomes. E apagar um nome para escrever outro não traz mais o original.
- Lição: `MacacoTest` chama as ações direto e não vê toque engolido. Para isso existe o `BotoesRespondemTest`.

**Ciclo 12 (toque de verdade em todos os botões de todas as ferramentas)**
- Nenhum botão morto. Nada a corrigir.

**Ciclo 13 (todas as ferramentas com o celular deitado)**
- Relógio de xadrez deitado: a legenda sumia atrás do número. Só isso.

Encerrado a pedido do André depois do ciclo 13 (ciclos 12 e 13 só com miudezas).

## Tentado e desfeito

- Chip "Todos" na votação: já existia "Todos da lista"; saiu. Teclas de 36 dp na calculadora deitada: abaixo do mínimo de
  48 dp; trocadas por teclas de 48 dp com o "=" do outro lado.


## Sugestões grandes (não feitas)

- Histórico escrito da partida de Magic. Expansões do 7 Wonders (Leaders, Cities, Armada). Portos sorteados no Catan.
- Levar para o `OdDialogo` do Open Design a rolagem que o `AtDialogo` faz aqui.
- Truco gaúcho. Placares em "modo mesa", com cada metade virada para um lado. Esconder a ficha do Detetive com um toque.

## Decisões conservadoras

- O relógio de xadrez pausa quando a tela sai de vista (antes o tempo corria com o app fechado).
- Truco abre em paulista, como sempre foi; o mineiro é escolhido em Ajustes.
