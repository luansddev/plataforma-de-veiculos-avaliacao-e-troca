package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.exception.RegraDeNegocioException;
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
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Proposta de troca vinculando uma {@link Avaliacao} de veículo do usuário a um {@link VeiculoCatalogo} (RF27 a RF30, RN26 a RN31).
 *
 * <p>Mapeada para a tabela {@code propostas_troca} conforme a seção 7 da documentação.</p>
 */
@Entity
@Table(name = "propostas_troca")
public class PropostaTroca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "avaliacao_id", nullable = false)
    private Avaliacao avaliacao;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "veiculo_catalogo_id", nullable = false)
    private VeiculoCatalogo veiculoCatalogo;

    @Column(name = "preco_catalogo", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoCatalogo;

    @Column(name = "valor_avaliado", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorAvaliado;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal diferenca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPropostaTroca status;

    @Column(name = "decidido_por")
    private String decididoPor;

    @Column(name = "decidido_em")
    private LocalDateTime decididoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected PropostaTroca() {
    }

    /**
     * Cria uma nova proposta de troca em estado PENDENTE, calculando a diferença conforme a RN26:
     * {@code diferenca = preco_catalogo - valor_avaliado}.
     */
    public PropostaTroca(Avaliacao avaliacao, VeiculoCatalogo veiculoCatalogo) {
        this.avaliacao = Validacao.objetoObrigatorio(avaliacao, "avaliação");
        this.veiculoCatalogo = Validacao.objetoObrigatorio(veiculoCatalogo, "veículo do catálogo");
        this.precoCatalogo = veiculoCatalogo.getPreco().setScale(2, RoundingMode.HALF_UP);
        this.valorAvaliado = avaliacao.getValorFinal().setScale(2, RoundingMode.HALF_UP);
        this.diferenca = this.precoCatalogo.subtract(this.valorAvaliado).setScale(2, RoundingMode.HALF_UP);
        this.status = StatusPropostaTroca.PENDENTE;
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

    /**
     * RN28: Transiciona de PENDENTE para ACEITA.
     */
    public void aceitar(String gestorResponsavel) {
        exigirStatusAtual(StatusPropostaTroca.PENDENTE, StatusPropostaTroca.ACEITA);
        this.status = StatusPropostaTroca.ACEITA;
        registrarDecisao(gestorResponsavel);
    }

    /**
     * RN28: Transiciona de PENDENTE para RECUSADA.
     */
    public void recusar(String gestorResponsavel) {
        exigirStatusAtual(StatusPropostaTroca.PENDENTE, StatusPropostaTroca.RECUSADA);
        this.status = StatusPropostaTroca.RECUSADA;
        registrarDecisao(gestorResponsavel);
    }

    /**
     * RN28: Transiciona de PENDENTE para CANCELADA.
     */
    public void cancelar(String responsavel) {
        exigirStatusAtual(StatusPropostaTroca.PENDENTE, StatusPropostaTroca.CANCELADA);
        this.status = StatusPropostaTroca.CANCELADA;
        registrarDecisao(responsavel);
    }

    /**
     * RN28: Transiciona de ACEITA para CONCLUIDA.
     */
    public void concluir(String gestorResponsavel) {
        exigirStatusAtual(StatusPropostaTroca.ACEITA, StatusPropostaTroca.CONCLUIDA);
        this.status = StatusPropostaTroca.CONCLUIDA;
        registrarDecisao(gestorResponsavel);
    }

    /**
     * RN28 / RN30: Transiciona de ACEITA para EXPIRADA quando a reserva de 72h vence sem conclusão.
     */
    public void expirar() {
        exigirStatusAtual(StatusPropostaTroca.ACEITA, StatusPropostaTroca.EXPIRADA);
        this.status = StatusPropostaTroca.EXPIRADA;
        registrarDecisao("Sistema (expiração de reserva - RN30)");
    }

    private void exigirStatusAtual(StatusPropostaTroca esperado, StatusPropostaTroca destino) {
        if (this.status != esperado) {
            throw new RegraDeNegocioException("RN28",
                    String.format("Transição de estado inválida: não é permitido mudar proposta de %s para %s (esperado: %s).",
                            this.status, destino, esperado));
        }
    }

    private void registrarDecisao(String responsavel) {
        this.decididoPor = (responsavel != null && !responsavel.isBlank()) ? responsavel.trim() : "SISTEMA";
        LocalDateTime agora = LocalDateTime.now();
        this.decididoEm = agora;
        this.atualizadoEm = agora;
    }

    public Long getId() {
        return id;
    }

    public Avaliacao getAvaliacao() {
        return avaliacao;
    }

    public VeiculoCatalogo getVeiculoCatalogo() {
        return veiculoCatalogo;
    }

    public BigDecimal getPrecoCatalogo() {
        return precoCatalogo;
    }

    public BigDecimal getValorAvaliado() {
        return valorAvaliado;
    }

    public BigDecimal getDiferenca() {
        return diferenca;
    }

    public StatusPropostaTroca getStatus() {
        return status;
    }

    public String getDecididoPor() {
        return decididoPor;
    }

    public LocalDateTime getDecididoEm() {
        return decididoEm;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
