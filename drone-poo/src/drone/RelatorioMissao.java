package drone;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Histórico fiel da missão: horário, ação, parâmetro e resultado.
 * No final, grava tudo em um arquivo .csv (separador ";", UTF-8).
 */
public class RelatorioMissao {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /** Uma linha do relatório. Imutável. */
    public record Registro(LocalDateTime horario, String acao, String parametro, String resultado) {
        public String comoLinha() {
            return HORA.format(horario) + " | " + acao + " | " + parametro + " | " + resultado;
        }
    }

    private final List<Registro> registros = new ArrayList<>();

    public void registrar(String acao, String parametro, String resultado) {
        registros.add(new Registro(LocalDateTime.now(), acao, parametro, resultado));
    }

    /** Visão somente leitura: ninguém de fora altera o histórico. */
    public List<Registro> registros() {
        return Collections.unmodifiableList(registros);
    }

    /** Verdadeiro se algum resultado contém o texto (usado nos testes). */
    public boolean contemResultado(String trecho) {
        return registros.stream().anyMatch(r -> r.resultado().contains(trecho));
    }

    public void imprimir() {
        System.out.println("----- RELATÓRIO DA MISSÃO -----");
        registros.forEach(r -> System.out.println(r.comoLinha()));
        System.out.println("-------------------------------");
    }

    /** Grava o relatório em CSV, criando as pastas necessárias. */
    public void salvar(Path arquivo) throws IOException {
        if (arquivo.getParent() != null) {
            Files.createDirectories(arquivo.getParent());
        }
        List<String> linhas = new ArrayList<>();
        linhas.add("horario;acao;parametro;resultado");
        for (Registro r : registros) {
            linhas.add(String.join(";", HORA.format(r.horario()), limpar(r.acao()),
                    limpar(r.parametro()), limpar(r.resultado())));
        }
        Files.write(arquivo, linhas, StandardCharsets.UTF_8);
    }

    private static String limpar(String texto) {
        return texto.replace(';', ',').replace('\n', ' ');
    }
}
