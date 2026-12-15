package drone;

/**
 * Um passo do percurso. Cada subclasse sabe executar a si mesma sobre
 * qualquer {@link Drone}.
 *
 * <p>A {@link Missao} só chama {@code acao.executar(drone)}: não existe if
 * ou switch para descobrir qual é a ação.</p>
 */
public abstract class AcaoDeVoo {

    /** Executa a ação. Lança {@link DroneException} se o drone não confirmar. */
    public abstract void executar(Drone drone) throws DroneException;

    /** Nome da ação, como aparece no relatório. */
    public abstract String nome();

    /** Parâmetro legível ("100 cm", "90°") ou "-" quando não há. */
    public String parametro() {
        return "-";
    }

    /** Distância que esta ação percorre, em cm. Só o avanço sobrescreve. */
    public int distanciaPlanejada() {
        return 0;
    }

    /** Verdadeiro para a ação de pouso (a missão usa isso ao tratar falhas). */
    public boolean ehPouso() {
        return false;
    }

    /** Texto para mostrar o plano ao operador. */
    public String descricao() {
        String p = parametro();
        return "-".equals(p) ? nome() : nome() + " " + p;
    }

    @Override
    public String toString() {
        return descricao();
    }
}
