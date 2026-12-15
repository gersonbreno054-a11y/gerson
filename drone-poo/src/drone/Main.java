package drone;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Ponto de entrada. Toda a digitação acontece ANTES da decolagem, porque o
 * Tello pousa sozinho após 15 s sem receber comandos.
 *
 * <p>A escolha entre {@link DroneSimulado} e {@link DroneTello} acontece uma única
 * vez, em {@link #escolherDrone}. Daí em diante só existe a interface {@link Drone}.</p>
 */
public class Main {

    public static void main(String[] args) throws IOException {
        Scanner teclado = new Scanner(System.in);
        RelatorioMissao relatorio = new RelatorioMissao();
        Path arquivo = Path.of("relatorios", "relatorio_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv");

        try {
            System.out.println("=== Missão de inspeção com o drone Tello ===\n");

            // 1) Entradas do operador (todas antes do voo)
            boolean modoReal = perguntarModo(teclado);
            Missao missao = perguntarPercurso(teclado, relatorio);
            Drone drone = escolherDrone(modoReal, teclado);

            // 2) Plano e confirmação antes da decolagem
            System.out.println("\nSequência planejada:");
            missao.descreverPlano().forEach(linha -> System.out.println("  " + linha));
            if (modoReal) {
                System.out.println("\nATENÇÃO: voo real. Área livre, sob supervisão, após validar no simulador.");
            }
            if (!confirmar(teclado, "\nConfirmar e iniciar a missão? (s/n): ")) {
                relatorio.registrar("Confirmação", "-", "cancelada pelo operador antes da decolagem");
                System.out.println("Missão cancelada. O drone não decolou.");
                drone.close();
                return;
            }

            // 3) Execução (sem mais perguntas)
            try (drone) {
                System.out.println("\nExecutando...");
                ResultadoMissao resultado = missao.executar(drone, relatorio);
                System.out.println("\nResultado: " + resultado.descricao());
                String estado = drone.resumoDoEstado();
                if (!estado.isEmpty()) {
                    System.out.println("Estado final do drone: " + estado);
                }
            }
        } catch (NoSuchElementException fimDaEntrada) {
            System.out.println("\nEntrada encerrada. Nada foi enviado ao drone.");
        } finally {
            if (!relatorio.registros().isEmpty()) {
                relatorio.imprimir();
                relatorio.salvar(arquivo);
                System.out.println("Relatório gravado em: " + arquivo.toAbsolutePath());
            }
        }
    }

    /** A única decisão entre simulador e drone real. */
    private static Drone escolherDrone(boolean modoReal, Scanner teclado) throws IOException {
        if (modoReal) {
            String ip = perguntarTexto(teclado, "IP do Tello [" + DroneTello.ENDERECO_PADRAO + "]: ",
                    DroneTello.ENDERECO_PADRAO);
            System.out.println("Conecte o computador ao Wi-Fi do Tello antes de confirmar.");
            return new DroneTello(ip, DroneTello.PORTA_PADRAO, DroneTello.TIMEOUT_PADRAO_MS);
        }
        int bateria = perguntarInteiro(teclado, "Bateria simulada em % [80]: ", 80, 0, 100);
        int avancoComFalha = perguntarInteiro(teclado,
                "Simular falta de resposta em qual avanço? (0 = nenhuma) [0]: ", 0, 0, 4);
        DroneSimulado simulado = new DroneSimulado(bateria);
        if (avancoComFalha > 0) {
            simulado.simularFalhaNoAvanco(avancoComFalha, false);
        }
        return simulado;
    }

    private static boolean perguntarModo(Scanner teclado) {
        while (true) {
            System.out.println("Modo: 1) Simulado   2) Tello real");
            String resposta = perguntarTexto(teclado, "Escolha [1]: ", "1");
            if (resposta.equals("1")) {
                return false;
            }
            if (resposta.equals("2")) {
                return true;
            }
            System.out.println("Digite 1 ou 2.");
        }
    }

    /** Pede as dimensões até serem válidas, apontando qual medida corrigir. */
    private static Missao perguntarPercurso(Scanner teclado, RelatorioMissao relatorio) {
        while (true) {
            int comprimento = perguntarInteiro(teclado, "Comprimento do retângulo (cm): ", null, null, null);
            int largura = perguntarInteiro(teclado, "Largura do retângulo (cm): ", null, null, null);
            try {
                return Missao.retangulo(comprimento, largura);
            } catch (MedidaInvalidaException e) {
                System.out.println("\nNão é possível decolar com estas medidas:");
                for (String problema : e.problemas()) {
                    System.out.println("  - " + problema + " Corrija esta medida.");
                    relatorio.registrar("Validar percurso", comprimento + " x " + largura + " cm",
                            "RECUSADA: " + problema);
                }
                System.out.println();
            }
        }
    }

    private static boolean confirmar(Scanner teclado, String pergunta) {
        System.out.print(pergunta);
        return teclado.nextLine().trim().equalsIgnoreCase("s");
    }

    private static String perguntarTexto(Scanner teclado, String pergunta, String padrao) {
        System.out.print(pergunta);
        String linha = teclado.nextLine().trim();
        return linha.isEmpty() ? padrao : linha;
    }

    private static int perguntarInteiro(Scanner teclado, String pergunta, Integer padrao,
                                        Integer minimo, Integer maximo) {
        while (true) {
            System.out.print(pergunta);
            String linha = teclado.nextLine().trim();
            if (linha.isEmpty() && padrao != null) {
                return padrao;
            }
            try {
                int valor = Integer.parseInt(linha);
                if ((minimo == null || valor >= minimo) && (maximo == null || valor <= maximo)) {
                    return valor;
                }
                System.out.println("Informe um valor entre " + minimo + " e " + maximo + ".");
            } catch (NumberFormatException e) {
                System.out.println("Digite um número inteiro.");
            }
        }
    }
}
