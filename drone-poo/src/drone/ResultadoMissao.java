package drone;

/** Como a missão terminou. */
public enum ResultadoMissao {
    CONCLUIDA("Missão concluída"),
    RECUSADA("Missão recusada: o drone não decolou"),
    INTERROMPIDA("Missão interrompida durante o voo");

    private final String descricao;

    ResultadoMissao(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
