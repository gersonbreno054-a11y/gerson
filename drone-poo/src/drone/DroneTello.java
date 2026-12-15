package drone;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Drone real: traduz cada operação em um comando de texto do SDK do Tello (1.3, idêntico no guia SDK 2.0),
 * envia por UDP para 192.168.10.1:8889 e interpreta a resposta.
 *
 * <p>Cada comando espera a resposta antes de o próximo ser enviado. Sem resposta
 * dentro do tempo limite, lança {@link ComunicacaoException}.</p>
 */
public class DroneTello implements Drone {

    public static final String ENDERECO_PADRAO = "192.168.10.1";
    public static final int PORTA_PADRAO = 8889;
    /** Decolar e girar demoram alguns segundos; 10 s evita falso "sem resposta". */
    public static final int TIMEOUT_PADRAO_MS = 10_000;

    private final InetAddress endereco;
    private final int porta;
    private final int timeoutMs;
    private final DatagramSocket socket;

    public DroneTello() throws IOException {
        this(ENDERECO_PADRAO, PORTA_PADRAO, TIMEOUT_PADRAO_MS);
    }

    /** Endereço e porta configuráveis para o drone real ou para um Tello falso de teste. */
    public DroneTello(String endereco, int porta, int timeoutMs) throws IOException {
        this.endereco = InetAddress.getByName(endereco);
        this.porta = porta;
        this.timeoutMs = timeoutMs;
        this.socket = new DatagramSocket();
        this.socket.setSoTimeout(timeoutMs);
    }

    @Override
    public void conectar() throws DroneException {
        exigirOk("command", enviar("command"));
    }

    @Override
    public int consultarBateria() throws DroneException {
        String resposta = enviar("battery?");
        try {
            return Integer.parseInt(resposta);
        } catch (NumberFormatException e) {
            throw new ComandoRecusadoException("resposta inesperada a \"battery?\": \"" + resposta + "\"");
        }
    }

    @Override
    public void decolar() throws DroneException {
        exigirOk("takeoff", enviar("takeoff"));
    }

    @Override
    public void avancar(int cm) throws DroneException {
        String comando = "forward " + cm;
        exigirOk(comando, enviar(comando));
    }

    @Override
    public void girarDireita(int graus) throws DroneException {
        String comando = "cw " + graus;
        exigirOk(comando, enviar(comando));
    }

    @Override
    public void pousar() throws DroneException {
        exigirOk("land", enviar("land"));
    }

    /** Envia o comando por UDP e devolve a resposta (sem espaços nas pontas). */
    private String enviar(String comando) throws ComunicacaoException {
        try {
            descartarRespostasAtrasadas();
            byte[] dados = comando.getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(dados, dados.length, endereco, porta));

            DatagramPacket resposta = new DatagramPacket(new byte[1024], 1024);
            socket.receive(resposta);
            return new String(resposta.getData(), 0, resposta.getLength(), StandardCharsets.UTF_8).trim();
        } catch (SocketTimeoutException e) {
            throw new ComunicacaoException("sem resposta ao comando \"" + comando + "\" em " + timeoutMs
                    + " ms; o comando pode ter sido perdido ou executado sem confirmação");
        } catch (IOException e) {
            throw new ComunicacaoException("falha de rede no comando \"" + comando + "\": " + e.getMessage());
        }
    }

    /** Evita confundir a resposta de um comando com a "ok" atrasada de outro. */
    private void descartarRespostasAtrasadas() throws IOException {
        socket.setSoTimeout(1);
        try {
            DatagramPacket lixo = new DatagramPacket(new byte[1024], 1024);
            while (true) {
                socket.receive(lixo);
            }
        } catch (SocketTimeoutException fim) {
            // nada pendente
        } finally {
            socket.setSoTimeout(timeoutMs);
        }
    }

    private void exigirOk(String comando, String resposta) throws ComandoRecusadoException {
        if (!"ok".equalsIgnoreCase(resposta)) {
            throw new ComandoRecusadoException("resposta \"" + resposta + "\" ao comando \"" + comando + "\"");
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
