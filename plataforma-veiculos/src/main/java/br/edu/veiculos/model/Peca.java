package br.edu.veiculos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Peça de reposição cadastrada pelo gestor para solucionar um {@link TipoProblema}.
 *
 * <p>Mapeada para a tabela {@code pecas} conforme a seção 7 da documentação (RF13, RN11, RN12):</p>
 * <ul>
 *   <li>Relacionamento {@code N:1} obrigatório com {@link TipoProblema} ({@code tipo_problema_id}).</li>
 *   <li>Relacionamento {@code N:1} opcional com {@link Modelo} ({@code modelo_id}): quando {@code null}, a peça é universal.</li>
 *   <li>Regras de integridade: {@code preco > 0}, {@code vidaUtilKm > 0} e {@code notaQualidade} entre 1 e 5.</li>
 * </ul>
 */
@Entity
@Table(name = "pecas")
public class Peca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tipo_problema_id", nullable = false)
    private TipoProblema tipoProblema;

    /** Quando {@code null}, indica que a peça é universal (compatível com qualquer modelo — RN11). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "modelo_id")
    private Modelo modelo;

    @Column(nullable = false)
    private String nome;

    @Column(name = "marca_peca", nullable = false)
    private String marcaPeca;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(name = "vida_util_km", nullable = false)
    private int vidaUtilKm;

    @Column(name = "nota_qualidade", nullable = false)
    private int notaQualidade;

    @Column(nullable = false)
    private boolean ativa;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected Peca() {
    }

    public Peca(TipoProblema tipoProblema,
                Modelo modelo,
                String nome,
                String marcaPeca,
                BigDecimal preco,
                int vidaUtilKm,
                int notaQualidade) {
        this.tipoProblema = Validacao.objetoObrigatorio(tipoProblema, "tipo de problema");
        this.modelo = modelo; // Pode ser nulo para peças universais
        this.nome = Validacao.textoObrigatorio(nome, "nome da peça");
        this.marcaPeca = Validacao.textoObrigatorio(marcaPeca, "marca da peça");
        this.preco = Validacao.preco(preco);
        this.vidaUtilKm = Validacao.inteiroPositivo(vidaUtilKm, "vida útil em km");
        this.notaQualidade = Validacao.notaQualidade(notaQualidade);
        this.ativa = true;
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

    public TipoProblema getTipoProblema() {
        return tipoProblema;
    }

    /** Devolve {@code null} quando a peça é universal. */
    public Modelo getModelo() {
        return modelo;
    }

    public boolean isUniversal() {
        return modelo == null;
    }

    public String getNome() {
        return nome;
    }

    public String getMarcaPeca() {
        return marcaPeca;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public int getVidaUtilKm() {
        return vidaUtilKm;
    }

    public int getNotaQualidade() {
        return notaQualidade;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * RN12: Calcula o custo por 1.000 km = preço dividido por (vida útil em km / 1.000).
     */
    public BigDecimal calcularCustoPorMilKm() {
        BigDecimal milharesKm = BigDecimal.valueOf(this.vidaUtilKm)
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        return this.preco.divide(milharesKm, 2, RoundingMode.HALF_UP);
    }

    public void alterarTipoProblema(TipoProblema novoTipoProblema) {
        this.tipoProblema = Validacao.objetoObrigatorio(novoTipoProblema, "tipo de problema");
        this.atualizadoEm = LocalDateTime.now();
    }

    /** Aceita {@code null} para tornar a peça universal. */
    public void alterarModelo(Modelo novoModelo) {
        this.modelo = novoModelo;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome da peça");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarMarcaPeca(String novaMarcaPeca) {
        this.marcaPeca = Validacao.textoObrigatorio(novaMarcaPeca, "marca da peça");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarPreco(BigDecimal novoPreco) {
        this.preco = Validacao.preco(novoPreco);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarVidaUtilKm(int novaVidaUtilKm) {
        this.vidaUtilKm = Validacao.inteiroPositivo(novaVidaUtilKm, "vida útil em km");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarNotaQualidade(int novaNotaQualidade) {
        this.notaQualidade = Validacao.notaQualidade(novaNotaQualidade);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void inativar() {
        this.ativa = false;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void ativar() {
        this.ativa = true;
        this.atualizadoEm = LocalDateTime.now();
    }
}
