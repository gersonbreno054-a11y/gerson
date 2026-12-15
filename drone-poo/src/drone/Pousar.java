package drone;

public final class Pousar extends AcaoDeVoo {

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.pousar();
    }

    @Override
    public String nome() {
        return "Pousar";
    }

    @Override
    public boolean ehPouso() {
        return true;
    }
}
