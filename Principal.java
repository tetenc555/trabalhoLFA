
import afds.*;
import java.io.IOException;
import java.io.PrintStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.xml.parsers.ParserConfigurationException;
import org.xml.sax.SAXException;

// Ponto de entrada: análise no terminal, simulação (-s) ou servidor Web (-w).
public class Principal {

    static final int SUCESSO = 0;
    static final int FALHA = 1;
    static final int USO_INVALIDO = 2;

    static final String USO = String.join(System.lineSeparator(),
            "Uso: java -cp out Principal [arquivo-entrada] [arquivo-AFD]",
            "     java -cp out Principal -s palavra [arquivo-AFD]",
            "     java -cp out Principal -w [porta] [arquivo-AFD]");

    private static final Path ARQUIVO_AFD_PADRAO = Paths.get("test", "AFD.XML");
    private static final Path ARQUIVO_ENTRADA_PADRAO = Paths.get("test", "arquivo.txt");
    private static final Path PAGINA_WEB = Paths.get("web", "index.html");
    private static final int PORTA_PADRAO = 8080;

    public static void main(String[] args) {
        int codigo = executar(args, System.out, System.err);
        // Com -w o servidor continua rodando depois que executar() retorna:
        // System.exit(0) o encerraria, por isso só se sai explicitamente em erro.
        if (codigo != SUCESSO) {
            System.exit(codigo);
        }
    }

    // Executa os argumentos e devolve o código de saída. Erros previstos
    // (uso, arquivo ausente ou inválido, porta) viram uma mensagem em `err`;
    // outros erros são falhas do programa e são propagados.
    static int executar(String[] args, PrintStream out, PrintStream err) {
        try {
            if (args.length > 0 && args[0].equals("-s")) {
                simular(args, out);
            } else if (args.length > 0 && args[0].equals("-w")) {
                servirWeb(args, out);
            } else {
                analisar(args, out);
            }
            return SUCESSO;
        } catch (Falha falha) {
            if (falha.getMessage() != null) {
                err.println(falha.getMessage());
            }
            if (falha.codigo == USO_INVALIDO) {
                err.println(USO);
            }
            return falha.codigo;
        }
    }

    private static void analisar(String[] args, PrintStream out) throws Falha {
        if (args.length > 2) {
            throw Falha.deUso(null);
        }
        Path arquivoEntrada = args.length > 0 ? Paths.get(args[0]) : ARQUIVO_ENTRADA_PADRAO;
        Path arquivoAfd = args.length > 1 ? Paths.get(args[1]) : ARQUIVO_AFD_PADRAO;
        AFD afd = lerAfd(arquivoAfd);
        String entrada = lerTexto(arquivoEntrada);
        out.println("AFD M' = " + afd);
        imprimir(new AnalisadorLexico(afd).analisar(entrada), out);
    }

    // Simulação da Aula 04: responde "sim" ou "não" para uma palavra.
    private static void simular(String[] args, PrintStream out) throws Falha {
        if (args.length < 2 || args.length > 3) {
            throw Falha.deUso(null);
        }
        Path arquivoAfd = args.length > 2 ? Paths.get(args[2]) : ARQUIVO_AFD_PADRAO;
        out.println(lerAfd(arquivoAfd).simular(args[1]));
    }

    // Servidor Web só no endereço local (127.0.0.1): não fica exposto na rede.
    private static void servirWeb(String[] args, PrintStream out) throws Falha {
        if (args.length > 3) {
            throw Falha.deUso(null);
        }
        int porta = args.length > 1 ? lerPorta(args[1]) : PORTA_PADRAO;
        Path arquivoAfd = args.length > 2 ? Paths.get(args[2]) : ARQUIVO_AFD_PADRAO;
        exigirArquivo(PAGINA_WEB);
        ServidorWeb servidor = new ServidorWeb(new AnalisadorLexico(lerAfd(arquivoAfd)), PAGINA_WEB);
        try {
            servidor.iniciar(new InetSocketAddress(InetAddress.getLoopbackAddress(), porta));
        } catch (BindException ex) {
            throw new Falha("Porta " + porta + " indisponível (já está em uso?): " + ex.getMessage());
        } catch (IOException ex) {
            throw new Falha("Não foi possível iniciar o servidor na porta " + porta + ": " + ex.getMessage());
        }
        out.println("Servidor em http://localhost:" + porta + "/ (Ctrl+C para encerrar)");
    }

    private static int lerPorta(String texto) throws Falha {
        int porta;
        try {
            porta = Integer.parseInt(texto);
        } catch (NumberFormatException ex) {
            throw Falha.deUso("Porta inválida: " + texto);
        }
        if (porta < 1 || porta > 65535) {
            throw Falha.deUso("Porta fora do intervalo 1-65535: " + texto);
        }
        return porta;
    }

    private static AFD lerAfd(Path arquivo) throws Falha {
        exigirArquivo(arquivo);
        AFD afd = new AFD();
        try {
            afd.ler(arquivo.toString());
        } catch (IOException | SAXException | ParserConfigurationException ex) {
            throw new Falha("AFD inválido em " + arquivo + ": " + ex.getMessage());
        }
        return afd;
    }

    // Lê o arquivo como UTF-8 estrito: bytes inválidos são erro, e não viram
    // U+FFFD em silêncio (o decodificador padrão do newDecoder() já reporta).
    private static String lerTexto(Path arquivo) throws Falha {
        exigirArquivo(arquivo);
        try {
            byte[] bytes = Files.readAllBytes(arquivo);
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException ex) {
            throw new Falha("Arquivo não está em UTF-8: " + arquivo);
        } catch (IOException ex) {
            throw new Falha("Não foi possível ler " + arquivo + ": " + ex.getMessage());
        }
    }

    private static void exigirArquivo(Path arquivo) throws Falha {
        if (!Files.isRegularFile(arquivo)) {
            throw new Falha("Arquivo não encontrado: " + arquivo
                    + " (os caminhos são relativos ao diretório atual; execute a partir da raiz do repositório)");
        }
    }

    private static void imprimir(Iterable<Token> tokens, PrintStream out) {
        for (Token token : tokens) {
            String posicao = " (linha " + token.getLinha() + ", coluna " + token.getColuna() + ")";
            if (token.getTipo() == TipoToken.ERRO) {
                out.println("Erro léxico: " + token.getLexema() + posicao);
            } else {
                out.println("Achou: " + token + posicao);
            }
        }
        out.println("fim");
    }

    // Erro previsto, com a mensagem para o usuário e o código de saída.
    static final class Falha extends Exception {
        private static final long serialVersionUID = 1L;

        final int codigo;

        Falha(String mensagem) {
            this(mensagem, FALHA);
        }

        private Falha(String mensagem, int codigo) {
            super(mensagem);
            this.codigo = codigo;
        }

        static Falha deUso(String mensagem) {
            return new Falha(mensagem, USO_INVALIDO);
        }
    }
}
