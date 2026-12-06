# Analisador Léxico — Linguagens Formais e Autômatos

## Sobre o projeto

Este projeto é um protótipo inicial de um framework para análise léxica, desenvolvido como trabalho acadêmico para a disciplina de **Linguagens Formais e Autômatos**. A proposta é estudar, na prática, como um Autômato Finito Determinístico (AFD) pode reconhecer sequências de caracteres e identificar tokens. O projeto também será aplicado à web.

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
| `afds/` | Implementa a leitura do AFD em XML, estados, símbolos e transições. |

## Execução

Execute o programa a partir da raiz do repositório. Sem argumentos, ele carrega
`test/arquivo.txt` e `test/AFD.XML`. Também é possível informar primeiro o
arquivo de entrada e, opcionalmente, o arquivo do AFD:

```text
java Principal [arquivo-entrada] [arquivo-AFD]
java Principal -s palavra [arquivo-AFD]
java Principal -w [porta] [arquivo-AFD]
```

A opção `-s` executa a simulação do AFD da Aula 04 e responde `sim` ou `não`
para a palavra informada.

A opção `-w` inicia a versão Web em `http://localhost:8080/` (porta padrão).
O servidor atende só no endereço local e lê a página de `web/index.html`, por
isso também deve ser iniciado a partir da raiz do repositório. A entrada é
limitada a 1 MiB.

Exemplo:

```text
java Principal test/arquivo.txt test/AFD.XML
```

Os caminhos informados são relativos ao diretório em que o comando é executado.
Compile os arquivos das subpastas a partir da raiz do repositório:

```sh
mkdir -p out
javac -sourcepath . -d out Principal.java
java -cp out Principal
```

Também é possível compilar com um diretório de saída temporário no lugar de
`out`.

### Testes

Os testes ficam em `test/TesteAnalisadorLexico.java`. Usam só o JDK, sem
bibliotecas externas, e devem ser rodados a partir da raiz (leem
`test/AFD.XML`):

```sh
mkdir -p out
javac -sourcepath . -d out test/TesteAnalisadorLexico.java
java -cp out TesteAnalisadorLexico
```

O programa mostra as falhas, se houver, e termina com código 1 quando algum caso falha.
Cobrem os exemplos do PDF (`tmp`, `a1`, `x0`, `10`, `00001`, `513`), vários
delimitadores seguidos, token no fim sem delimitador, símbolos inválidos,
retrocesso (`3.` vira `3` e erro em `.`), palavras reservadas, linha e coluna,
comentários e a simulação `-s`.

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
