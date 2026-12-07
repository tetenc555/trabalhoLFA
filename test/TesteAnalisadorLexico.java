import afds.AFD;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Testes do analisador léxico com o AFD de test/AFD.XML, sem bibliotecas
// externas. Rodar a partir da raiz do repositório:
//
//   mkdir -p out && javac -sourcepath . -d out test/TesteAnalisadorLexico.java
//   java -cp out TesteAnalisadorLexico
//
// Imprime as falhas e termina com código 1 se alguma ocorrer.
//
// Cada token é escrito como TIPO:lexema@linha:coluna; os casos do PDF da
// Aula 04 vêm primeiro.
public final class TesteAnalisadorLexico {

    private static final String ARQUIVO_AFD = "test/AFD.XML";

    private final AFD afd;
    private final AnalisadorLexico analisador;
    private final List<String> falhas = new ArrayList<>();
    private int executados;

    private TesteAnalisadorLexico(AFD afd) {
        this.afd = afd;
        this.analisador = new AnalisadorLexico(afd);
    }

    public static void main(String[] args) throws Exception {
        AFD afd = new AFD();
        afd.ler(ARQUIVO_AFD);
        TesteAnalisadorLexico t = new TesteAnalisadorLexico(afd);
        t.casosDoPdf();
        t.maiorCorrespondenciaERetrocesso();
        t.erros();
        t.palavrasReservadas();
        t.linhaEColuna();
        t.comentarios();
        t.simulacao();
        t.linhaDeComando();
        t.relatar();
    }

    private void casosDoPdf() {
        // Identificadores: letra (letra | dígito)*
        analisa("tmp", "IDENTIFICADOR:tmp@1:1");
        analisa("a1", "IDENTIFICADOR:a1@1:1");
        analisa("x0", "IDENTIFICADOR:x0@1:1");
        // Inteiros sem sinal: dígito dígito*
        analisa("10", "NUMERO:10@1:1");
        analisa("00001", "NUMERO:00001@1:1");
        analisa("513", "NUMERO:513@1:1");
        // Vários delimitadores seguidos formam um só delimitador, descartado.
        analisa("a \t\n\r\n  b", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@3:3");
        analisa(" \t\n ");
        // Token no fim da entrada, sem delimitador depois (EOF como "outro").
        analisa("x0 513", "IDENTIFICADOR:x0@1:1", "NUMERO:513@1:4");
        analisa("513 x0", "NUMERO:513@1:1", "IDENTIFICADOR:x0@1:5");
        // Símbolo fora do alfabeto.
        analisa("$", "ERRO:$@1:1");
        analisa("", new String[0]);
    }

    private void maiorCorrespondenciaERetrocesso() {
        analisa("a1b2_c", "IDENTIFICADOR:a1b2_c@1:1");
        analisa("3.14", "NUMERO:3.14@1:1");
        analisa("0.5", "NUMERO:0.5@1:1");
        // O AFD lê o '.', não acha estado final e volta ao último (o "3").
        analisa("3.", "NUMERO:3@1:1", "ERRO:.@1:2");
        analisa("3. x", "NUMERO:3@1:1", "ERRO:.@1:2", "IDENTIFICADOR:x@1:4");
        // Sem delimitador entre tokens de autômatos diferentes.
        analisa("12ab", "NUMERO:12@1:1", "IDENTIFICADOR:ab@1:3");
        analisa("ab.5", "IDENTIFICADOR:ab@1:1", "ERRO:.@1:3", "NUMERO:5@1:4");
    }

    private void erros() {
        // A análise continua depois do erro e lista todos os erros.
        analisa("a $ b # 1",
                "IDENTIFICADOR:a@1:1", "ERRO:$@1:3", "IDENTIFICADOR:b@1:5",
                "ERRO:#@1:7", "NUMERO:1@1:9");
        // O erro não engole o início do próximo token.
        analisa("1..2", "NUMERO:1@1:1", "ERRO:.@1:2", "ERRO:.@1:3", "NUMERO:2@1:4");
        // Maiúsculas não estão no alfabeto: cada uma é um erro.
        analisa("Ab", "ERRO:A@1:1", "IDENTIFICADOR:b@1:2");
        analisa("$$", "ERRO:$@1:1", "ERRO:$@1:2");
    }

    private void palavrasReservadas() {
        analisa("if iff int x_if while",
                "PALAVRA_RESERVADA:if@1:1", "IDENTIFICADOR:iff@1:4",
                "PALAVRA_RESERVADA:int@1:8", "IDENTIFICADOR:x_if@1:12",
                "PALAVRA_RESERVADA:while@1:17");
        // A tabela pertence à instância.
        analisa(new AnalisadorLexico(afd, Collections.singleton("tmp")), "tmp if",
                "PALAVRA_RESERVADA:tmp@1:1", "IDENTIFICADOR:if@1:5");
    }

    private void linhaEColuna() {
        analisa("a\nbb c\n\n1", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:bb@2:1",
                "IDENTIFICADOR:c@2:4", "NUMERO:1@4:1");
        // Em "\r\n" só o '\n' muda de linha; tab ocupa uma coluna.
        analisa("a\r\n\tb", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@2:2");
        analisa("x\n$", "IDENTIFICADOR:x@1:1", "ERRO:$@2:1");
        // Entrada de exemplo do repositório (test/arquivo.txt).
        analisa("1 0 10 123 if tmp contador int while",
                "NUMERO:1@1:1", "NUMERO:0@1:3", "NUMERO:10@1:5", "NUMERO:123@1:8",
                "PALAVRA_RESERVADA:if@1:12", "IDENTIFICADOR:tmp@1:15",
                "IDENTIFICADOR:contador@1:19", "PALAVRA_RESERVADA:int@1:28",
                "PALAVRA_RESERVADA:while@1:32");
    }

    private void comentarios() {
        // "//" vai até o fim da linha; o '\n' continua sendo delimitador.
        analisa("a // x", "IDENTIFICADOR:a@1:1");
        analisa("a // x $\nb", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@2:1");
        analisa("a //x\r\nb", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@2:1");
        analisa("// só comentário");
        analisa("//");
        // "/* ... */" pode ocupar várias linhas e separa tokens.
        analisa("a/* x */b", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@1:9");
        analisa("1/*x*/2", "NUMERO:1@1:1", "NUMERO:2@1:7");
        analisa("a /* x\ny */ b", "IDENTIFICADOR:a@1:1", "IDENTIFICADOR:b@2:6");
        analisa("/**/");
        analisa("/***/");
        // Um marcador dentro do outro comentário não tem efeito.
        analisa("/* // */ a", "IDENTIFICADOR:a@1:10");
        analisa("// /*\nb", "IDENTIFICADOR:b@2:1");
        // Sem aninhamento: o primeiro "*/" fecha.
        analisa("/* /* */ a */", "IDENTIFICADOR:a@1:10", "ERRO:*@1:12", "ERRO:/@1:13");
        // "/*" sem "*/" é erro com o resto da entrada; "/*/" não fecha.
        analisa("a /* x", "IDENTIFICADOR:a@1:1", "ERRO:/* x@1:3");
        analisa("a\n/* x\ny", "IDENTIFICADOR:a@1:1", "ERRO:/* x\ny@2:1");
        analisa("/*/", "ERRO:/*/@1:1");
        // '/' e '*' fora de comentário continuam fora do alfabeto.
        analisa("a / b", "IDENTIFICADOR:a@1:1", "ERRO:/@1:3", "IDENTIFICADOR:b@1:5");
        analisa("*/", "ERRO:*@1:1", "ERRO:/@1:2");
    }

    // AFD.simular (Aula 04): "sim" se a palavra inteira leva a estado final.
    private void simulacao() {
        simula("tmp", "sim");
        simula("a1", "sim");
        simula("00001", "sim");
        simula("3.14", "sim");
        simula("3.", "não");
        simula("a b", "não");
        simula("A", "não");
        simula("", "não");
    }

    // Principal.executar: códigos de saída e mensagens de erro, sem o
    // servidor no ar (ele manteria a JVM rodando).
    private void linhaDeComando() throws IOException {
        executa(0, "Achou: <PALAVRA_RESERVADA, if> (linha 1, coluna 12)");
        executa(0, "sim", "-s", "tmp");
        executa(0, "não", "-s", "3.");

        Path entrada = Files.createTempFile("entrada", ".txt");
        Path invalida = Files.createTempFile("latin1", ".txt");
        Path afdInvalido = Files.createTempFile("afd", ".xml");
        try {
            Files.write(entrada, "tmp 3.".getBytes(StandardCharsets.UTF_8));
            executa(0, "Erro léxico: . (linha 1, coluna 6)", entrada.toString());
            Files.write(invalida, new byte[] {'a', ' ', (byte) 0xE7}); // "ç" em Latin-1
            executa(Principal.FALHA, "Arquivo não está em UTF-8: " + invalida, invalida.toString());
            Files.write(afdInvalido, "<afd/>".getBytes(StandardCharsets.UTF_8));
            executa(Principal.FALHA, "AFD inválido em " + afdInvalido + ": O XML não define estados",
                    entrada.toString(), afdInvalido.toString());
            executa(Principal.FALHA, "AFD inválido em " + afdInvalido, "-s", "a", afdInvalido.toString());
        } finally {
            Files.delete(entrada);
            Files.delete(invalida);
            Files.delete(afdInvalido);
        }

        executa(Principal.FALHA, "Arquivo não encontrado: nao-existe.txt", "nao-existe.txt");
        executa(Principal.FALHA, "Arquivo não encontrado: nao-existe.xml", "-s", "a", "nao-existe.xml");
        executa(Principal.FALHA, "Arquivo não encontrado: test", "test");

        executa(Principal.USO_INVALIDO, Principal.USO, "a", "b", "c");
        executa(Principal.USO_INVALIDO, Principal.USO, "-s");
        executa(Principal.USO_INVALIDO, Principal.USO, "-s", "a", "b", "c");
        executa(Principal.USO_INVALIDO, Principal.USO, "-w", "1", "2", "3");
        executa(Principal.USO_INVALIDO, "Porta inválida: abc", "-w", "abc");
        executa(Principal.USO_INVALIDO, "Porta fora do intervalo 1-65535: 0", "-w", "0");
        executa(Principal.USO_INVALIDO, "Porta fora do intervalo 1-65535: 65536", "-w", "65536");

        try (ServerSocket ocupada = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            int porta = ocupada.getLocalPort();
            executa(Principal.FALHA, "Porta " + porta + " indisponível", "-w", String.valueOf(porta));
        }
    }

    private void analisa(String entrada, String... esperado) {
        analisa(analisador, entrada, esperado);
    }

    private void analisa(AnalisadorLexico a, String entrada, String... esperado) {
        List<String> obtido;
        try {
            obtido = formatar(a.analisar(entrada));
        } catch (RuntimeException ex) {
            executados++;
            falhas.add(visivel(entrada) + "\n    exceção: " + ex);
            return;
        }
        verifica(visivel(entrada), Arrays.asList(esperado), obtido);
    }

    private void simula(String palavra, String esperado) {
        verifica("simular " + visivel(palavra), esperado, afd.simular(palavra));
    }

    // Verifica o código de saída e se a saída (out + err) contém o trecho.
    private void executa(int codigo, String trecho, String... args) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        int obtido;
        try (PrintStream ps = new PrintStream(saida, true, "UTF-8")) {
            obtido = Principal.executar(args, ps, ps);
        }
        String texto = new String(saida.toByteArray(), StandardCharsets.UTF_8);
        String caso = "executar " + Arrays.toString(args);
        executados++;
        if (obtido != codigo || !texto.contains(trecho)) {
            falhas.add(caso + "\n    esperado: código " + codigo + ", saída com \"" + trecho + "\""
                    + "\n    obtido:   código " + obtido + ", saída:\n" + texto);
        }
    }

    private void verifica(String caso, Object esperado, Object obtido) {
        executados++;
        if (!esperado.equals(obtido)) {
            falhas.add(caso + "\n    esperado: " + esperado + "\n    obtido:   " + obtido);
        }
    }

    private void relatar() {
        for (String falha : falhas) {
            System.out.println("FALHOU " + falha);
        }
        System.out.println((executados - falhas.size()) + "/" + executados + " casos passaram");
        if (!falhas.isEmpty()) {
            System.exit(1);
        }
    }

    private static List<String> formatar(List<Token> tokens) {
        List<String> r = new ArrayList<>();
        for (Token t : tokens) {
            r.add(t.getTipo() + ":" + t.getLexema() + "@" + t.getLinha() + ":" + t.getColuna());
        }
        return r;
    }

    private static String visivel(String s) {
        return "\"" + s.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t") + "\"";
    }
}
