# Analisador Léxico — Linguagens Formais e Autômatos

## Sobre o projeto

Este projeto é um protótipo inicial de um framework para análise léxica, desenvolvido como trabalho acadêmico para a disciplina de **Linguagens Formais e Autômatos**. A proposta é estudar, na prática, como um Autômato Finito Determinístico (AFD) pode reconhecer sequências de caracteres e identificar tokens. O analisador pode ser usado no terminal ou por uma página Web servida em `localhost`.

## Tarefas realizadas

- [x] Criada a classe principal em Java para iniciar a análise léxica.
- [x] Carregada a definição do AFD a partir de um arquivo XML.
- [x] Implementada a leitura do texto de entrada caractere por caractere.
- [x] Implementado o acompanhamento das transições do AFD para formar tokens.
- [x] Implementada a identificação de estados finais para reconhecer tokens.
- [x] Implementado o tratamento básico de fim de arquivo e de erro léxico.
- [x] Criados arquivos de exemplo para a definição do AFD e para o texto de entrada.

## Organização atual

| Arquivo | Finalidade |
| --- | --- |
| `Principal.java` | Ponto de entrada: análise no terminal, simulação (`-s`) ou servidor Web (`-w`). |
| `AnalisadorLexico.java` | Analisador léxico: `analisar(String)` devolve a lista de tokens do texto. Não lê arquivos nem imprime, para ser reutilizado pela parte Web. |
| `ServidorWeb.java` | Servidor HTTP do JDK (`com.sun.net.httpserver`): serve a página e responde `POST /analisar` com os tokens em JSON. |
| `web/index.html` | Página com caixa de texto e tabela de tokens e erros (linha e coluna); clicar num token o seleciona no texto. |
| `test/AFD.XML` | Define o alfabeto, os estados, o estado inicial, os estados finais e as transições do AFD de exemplo. |
| `test/arquivo.txt` | Texto de exemplo usado como entrada padrão do analisador. |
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
  repositório: os arquivos padrão (`test/AFD.XML`, `test/arquivo.txt` e
  `web/index.html`) e os caminhos informados são relativos a ela.

### Compilação

```sh
mkdir -p out
javac -sourcepath . -d out Principal.java
```

No Windows (`cmd`), use `mkdir out` no lugar de `mkdir -p out`. As classes
compiladas ficam em `out/`, que não vai para o repositório. Para gerar classes
que rodem num Java mais antigo que o JDK usado na compilação, acrescente
`--release 8` ao `javac`.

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

### Testes

Os testes ficam em `test/TesteAnalisadorLexico.java` e usam só o JDK:

```sh
mkdir -p out
javac -sourcepath . -d out test/TesteAnalisadorLexico.java
java -cp out TesteAnalisadorLexico
```

O programa mostra as falhas, se houver, e termina com código 1 quando algum caso falha.
Cobrem os exemplos do PDF (`tmp`, `a1`, `x0`, `10`, `00001`, `513`), vários
delimitadores seguidos, token no fim sem delimitador, símbolos inválidos,
retrocesso (`3.` vira `3` e erro em `.`), palavras reservadas, linha e coluna,
comentários, a simulação `-s` e as mensagens e códigos de saída da linha de comando.

## Funcionamento

Atualmente, o AFD de exemplo reconhece números inteiros e decimais,
identificadores em letras minúsculas e delimitadores (branco, tab e quebra de
linha). Cada estado final declara no XML o tipo de token que reconhece
(atributo `token`, com um valor de `TipoToken`); o analisador usa o estado final
em que o AFD parou para classificar o token. Identificadores que estão na
tabela de palavras reservadas são devolvidos como `PALAVRA_RESERVADA`. Os
tokens `DELIMITADOR` são reconhecidos pelo AFD e descartados por
`AnalisadorLexico.analisar()`.

Comentários `//` (até o fim da linha) e `/* ... */` (podem ocupar várias
linhas, sem aninhamento) são descartados por `AnalisadorLexico.comentario()`
antes de chegar ao AFD, porque o XML não tem a classe `outro` para expressar
"qualquer símbolo até `*/`". Um `/*` sem `*/` vira um token `ERRO` com o resto
da entrada. Fora de comentários, `/` e `*` continuam fora do alfabeto.

### Relação com os autômatos da Aula 04

Nos autômatos da Aula 04, o token é aceito ao ler um símbolo `outro`, que leva a
um estado final marcado com `*`, e essa última leitura é desfeita. Aqui, o AFD
segue enquanto houver transição (regra da maior correspondência), guarda o
último estado final alcançado e, quando a transição não existe ou chega o EOF,
devolve à entrada os símbolos lidos depois desse estado. As duas formas aceitam
os mesmos tokens. Esta, porém, dispensa listar a transição `outro` em cada
autômato e também trata o caso em que mais de um símbolo precisa ser desfeito
(ex.: `3.` é lido como `3` e o `.` volta para a entrada).

## Próximas etapas

- [x] Organizar os arquivos de exemplo e permitir configurar os caminhos de entrada.
- [x] Melhorar a apresentação das mensagens de erro e dos resultados da análise.
- [x] **Diferenciação de Palavras Reservadas:** Implementada uma tabela de palavras reservadas consultada em `AnalisadorLexico.tipoDoToken()`. O mesmo lexema reconhecido como identificador é retornado como `PALAVRA_RESERVADA` quando está na tabela, ou como `IDENTIFICADOR` caso contrário. A tabela é imutável e pertence a cada analisador: o padrão é `AnalisadorLexico.PALAVRAS_RESERVADAS_PADRAO`, e outra tabela pode ser passada no construtor.
- [x] **Regra da Maior Correspondência (*Maximal Munch*) e Retrocesso (*Unget/Unread*):** `AnalisadorLexico.reconhecer()` continua até não haver transição válida ou chegar ao fim da entrada, guarda o último estado final e começa o próximo token logo depois dele; os caracteres lidos além do último lexema aceito voltam para a entrada, sem limite de quantidade.
- [x] **Ignorar Espaços em Branco e Comentários:** delimitadores são reconhecidos pelo AFD e descartados; comentários `//` e `/* ... */` são descartados antes do AFD; `/*` sem fechamento gera erro léxico.
- [x] **Rastreamento de Linha e Coluna:** cada `Token` guarda a linha e a coluna (a partir de 1) do primeiro caractere do lexema. Só `\n` muda de linha (em `\r\n` o `\r` conta como coluna) e o tab ocupa uma coluna.
- [x] **Tratamento de EOF no meio de um token:** se o arquivo terminar antes de o AFD chegar a um estado final, `reconhecer()` retorna um token `ERRO`; se algum estado final foi alcançado, retorna o token do último deles.
- [ ] **Integração com Tabela de Símbolos:** Falta inserir ou consultar identificadores e literais em uma Tabela de Símbolos para otimizar o uso de memória nas fases seguintes da compilação.
- [x] **Simulação do AFD (Aula 04):** `AFD.simular()` implementa o algoritmo (`s := s0; enquanto c != eof: s := movimento(s,c)`) e responde "sim"/"não"; `movimento` indefinido leva ao estado inválido (`null`). Disponível por `java Principal -s palavra`.
- [ ] **Classes de símbolos no AFD:** permitir no `AFD.XML` (ou na leitura) as classes `letra` (a–z), `dígito` (0–9), `del` (branco, tab, quebra de linha) e `outro = A − {...}`, evitando listar um símbolo por transição.
- [x] **AFDs do analisador léxico:** os três autômatos do PDF estão no `AFD.XML` (estados 7, 6 e 2/5); a transição `outro*` é substituída pelo retrocesso ao último estado final (ver "Relação com os autômatos da Aula 04"):
  - delimitadores: `del` `del*` `outro*`
  - identificadores: `letra` `(letra | dígito)*` `outro*`
  - inteiros sem sinal: `dígito` `dígito*` `outro*`
- [x] **Retrocesso para o último estado final:** quando a leitura ultrapassa o último estado final, os caracteres excedentes são devolvidos à entrada para o próximo token.
- [x] **Classificação dos tokens (par `<Tipo, Lexema>`):** `analisar()` retorna `Token`s com tipo e lexema; o tipo vem do atributo `token` do estado final no `AFD.XML`, e a tabela de palavras reservadas separa `PALAVRA_RESERVADA` de `IDENTIFICADOR`.
- [x] **Delimitadores como token:** branco, tab (`\t`), retorno de carro (`\r`) e quebra de linha (`\n`) formam o autômato `del del*` no `AFD.XML` (estado 7, token `DELIMITADOR`). O token é reconhecido pelo AFD e descartado por `analisar()`, sem aparecer na saída.
- [x] **Tratamento do EOF como símbolo `outro`:** um token no final do texto sem delimitador depois (ex.: `abc<eof>`) é reconhecido; se o EOF ocorrer sem estado final alcançado, é reportado erro léxico.
- [x] **Revisar o início da análise:** o fim é detectado pelo fim da entrada, e não pelo teste "estado inicial é final".
- [x] **Mensagens de erro e rastreamento:** o erro léxico mostra os símbolos inválidos e sua posição (`Erro léxico: / (linha 1, coluna 3)`).
- [x] **Continuar após erro léxico:** o erro vira um token `ERRO` e a análise segue, listando todos os erros. O `ERRO` contém os símbolos lidos sem chegar a estado final, sem o símbolo que não tem transição; se o primeiro símbolo já não tem transição, o `ERRO` é só ele. Assim a análise sempre avança e o erro não engole o início do próximo token.
- [x] **Testes com os exemplos do PDF:** `tmp`, `a1`, `x0` (identificadores); `10`, `00001`, `513` (inteiros); sequências com vários delimitadores seguidos; entrada que termina sem delimitador; símbolo inválido (`test/TesteAnalisadorLexico.java`, ver "Testes").
- [x] Integrar o analisador a uma aplicação web, com entrada de texto e exibição dos tokens e erros (`java Principal -w`).
