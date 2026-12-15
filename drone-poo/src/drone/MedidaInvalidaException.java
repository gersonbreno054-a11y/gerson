package drone;

import java.util.Collections;
import java.util.List;

/**
 * As dimensões informadas não servem para o percurso.
 *
 * <p>Guarda uma mensagem por medida errada, para o programa dizer
 * exatamente qual valor precisa ser corrigido.</p>
 */
@SuppressWarnings("serial")
public class MedidaInvalidaException extends Exception {

    private final List<String> problemas;

    public MedidaInvalidaException(List<String> problemas) {
        super(String.join(" ", problemas));
        this.problemas = List.copyOf(problemas);
    }

    public List<String> problemas() {
        return Collections.unmodifiableList(problemas);
    }
}
