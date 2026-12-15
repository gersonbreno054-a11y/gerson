package drone;

/**
 * O drone não respondeu (ou a conversa falhou).
 *
 * <p>Não dá para saber se o comando se perdeu ou se foi executado e só a
 * confirmação se perdeu. Por isso a missão nunca repete o comando
 * automaticamente: registra "NÃO CONFIRMADA" e interrompe o percurso.</p>
 */
@SuppressWarnings("serial")
public class ComunicacaoException extends DroneException {

    public ComunicacaoException(String mensagem) {
        super(mensagem);
    }

    @Override
    public String situacao() {
        return "NÃO CONFIRMADA";
    }
}
