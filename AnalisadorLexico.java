import afds.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// Analisador léxico sobre um AFD já carregado. Não lê arquivos nem imprime:
// recebe o texto e devolve os tokens, para ser usado tanto pelo terminal
// (Principal) quanto pela parte Web.
//
// Não altera o AFD nem guarda estado entre chamadas; desde que o AFD não seja
// recarregado (AFD.ler) depois de construído o analisador, uma mesma instância
// pode atender várias análises, inclusive em paralelo.
public final class AnalisadorLexico {

    public static final Set<String> PALAVRAS_RESERVADAS_PADRAO = copiaImutavel(Arrays.asList(
            "if", "else", "while", "for", "do", "int", "float", "double",
            "char", "boolean", "void", "return", "break", "continue",
            "switch", "case", "true", "false", "null"));

    private final AFD afd;
    private final ConjuntoEstados estadosFinais;
    private final Set<String> palavrasReservadas;

    public AnalisadorLexico(AFD afd) {
        this(afd, PALAVRAS_RESERVADAS_PADRAO);
    }

    public AnalisadorLexico(AFD afd, Set<String> palavrasReservadas) {
        this.afd = Objects.requireNonNull(afd, "afd");
        if (afd.getEstadoInicial() == null) {
            throw new IllegalArgumentException("AFD sem estado inicial: carregue-o com AFD.ler antes");
        }
        this.estadosFinais = afd.getEstadosFinais();
        this.palavrasReservadas = copiaImutavel(palavrasReservadas);
    }

    // Equivalente a Set.copyOf (Java 10), mantido aqui para compilar em Java 8.
    private static Set<String> copiaImutavel(Collection<String> palavras) {
        Set<String> copia = new HashSet<>(palavras);
        if (copia.contains(null)) {
            throw new NullPointerException("palavra reservada nula");
        }
        return Collections.unmodifiableSet(copia);
    }

    // Devolve os tokens da entrada na ordem em que aparecem, cada um com a
    // linha e a coluna em que começa. Delimitadores são reconhecidos pelo AFD
    // e descartados; comentários ("//" até o fim da linha e "/* ... */") são
    // descartados antes de chegar ao AFD. Um erro léxico vira um token ERRO e
    // a análise continua logo depois dele, para que todos os erros apareçam
    // de uma vez.
    public List<Token> analisar(String entrada) {
        Objects.requireNonNull(entrada, "entrada");
        List<Token> tokens = new ArrayList<>();
        int posicao = 0;
        int linha = 1;
        int coluna = 1;
        while (posicao < entrada.length()) {
            Reconhecimento r = comentario(entrada, posicao);
            if (r == null) {
                r = reconhecer(entrada, posicao);
            }
            String lexema = entrada.substring(posicao, r.fim);
            if (r.tipo != TipoToken.DELIMITADOR) {
                tokens.add(new Token(r.tipo, lexema, linha, coluna));
            }
            // Só '\n' muda de linha: em "\r\n" o '\r' conta como coluna e o
            // '\n' volta para a coluna 1.
            for (int i = 0; i < lexema.length(); i++) {
                if (lexema.charAt(i) == '\n') {
                    linha++;
                    coluna = 1;
                } else {
                    coluna++;
                }
            }
            posicao = r.fim;
        }
        return Collections.unmodifiableList(tokens);
    }

    // Comentários não passam pelo AFD: "/*" e "*/" envolvem qualquer símbolo,
    // e o XML não tem a classe "outro" para expressar isso. Devolve null se
    // não há comentário em "inicio".
    //
    // "//" vai até antes do próximo '\n' (ou o fim da entrada); o '\n' fica
    // para o AFD como delimitador. "/*" vai até o primeiro "*/" (sem
    // aninhamento). O comentário é tratado como DELIMITADOR, isto é,
    // descartado; "/*" sem "*/" vira ERRO com o resto da entrada.
    private static Reconhecimento comentario(String entrada, int inicio) {
        if (entrada.startsWith("//", inicio)) {
            int fim = entrada.indexOf('\n', inicio);
            return new Reconhecimento(TipoToken.DELIMITADOR, fim < 0 ? entrada.length() : fim);
        }
        if (entrada.startsWith("/*", inicio)) {
            int fechamento = entrada.indexOf("*/", inicio + 2);
            return fechamento < 0
                    ? new Reconhecimento(TipoToken.ERRO, entrada.length())
                    : new Reconhecimento(TipoToken.DELIMITADOR, fechamento + 2);
        }
        return null;
    }

    // Reconhece o token de maior comprimento que começa em "inicio".
    //
    // Equivale aos autômatos da Aula 04 com a transição "outro*": em vez de
    // ler um símbolo "outro" e desfazer a leitura, o AFD segue até não haver
    // transição (ou até o fim da entrada) e os símbolos lidos depois do
    // último estado final voltam para a entrada, isto é, o próximo token
    // começa logo após o último estado final.
    //
    // Sem estado final alcançado, devolve ERRO com os símbolos lidos antes do
    // que não tem transição; se o primeiro símbolo já não tem transição, o
    // ERRO é só ele. Assim o erro consome ao menos um símbolo (a análise
    // sempre avança) e nunca engole o início do próximo token.
    private Reconhecimento reconhecer(String entrada, int inicio) {
        Estado corrente = afd.getEstadoInicial();
        Estado ultimoFinal = null;
        int fimAceito = inicio;
        int i = inicio;
        while (i < entrada.length()) {
            Estado proximo = afd.p(corrente, new Simbolo(entrada.charAt(i)));
            if (proximo == null) {
                break; // movimento indefinido: estado inválido
            }
            corrente = proximo;
            i++;
            if (estadosFinais.pertence(corrente)) {
                ultimoFinal = corrente;
                fimAceito = i;
            }
        }
        if (ultimoFinal == null) {
            return new Reconhecimento(TipoToken.ERRO, Math.max(i, inicio + 1));
        }
        return new Reconhecimento(
                tipoDoToken(ultimoFinal, entrada.substring(inicio, fimAceito)), fimAceito);
    }

    // O tipo vem do estado final em que o AFD parou (atributo "token" no XML).
    // Palavras reservadas são reconhecidas pelo AFD como identificadores e
    // depois consultadas na tabela.
    private TipoToken tipoDoToken(Estado estadoFinal, String lexema) {
        TipoToken tipo = TipoToken.valueOf(afd.getToken(estadoFinal));
        if (tipo == TipoToken.IDENTIFICADOR && palavrasReservadas.contains(lexema)) {
            return TipoToken.PALAVRA_RESERVADA;
        }
        return tipo;
    }

    private static final class Reconhecimento {
        private final TipoToken tipo;
        private final int fim; // índice logo após o lexema consumido

        private Reconhecimento(TipoToken tipo, int fim) {
            this.tipo = tipo;
            this.fim = fim;
        }
    }
}
