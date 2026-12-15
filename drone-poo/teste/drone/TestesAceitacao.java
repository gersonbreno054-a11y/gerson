package drone;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Testes de aceitação do enunciado (seção 4), sem bibliotecas externas.
 * Cada cenário imprime o relatório gerado e grava o CSV em relatorios/testes.
 * Termina com código 1 se algo falhar.
 */
public class TestesAceitacao {

    private static int verificacoes = 0;
    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        missaoValida();
        distanciaInvalida();
        limiteDeBateria();
        falhaDuranteOVoo();
        integracaoUdpComTelloFalso();
        falhaDuranteOVooNoTello();

        System.out.println("\n==============================");
        System.out.println(verificacoes + " verificações, " + falhas + " falha(s)");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ---------- Cenário 1 ----------
    static void missaoValida() throws Exception {
        titulo("Missão válida (80%, 100 x 60 cm)");
        DroneSimulado drone = new DroneSimulado(80);
        Missao missao = Missao.retangulo(100, 60);
        RelatorioMissao relatorio = new RelatorioMissao();

        ResultadoMissao resultado = missao.executar(drone, relatorio);
        mostrar(relatorio, "missao_valida");

        verificar(resultado == ResultadoMissao.CONCLUIDA, "resultado CONCLUIDA");
        verificar(missao.distanciaPlanejada() == 320, "distância planejada = 320 cm");
        verificar(drone.distanciaPercorrida() == 320, "drone percorreu 320 cm");
        verificar(drone.x() == 0 && drone.y() == 0, "retornou à posição inicial (0, 0): (" + drone.x() + ", " + drone.y() + ")");
        verificar(drone.orientacao() == 0, "retornou à orientação inicial (0°): " + drone.orientacao() + "°");
        verificar(!drone.voando(), "terminou no solo");
        verificar(missao.acoes().size() == 10, "10 ações na ordem (decolar, 2 x 4, pousar)");
    }

    // ---------- Cenário 2 ----------
    static void distanciaInvalida() {
        titulo("Distância inválida (lado de 10 cm)");
        try {
            Missao.retangulo(10, 60);
            verificar(false, "deveria recusar comprimento de 10 cm");
        } catch (MedidaInvalidaException e) {
            System.out.println("  mensagem: " + e.getMessage());
            verificar(e.problemas().size() == 1, "apenas uma medida incorreta");
            verificar(e.problemas().get(0).startsWith("Comprimento"), "aponta o COMPRIMENTO para corrigir");
        }

        try {
            Missao.retangulo(100, 10);
            verificar(false, "deveria recusar largura de 10 cm");
        } catch (MedidaInvalidaException e) {
            verificar(e.problemas().size() == 1 && e.problemas().get(0).startsWith("Largura"),
                    "aponta a LARGURA para corrigir");
        }

        try {
            Missao.retangulo(10, 600);
            verificar(false, "deveria recusar as duas medidas");
        } catch (MedidaInvalidaException e) {
            verificar(e.problemas().size() == 2, "aponta as duas medidas quando ambas estão erradas");
        }

        // Sem missão montada não há o que executar: a decolagem fica impedida.
        boolean recusou = false;
        try {
            new Avancar(10);
        } catch (IllegalArgumentException e) {
            recusou = true;
        }
        verificar(recusou, "a própria ação Avancar não aceita 10 cm");
    }

    // ---------- Cenário 3 ----------
    static void limiteDeBateria() throws Exception {
        titulo("Limite de bateria (29% e 30%)");

        DroneSimulado drone29 = new DroneSimulado(29);
        RelatorioMissao rel29 = new RelatorioMissao();
        ResultadoMissao r29 = Missao.retangulo(100, 60).executar(drone29, rel29);
        mostrar(rel29, "bateria_29");
        verificar(r29 == ResultadoMissao.RECUSADA, "29%: missão recusada");
        verificar(rel29.contemResultado("RECUSADA: bateria em 29%"), "29%: motivo aparece no relatório");
        verificar(!drone29.voando() && drone29.distanciaPercorrida() == 0, "29%: o drone não decolou");

        DroneSimulado drone30 = new DroneSimulado(30);
        RelatorioMissao rel30 = new RelatorioMissao();
        ResultadoMissao r30 = Missao.retangulo(100, 60).executar(drone30, rel30);
        mostrar(rel30, "bateria_30");
        verificar(r30 == ResultadoMissao.CONCLUIDA, "30%: missão permitida e concluída");
        verificar(drone30.distanciaPercorrida() == 320, "30%: percorreu 320 cm");
    }

    // ---------- Cenário 4 ----------
    static void falhaDuranteOVoo() throws Exception {
        titulo("Falha durante o voo (segundo avanço sem resposta)");

        DroneSimulado drone = new DroneSimulado(80);
        drone.simularFalhaNoAvanco(2, false);
        RelatorioMissao relatorio = new RelatorioMissao();
        ResultadoMissao resultado = Missao.retangulo(100, 60).executar(drone, relatorio);
        mostrar(relatorio, "falha_no_voo");

        verificar(resultado == ResultadoMissao.INTERROMPIDA, "percurso interrompido");
        verificar(relatorio.contemResultado("NÃO CONFIRMADA"), "segundo avanço registrado como NÃO CONFIRMADA");
        verificar(contar(relatorio, "Avançar") == 2, "não há terceiro avanço: nenhuma repetição automática");
        verificar(drone.distanciaPercorrida() == 100, "o avanço sem resposta não foi repetido (só 100 cm percorridos)");
        verificar(relatorio.contemResultado("pouso confirmado"), "tentou pousar e registrou o pouso confirmado");
        verificar(!drone.voando(), "o drone terminou no solo");

        // Pouso também sem confirmação: o relatório precisa dizer isso.
        DroneSimulado drone2 = new DroneSimulado(80);
        drone2.simularFalhaNoAvanco(2, true);
        drone2.simularPousoSemResposta();
        RelatorioMissao relatorio2 = new RelatorioMissao();
        Missao.retangulo(100, 60).executar(drone2, relatorio2);
        mostrar(relatorio2, "falha_no_voo_pouso_nao_confirmado");
        verificar(relatorio2.contemResultado("pouso NÃO CONFIRMADO"), "registra quando o pouso NÃO foi confirmado");
        verificar(drone2.distanciaPercorrida() == 160,
                "avanço executado sem confirmação ficou no histórico como NÃO CONFIRMADO (o drone andou 160 cm)");
    }

    // ---------- Integração com o SDK (UDP) ----------
    static void integracaoUdpComTelloFalso() throws Exception {
        titulo("DroneTello: comandos do SDK por UDP (Tello falso em localhost)");
        try (TelloFalso falso = new TelloFalso();
             DroneTello tello = new DroneTello("127.0.0.1", falso.porta(), 800)) {
            RelatorioMissao relatorio = new RelatorioMissao();
            ResultadoMissao resultado = Missao.retangulo(100, 60).executar(tello, relatorio);
            mostrar(relatorio, "tello_udp");

            verificar(resultado == ResultadoMissao.CONCLUIDA, "mesma missão concluída com o DroneTello");
            List<String> esperado = List.of("command", "battery?", "takeoff",
                    "forward 100", "cw 90", "forward 60", "cw 90",
                    "forward 100", "cw 90", "forward 60", "cw 90", "land");
            verificar(falso.comandos().equals(esperado), "comandos enviados: " + falso.comandos());
        }

        try (TelloFalso falso = new TelloFalso();
             DroneTello tello = new DroneTello("127.0.0.1", falso.porta(), 800)) {
            falso.definirBateria(29);
            RelatorioMissao relatorio = new RelatorioMissao();
            ResultadoMissao resultado = Missao.retangulo(100, 60).executar(tello, relatorio);
            verificar(resultado == ResultadoMissao.RECUSADA, "Tello com 29%: missão recusada");
            verificar(!falso.comandos().contains("takeoff"), "Tello com 29%: takeoff nunca foi enviado");
        }
    }

    static void falhaDuranteOVooNoTello() throws Exception {
        titulo("DroneTello: segundo \"forward\" sem resposta (timeout)");
        try (TelloFalso falso = new TelloFalso();
             DroneTello tello = new DroneTello("127.0.0.1", falso.porta(), 500)) {
            falso.ignorarAvanco(2);
            RelatorioMissao relatorio = new RelatorioMissao();
            ResultadoMissao resultado = Missao.retangulo(100, 60).executar(tello, relatorio);
            mostrar(relatorio, "tello_falha_no_voo");

            verificar(resultado == ResultadoMissao.INTERROMPIDA, "percurso interrompido");
            verificar(relatorio.contemResultado("NÃO CONFIRMADA"), "avanço registrado como NÃO CONFIRMADA");
            List<String> esperado = List.of("command", "battery?", "takeoff",
                    "forward 100", "cw 90", "forward 60", "land");
            verificar(falso.comandos().equals(esperado),
                    "sem repetir o forward; depois tenta land: " + falso.comandos());
            verificar(relatorio.contemResultado("pouso confirmado"), "pouso confirmado registrado");
        }
    }

    // ---------- utilitários ----------
    private static long contar(RelatorioMissao relatorio, String acao) {
        return relatorio.registros().stream().filter(r -> r.acao().equals(acao)).count();
    }

    private static void mostrar(RelatorioMissao relatorio, String nome) throws IOException {
        relatorio.imprimir();
        Path destino = Path.of("relatorios", "testes", nome + ".csv");
        relatorio.salvar(destino);
        System.out.println("  (relatório salvo em " + destino + ")");
    }

    private static void titulo(String texto) {
        System.out.println("\n### " + texto);
    }

    private static void verificar(boolean condicao, String descricao) {
        verificacoes++;
        if (condicao) {
            System.out.println("  [OK]    " + descricao);
        } else {
            falhas++;
            System.out.println("  [FALHA] " + descricao);
        }
    }
}
