package drone;

/**
 * Contrato de qualquer drone que a missão sabe conduzir.
 *
 * <p>A missão e as ações de voo dependem apenas desta interface, nunca de
 * {@link DroneTello} ou {@link DroneSimulado}. É isso que permite trocar o
 * drone (polimorfismo) sem alterar o código que descreve o percurso.</p>
 *
 * <p>Toda operação lança {@link DroneException} quando o drone não confirma o
 * comando ({@link ComunicacaoException}) ou o recusa ({@link ComandoRecusadoException}).</p>
 */
public interface Drone extends AutoCloseable {

    /** Ativa o modo SDK (comando "command" no Tello). */
    void conectar() throws DroneException;

    /** Devolve a bateria em porcentagem (0 a 100). */
    int consultarBateria() throws DroneException;

    void decolar() throws DroneException;

    /** Avança em linha reta, em centímetros. */
    void avancar(int cm) throws DroneException;

    /** Gira no sentido horário, em graus. */
    void girarDireita(int graus) throws DroneException;

    void pousar() throws DroneException;

    /** Texto opcional com o estado final do drone (útil no simulador). */
    default String resumoDoEstado() {
        return "";
    }

    /** Libera recursos (por exemplo, o socket UDP do Tello). */
    @Override
    default void close() {
        // nada a liberar por padrão
    }
}
