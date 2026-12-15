package drone;

/** Gira no sentido horário. */
public final class GirarDireita extends AcaoDeVoo {

    private final int graus;

    /** @throws IllegalArgumentException se os graus não estiverem entre 1 e 360 */
    public GirarDireita(int graus) {
        if (graus < 1 || graus > 360) {
            throw new IllegalArgumentException("Giro inválido (" + graus + "°): informe de 1 a 360 graus.");
        }
        this.graus = graus;
    }

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.girarDireita(graus);
    }

    @Override
    public String nome() {
        return "Girar à direita";
    }

    @Override
    public String parametro() {
        return graus + "°";
    }
}
