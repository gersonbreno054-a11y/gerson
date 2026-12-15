package drone;

public final class Decolar extends AcaoDeVoo {

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.decolar();
    }

    @Override
    public String nome() {
        return "Decolar";
    }
}
