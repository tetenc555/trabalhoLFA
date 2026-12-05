package afds;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class ConjuntoEstados {
    private final Set<Estado> estados;

    public ConjuntoEstados(Set<Estado> estados) {
        this.estados = Collections.unmodifiableSet(new HashSet<>(estados));
    }

    public boolean pertence(Estado estado) {
        return estados.contains(estado);
    }

    @Override
    public String toString() {
        return estados.toString();
    }
}
