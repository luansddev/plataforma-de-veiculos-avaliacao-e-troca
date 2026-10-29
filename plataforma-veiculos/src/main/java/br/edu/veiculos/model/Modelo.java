package br.edu.veiculos.model;

/**
 * Modelo de carro de uma {@link Marca} (por exemplo, "Corolla" da Toyota).
 *
 * <p>Guarda os dados que valem para todos os carros daquele modelo: categoria, pressão
 * recomendada dos pneus (usada na calibragem) e os identificadores que serão usados para
 * consultar o valor na tabela FIPE nas etapas futuras.</p>
 *
 * <p>Relacionamento: um modelo <b>tem uma</b> marca (associação). A marca é obrigatória e
 * não muda depois da criação, por isso o atributo é {@code final}.</p>
 */
public class Modelo {

    private final Marca marca;
    private String nome;
    private String categoria;
    private final double pressaoDianteiraPsi;
    private final double pressaoTraseiraPsi;
    private final String codigoFipeMarca;
    private final String codigoFipeModelo;
    private boolean ativo;

    public Modelo(Marca marca,
                  String nome,
                  String categoria,
                  double pressaoDianteiraPsi,
                  double pressaoTraseiraPsi,
                  String codigoFipeMarca,
                  String codigoFipeModelo) {
        this.marca = Validacao.objetoObrigatorio(marca, "marca");
        this.nome = Validacao.textoObrigatorio(nome, "nome do modelo");
        this.categoria = Validacao.textoObrigatorio(categoria, "categoria");
        this.pressaoDianteiraPsi = Validacao.positivo(pressaoDianteiraPsi, "pressão dos pneus dianteiros");
        this.pressaoTraseiraPsi = Validacao.positivo(pressaoTraseiraPsi, "pressão dos pneus traseiros");
        this.codigoFipeMarca = Validacao.textoObrigatorio(codigoFipeMarca, "código FIPE da marca");
        this.codigoFipeModelo = Validacao.textoObrigatorio(codigoFipeModelo, "código FIPE do modelo");
        this.ativo = true;
    }

    public Marca getMarca() {
        return marca;
    }

    public String getNome() {
        return nome;
    }

    public String getCategoria() {
        return categoria;
    }

    /** Pressão recomendada para os pneus dianteiros, em psi. */
    public double getPressaoDianteiraPsi() {
        return pressaoDianteiraPsi;
    }

    /** Pressão recomendada para os pneus traseiros, em psi. */
    public double getPressaoTraseiraPsi() {
        return pressaoTraseiraPsi;
    }

    public String getCodigoFipeMarca() {
        return codigoFipeMarca;
    }

    public String getCodigoFipeModelo() {
        return codigoFipeModelo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome do modelo");
    }

    public void alterarCategoria(String novaCategoria) {
        this.categoria = Validacao.textoObrigatorio(novaCategoria, "categoria");
    }

    /** RN07: modelo com veículos vinculados é inativado, nunca excluído. */
    public void inativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }
}
