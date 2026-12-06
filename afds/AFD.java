package afds;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public final class AFD {
    private final Map<String, Estado> estados = new HashMap<>();
    private final Map<Transicao, Estado> transicoes = new HashMap<>();
    // Estado final -> tipo do token que ele reconhece (atributo "token" no XML).
    private final Map<Estado, String> estadosFinais = new HashMap<>();
    private Estado estadoInicial;

    public void ler(String arquivo) throws IOException, ParserConfigurationException, SAXException {
        estados.clear();
        transicoes.clear();
        estadosFinais.clear();
        estadoInicial = null;

        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        fabrica.setFeature("http://xml.org/sax/features/external-general-entities", false);
        fabrica.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        fabrica.setXIncludeAware(false);
        fabrica.setExpandEntityReferences(false);

        Element raiz = fabrica.newDocumentBuilder().parse(Path.of(arquivo).toFile())
                .getDocumentElement();
        carregarEstados(raiz);
        carregarEstadoInicial(raiz);
        carregarEstadosFinais(raiz);
        carregarTransicoes(raiz);
    }

    public Estado getEstadoInicial() {
        return estadoInicial;
    }

    public ConjuntoEstados getEstadosFinais() {
        return new ConjuntoEstados(estadosFinais.keySet());
    }

    // Tipo do token reconhecido por um estado final; null se o estado não é final.
    public String getToken(Estado estadoFinal) {
        return estadosFinais.get(estadoFinal);
    }

    // Simulação do AFD (Aula 04):
    //   s := s0; c := próximo();
    //   enquanto c != eof faça s := movimento(s, c); c := próximo();
    //   se s estiver em F então "sim" senão "não"
    // movimento(s, c) é p(s, c), que devolve null (estado inválido) quando
    // a transição não é definida; p(null, c) continua inválido até o fim.
    public String simular(String palavra) {
        Estado s = estadoInicial;
        for (char c : palavra.toCharArray()) {
            s = p(s, new Simbolo(c));
        }
        return s != null && estadosFinais.containsKey(s) ? "sim" : "não";
    }

    public Estado p(Estado origem, Simbolo simbolo) {
        if (origem == null || simbolo == null) {
            return null;
        }
        return transicoes.get(new Transicao(origem, simbolo.getValor()));
    }

    private void carregarEstados(Element raiz) throws IOException {
        NodeList nos = raiz.getElementsByTagName("estados");
        if (nos.getLength() == 0) {
            throw new IOException("O XML não define estados");
        }
        NodeList elementos = ((Element) nos.item(0)).getElementsByTagName("elemento");
        for (int i = 0; i < elementos.getLength(); i++) {
            Element elemento = (Element) elementos.item(i);
            estados.put(elemento.getAttribute("valor"), new Estado(elemento.getAttribute("valor")));
        }
    }

    private void carregarEstadoInicial(Element raiz) throws IOException {
        NodeList nos = raiz.getElementsByTagName("estadoInicial");
        if (nos.getLength() == 0) {
            throw new IOException("O XML não define estado inicial");
        }
        String valor = ((Element) nos.item(0)).getAttribute("valor");
        estadoInicial = estados.get(valor);
        if (estadoInicial == null) {
            throw new IOException("Estado inicial não declarado: " + valor);
        }
    }

    private void carregarEstadosFinais(Element raiz) throws IOException {
        NodeList nos = raiz.getElementsByTagName("estadosFinais");
        if (nos.getLength() == 0) {
            throw new IOException("O XML não define estados finais");
        }
        NodeList elementos = ((Element) nos.item(0)).getElementsByTagName("elemento");
        for (int i = 0; i < elementos.getLength(); i++) {
            Element elemento = (Element) elementos.item(i);
            String valor = elemento.getAttribute("valor");
            Estado estado = estados.get(valor);
            if (estado == null) {
                throw new IOException("Estado final não declarado: " + valor);
            }
            String token = elemento.getAttribute("token");
            if (token.isEmpty()) {
                throw new IOException("Estado final sem atributo token: " + valor);
            }
            estadosFinais.put(estado, token);
        }
    }

    private void carregarTransicoes(Element raiz) throws IOException {
        NodeList nos = raiz.getElementsByTagName("funcaoPrograma");
        if (nos.getLength() == 0) {
            throw new IOException("O XML não define função de transição");
        }
        NodeList elementos = ((Element) nos.item(0)).getElementsByTagName("elemento");
        for (int i = 0; i < elementos.getLength(); i++) {
            Element elemento = (Element) elementos.item(i);
            String origem = elemento.getAttribute("origem");
            String destino = elemento.getAttribute("destino");
            String simbolo = decodificarSimbolo(elemento.getAttribute("simbolo"));
            Estado estadoOrigem = estados.get(origem);
            Estado estadoDestino = estados.get(destino);
            if (estadoOrigem == null || estadoDestino == null) {
                throw new IOException("Transição referencia estado não declarado: "
                        + origem + " -> " + destino);
            }
            if (simbolo.length() != 1) {
                throw new IOException("Símbolo de transição deve conter um caractere: " + simbolo);
            }
            transicoes.put(new Transicao(estadoOrigem, simbolo.charAt(0)), estadoDestino);
        }
    }

    private String decodificarSimbolo(String valor) {
        switch (valor) {
            case "\\n":
                return "\n";
            case "\\r":
                return "\r";
            case "\\t":
                return "\t";
            default:
                return valor;
        }
    }

    @Override
    public String toString() {
        return "AFD{estadoInicial=" + estadoInicial
                + ", estadosFinais=" + estadosFinais
                + ", transicoes=" + transicoes.size() + "}";
    }

    private static final class Transicao {
        private final Estado origem;
        private final char simbolo;

        private Transicao(Estado origem, char simbolo) {
            this.origem = origem;
            this.simbolo = simbolo;
        }

        @Override
        public boolean equals(Object objeto) {
            if (this == objeto) {
                return true;
            }
            if (!(objeto instanceof Transicao)) {
                return false;
            }
            Transicao outra = (Transicao) objeto;
            return simbolo == outra.simbolo && origem.equals(outra.origem);
        }

        @Override
        public int hashCode() {
            return 31 * origem.hashCode() + simbolo;
        }
    }
}
