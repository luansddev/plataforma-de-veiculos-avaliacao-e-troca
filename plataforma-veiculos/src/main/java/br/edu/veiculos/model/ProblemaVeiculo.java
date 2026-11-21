package br.edu.veiculos.model;

import br.edu.veiculos.enums.GravidadeProblema;
import br.edu.veiculos.enums.StatusProblemaVeiculo;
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

import java.time.LocalDateTime;

/**
 * Problema registrado por um usuário em um veículo da sua garagem (RF19, RN10).
 *
 * <p>Mapeada para a tabela {@code problemas_veiculo} conforme a seção 7 da documentação:</p>
 * <ul>
 *   <li>Relacionamento {@code N:1} com {@link VeiculoUsuario} ({@code veiculo_usuario_id}).</li>
 *   <li>Relacionamento {@code N:1} com {@link TipoProblema} ({@code tipo_problema_id}).</li>
 *   <li><b>RN10:</b> Todo problema tem tipo, gravidade ({@code BAIXA}, {@code MEDIA} ou {@code ALTA})
 *       e nasce com status {@link StatusProblemaVeiculo#PENDENTE}.</li>
 * </ul>
 */
@Entity
@Table(name = "problemas_veiculo")
public class ProblemaVeiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "veiculo_usuario_id", nullable = false)
    private VeiculoUsuario veiculoUsuario;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tipo_problema_id", nullable = false)
    private TipoProblema tipoProblema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GravidadeProblema gravidade;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusProblemaVeiculo status;

    @Column(name = "resolvido_em")
    private LocalDateTime resolvidoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected ProblemaVeiculo() {
    }

    /**
     * RN10: Cria um problema associado ao veículo e ao tipo de problema, sempre com status inicial PENDENTE.
     */
    public ProblemaVeiculo(VeiculoUsuario veiculoUsuario,
                           TipoProblema tipoProblema,
                           GravidadeProblema gravidade,
                           String descricao) {
        this.veiculoUsuario = Validacao.objetoObrigatorio(veiculoUsuario, "veículo do usuário");
        this.tipoProblema = Validacao.objetoObrigatorio(tipoProblema, "tipo de problema");
        this.gravidade = Validacao.objetoObrigatorio(gravidade, "gravidade");
        this.descricao = Validacao.textoOpcional(descricao);
        this.status = StatusProblemaVeiculo.PENDENTE;
        this.resolvidoEm = null;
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

    public VeiculoUsuario getVeiculoUsuario() {
        return veiculoUsuario;
    }

    public TipoProblema getTipoProblema() {
        return tipoProblema;
    }

    public GravidadeProblema getGravidade() {
        return gravidade;
    }

    public String getDescricao() {
        return descricao;
    }

    public StatusProblemaVeiculo getStatus() {
        return status;
    }

    public LocalDateTime getResolvidoEm() {
        return resolvidoEm;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void alterarGravidade(GravidadeProblema novaGravidade) {
        this.gravidade = Validacao.objetoObrigatorio(novaGravidade, "gravidade");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarDescricao(String novaDescricao) {
        this.descricao = Validacao.textoOpcional(novaDescricao);
        this.atualizadoEm = LocalDateTime.now();
    }

    /**
     * Marca o problema como RESOLVIDO e registra a data/hora da resolução.
     */
    public void resolver() {
        this.status = StatusProblemaVeiculo.RESOLVIDO;
        this.resolvidoEm = LocalDateTime.now();
        this.atualizadoEm = this.resolvidoEm;
    }

    /**
     * Reabre o problema voltando para o status PENDENTE.
     */
    public void reabrir() {
        this.status = StatusProblemaVeiculo.PENDENTE;
        this.resolvidoEm = null;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarStatus(StatusProblemaVeiculo novoStatus) {
        Validacao.objetoObrigatorio(novoStatus, "status");
        if (novoStatus == StatusProblemaVeiculo.RESOLVIDO) {
            resolver();
        } else {
            reabrir();
        }
    }
}
