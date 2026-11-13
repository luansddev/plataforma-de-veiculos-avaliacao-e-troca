package br.edu.veiculos.model;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidade que representa uma pessoa cadastrada na plataforma (perfil USUARIO ou GESTOR).
 *
 * <p>Mapeada para a tabela {@code usuarios} conforme a seção 7 da documentação:</p>
 * <ul>
 *   <li><b>RN01:</b> E-mail único e senha com no mínimo 8 caracteres, armazenada com hash BCrypt na camada de serviço.</li>
 *   <li><b>RN02:</b> Cadastro público cria sempre o perfil {@link PerfilUsuario#USUARIO}. Promoção a {@link PerfilUsuario#GESTOR} é exclusiva do gestor.</li>
 *   <li><b>RN04:</b> Exclusão lógica ({@link #desativar()}) — o registro nunca é removido fisicamente do banco.</li>
 * </ul>
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    private static final int TAMANHO_MINIMO_SENHA = 8;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senha;

    @Column(name = "telefone")
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PerfilUsuario perfil;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. Protegido para impedir criação sem validação no domínio. */
    protected Usuario() {
    }

    /**
     * Cadastro público: o perfil é sempre {@link PerfilUsuario#USUARIO} (RN02) e a conta nasce ativa.
     */
    public Usuario(String nome, String email, String senha) {
        this(nome, email, senha, null);
    }

    /**
     * Cadastro público com telefone opcional.
     */
    public Usuario(String nome, String email, String senha, String telefone) {
        this.nome = Validacao.textoObrigatorio(nome, "nome");
        this.email = normalizarEmail(email);
        this.senha = validarSenha(senha);
        this.telefone = Validacao.textoOpcional(telefone);
        this.perfil = PerfilUsuario.USUARIO;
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

    public String getEmail() {
        return email;
    }

    /**
     * Devolve a senha (ou o hash BCrypt após o processamento pelo {@code UsuarioService}).
     */
    public String getSenha() {
        return senha;
    }

    public String getTelefone() {
        return telefone;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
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
        this.nome = Validacao.textoObrigatorio(novoNome, "nome");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarEmail(String novoEmail) {
        this.email = normalizarEmail(novoEmail);
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarSenha(String novaSenha) {
        this.senha = validarSenha(novaSenha);
        this.atualizadoEm = LocalDateTime.now();
    }

    /**
     * RN01 / RNF01: Registra o hash BCrypt gerado pelo serviço após a validação da senha bruta.
     */
    public void definirSenhaHash(String senhaHash) {
        this.senha = Validacao.textoObrigatorio(senhaHash, "hash da senha");
        this.atualizadoEm = LocalDateTime.now();
    }

    public void alterarTelefone(String novoTelefone) {
        this.telefone = Validacao.textoOpcional(novoTelefone);
        this.atualizadoEm = LocalDateTime.now();
    }

    /**
     * RN02: Permite que um gestor altere o perfil de um usuário (ex.: promover a GESTOR).
     */
    public void alterarPerfil(PerfilUsuario novoPerfil) {
        this.perfil = Validacao.objetoObrigatorio(novoPerfil, "perfil");
        this.atualizadoEm = LocalDateTime.now();
    }

    /** RN04: Conta desativada não faz login, mas os dados continuam preservados (exclusão lógica). */
    public void desativar() {
        this.ativo = false;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void ativar() {
        this.ativo = true;
        this.atualizadoEm = LocalDateTime.now();
    }

    /** Aparar espaços e usar minúsculas evita que "Ana@x.com " e "ana@x.com" sejam tratados como e-mails diferentes. */
    public static String normalizarEmail(String email) {
        return Validacao.textoObrigatorio(email, "e-mail").toLowerCase();
    }

    /** A senha não é "aparada": espaços são caracteres válidos e contam no tamanho. */
    public static String validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new DadoInvalidoException(
                    "A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        return senha;
    }
}
