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

import java.time.LocalDateTime;

/**
 * Modelo de carro de uma {@link Marca} (por exemplo, "Corolla" da Toyota).
 *
 * <p>Relacionamento N:1 com {@link Marca}: vários modelos pertencem a uma marca.</p>
 * <p>RN07: modelo com veículos vinculados não pode ser excluído fisicamente, apenas inativado.</p>
 */
@Entity
@Table(name = "modelos")
public class Modelo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "marca_id", nullable = false)
    private Marca marca;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String categoria;

    @Column(name = "pressao_dianteira_psi", nullable = false)
    private double pressaoDianteiraPsi;

    @Column(name = "pressao_traseira_psi", nullable = false)
    private double pressaoTraseiraPsi;

    @Column(name = "codigo_fipe_marca", nullable = false)
    private String codigoFipeMarca;

    @Column(name = "codigo_fipe_modelo", nullable = false)
    private String codigoFipeModelo;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected Modelo() {
    }

    public Modelo(Marca marca,
                  String nome,
                  String categoria,
                  double pressaoDianteiraPsi,
                  double pressaoTraseiraPsi,
                  String codigoFipeMarca,
                  String codigoFipeModelo) {
        this.marca = Validacao.objetoObrigatorio(marca, "marca");
        this.nome = Validacao.textoObrigatorio(nome, "nome do modelo");
        this.categoria = Validacao.textoObrigatorio(categoria, "categoria");
        this.pressaoDianteiraPsi = Validacao.positivo(pressaoDianteiraPsi, "pressão dos pneus dianteiros");
        this.pressaoTraseiraPsi = Validacao.positivo(pressaoTraseiraPsi, "pressão dos pneus traseiros");
        this.codigoFipeMarca = Validacao.textoObrigatorio(codigoFipeMarca, "código FIPE da marca");
        this.codigoFipeModelo = Validacao.textoObrigatorio(codigoFipeModelo, "código FIPE do modelo");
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

    public Marca getMarca() {
        return marca;
    }

    public String getNome() {
        return nome;
    }

    public String getCategoria() {
        return categoria;
    }

    /** Pressão recomendada para os pneus dianteiros, em psi. */
    public double getPressaoDianteiraPsi() {
        return pressaoDianteiraPsi;
    }

    /** Pressão recomendada para os pneus traseiros, em psi. */
    public double getPressaoTraseiraPsi() {
        return pressaoTraseiraPsi;
    }

    public String getCodigoFipeMarca() {
        return codigoFipeMarca;
    }

    public String getCodigoFipeModelo() {
        return codigoFipeModelo;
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
        this.nome = Validacao.textoObrigatorio(novoNome, "nome do modelo");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCategoria(String novaCategoria) {
        this.categoria = Validacao.textoObrigatorio(novaCategoria, "categoria");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarPressaoPneus(double novaPressaoDianteiraPsi, double novaPressaoTraseiraPsi) {
        this.pressaoDianteiraPsi = Validacao.positivo(novaPressaoDianteiraPsi, "pressão dos pneus dianteiros");
        this.pressaoTraseiraPsi = Validacao.positivo(novaPressaoTraseiraPsi, "pressão dos pneus traseiros");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarCodigosFipe(String novoCodigoMarca, String novoCodigoModelo) {
        this.codigoFipeMarca = Validacao.textoObrigatorio(novoCodigoMarca, "código FIPE da marca");
        this.codigoFipeModelo = Validacao.textoObrigatorio(novoCodigoModelo, "código FIPE do modelo");
        this.atualizadoEm = LocalDateTime.now();
    }

    /** RN07: modelo com veículos vinculados é inativado, nunca excluído. */
    public void inativar() {
        this.ativo = false;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void ativar() {
        this.ativo = true;
        this.atualizadoEm = LocalDateTime.now();
    }
}
