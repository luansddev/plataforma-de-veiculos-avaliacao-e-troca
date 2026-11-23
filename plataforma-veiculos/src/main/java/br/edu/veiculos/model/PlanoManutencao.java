package br.edu.veiculos.model;

import br.edu.veiculos.exception.DadoInvalidoException;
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

import java.time.LocalDateTime;

/**
 * Item do plano de manutenção preventiva recomendada para um {@link Modelo} (RF14, RN15).
 *
 * <p>Mapeada para a tabela {@code planos_manutencao} conforme a seção 7 da documentação.</p>
 * <p>RN15: Cada item do plano deve ter intervalo em km ({@code > 0}) e/ou intervalo em meses ({@code > 0}).</p>
 */
@Entity
@Table(name = "planos_manutencao")
public class PlanoManutencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false)
    private Modelo modelo;

    @Column(nullable = false)
    private String item;

    @Column(name = "intervalo_km")
    private Integer intervaloKm;

    @Column(name = "intervalo_meses")
    private Integer intervaloMeses;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected PlanoManutencao() {
    }

    public PlanoManutencao(Modelo modelo,
                           String item,
                           Integer intervaloKm,
                           Integer intervaloMeses,
                           String observacao) {
        this.modelo = Validacao.objetoObrigatorio(modelo, "modelo");
        this.item = Validacao.textoObrigatorio(item, "item do plano de manutenção");
        validarIntervalos(intervaloKm, intervaloMeses);
        this.intervaloKm = intervaloKm;
        this.intervaloMeses = intervaloMeses;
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

    public void atualizarDados(String novoItem,
                               Integer novoIntervaloKm,
                               Integer novoIntervaloMeses,
                               String novaObservacao) {
        if (novoItem != null) {
            this.item = Validacao.textoObrigatorio(novoItem, "item do plano de manutenção");
        }
        Integer kmFinal = novoIntervaloKm != null ? novoIntervaloKm : this.intervaloKm;
        Integer mesesFinal = novoIntervaloMeses != null ? novoIntervaloMeses : this.intervaloMeses;
        validarIntervalos(kmFinal, mesesFinal);
        this.intervaloKm = kmFinal;
        this.intervaloMeses = mesesFinal;
        if (novaObservacao != null) {
            this.observacao = Validacao.textoOpcional(novaObservacao);
        }
        this.atualizadoEm = LocalDateTime.now();
    }

    private static void validarIntervalos(Integer intervaloKm, Integer intervaloMeses) {
        if (intervaloKm == null && intervaloMeses == null) {
            throw new DadoInvalidoException(
                    "O item do plano de manutenção deve possuir intervalo em km e/ou em meses (RN15).");
        }
        if (intervaloKm != null && intervaloKm <= 0) {
            throw new DadoInvalidoException("O intervalo em km deve ser maior que zero.");
        }
        if (intervaloMeses != null && intervaloMeses <= 0) {
            throw new DadoInvalidoException("O intervalo em meses deve ser maior que zero.");
        }
    }

    public Long getId() {
        return id;
    }

    public Modelo getModelo() {
        return modelo;
    }

    public String getItem() {
        return item;
    }

    public Integer getIntervaloKm() {
        return intervaloKm;
    }

    public Integer getIntervaloMeses() {
        return intervaloMeses;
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
