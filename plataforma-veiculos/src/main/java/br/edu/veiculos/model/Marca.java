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
 * Fabricante de veículos (por exemplo, "Toyota"). Agrupa os {@link Modelo}s.
 *
 * <p>RN07: marca que já tem veículos ou modelos vinculados não pode ser excluída fisicamente,
 * apenas inativada via {@link #inativar()}.</p>
 */
@Entity
@Table(name = "marcas")
public class Marca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(nullable = false)
    private boolean ativa;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected Marca() {
    }

    public Marca(String nome) {
        this.nome = Validacao.textoObrigatorio(nome, "nome da marca");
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

    public String getNome() {
        return nome;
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

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome da marca");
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
