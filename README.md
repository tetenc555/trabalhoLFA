# Analisador Léxico — Linguagens Formais e Autômatos

## Sobre o projeto

Este projeto é um protótipo inicial de um framework para análise léxica, desenvolvido como trabalho acadêmico para a disciplina de **Linguagens Formais e Autômatos**. A proposta é estudar, na prática, como um Autômato Finito Determinístico (AFD) pode reconhecer sequências de caracteres e identificar tokens. O analisador pode ser usado no terminal ou por uma página Web servida em `localhost`.

## Organização

| Arquivo | Finalidade |
| --- | --- |
| `Principal.java` | Ponto de entrada: análise no terminal, simulação (`-s`) ou servidor Web (`-w`). |
| `AnalisadorLexico.java` | Analisador léxico: `analisar(String)` devolve a lista de tokens do texto. Não lê arquivos nem imprime, para ser reutilizado pela parte Web. |
| `ServidorWeb.java` | Servidor HTTP do JDK (`com.sun.net.httpserver`): serve a página e responde `POST /analisar` com os tokens em JSON. |
| `web/index.html` | Página com caixa de texto e tabela de tokens e erros (linha e coluna); clicar num token o seleciona no texto. |
| `test/AFD.XML` | Define o alfabeto, os estados, o estado inicial, os estados finais e as transições do AFD de exemplo. |
| `test/arquivo.txt` | Texto de exemplo usado como entrada padrão do analisador. |
| `test/*-aceito.txt`, `test/*-erros.txt` | Pares de exemplos (pequeno, médio e grande): um aceito sem erros léxicos e outro com erros. |
| `test/TesteAnalisadorLexico.java` | Testes automatizados do analisador e da simulação (sem bibliotecas externas). |
| `Token.java` | Representa um token como o par `<tipo, lexema>`. |
| `TipoToken.java` | Define os tipos reconhecidos pelo analisador. |
| `Utf8.java` | Decodificação UTF-8 estrita, usada pelo terminal e pela parte Web: bytes inválidos são erro. |
| `afds/` | Implementa a leitura do AFD em XML, estados, símbolos e transições. |

## Execução

### Requisitos

- JDK 8 ou superior (`javac` e `java`). Não há bibliotecas externas: o
  servidor Web usa o `com.sun.net.httpserver`, que já vem no JDK.
- Todos os comandos abaixo devem ser executados a partir da raiz do
  projeto: os arquivos padrão (`test/AFD.XML`, `test/arquivo.txt` e
  `web/index.html`) e os caminhos informados são relativos a ela.

### Compilação

```sh
mkdir -p out
javac -sourcepath . -d out Principal.java
```

No Windows (`cmd`), use `mkdir out` no lugar de `mkdir -p out`. As classes
compiladas ficam em `out/`. Para gerar classes que rodem num Java mais antigo
que o JDK usado na compilação, acrescente `--release 8` ao `javac`.

### Uso

```text
java -cp out Principal [arquivo-entrada] [arquivo-AFD]
java -cp out Principal -s palavra [arquivo-AFD]
java -cp out Principal -w [porta] [arquivo-AFD]
```

| Opção | O que faz | Padrões |
| --- | --- | --- |
| (nenhuma) | Analisa o arquivo de entrada e imprime cada token como `<TIPO, lexema>` com linha e coluna; erros léxicos aparecem na mesma lista. | entrada `test/arquivo.txt`, AFD `test/AFD.XML` |
| `-s palavra` | Simulação do AFD da Aula 04: responde `sim` se a palavra inteira leva a um estado final, ou `não`. | AFD `test/AFD.XML` |
| `-w [porta]` | Inicia a versão Web. | porta `8080`, AFD `test/AFD.XML` |

Para informar só o AFD na opção `-w`, informe também a porta
(`-w 8080 outro-AFD.XML`). O arquivo de entrada deve estar em UTF-8.

Em caso de erro, o programa mostra uma mensagem de uma linha e termina com
código diferente de zero:

| Código | Quando |
| --- | --- |
| `0` | Sucesso. Erros léxicos fazem parte do resultado da análise, não são erro de execução. |
| `1` | Arquivo não encontrado, entrada fora de UTF-8, AFD inválido ou porta em uso. |
| `2` | Argumentos inválidos (quantidade errada, porta não numérica ou fora de 1–65535); mostra também a mensagem de uso. |

Exemplos:

```sh
java -cp out Principal
java -cp out Principal test/arquivo.txt test/AFD.XML
java -cp out Principal -s tmp        # sim
java -cp out Principal -s 3.         # não
java -cp out Principal -w            # http://localhost:8080/
```

### Versão Web

Com `java -cp out Principal -w` em execução, abra `http://localhost:8080/` no
navegador, digite ou cole o texto e clique em **Analisar**. A página mostra a
tabela de tokens (tipo, lexema, linha e coluna) e a quantidade de erros
léxicos; clicar num token o seleciona no texto. Encerre o servidor com
`Ctrl+C`.

O servidor atende só no endereço local (`localhost`), relê `web/index.html` a
cada acesso e limita a entrada a 1 MiB. A página usa `POST /analisar`, que
recebe o texto puro (UTF-8; bytes inválidos dão erro 400) e devolve os tokens em JSON:

```sh
curl -X POST --data-binary 'if tmp 10' http://localhost:8080/analisar
```

### Exemplos

A pasta `test/` tem três pares de arquivos de tamanhos diferentes. Em cada par,
o arquivo `-aceito` só tem tokens reconhecidos pelo AFD, e o arquivo `-erros`
tem erros léxicos:

| Arquivo | Linhas | Erros léxicos |
| --- | --- | --- |
| `test/pequeno-aceito.txt` | 1 | 0 |
| `test/pequeno-erros.txt` | 1 | 3 |
| `test/medio-aceito.txt` | 11 | 0 |
| `test/medio-erros.txt` | 11 | 23 |
| `test/grande-aceito.txt` | 300 | 0 |
| `test/grande-erros.txt` | 300 | 60 |

```sh
java -cp out Principal test/medio-erros.txt
```

### Testes

Os testes ficam em `test/TesteAnalisadorLexico.java` e usam só o JDK:

```sh
mkdir -p out
javac -sourcepath . -d out test/TesteAnalisadorLexico.java
java -cp out TesteAnalisadorLexico
```

O programa mostra as falhas, se houver, e termina com código 1 quando algum
caso falha. Os testes cobrem os exemplos do PDF (`tmp`, `a1`, `x0`, `10`, `00001`,
`513`), vários delimitadores seguidos, token no fim sem delimitador, símbolos
inválidos, retrocesso (`3.` vira `3` e erro em `.`), palavras reservadas,
linha e coluna, comentários, a simulação `-s` e as mensagens e códigos de
saída da linha de comando.

## Repositório

<https://github.com/tetenc555/trabalhoLFA>

## Apresentação

Slides do trabalho: <https://canva.link/9u05mgxmjsbcur3>
