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
 * Registro em cache do valor de referência da Tabela FIPE para uma combinação de marca, modelo e ano (RF23, RN19, RNF14).
 *
 * <p>Mapeada para a tabela {@code cache_fipe} conforme a seção 7 da documentação.</p>
 */
@Entity
@Table(name = "cache_fipe")
public class CacheFipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String chave;

    @Column(name = "valor_fipe", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorFipe;

    @Column(name = "mes_referencia", nullable = false)
    private String mesReferencia;

    @Column(name = "consultado_em", nullable = false)
    private LocalDateTime consultadoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected CacheFipe() {
    }

    public CacheFipe(String chave, BigDecimal valorFipe, String mesReferencia) {
        this.chave = Validacao.textoObrigatorio(chave, "chave FIPE").toLowerCase();
        this.valorFipe = Validacao.preco(valorFipe);
        this.mesReferencia = Validacao.textoObrigatorio(mesReferencia, "mês de referência FIPE");
        LocalDateTime agora = LocalDateTime.now();
        this.consultadoEm = agora;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    @PrePersist
    protected void aoPersistir() {
        LocalDateTime agora = LocalDateTime.now();
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        if (this.consultadoEm == null) {
            this.consultadoEm = agora;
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

    public String getChave() {
        return chave;
    }

    public BigDecimal getValorFipe() {
        return valorFipe;
    }

    public String getMesReferencia() {
        return mesReferencia;
    }

    public LocalDateTime getConsultadoEm() {
        return consultadoEm;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void atualizarCotacao(BigDecimal novoValorFipe, String novoMesReferencia) {
        this.valorFipe = Validacao.preco(novoValorFipe);
        this.mesReferencia = Validacao.textoObrigatorio(novoMesReferencia, "mês de referência FIPE");
        LocalDateTime agora = LocalDateTime.now();
        this.consultadoEm = agora;
        this.atualizadoEm = agora;
    }

    public static String gerarChave(String marca, String modelo, int anoModelo) {
        String m1 = Validacao.textoObrigatorio(marca, "marca").toLowerCase();
        String m2 = Validacao.textoObrigatorio(modelo, "modelo").toLowerCase();
        return m1 + ":" + m2 + ":" + anoModelo;
    }
}
