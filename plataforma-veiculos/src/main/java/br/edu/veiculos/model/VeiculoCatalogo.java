package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Carro à venda na plataforma, cadastrado pelo gestor.
 *
 * <p>Regras aplicadas aqui (RN06): preço maior que zero, quilometragem maior ou igual a zero,
 * ano do modelo não anterior ao de fabricação e no máximo igual ao ano atual + 1.</p>
 *
 * <p>Dinheiro usa {@link BigDecimal} (nunca {@code double}) para evitar erros de arredondamento.</p>
 *
 * <p><b>Fica para depois:</b> a unicidade da placa (RN08), que exige consultar os demais veículos,
 * e as transições de status DISPONIVEL, RESERVADO e VENDIDO com o prazo de reserva (RN29 a RN31).
 * Hoje o veículo nasce DISPONIVEL e sem data de reserva.</p>
 */
public class VeiculoCatalogo {

    private final Modelo modelo;
    private final int anoFabricacao;
    private final int anoModelo;
    private String cor;
    private int quilometragem;
    private String combustivel;
    private String cambio;
    private BigDecimal preco;
    private String descricao;
    private String fotoUrl;
    private final String placa;
    private StatusVeiculoCatalogo status;
    private LocalDateTime reservadoAte;

    /**
     * Descrição e URL da foto são opcionais (podem ser {@code null}); os demais dados são obrigatórios.
     */
    public VeiculoCatalogo(Modelo modelo,
                           int anoFabricacao,
                           int anoModelo,
                           String cor,
                           int quilometragem,
                           String combustivel,
                           String cambio,
                           BigDecimal preco,
                           String descricao,
                           String fotoUrl,
                           String placa) {
        this.modelo = Validacao.objetoObrigatorio(modelo, "modelo");
        Validacao.anoModeloNaoAnteriorAoDeFabricacao(anoFabricacao, anoModelo);
        this.anoFabricacao = anoFabricacao;
        this.anoModelo = Validacao.anoModelo(anoModelo);
        this.cor = Validacao.textoObrigatorio(cor, "cor");
        this.quilometragem = Validacao.quilometragem(quilometragem);
        this.combustivel = Validacao.textoObrigatorio(combustivel, "combustível");
        this.cambio = Validacao.textoObrigatorio(cambio, "câmbio");
        this.preco = Validacao.preco(preco);
        this.descricao = Validacao.textoOpcional(descricao);
        this.fotoUrl = Validacao.textoOpcional(fotoUrl);
        this.placa = Validacao.placa(placa);
        this.status = StatusVeiculoCatalogo.DISPONIVEL;
        this.reservadoAte = null;
    }

    public Modelo getModelo() {
        return modelo;
    }

    public int getAnoFabricacao() {
        return anoFabricacao;
    }

    public int getAnoModelo() {
        return anoModelo;
    }

    public String getCor() {
        return cor;
    }

    public int getQuilometragem() {
        return quilometragem;
    }

    public String getCombustivel() {
        return combustivel;
    }

    public String getCambio() {
        return cambio;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    /** Pode ser {@code null}, pois a descrição é opcional. */
    public String getDescricao() {
        return descricao;
    }

    /** Pode ser {@code null}, pois a foto é opcional. */
    public String getFotoUrl() {
        return fotoUrl;
    }

    public String getPlaca() {
        return placa;
    }

    public StatusVeiculoCatalogo getStatus() {
        return status;
    }

    /** Fim da reserva; é {@code null} enquanto o veículo não estiver reservado. */
    public LocalDateTime getReservadoAte() {
        return reservadoAte;
    }

    /**
     * Único caminho para mudar o preço, e ele passa pela mesma validação do construtor:
     * assim é impossível deixar o objeto num estado inválido depois de criado.
     */
    public void alterarPreco(BigDecimal novoPreco) {
        this.preco = Validacao.preco(novoPreco);
    }
}
