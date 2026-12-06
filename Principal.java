
import afds.*;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PushbackReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Principal {

    private static final Path ARQUIVO_AFD_PADRAO = Paths.get("test", "AFD.XML");
    private static final Path ARQUIVO_ENTRADA_PADRAO = Paths.get("test", "arquivo.txt");

    private static final Set<String> PALAVRAS_RESERVADAS = criarTabelaPalavrasReservadas();

    public String nomeArquivo;
    public AFD a = new AFD();
    public Estado corrente;
    public String token;

    public Principal() throws Exception {
        this(ARQUIVO_ENTRADA_PADRAO, ARQUIVO_AFD_PADRAO);
    }

    public Principal(Path arquivoEntrada, Path arquivoAfd) throws Exception {
        a.ler(arquivoAfd.toString());
        nomeArquivo = arquivoEntrada.toString();
    }

    private static Set<String> criarTabelaPalavrasReservadas() {
        Set<String> palavras = new HashSet<>();
        Collections.addAll(palavras,
                "if", "else", "while", "for", "do", "int", "float", "double",
                "char", "boolean", "void", "return", "break", "continue",
                "switch", "case", "true", "false", "null");
        return palavras;
    }

    public static void adicionarPalavraReservada(String palavra) {
        if (palavra != null && !palavra.isEmpty()) {
            PALAVRAS_RESERVADAS.add(palavra);
        }
    }

    public static boolean ehPalavraReservada(String lexema) {
        return PALAVRAS_RESERVADAS.contains(lexema);
    }

    // O tipo vem do estado final em que o AFD parou (atributo "token" no XML).
    // Palavras reservadas são reconhecidas pelo AFD como identificadores e
    // depois consultadas na tabela.
    public TipoToken tipoDoToken(Estado estadoFinal, String lexema) {
        TipoToken tipo = TipoToken.valueOf(a.getToken(estadoFinal));
        if (tipo == TipoToken.IDENTIFICADOR && ehPalavraReservada(lexema)) {
            return TipoToken.PALAVRA_RESERVADA;
        }
        return tipo;
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("-s")) {
            simular(args);
            return;
        }
        if (args.length > 2) {
            System.err.println("Uso: java Principal [arquivo-entrada] [arquivo-AFD]");
            System.err.println("     java Principal -s palavra [arquivo-AFD]");
            return;
        }

        try {
            Path arquivoEntrada = args.length > 0
                    ? Paths.get(args[0])
                    : ARQUIVO_ENTRADA_PADRAO;
            Path arquivoAfd = args.length > 1
                    ? Paths.get(args[1])
                    : ARQUIVO_AFD_PADRAO;
            Principal t = new Principal(arquivoEntrada, arquivoAfd);
            t.inicio();
        } catch (Exception ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    // Simulação da Aula 04: responde "sim" ou "não" para uma palavra.
    private static void simular(String[] args) {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Uso: java Principal -s palavra [arquivo-AFD]");
            return;
        }
        try {
            Path arquivoAfd = args.length > 2 ? Paths.get(args[2]) : ARQUIVO_AFD_PADRAO;
            Principal t = new Principal(ARQUIVO_ENTRADA_PADRAO, arquivoAfd);
            System.out.println(t.a.simular(args[1]));
        } catch (Exception ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public Simbolo proximo(PushbackReader reader) throws IOException {
        int charLido;
        if ((charLido = reader.read()) != -1) {
            return new Simbolo((char) charLido);
        }
        return null;
    }

    // Retorna o token de maior comprimento aceito pelo AFD, null no fim do
    // arquivo e um token do tipo ERRO em caso de erro léxico.
    //
    // Equivale aos autômatos da Aula 04 com a transição "outro*": em vez de
    // ler um símbolo "outro" e desfazer a leitura, o AFD segue até não haver
    // transição (ou até o EOF) e os símbolos lidos depois do último estado
    // final são devolvidos à entrada.
    public Token lexico(PushbackReader r) throws IOException {
        StringBuilder lexema = new StringBuilder();
        ConjuntoEstados estadosFinais = a.getEstadosFinais();
        corrente = a.getEstadoInicial();
        Estado ultimoFinal = null;
        int comprimentoAceito = 0;

        Simbolo p = proximo(r);
        while (p != null) {
            lexema.append(p.toString());
            corrente = a.p(corrente, p);
            if (corrente == null) {
                break; // movimento indefinido: estado inválido
            }
            if (estadosFinais.pertence(corrente)) {
                ultimoFinal = corrente;
                comprimentoAceito = lexema.length();
            }
            p = proximo(r);
        }
        if (ultimoFinal == null) {
            return lexema.length() == 0 ? null : new Token(TipoToken.ERRO, lexema.toString());
        }
        devolverSufixo(r, lexema, comprimentoAceito);
        String texto = lexema.substring(0, comprimentoAceito);
        return new Token(tipoDoToken(ultimoFinal, texto), texto);
    }

    private void devolverSufixo(PushbackReader reader, StringBuilder lexema,
            int comprimentoAceito) throws IOException {
        for (int i = lexema.length() - 1; i >= comprimentoAceito; i--) {
            reader.unread(lexema.charAt(i));
        }
    }

    // chama lexico até chegar no final de arquivo ou erro léxico
    public void inicio() {
        System.out.println(("AFD M' = " + a.toString()));
        // Loop de leitura de tokens  
        try (PushbackReader reader = new PushbackReader(
                Files.newBufferedReader(Paths.get(nomeArquivo)), 2)) {
            Token achou = lexico(reader);
            while (achou != null && achou.getTipo() != TipoToken.ERRO) {
                if (achou.getTipo() != TipoToken.DELIMITADOR) { // delimitadores são descartados
                    System.out.println("Achou: " + achou);
                }
                achou = lexico(reader);
            }
            if (achou == null) {
                System.out.println("fim");
            } else {
                System.out.println("Erro léxico: " + achou.getLexema());
            }
        } catch (FileNotFoundException ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
