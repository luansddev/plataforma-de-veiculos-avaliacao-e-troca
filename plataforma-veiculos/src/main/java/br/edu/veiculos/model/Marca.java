package br.edu.veiculos.model;

/**
 * Fabricante de veículos (por exemplo, "Toyota"). Agrupa os {@link Modelo}s.
 *
 * <p>RN07: marca que já tem veículos vinculados não pode ser excluída, só inativada.
 * Por isso a classe oferece {@link #inativar()}; a decisão de quando inativar (e a
 * verificação de vínculos) ficará para a camada de serviço.</p>
 */
public class Marca {

    private String nome;
    private boolean ativa;

    public Marca(String nome) {
        this.nome = Validacao.textoObrigatorio(nome, "nome da marca");
        this.ativa = true;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome da marca");
    }

    public void inativar() {
        this.ativa = false;
    }

    public void ativar() {
        this.ativa = true;
    }
}
