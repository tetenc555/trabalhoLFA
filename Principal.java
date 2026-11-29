
import afds.*;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Principal {

    private static final Path ARQUIVO_AFD_PADRAO = Paths.get("test", "AFD.XML");
    private static final Path ARQUIVO_ENTRADA_PADRAO = Paths.get("test", "arquivo.txt");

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

    public Simbolo proximo(BufferedReader reader) throws IOException {
        int charLido;
        while ((charLido = reader.read()) != -1) {
            if (charLido == 10) {
                return new Simbolo(' ');
            }
            return new Simbolo((char) charLido);
        }
        return null;
    }

    // Le um token retona 1: se sucesso e 0: se erro -1 se fim
    @SuppressWarnings("empty-statement")
    public String lexico(BufferedReader r) throws IOException {
        String token = "";
        corrente = a.getEstadoInicial();
        if (a.getEstadosFinais().pertence(corrente)) {
            return "fim";
        }

        Simbolo p = proximo(r);
        while (p != null) {
            token = token + p.toString();
            corrente = a.p(corrente, p);
            if (corrente == null) {
                return "erro"; // erro lexico
            }
            if (a.getEstadosFinais().pertence(corrente)) {
                return token;
            }
            p = proximo(r);
        }
        return "fim";
    }

    // chama lexico até chegar no final de arquivo ou erro léxico
    public void inicio() {
        System.out.println(("AFD M' = " + a.toString()));
        // Loop de leitura de tokens  
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(nomeArquivo))) {
            String achou = lexico(reader);
            while (!(achou.equals("erro")||achou.equals("fim"))) {
                System.out.println("Achou: "+achou);
                achou = lexico(reader);
            };
            System.out.println(achou);
        } catch (FileNotFoundException ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(Principal.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
