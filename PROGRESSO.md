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
| Magic | | |
| 7 Wonders | feita | |
| Placares (rodadas, contadores) | feita | |
| Truco | feita | |
| Sorteios (diversos, moeda, roleta, Stop) e dados | | |
| Ampulheta e mesa (xadrez, turnos, dedo, votação) | | |
| Tarô e cartas | | |
| Tela inicial e navegação | | |
| Configurações | | |
| Catan, Detetive, utilitários | | |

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

## Tentado e desfeito

## Sugestões grandes (não feitas)

- Histórico escrito da partida de Magic. Expansões do 7 Wonders (Leaders, Cities, Armada). Portos sorteados no Catan.
- Truco gaúcho. Placares em "modo mesa", com cada metade virada para um lado. Esconder a ficha do Detetive com um toque.

## Decisões conservadoras

- Truco abre em paulista, como sempre foi; o mineiro é escolhido em Ajustes.
