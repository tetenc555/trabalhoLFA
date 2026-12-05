package afds;

import java.util.Objects;

public final class Simbolo {
    private final char valor;

    public Simbolo(char valor) {
        this.valor = valor;
    }

    public char getValor() {
        return valor;
    }

    @Override
    public String toString() {
        return Character.toString(valor);
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        if (!(objeto instanceof Simbolo)) {
            return false;
        }
        Simbolo outro = (Simbolo) objeto;
        return valor == outro.valor;
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }
}
