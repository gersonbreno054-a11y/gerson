# Missão de inspeção com o drone Tello (POO em Java)

Aplicação Java que monta uma missão em retângulo, valida os movimentos, executa o percurso e grava um relatório (.csv).
A **mesma missão** roda em dois modos: **simulado** e **Tello real**. A escolha acontece uma única vez, no início do programa.

Integrantes: `[nome 1]` e `[nome 2]` · Disciplina: Programação Orientada a Objetos (TEADS0295)

## Requisitos

- Java 17 ou superior (testado com Java 21). Não usa bibliotecas externas nem Maven/Gradle.

## Como compilar e executar

Windows (PowerShell ou Prompt), na pasta do projeto:

```bat
compilar.bat      :: compila para a pasta out\
executar.bat      :: roda o programa (escolha o modo no início)
testar.bat        :: roda os testes de aceitação
```

Linux/macOS: `./compilar.sh`, `./executar.sh`, `./testar.sh`.

Sem scripts:

```bat
javac -encoding UTF-8 -d out src\drone\*.java teste\drone\*.java
java -Dfile.encoding=UTF-8 -cp out drone.Main
java -cp out drone.TestesAceitacao
```

> Se os acentos aparecerem errados no Prompt do Windows, rode `chcp 65001` antes de executar.

## Os dois modos

O programa pergunta tudo **antes** da decolagem (o Tello pousa sozinho após 15 s sem comandos):

1. **Modo**: `1` simulado ou `2` Tello real.
2. **Comprimento e largura** do retângulo, em cm (20 a 500 cada). Se uma medida for inválida, o programa diz qual corrigir e não decola.
3. Simulado: bateria inicial (%) e, opcionalmente, qual avanço ficará sem resposta. Real: IP do Tello (padrão `192.168.10.1`).
4. O programa mostra a sequência planejada e pede confirmação (`s`/`n`).

### Simulado

Escolha `1`. Exemplo para a missão do enunciado: comprimento `100`, largura `60`, bateria `80`, falha `0`, confirmar `s`.
Resultado esperado: 320 cm percorridos, retorno a (0, 0) com orientação 0° e drone no solo.

### Tello real

1. Valide o percurso no simulador antes.
2. Ligue o Tello e conecte o computador ao **Wi-Fi do drone** (`TELLO-XXXXXX`).
3. Escolha `2`, use as dimensões liberadas pelo professor, área livre e sob supervisão.
4. Os comandos seguem o SDK por UDP (`192.168.10.1:8889`): `command`, `battery?`, `takeoff`, `forward N`, `cw 90`, `land`.

Conferência com o *Tello SDK 2.0 User Guide* (o enunciado cita o SDK 1.3; estes comandos são os mesmos nos dois):

| Item do guia | Como o projeto atende |
|---|---|
| `command` deve ser o primeiro comando (modo SDK) | `Missao` chama `conectar()` antes de qualquer outra operação |
| Respostas `ok` / `error` | `DroneTello` aceita só `ok`; qualquer outra resposta vira `ComandoRecusadoException` |
| `forward x`, `x` = 20–500 | `Avancar` valida 20–500 cm antes de qualquer voo |
| `cw x`, `x` = 1–360 | `GirarDireita` valida 1–360° |
| `battery?` devolve 0–100 | `consultarBateria()` converte para inteiro; texto inesperado é recusado |
| Sem comando por 15 s o Tello pousa sozinho | Todas as entradas de teclado ocorrem antes da decolagem |
| Mesma porta (8889) para enviar e receber | Um único `DatagramSocket` envia o comando e espera a resposta |

A porta 8890 (estado do drone) e o vídeo (11111) não são usados nesta atividade.

## Modelagem

| Classe / interface | Responsabilidade |
|---|---|
| `Drone` (interface) | `conectar`, `consultarBateria`, `decolar`, `avancar(cm)`, `girarDireita(graus)`, `pousar` |
| `DroneTello` | Implementa `Drone`; envia comandos de texto por UDP (`DatagramSocket`/`DatagramPacket`) e interpreta `ok`, `error` e o valor da bateria |
| `DroneSimulado` | Implementa `Drone`; mantém posição, orientação, bateria e estado de voo; bateria e falhas configuráveis |
| `AcaoDeVoo` (abstrata) | `executar(Drone)`; subclasses `Decolar`, `Avancar`, `GirarDireita`, `Pousar` |
| `Missao` | Guarda `List<AcaoDeVoo>`, preserva a ordem e executa cada ação sobre o drone escolhido |
| `RelatorioMissao` | Registra horário, ação, parâmetro e resultado e grava o `.csv` |
| `DroneException` e filhas | `ComunicacaoException` (sem resposta), `ComandoRecusadoException` (resposta de erro), `MedidaInvalidaException` (medidas) |

### Onde cada conceito aparece

- **Encapsulamento:** estado privado em `DroneSimulado`, `Avancar`, `Missao` e `RelatorioMissao` (listas devolvidas como somente leitura). Parâmetros validados nos construtores (`Avancar` 20–500 cm, `GirarDireita` 1–360°, bateria 0–100).
- **Herança e polimorfismo:** `Missao` chama só `acao.executar(drone)`. Não há `if`/`switch` para descobrir a classe da ação nem do drone. A falha é registrada via `DroneException.situacao()`, também sem `if` por tipo.
- **Composição:** `Missao` *tem* uma lista de `AcaoDeVoo`; cada ação *usa* um `Drone`; `DroneTello` *tem* um `DatagramSocket`.
- **Coleções:** `List<AcaoDeVoo>` na missão e `List<Registro>` no relatório.
- **A decisão simulado × real** está em um único lugar: `Main.escolherDrone`.

### Regras da missão

- Bateria mínima de **30%** (`Missao.BATERIA_MINIMA`). Com 29% a missão é recusada, o motivo vai ao relatório e o drone não decola.
- Se um comando não for confirmado, o resultado é registrado como **NÃO CONFIRMADA**, o comando **não é repetido**, o percurso é interrompido e há **uma** tentativa de pouso, cujo resultado também é registrado. Sem resposta não dá para saber se o comando se perdeu ou se foi executado sem confirmação.

## Testes de aceitação

`testar.bat` executa `drone.TestesAceitacao` (33 verificações) e grava os relatórios em `relatorios/testes/`.

| Cenário | O que é verificado |
|---|---|
| Missão válida | 80%, 100 × 60: 320 cm, volta a (0, 0) e 0°, termina no solo, 10 ações na ordem |
| Distância inválida | Lado de 10 cm: aponta *Comprimento* ou *Largura*; nenhuma ação é criada, então não há decolagem |
| Limite de bateria | 29% recusa (motivo no relatório, drone não decolou); 30% conclui |
| Falha durante o voo | 2º avanço sem resposta: **NÃO CONFIRMADA**, sem 3º avanço, pouso tentado e registrado (confirmado ou não) |
| Integração com o SDK | `DroneTello` contra um **Tello falso** em localhost: confere a sequência exata de comandos UDP e o timeout |

Os relatórios de exemplo estão em `relatorios/testes/*.csv`.

## Gravação do vídeo e entrega no GitHub

Sugestão de roteiro (cerca de 5 min): (1) diagrama de classes; (2) `testar.bat` com os quatro cenários; (3) `executar.bat` em modo simulado com 100 × 60; (4) falha no 2º avanço; (5) voo real, se o professor liberar.

```bash
git init
git add .
git commit -m "Missão de inspeção com drone Tello"
git branch -M main
git remote add origin https://github.com/<usuario>/<repositorio>.git
git push -u origin main
```
