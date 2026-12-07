
import afds.*;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Level;
import java.util.logging.Logger;

// Ponto de entrada: análise no terminal, simulação (-s) ou servidor Web (-w).
public class Principal {

    private static final Path ARQUIVO_AFD_PADRAO = Paths.get("test", "AFD.XML");
    private static final Path ARQUIVO_ENTRADA_PADRAO = Paths.get("test", "arquivo.txt");
    private static final Path PAGINA_WEB = Paths.get("web", "index.html");
    private static final int PORTA_PADRAO = 8080;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("-s")) {
            simular(args);
            return;
        }
        if (args.length > 0 && args[0].equals("-w")) {
            servirWeb(args);
            return;
        }
        if (args.length > 2) {
            System.err.println("Uso: java Principal [arquivo-entrada] [arquivo-AFD]");
            System.err.println("     java Principal -s palavra [arquivo-AFD]");
            System.err.println("     java Principal -w [porta] [arquivo-AFD]");
            return;
        }

        try {
            Path arquivoEntrada = args.length > 0
                    ? Paths.get(args[0])
                    : ARQUIVO_ENTRADA_PADRAO;
            Path arquivoAfd = args.length > 1
                    ? Paths.get(args[1])
                    : ARQUIVO_AFD_PADRAO;
            AFD afd = lerAfd(arquivoAfd);
            System.out.println("AFD M' = " + afd);
            imprimir(new AnalisadorLexico(afd).analisar(
                    new String(Files.readAllBytes(arquivoEntrada), StandardCharsets.UTF_8)));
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
            System.out.println(lerAfd(arquivoAfd).simular(args[1]));
        } catch (Exception ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    // Servidor Web só no endereço local (127.0.0.1): não fica exposto na rede.
    private static void servirWeb(String[] args) {
        if (args.length > 3) {
            System.err.println("Uso: java Principal -w [porta] [arquivo-AFD]");
            return;
        }
        try {
            int porta = args.length > 1 ? Integer.parseInt(args[1]) : PORTA_PADRAO;
            Path arquivoAfd = args.length > 2 ? Paths.get(args[2]) : ARQUIVO_AFD_PADRAO;
            ServidorWeb servidor = new ServidorWeb(new AnalisadorLexico(lerAfd(arquivoAfd)), PAGINA_WEB);
            servidor.iniciar(new InetSocketAddress(InetAddress.getLoopbackAddress(), porta));
            System.out.println("Servidor em http://localhost:" + porta + "/ (Ctrl+C para encerrar)");
        } catch (NumberFormatException ex) {
            System.err.println("Porta inválida: " + args[1]);
        } catch (Exception ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private static AFD lerAfd(Path arquivo) throws Exception {
        AFD afd = new AFD();
        afd.ler(arquivo.toString());
        return afd;
    }

    private static void imprimir(Iterable<Token> tokens) {
        for (Token token : tokens) {
            String posicao = " (linha " + token.getLinha() + ", coluna " + token.getColuna() + ")";
            if (token.getTipo() == TipoToken.ERRO) {
                System.out.println("Erro léxico: " + token.getLexema() + posicao);
            } else {
                System.out.println("Achou: " + token + posicao);
            }
        }
        System.out.println("fim");
    }
}
