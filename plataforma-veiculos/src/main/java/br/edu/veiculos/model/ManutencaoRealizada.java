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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro de uma revisão/manutenção realizada em um {@link VeiculoUsuario} vinculada
 * a um item do {@link PlanoManutencao} (RF21, RN15, RN16).
 *
 * <p>Mapeada para a tabela {@code manutencoes_realizadas} conforme a seção 7 da documentação.</p>
 */
@Entity
@Table(name = "manutencoes_realizadas")
public class ManutencaoRealizada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "veiculo_usuario_id", nullable = false)
    private VeiculoUsuario veiculoUsuario;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "plano_manutencao_id", nullable = false)
    private PlanoManutencao planoManutencao;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false)
    private int km;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected ManutencaoRealizada() {
    }

    public ManutencaoRealizada(VeiculoUsuario veiculoUsuario,
                               PlanoManutencao planoManutencao,
                               LocalDate data,
                               int km,
                               String observacao) {
        this.veiculoUsuario = Validacao.objetoObrigatorio(veiculoUsuario, "veículo do usuário");
        this.planoManutencao = Validacao.objetoObrigatorio(planoManutencao, "plano de manutenção");
        this.data = Validacao.objetoObrigatorio(data, "data da revisão");
        this.km = Validacao.quilometragem(km);
        this.observacao = Validacao.textoOpcional(observacao);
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

    public PlanoManutencao getPlanoManutencao() {
        return planoManutencao;
    }

    public LocalDate getData() {
        return data;
    }

    public int getKm() {
        return km;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
