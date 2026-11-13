package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Carro à venda na plataforma, cadastrado pelo gestor.
 *
 * <p>
 * Relacionamento N:1 com {@link Modelo}: vários veículos do catálogo podem ser
 * de um mesmo modelo.
 * </p>
 * <p>
 * Regras aplicadas (RN06): preço maior que zero, quilometragem maior ou igual a
 * zero,
 * ano do modelo não anterior ao de fabricação e no máximo igual ao ano atual +
 * 1.
 * </p>
 * <p>
 * RN08: a placa é normalizada em maiúsculas e sua unicidade global é verificada
 * pelo {@code VeiculoCatalogoService}.
 * </p>
 */
@Entity
@Table(name = "veiculos_catalogo")
public class VeiculoCatalogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false)
    private Modelo modelo;

    @Column(name = "ano_fabricacao", nullable = false)
    private int anoFabricacao;

    @Column(name = "ano_modelo", nullable = false)
    private int anoModelo;

    @Column(nullable = false)
    private String cor;

    @Column(name = "km", nullable = false)
    private int quilometragem;

    @Column(nullable = false)
    private String combustivel;

    @Column(nullable = false)
    private String cambio;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "foto_url")
    private String fotoUrl;

    @Column(nullable = false, unique = true)
    private String placa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVeiculoCatalogo status;

    @Column(name = "reservado_ate")
    private LocalDateTime reservadoAte;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected VeiculoCatalogo() {
    }

    /**
     * Descrição e URL da foto são opcionais (podem ser {@code null}); os demais
     * dados são obrigatórios.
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
        LocalDateTime agora = LocalDateTime.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    @PrePersist
    protected void aoPersistir() {
        LocalDateTime agora = LocalDateTime.now();
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        this.atualizadoEm = agora;
    }

    @PreUpdate
    protected void aoAtualizar() {
        this.atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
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

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void alterarModelo(Modelo novoModelo) {
        this.modelo = Validacao.objetoObrigatorio(novoModelo, "modelo");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarAnos(int novoAnoFabricacao, int novoAnoModelo) {
        Validacao.anoModeloNaoAnteriorAoDeFabricacao(novoAnoFabricacao, novoAnoModelo);
        int anoModeloValidado = Validacao.anoModelo(novoAnoModelo);
        this.anoFabricacao = novoAnoFabricacao;
        this.anoModelo = anoModeloValidado;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCor(String novaCor) {
        this.cor = Validacao.textoObrigatorio(novaCor, "cor");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarQuilometragem(int novaQuilometragem) {
        this.quilometragem = Validacao.quilometragem(novaQuilometragem);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCombustivel(String novoCombustivel) {
        this.combustivel = Validacao.textoObrigatorio(novoCombustivel, "combustível");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCambio(String novoCambio) {
        this.cambio = Validacao.textoObrigatorio(novoCambio, "câmbio");
        this.atualizadoEm = LocalDateTime.now();
    }

    /**
     * Único caminho para mudar o preço, e ele passa pela mesma validação do
     * construtor:
     * assim é impossível deixar o objeto num estado inválido depois de criado.
     */
    public void alterarPreco(BigDecimal novoPreco) {
        this.preco = Validacao.preco(novoPreco);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarDescricao(String novaDescricao) {
        this.descricao = Validacao.textoOpcional(novaDescricao);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarFotoUrl(String novaFotoUrl) {
        this.fotoUrl = Validacao.textoOpcional(novaFotoUrl);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarPlaca(String novaPlaca) {
        this.placa = Validacao.placa(novaPlaca);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarStatus(StatusVeiculoCatalogo novoStatus) {
        this.status = Validacao.objetoObrigatorio(novoStatus, "status");
        if (novoStatus != StatusVeiculoCatalogo.RESERVADO) {
            this.reservadoAte = null;
        }
        this.atualizadoEm = LocalDateTime.now();
    }

    public void reservarAte(LocalDateTime dataLimite) {
        this.status = StatusVeiculoCatalogo.RESERVADO;
        this.reservadoAte = Validacao.objetoObrigatorio(dataLimite, "data limite da reserva");
        this.atualizadoEm = LocalDateTime.now();
    }

    public static String normalizarPlaca(String placa) {
        return Validacao.placa(placa);
    }
}
