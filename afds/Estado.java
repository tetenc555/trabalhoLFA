package afds;

import java.util.Objects;

public final class Estado {
    private final String valor;

    public Estado(String valor) {
        this.valor = Objects.requireNonNull(valor, "valor");
    }

    public String getValor() {
        return valor;
    }

    @Override
    public String toString() {
        return valor;
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        if (!(objeto instanceof Estado)) {
            return false;
        }
        Estado outro = (Estado) objeto;
        return valor.equals(outro.valor);
    }

    @Override
    public int hashCode() {
        return valor.hashCode();
    }
}
