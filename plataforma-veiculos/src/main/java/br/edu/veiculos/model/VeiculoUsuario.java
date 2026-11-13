package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;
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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Carro que pertence a um {@link Usuario}: representa o veículo da "garagem" do usuário
 * que pode acompanhar manutenção/calibragem e ser avaliado para troca.
 *
 * <p>Relacionamentos JPA:</p>
 * <ul>
 *   <li>{@code N:1} com {@link Usuario} ({@code usuario_id})</li>
 *   <li>{@code N:1} com {@link Modelo} ({@code modelo_id})</li>
 * </ul>
 *
 * <p>Regras aplicadas:</p>
 * <ul>
 *   <li><b>RN03:</b> Acesso restrito ao proprietário do veículo.</li>
 *   <li><b>RN09:</b> Placa única por usuário (restrição composta {@code usuario_id + placa}).</li>
 *   <li><b>RN14:</b> A quilometragem nunca sofre regressão ({@link #atualizarQuilometragem(int)}).</li>
 * </ul>
 */
@Entity
@Table(
        name = "veiculos_usuario",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_veiculo_usuario_placa", columnNames = {"usuario_id", "placa"})
        }
)
public class VeiculoUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario proprietario;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false)
    private Modelo modelo;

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

    @Column(nullable = false)
    private String placa;

    @Column(name = "data_ultima_calibragem")
    private LocalDate dataUltimaCalibragem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVeiculoUsuario status;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected VeiculoUsuario() {
    }

    public VeiculoUsuario(Usuario proprietario,
                          Modelo modelo,
                          int anoModelo,
                          String cor,
                          int quilometragem,
                          String combustivel,
                          String cambio,
                          String placa) {
        this.proprietario = Validacao.objetoObrigatorio(proprietario, "proprietário");
        this.modelo = Validacao.objetoObrigatorio(modelo, "modelo");
        this.anoModelo = Validacao.anoModelo(anoModelo);
        this.cor = Validacao.textoObrigatorio(cor, "cor");
        this.quilometragem = Validacao.quilometragem(quilometragem);
        this.combustivel = Validacao.textoObrigatorio(combustivel, "combustível");
        this.cambio = Validacao.textoObrigatorio(cambio, "câmbio");
        this.placa = Validacao.placa(placa);
        this.dataUltimaCalibragem = null;
        this.status = StatusVeiculoUsuario.ATIVO;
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

    public Usuario getProprietario() {
        return proprietario;
    }

    public Modelo getModelo() {
        return modelo;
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

    public String getPlaca() {
        return placa;
    }

    /** É {@code null} enquanto nenhuma calibragem tiver sido registrada. */
    public LocalDate getDataUltimaCalibragem() {
        return dataUltimaCalibragem;
    }

    public StatusVeiculoUsuario getStatus() {
        return status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * RN14: a quilometragem nunca diminui. Não há um "setter" comum de quilometragem:
     * este método é o único caminho e compara o novo valor com o atual.
     * Informar o mesmo valor é aceito (o carro pode não ter rodado).
     */
    public void atualizarQuilometragem(int novaQuilometragem) {
        Validacao.quilometragem(novaQuilometragem);
        if (novaQuilometragem < this.quilometragem) {
            throw new DadoInvalidoException(
                    "A quilometragem não pode diminuir: atual " + this.quilometragem
                            + ", informada " + novaQuilometragem + ".");
        }
        this.quilometragem = novaQuilometragem;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarModelo(Modelo novoModelo) {
        this.modelo = Validacao.objetoObrigatorio(novoModelo, "modelo");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarAnoModelo(int novoAnoModelo) {
        this.anoModelo = Validacao.anoModelo(novoAnoModelo);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCor(String novaCor) {
        this.cor = Validacao.textoObrigatorio(novaCor, "cor");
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

    public void alterarPlaca(String novaPlaca) {
        this.placa = Validacao.placa(novaPlaca);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void registrarCalibragem(LocalDate data) {
        this.dataUltimaCalibragem = Validacao.objetoObrigatorio(data, "data da calibragem");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarStatus(StatusVeiculoUsuario novoStatus) {
        this.status = Validacao.objetoObrigatorio(novoStatus, "status");
        this.atualizadoEm = LocalDateTime.now();
    }

    public static String normalizarPlaca(String placa) {
        return Validacao.placa(placa);
    }
}
