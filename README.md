# Análise de desempenho de algoritmos de ordenação

Trabalho 2 da disciplina Estrutura de Dados (Engenharia de Computação, IFC campus São Bento do Sul), Prof. Lucas Dominguez Cordeiro.

Autores: Luan Henrique Souza e Ana Luiza Lemos Corrêa.

## O que o projeto faz

Compara, em Java, o desempenho de quatro algoritmos de ordenação implementados pela equipe:

| Tipo | Algoritmo |
|---|---|
| Quadráticos | Bubble Sort (com parada antecipada) e Selection Sort |
| Eficientes | Quick Sort (pivô por mediana de três, partição de Hoare) e Merge Sort |

Os dados são reais: tornados dos EUA (NOAA/SPC), ordenados pela coluna `len` (comprimento do trajeto, em milhas). O experimento varia o tamanho (10 mil, 100 mil e 1 milhão de registros) e o padrão da entrada (aleatório, já ordenado e em ordem reversa). As métricas são tempo de execução, número de comparações e número de trocas.

## Requisitos

- JDK (testado com Java 25.0.2).
- Sem bibliotecas externas.

## Estrutura do repositório

| Pasta | Conteúdo |
|---|---|
| `src/ordenacao/` | Código-fonte: algoritmos, gerador de dados, benchmark e gerador de gráficos |
| `src/ordenacao/gui/` | Interface gráfica (janela principal, gráfico e painel de resultados) |
| `data/` | Dataset original (`tornado_full.csv`, 74.956 registros) |
| `results/` | Resultados do benchmark oficial e gráficos (`results/graficos/`) |
| `article/` | Artigo técnico e slides em PDF |

## Como compilar

Na raiz do repositório:

```
javac -d bin src/ordenacao/*.java src/ordenacao/gui/*.java
```

## Como rodar o benchmark oficial

```
java -cp bin ordenacao.BenchmarkRunner
```

Para resultados confiáveis, feche os outros programas e não use o computador durante a execução. Leva alguns minutos. Gera em `results/`:

- `resultados.csv`: uma linha por execução (`algoritmo,tamanho,padrao,execucao,tempo_ns,comparacoes,trocas,ordenado,status`);
- `resumo.csv`: média e desvio-padrão por (algoritmo, tamanho, padrão);
- `ambiente.txt`: descrição do ambiente de testes.

Para um teste rápido (tamanhos pequenos, 2 repetições, grava em `results/rapido/`, que não entra nos resultados do artigo):

```
java -cp bin ordenacao.BenchmarkRunner rapido
```

## Como gerar os gráficos

```
java -cp bin ordenacao.GeradorGraficos
```

Lê `results/resumo.csv` e grava um PNG por padrão de entrada em `results/graficos/`, com os dois eixos em escala logarítmica.

## Interface gráfica

```
java -cp bin ordenacao.gui.JanelaPrincipal
```

Rode pela raiz do repositório. A interface tem duas abas:

- **Resultados do benchmark:** tabela e gráficos do benchmark oficial (lê `results/resumo.csv`, só para leitura).
- **Demonstração ao vivo:** roda uma versão pequena do benchmark (até 20 mil registros, 5 repetições) para o algoritmo, o tamanho e o padrão escolhidos, com barra de progresso.

A demonstração não grava arquivos e seus tempos não são oficiais, pois rodam com a interface aberta. Os números do artigo vêm do benchmark oficial, executado pela linha de comando, sem interface.

## Dataset e decisões

- **Fonte:** tornados dos EUA (NOAA/SPC), o mesmo dataset do Trabalho 1. Arquivo: `data/tornado_full.csv`.
- **Chave de ordenação:** coluna `len` (milhas), lida como `double`. Os 263 registros com `len` igual a zero foram mantidos.
- **1 milhão de registros:** o dataset tem 74.956 registros. A base de 1 milhão é gerada por amostragem com reposição (bootstrap), com `new Random(42)`. Os tamanhos de 10 mil e 100 mil são os primeiros elementos dessa mesma base. A base de 1 milhão é derivada dos dados reais, e não 1 milhão de tornados distintos, e por isso tem muitas chaves repetidas (cerca de 2.770 valores distintos).
- **Padrões:** aleatório é a base como sorteada; ordenado e reverso partem dos mesmos elementos. `Arrays.sort` é usado apenas na preparação do padrão ordenado e como referência para verificar a correção, sempre fora da medição. Não é um dos algoritmos avaliados.

## Procedimento de medição

- **Aquecimento (warm-up):** antes de medir, cada algoritmo roda 3 vezes em cada padrão no menor tamanho, sem gravar nada, por causa do JIT do Java.
- **Repetições:** 5 execuções por experimento; o resumo traz média e desvio-padrão amostral. Como os dados são os mesmos em todas as repetições, o desvio mede apenas o ruído da máquina e da JVM.
- **Mesma entrada:** em cada (tamanho, padrão) a entrada é gerada uma vez, e cada execução recebe uma cópia.
- **Só a ordenação é cronometrada:** a cópia do vetor, o `System.gc()` e a verificação ficam fora da medição.
- **Verificação:** a cada execução a saída é comparada com a referência ordenada.
- **Contadores:** comparação é cada comparação entre elementos; troca é cada troca de duas posições (no Merge Sort, cada elemento escrito de volta). Os contadores rodam dentro da medição de tempo, igualmente para todos os algoritmos. As trocas do Merge Sort e do Quick Sort não são diretamente comparáveis.
- **Limite dos quadráticos:** se o tempo projetado para um tamanho (tempo do tamanho anterior multiplicado pelo quadrado da razão entre os tamanhos) passar de 60 s por execução, a combinação não é executada e fica registrada como `PULADO_LIMITE`. Combinações puladas não têm medição, e nenhum valor estimado é gravado nos arquivos.

## Ambiente de testes

- Processador: Intel Core i5-1345U
- Memória RAM: 16 GB
- Sistema operacional: Windows 11
- Java: 25.0.2
- Condições: execução pelo PowerShell, com apenas o PowerShell aberto

(Detalhes em `results/ambiente.txt`.)

## Uso de inteligência artificial

Utilização de IA generativa como apoio à programação, à pesquisa e à revisão. 