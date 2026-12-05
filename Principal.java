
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

    public static TipoToken classificarLexema(String lexema) {
        if (lexema == null || lexema.isEmpty()) {
            return TipoToken.ERRO;
        }

        boolean numero = true;
        boolean pontoDecimal = false;
        int digitosAntesDoPonto = 0;
        int digitosDepoisDoPonto = 0;
        boolean identificador = ehLetra(lexema.charAt(0));

        for (int i = 0; i < lexema.length(); i++) {
            char caractere = lexema.charAt(i);
            if (ehDigito(caractere)) {
                if (pontoDecimal) {
                    digitosDepoisDoPonto++;
                } else {
                    digitosAntesDoPonto++;
                }
            } else if (caractere == '.' && !pontoDecimal && digitosAntesDoPonto > 0) {
                pontoDecimal = true;
            } else {
                numero = false;
            }
            if (i > 0 && !ehLetra(caractere) && !ehDigito(caractere)) {
                identificador = false;
            }
        }
        numero &= digitosAntesDoPonto > 0
                && (!pontoDecimal || digitosDepoisDoPonto > 0);

        if (identificador) {
            return ehPalavraReservada(lexema)
                    ? TipoToken.PALAVRA_RESERVADA
                    : TipoToken.IDENTIFICADOR;
        }
        return numero ? TipoToken.NUMERO : TipoToken.ERRO;
    }

    private static boolean ehLetra(char caractere) {
        return (caractere >= 'a' && caractere <= 'z')
                || (caractere >= 'A' && caractere <= 'Z')
                || caractere == '_';
    }

    private static boolean ehDigito(char caractere) {
        return caractere >= '0' && caractere <= '9';
    }

    public static void main(String[] args) {
        if (args.length > 2) {
            System.err.println("Uso: java Principal [arquivo-entrada] [arquivo-AFD]");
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

    public Simbolo proximo(PushbackReader reader) throws IOException {
        int charLido;
        if ((charLido = reader.read()) != -1) {
            return new Simbolo((char) charLido);
        }
        return null;
    }

    // Retorna null no fim do arquivo e um token do tipo ERRO em caso de erro léxico.
    public Token lexico(PushbackReader r) throws IOException {
        StringBuilder lexema = new StringBuilder();
        ConjuntoEstados estadosFinais = a.getEstadosFinais();
        corrente = a.getEstadoInicial();
        int comprimentoAceito = 0;

        Token erroIgnoraveis = ignorarEspacosEComentarios(r);
        if (erroIgnoraveis != null) {
            return erroIgnoraveis;
        }

        Simbolo p = proximo(r);
        while (p != null) {
            lexema.append(p.toString());
            corrente = a.p(corrente, p);
            if (corrente == null) {
                if (comprimentoAceito > 0) {
                    devolverSufixo(r, lexema, comprimentoAceito);
                    String texto = lexema.substring(0, comprimentoAceito);
                    return new Token(classificarLexema(texto), texto);
                }
                return new Token(TipoToken.ERRO, lexema.toString());
            }
            if (estadosFinais.pertence(corrente)) {
                comprimentoAceito = lexema.length();
            }
            p = proximo(r);
        }
        if (comprimentoAceito > 0) {
            devolverSufixo(r, lexema, comprimentoAceito);
            String texto = lexema.substring(0, comprimentoAceito);
            return new Token(classificarLexema(texto), texto);
        }
        return lexema.length() == 0 ? null : new Token(TipoToken.ERRO, lexema.toString());
    }

    private Token ignorarEspacosEComentarios(PushbackReader reader) throws IOException {
        int caractere;
        while ((caractere = reader.read()) != -1) {
            if (Character.isWhitespace((char) caractere)) {
                continue;
            }

            if (caractere == '/') {
                int seguinte = reader.read();
                if (seguinte == '/') {
                    consumirComentarioDeLinha(reader);
                    continue;
                }
                if (seguinte == '*') {
                    Token erro = consumirComentarioDeBloco(reader);
                    if (erro != null) {
                        return erro;
                    }
                    continue;
                }
                if (seguinte != -1) {
                    reader.unread(seguinte);
                }
            }

            reader.unread(caractere);
            return null;
        }
        return null;
    }

    private void consumirComentarioDeLinha(PushbackReader reader) throws IOException {
        int caractere;
        while ((caractere = reader.read()) != -1 && caractere != '\n' && caractere != '\r') {
            // Consome o comentário até o fim da linha.
        }
        if (caractere == '\r') {
            int seguinte = reader.read();
            if (seguinte != '\n' && seguinte != -1) {
                reader.unread(seguinte);
            }
        }
    }

    private Token consumirComentarioDeBloco(PushbackReader reader) throws IOException {
        StringBuilder comentario = new StringBuilder("/*");
        int anterior = -1;
        int caractere;
        while ((caractere = reader.read()) != -1) {
            comentario.append((char) caractere);
            if (anterior == '*' && caractere == '/') {
                return null;
            }
            anterior = caractere;
        }
        return new Token(TipoToken.ERRO, comentario.toString());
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
                System.out.println("Achou: " + achou);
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
