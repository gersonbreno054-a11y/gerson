package drone;

/**
 * Drone de mentira: mantém posição, orientação, bateria e estado de voo.
 *
 * <p>Convenção: a origem é (0, 0), a orientação 0° aponta para +y e cada giro à
 * direita soma graus no sentido horário. Todo o estado é privado: só muda
 * pelos comandos da interface {@link Drone}.</p>
 */
public class DroneSimulado implements Drone {

    private final int bateria;

    private boolean conectado;
    private boolean voando;
    private int x;
    private int y;
    private int orientacao;
    private int distanciaPercorrida;
    private int avancosRecebidos;

    // Configuração de falhas para os testes
    private int avancoSemResposta;          // 0 = nenhum
    private boolean avancoSemRespostaExecuta;
    private boolean pousoSemResposta;

    /** @throws IllegalArgumentException se a bateria não estiver entre 0 e 100 */
    public DroneSimulado(int bateriaInicial) {
        if (bateriaInicial < 0 || bateriaInicial > 100) {
            throw new IllegalArgumentException("Bateria deve estar entre 0 e 100: " + bateriaInicial);
        }
        this.bateria = bateriaInicial;
    }

    /**
     * O avanço de número {@code numero} (1 = primeiro) fica sem resposta.
     *
     * @param movimentoExecutado true: o drone se move mas a confirmação se perde;
     *                           false: o comando se perde e o drone não se move
     */
    public void simularFalhaNoAvanco(int numero, boolean movimentoExecutado) {
        if (numero < 1) {
            throw new IllegalArgumentException("O número do avanço começa em 1.");
        }
        this.avancoSemResposta = numero;
        this.avancoSemRespostaExecuta = movimentoExecutado;
    }

    /** O comando de pouso não será confirmado (e o drone continua no ar). */
    public void simularPousoSemResposta() {
        this.pousoSemResposta = true;
    }

    @Override
    public void conectar() {
        conectado = true;
    }

    @Override
    public int consultarBateria() throws DroneException {
        exigirConectado();
        return bateria;
    }

    @Override
    public void decolar() throws DroneException {
        exigirConectado();
        if (voando) {
            throw new ComandoRecusadoException("o drone já está no ar");
        }
        voando = true;
    }

    @Override
    public void avancar(int cm) throws DroneException {
        exigirVoando();
        if (cm < Avancar.MINIMO_CM || cm > Avancar.MAXIMO_CM) {
            throw new ComandoRecusadoException("distância fora de 20 a 500 cm: " + cm);
        }
        avancosRecebidos++;
        boolean semResposta = avancosRecebidos == avancoSemResposta;
        if (!semResposta || avancoSemRespostaExecuta) {
            mover(cm);
        }
        if (semResposta) {
            throw new ComunicacaoException("sem resposta ao comando \"forward " + cm + "\" (avanço " + avancosRecebidos
                    + "); o comando pode ter sido perdido ou executado sem confirmação");
        }
    }

    @Override
    public void girarDireita(int graus) throws DroneException {
        exigirVoando();
        orientacao = (orientacao + graus) % 360;
    }

    @Override
    public void pousar() throws DroneException {
        if (pousoSemResposta) {
            throw new ComunicacaoException("sem resposta ao comando \"land\"");
        }
        exigirVoando();
        voando = false;
    }

    private void mover(int cm) {
        double radianos = Math.toRadians(orientacao);
        x += (int) Math.round(cm * Math.sin(radianos));
        y += (int) Math.round(cm * Math.cos(radianos));
        distanciaPercorrida += cm;
    }

    private void exigirConectado() throws ComandoRecusadoException {
        if (!conectado) {
            throw new ComandoRecusadoException("modo SDK não ativado: envie conectar() primeiro");
        }
    }

    private void exigirVoando() throws ComandoRecusadoException {
        exigirConectado();
        if (!voando) {
            throw new ComandoRecusadoException("o drone está no solo");
        }
    }

    // Consultas usadas pelos testes e pelo resumo final (somente leitura)
    public int x() { return x; }
    public int y() { return y; }
    public int orientacao() { return orientacao; }
    public boolean voando() { return voando; }
    public int distanciaPercorrida() { return distanciaPercorrida; }
    public int bateria() { return bateria; }

    @Override
    public String resumoDoEstado() {
        return "posição (" + x + ", " + y + ") cm, orientação " + orientacao + "°, "
                + (voando ? "no ar" : "no solo") + ", " + distanciaPercorrida + " cm percorridos, bateria "
                + bateria + "%";
    }
}
