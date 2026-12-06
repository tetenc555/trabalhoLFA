// Par <Tipo, Lexema> e a posição do primeiro caractere do lexema na entrada.
// Linha e coluna começam em 1; cada caractere (inclusive tab) ocupa uma coluna.
public final class Token {

    private final TipoToken tipo;
    private final String lexema;
    private final int linha;
    private final int coluna;

    public Token(TipoToken tipo, String lexema, int linha, int coluna) {
        if (linha < 1 || coluna < 1) {
            throw new IllegalArgumentException("Posição inválida: " + linha + ":" + coluna);
        }
        this.tipo = tipo;
        this.lexema = lexema;
        this.linha = linha;
        this.coluna = coluna;
    }

    public TipoToken getTipo() {
        return tipo;
    }

    public String getLexema() {
        return lexema;
    }

    public int getLinha() {
        return linha;
    }

    public int getColuna() {
        return coluna;
    }

    @Override
    public String toString() {
        return "<" + tipo + ", " + lexema + ">";
    }
}
