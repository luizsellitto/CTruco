# Respostas

## Parte 1: Identificação dos Code Smells

Linhas com base no arquivo original da classe RefactorMePleaseBot.java.

| Linha Inicial	| Linha Final	| Nome do Code Smell	| Justificativa																|
|---------------|---------------|-----------------------|---------------------------------------------------------------------------|
| 18			| 18			| Temporary Field		| As variáveis são utilizadas apenas uma vez logo na sequência				|
| 30			| 69			| Long Method			| Método decideIfRaises muito grande, faz várias verificações diferentes	|
| 49			| 66			| Switch Statements		| Vários ifs iguais comparando rounds.get(0)								|
| 84			| 107			| Long Method			| chooseCardFirstRound grande e com if dentro de if							|
| 98			| 98			| Primitive Obsession	| Número 8 solto no código sem dizer o que é								|
| 118			| 122			| Switch Statements		| Mesmos ifs com rounds.get(0) repetidos									|
| 146			| 146			| Duplicate Code		| Faz a mesma coisa que o método isFirstRound da linha 80					|
| 151			| 151			| Temporary Field		| handPowerRank recebe valores diferentes dependendo da rodada				|
| 158			| 171			| Duplicate Code		| O switch que converte o rank em resposta está repetido					|
| 174			| 185			| Data Clumps			| Recebe intel e vira juntos, mas a vira já está no intel					|
| 196			| 222			| Primitive Obsession	| Força da mão como int de 1 a 4 e faixas com números mágicos				|
| 196			| 232			| Data Clumps			| hand e vira sempre passados juntos para os métodos						|
