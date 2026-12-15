package drone;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tello de mentira: escuta UDP em localhost e responde como o SDK 1.3
 * ("ok" ou o valor da bateria). Serve para testar {@link DroneTello} sem o
 * drone real, inclusive o caso de um comando ficar sem resposta.
 */
class TelloFalso implements AutoCloseable {

    private final DatagramSocket socket;
    private final List<String> comandos = Collections.synchronizedList(new ArrayList<>());
    private volatile int bateria = 75;
    private volatile int avancoSemResposta = 0;
    private int avancosRecebidos = 0;

    TelloFalso() throws IOException {
        socket = new DatagramSocket(0, InetAddress.getLoopbackAddress());
        Thread servidor = new Thread(this::servir, "tello-falso");
        servidor.setDaemon(true);
        servidor.start();
    }

    int porta() {
        return socket.getLocalPort();
    }

    void definirBateria(int valor) {
        bateria = valor;
    }

    void ignorarAvanco(int numero) {
        avancoSemResposta = numero;
    }

    /** Comandos recebidos, na ordem. */
    List<String> comandos() {
        synchronized (comandos) {
            return new ArrayList<>(comandos);
        }
    }

    private void servir() {
        byte[] buffer = new byte[1024];
        while (!socket.isClosed()) {
            try {
                DatagramPacket pedido = new DatagramPacket(buffer, buffer.length);
                socket.receive(pedido);
                String comando = new String(pedido.getData(), 0, pedido.getLength()).trim();
                comandos.add(comando);

                if (comando.startsWith("forward")) {
                    avancosRecebidos++;
                    if (avancosRecebidos == avancoSemResposta) {
                        continue; // não responde
                    }
                }
                String resposta = comando.equals("battery?") ? String.valueOf(bateria) : "ok";
                byte[] dados = resposta.getBytes();
                socket.send(new DatagramPacket(dados, dados.length, pedido.getSocketAddress()));
            } catch (IOException e) {
                return; // socket fechado
            }
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
