package drone;

import java.util.Optional;

/** Avança em linha reta. O SDK do Tello aceita de 20 a 500 cm. */
public final class Avancar extends AcaoDeVoo {

    public static final int MINIMO_CM = 20;
    public static final int MAXIMO_CM = 500;

    private final int cm;

    /** @throws IllegalArgumentException se a distância estiver fora de 20 a 500 cm */
    public Avancar(int cm) {
        Optional<String> erro = verificar("distância", cm);
        if (erro.isPresent()) {
            throw new IllegalArgumentException(erro.get());
        }
        this.cm = cm;
    }

    /**
     * Confere uma medida sem lançar exceção. Devolve a mensagem de erro,
     * com o nome da medida, ou vazio se estiver correta.
     */
    public static Optional<String> verificar(String nomeDaMedida, int cm) {
        if (cm < MINIMO_CM || cm > MAXIMO_CM) {
            return Optional.of(nomeDaMedida + " inválido(a) (" + cm + " cm): informe um valor entre "
                    + MINIMO_CM + " e " + MAXIMO_CM + " cm.");
        }
        return Optional.empty();
    }

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.avancar(cm);
    }

    @Override
    public String nome() {
        return "Avançar";
    }

    @Override
    public String parametro() {
        return cm + " cm";
    }

    @Override
    public int distanciaPlanejada() {
        return cm;
    }
}
