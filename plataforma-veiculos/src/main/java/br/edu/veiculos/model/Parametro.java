package br.edu.veiculos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Parâmetro global configurável pelo gestor para o motor de avaliação e troca (RF15, RN20, RN24).
 *
 * <p>Mapeada para a tabela {@code parametros} conforme a seção 7 da documentação.</p>
 */
@Entity
@Table(name = "parametros")
public class Parametro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String chave;

    @Column(nullable = false)
    private String valor;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected Parametro() {
    }

    public Parametro(String chave, String valor, String descricao) {
        this.chave = Validacao.textoObrigatorio(chave, "chave do parâmetro").toLowerCase();
        this.valor = Validacao.textoObrigatorio(valor, "valor do parâmetro");
        this.descricao = Validacao.textoOpcional(descricao);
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

    public String getChave() {
        return chave;
    }

    public String getValor() {
        return valor;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void alterarValor(String novoValor) {
        this.valor = Validacao.textoObrigatorio(novoValor, "valor do parâmetro");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarDescricao(String novaDescricao) {
        this.descricao = Validacao.textoOpcional(novaDescricao);
        this.atualizadoEm = LocalDateTime.now();
    }
}
