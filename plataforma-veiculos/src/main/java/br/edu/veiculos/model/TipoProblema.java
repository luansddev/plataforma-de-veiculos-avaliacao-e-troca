package br.edu.veiculos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Categoria padronizada de problema mecânico, elétrico ou estético (ex.: "Pastilha de freio gasta").
 *
 * <p>Mapeada para a tabela {@code tipos_problema} conforme a seção 7 da documentação (RF13, RN10, RN13).</p>
 * <p>A exclusão é sempre lógica ({@link #inativar()}) para preservar vínculos com peças e problemas de veículos.</p>
 */
@Entity
@Table(name = "tipos_problema")
public class TipoProblema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "mao_de_obra_estimada", nullable = false, precision = 12, scale = 2)
    private BigDecimal maoDeObraEstimada;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected TipoProblema() {
    }

    public TipoProblema(String nome, String descricao, BigDecimal maoDeObraEstimada) {
        this.nome = Validacao.textoObrigatorio(nome, "nome do tipo de problema");
        this.descricao = Validacao.textoOpcional(descricao);
        this.maoDeObraEstimada = Validacao.valorMonetarioNaoNegativo(maoDeObraEstimada, "mão de obra estimada");
        this.ativo = true;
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

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getMaoDeObraEstimada() {
        return maoDeObraEstimada;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome do tipo de problema");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarDescricao(String novaDescricao) {
        this.descricao = Validacao.textoOpcional(novaDescricao);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarMaoDeObraEstimada(BigDecimal novaMaoDeObra) {
        this.maoDeObraEstimada = Validacao.valorMonetarioNaoNegativo(novaMaoDeObra, "mão de obra estimada");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void inativar() {
        this.ativo = false;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void ativar() {
        this.ativo = true;
        this.atualizadoEm = LocalDateTime.now();
    }
}
