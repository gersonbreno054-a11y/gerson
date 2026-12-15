package drone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Conhece o percurso: guarda uma {@code List<AcaoDeVoo>}, preserva a ordem e
 * executa cada ação sobre o drone escolhido.
 *
 * <p>Não sabe se o drone é simulado ou real e não sabe quais são as classes
 * das ações: só chama {@code acao.executar(drone)}.</p>
 */
public class Missao {

    /** Regra didática do projeto: bateria mínima para iniciar a missão. */
    public static final int BATERIA_MINIMA = 30;

    private final List<AcaoDeVoo> acoes = new ArrayList<>();

    public void adicionar(AcaoDeVoo acao) {
        acoes.add(Objects.requireNonNull(acao, "acao"));
    }

    /** Visão somente leitura, na ordem de execução. */
    public List<AcaoDeVoo> acoes() {
        return Collections.unmodifiableList(acoes);
    }

    /**
     * Monta a missão do retângulo: decolar, percorrer os quatro lados
     * (avançar + girar 90° à direita, duas vezes) e pousar.
     * Valida os dois lados ANTES de criar qualquer ação.
     *
     * @throws MedidaInvalidaException dizendo qual medida precisa ser corrigida
     */
    public static Missao retangulo(int comprimentoCm, int larguraCm) throws MedidaInvalidaException {
        List<String> problemas = new ArrayList<>();
        Avancar.verificar("Comprimento", comprimentoCm).ifPresent(problemas::add);
        Avancar.verificar("Largura", larguraCm).ifPresent(problemas::add);
        if (!problemas.isEmpty()) {
            throw new MedidaInvalidaException(problemas);
        }

        Missao missao = new Missao();
        missao.adicionar(new Decolar());
        for (int metade = 0; metade < 2; metade++) {
            missao.adicionar(new Avancar(comprimentoCm));
            missao.adicionar(new GirarDireita(90));
            missao.adicionar(new Avancar(larguraCm));
            missao.adicionar(new GirarDireita(90));
        }
        missao.adicionar(new Pousar());
        return missao;
    }

    /** Soma das distâncias planejadas, em cm (100 x 60 resulta em 320). */
    public int distanciaPlanejada() {
        return acoes.stream().mapToInt(AcaoDeVoo::distanciaPlanejada).sum();
    }

    /** Sequência planejada, para mostrar ao operador antes da decolagem. */
    public List<String> descreverPlano() {
        List<String> linhas = new ArrayList<>();
        linhas.add("Preparação: conectar, consultar a bateria (mínimo " + BATERIA_MINIMA
                + "%) e verificar se a missão pode começar");
        for (int i = 0; i < acoes.size(); i++) {
            linhas.add(String.format("%2d. %s", i + 1, acoes.get(i).descricao()));
        }
        linhas.add("Encerramento: salvar o relatório (distância total planejada: "
                + distanciaPlanejada() + " cm)");
        return linhas;
    }

    /**
     * Prepara o drone e executa as ações em ordem, registrando tudo.
     *
     * <ul>
     *   <li>Bateria abaixo do mínimo ou falha na preparação: {@code RECUSADA}, sem decolar.</li>
     *   <li>Falha em uma ação: registra o resultado, NÃO repete a ação, interrompe o
     *       percurso e tenta pousar. O resultado do pouso também é registrado.</li>
     * </ul>
     */
    public ResultadoMissao executar(Drone drone, RelatorioMissao relatorio) {
        if (!preparar(drone, relatorio)) {
            return ResultadoMissao.RECUSADA;
        }
        for (AcaoDeVoo acao : acoes) {
            try {
                acao.executar(drone);
                relatorio.registrar(acao.nome(), acao.parametro(), "confirmada");
            } catch (DroneException falha) {
                relatorio.registrar(acao.nome(), acao.parametro(), falha.situacao() + ": " + falha.getMessage());
                relatorio.registrar("Percurso", "-", "interrompido; a ação não será repetida automaticamente");
                tentarPousar(drone, relatorio, acao);
                return ResultadoMissao.INTERROMPIDA;
            }
        }
        return ResultadoMissao.CONCLUIDA;
    }

    private boolean preparar(Drone drone, RelatorioMissao relatorio) {
        try {
            drone.conectar();
            relatorio.registrar("Conectar", "-", "confirmada (modo SDK ativo)");

            int bateria = drone.consultarBateria();
            relatorio.registrar("Consultar bateria", "-", bateria + "%");

            if (bateria < BATERIA_MINIMA) {
                relatorio.registrar("Verificar missão", "mínimo " + BATERIA_MINIMA + "%",
                        "RECUSADA: bateria em " + bateria + "% está abaixo do mínimo de "
                                + BATERIA_MINIMA + "%");
                return false;
            }
            relatorio.registrar("Verificar missão", "mínimo " + BATERIA_MINIMA + "%",
                    "autorizada com " + bateria + "% de bateria");
            return true;
        } catch (DroneException falha) {
            relatorio.registrar("Preparação", "-", "RECUSADA: " + falha.situacao() + ": " + falha.getMessage());
            return false;
        }
    }

    /** Uma única tentativa de pouso após a falha, sem repetir o comando que falhou. */
    private void tentarPousar(Drone drone, RelatorioMissao relatorio, AcaoDeVoo acaoQueFalhou) {
        if (acaoQueFalhou.ehPouso()) {
            relatorio.registrar("Pouso", "-", "NÃO CONFIRMADO: o próprio pouso não foi confirmado");
            return;
        }
        try {
            new Pousar().executar(drone);
            relatorio.registrar("Pousar (após falha)", "-", "pouso confirmado");
        } catch (DroneException falha) {
            relatorio.registrar("Pousar (após falha)", "-", "pouso NÃO CONFIRMADO: " + falha.getMessage());
        }
    }
}
