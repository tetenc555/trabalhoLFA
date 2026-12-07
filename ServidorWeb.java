import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

// Parte Web: serve a página e expõe o AnalisadorLexico por HTTP, usando só o
// servidor que vem no JDK (com.sun.net.httpserver).
//
//   GET  /          -> página HTML
//   POST /analisar  -> corpo: texto a analisar (UTF-8)
//                      resposta: {"tokens":[{"tipo":..,"lexema":..,"linha":..,"coluna":..}]}
public final class ServidorWeb {

    private static final Logger LOG = Logger.getLogger(ServidorWeb.class.getName());
    private static final int TAMANHO_MAXIMO_ENTRADA = 1 << 20; // 1 MiB

    private final AnalisadorLexico analisador;
    private final Path pagina;

    public ServidorWeb(AnalisadorLexico analisador, Path pagina) {
        this.analisador = Objects.requireNonNull(analisador, "analisador");
        if (!Files.isRegularFile(pagina)) {
            throw new IllegalArgumentException("Página não encontrada: " + pagina.toAbsolutePath());
        }
        this.pagina = pagina;
    }

    public HttpServer iniciar(InetSocketAddress endereco) throws IOException {
        HttpServer servidor = HttpServer.create(endereco, 0);
        servidor.createContext("/", tratarErros(this::servirPagina));
        servidor.createContext("/analisar", tratarErros(this::analisar));
        servidor.start();
        return servidor;
    }

    private void servirPagina(HttpExchange troca) throws IOException {
        if (!troca.getRequestURI().getPath().equals("/")) {
            responder(troca, 404, "text/plain", "Não encontrado");
            return;
        }
        if (!exigirMetodo(troca, "GET")) {
            return;
        }
        // Lida a cada requisição para que mudanças no HTML apareçam sem reiniciar.
        responder(troca, 200, "text/html",
                new String(Files.readAllBytes(pagina), StandardCharsets.UTF_8));
    }

    private void analisar(HttpExchange troca) throws IOException {
        if (!exigirMetodo(troca, "POST")) {
            return;
        }
        byte[] corpo;
        try (InputStream entrada = troca.getRequestBody()) {
            corpo = lerAte(entrada, TAMANHO_MAXIMO_ENTRADA + 1);
        }
        if (corpo.length > TAMANHO_MAXIMO_ENTRADA) {
            responder(troca, 413, "text/plain", "Entrada maior que " + TAMANHO_MAXIMO_ENTRADA + " bytes");
            return;
        }
        String texto;
        try {
            texto = Utf8.decodificar(corpo);
        } catch (CharacterCodingException ex) {
            responder(troca, 400, "text/plain", "A entrada não está em UTF-8");
            return;
        }
        List<Token> tokens = analisador.analisar(texto);
        responder(troca, 200, "application/json", paraJson(tokens));
    }

    // Lê no máximo `limite` bytes (InputStream.readNBytes(int) só existe a partir do Java 11).
    private static byte[] lerAte(InputStream entrada, int limite) throws IOException {
        ByteArrayOutputStream lidos = new ByteArrayOutputStream();
        byte[] bloco = new byte[8192];
        int n;
        while (lidos.size() < limite
                && (n = entrada.read(bloco, 0, Math.min(bloco.length, limite - lidos.size()))) != -1) {
            lidos.write(bloco, 0, n);
        }
        return lidos.toByteArray();
    }

    private static boolean exigirMetodo(HttpExchange troca, String metodo) throws IOException {
        if (troca.getRequestMethod().equals(metodo)) {
            return true;
        }
        troca.getResponseHeaders().set("Allow", metodo);
        responder(troca, 405, "text/plain", "Use " + metodo);
        return false;
    }

    private static void responder(HttpExchange troca, int status, String tipo, String corpo)
            throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", tipo + "; charset=utf-8");
        troca.sendResponseHeaders(status, bytes.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(bytes);
        }
    }

    // O HttpServer descarta exceções dos handlers sem registrar nada e deixa
    // o cliente esperando; aqui elas viram 500 e vão para o log.
    private static HttpHandler tratarErros(HttpHandler handler) {
        return troca -> {
            try {
                handler.handle(troca);
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Erro ao atender " + troca.getRequestURI(), ex);
                try {
                    responder(troca, 500, "text/plain", "Erro interno");
                } catch (IOException | RuntimeException jaRespondido) {
                    // Cabeçalhos já enviados ou conexão fechada: só resta encerrar.
                }
            } finally {
                troca.close();
            }
        };
    }

    private static String paraJson(List<Token> tokens) {
        StringBuilder json = new StringBuilder("{\"tokens\":[");
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"tipo\":");
            textoJson(json, t.getTipo().name());
            json.append(",\"lexema\":");
            textoJson(json, t.getLexema());
            json.append(",\"linha\":").append(t.getLinha());
            json.append(",\"coluna\":").append(t.getColuna());
            json.append('}');
        }
        return json.append("]}").toString();
    }

    private static void textoJson(StringBuilder json, String texto) {
        json.append('"');
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '"' || c == '\\') {
                json.append('\\').append(c);
            } else if (c < 0x20) {
                // Sem String.format, cujos dígitos dependem da localidade.
                json.append(c < 0x10 ? "\\u000" : "\\u00").append(Integer.toHexString(c));
            } else {
                json.append(c);
            }
        }
        json.append('"');
    }
}
