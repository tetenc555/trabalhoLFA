import afds.*;
import java.util.ArrayList;
import java.util.Collections;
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

    public static final Set<String> PALAVRAS_RESERVADAS_PADRAO = Set.of(
            "if", "else", "while", "for", "do", "int", "float", "double",
            "char", "boolean", "void", "return", "break", "continue",
            "switch", "case", "true", "false", "null");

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
        this.palavrasReservadas = Set.copyOf(palavrasReservadas);
    }

    // Devolve os tokens da entrada na ordem em que aparecem. Delimitadores
    // são reconhecidos pelo AFD e descartados. Ao encontrar um erro léxico,
    // o token ERRO é o último da lista e a análise para.
    public List<Token> analisar(String entrada) {
        Objects.requireNonNull(entrada, "entrada");
        List<Token> tokens = new ArrayList<>();
        int posicao = 0;
        while (posicao < entrada.length()) {
            Reconhecimento r = reconhecer(entrada, posicao);
            if (r.token.getTipo() != TipoToken.DELIMITADOR) {
                tokens.add(r.token);
            }
            if (r.token.getTipo() == TipoToken.ERRO) {
                break;
            }
            posicao = r.fim;
        }
        return Collections.unmodifiableList(tokens);
    }

    // Reconhece o token de maior comprimento que começa em "inicio".
    //
    // Equivale aos autômatos da Aula 04 com a transição "outro*": em vez de
    // ler um símbolo "outro" e desfazer a leitura, o AFD segue até não haver
    // transição (ou até o fim da entrada) e os símbolos lidos depois do
    // último estado final voltam para a entrada, isto é, o próximo token
    // começa logo após o último estado final.
    //
    // Sem estado final alcançado, devolve ERRO com os símbolos lidos até o
    // que não tem transição (inclusive) ou até o fim da entrada.
    private Reconhecimento reconhecer(String entrada, int inicio) {
        Estado corrente = afd.getEstadoInicial();
        Estado ultimoFinal = null;
        int fimAceito = inicio;
        int i = inicio;
        while (i < entrada.length()) {
            corrente = afd.p(corrente, new Simbolo(entrada.charAt(i)));
            i++;
            if (corrente == null) {
                break; // movimento indefinido: estado inválido
            }
            if (estadosFinais.pertence(corrente)) {
                ultimoFinal = corrente;
                fimAceito = i;
            }
        }
        if (ultimoFinal == null) {
            return new Reconhecimento(new Token(TipoToken.ERRO, entrada.substring(inicio, i)), i);
        }
        String lexema = entrada.substring(inicio, fimAceito);
        return new Reconhecimento(new Token(tipoDoToken(ultimoFinal, lexema), lexema), fimAceito);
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
        private final Token token;
        private final int fim; // índice logo após o lexema consumido

        private Reconhecimento(Token token, int fim) {
            this.token = token;
            this.fim = fim;
        }
    }
}
