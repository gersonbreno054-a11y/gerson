package drone;

/** O drone respondeu, mas recusou o comando (por exemplo, resposta "error"). */
@SuppressWarnings("serial")
public class ComandoRecusadoException extends DroneException {

    public ComandoRecusadoException(String mensagem) {
        super(mensagem);
    }

    @Override
    public String situacao() {
        return "RECUSADA";
    }
}
