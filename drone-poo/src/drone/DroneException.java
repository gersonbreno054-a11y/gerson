package drone;

/**
 * Raiz das falhas de um comando enviado ao drone.
 *
 * <p>Cada subclasse informa a própria {@link #situacao()}, que vai para o
 * relatório. Assim a missão registra o resultado sem precisar identificar o
 * tipo da exceção com if/else.</p>
 */
@SuppressWarnings("serial")
public abstract class DroneException extends Exception {

    protected DroneException(String mensagem) {
        super(mensagem);
    }

    /** Rótulo curto usado no relatório, por exemplo "NÃO CONFIRMADA". */
    public abstract String situacao();
}
