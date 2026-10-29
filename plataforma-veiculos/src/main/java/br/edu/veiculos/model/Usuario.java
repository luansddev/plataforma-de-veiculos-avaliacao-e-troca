package br.edu.veiculos.model;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;

/**
 * Pessoa que usa a plataforma: visitante cadastrado (perfil USUARIO) ou gestor.
 *
 * <p>Regras aplicadas aqui (RN01 a RN04 da documentação): nome e e-mail obrigatórios,
 * senha com pelo menos 8 caracteres, cadastro público sempre com perfil USUARIO e
 * desativação em vez de exclusão.</p>
 *
 * <p><b>O que NÃO está aqui de propósito:</b></p>
 * <ul>
 *   <li>Unicidade do e-mail: depende de olhar todos os usuários, então será verificada por
 *       um serviço/repositório. Uma entidade só conhece a si mesma.</li>
 *   <li>Promoção a GESTOR: será um serviço próprio. Por isso o perfil é {@code final} por ora.</li>
 *   <li>Autenticação e hash de senha: etapa futura. Hoje a senha é guardada como texto apenas
 *       porque não existe login; na etapa de autenticação este campo vira {@code senhaHash}.</li>
 * </ul>
 */
public class Usuario {

    private static final int TAMANHO_MINIMO_SENHA = 8;

    private String nome;
    private String email;
    private String senha;
    private final PerfilUsuario perfil;
    private boolean ativo;

    /**
     * Cadastro público: o perfil é sempre {@link PerfilUsuario#USUARIO} e a conta nasce ativa.
     * Quem chama não consegue escolher o perfil, o que impede criar um gestor por engano.
     */
    public Usuario(String nome, String email, String senha) {
        this.nome = Validacao.textoObrigatorio(nome, "nome");
        this.email = normalizarEmail(email);
        this.senha = validarSenha(senha);
        this.perfil = PerfilUsuario.USUARIO;
        this.ativo = true;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    /**
     * Existe por enquanto só para que o campo seja legível; será substituído por
     * {@code getSenhaHash()} quando a autenticação for implementada.
     */
    public String getSenha() {
        return senha;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void alterarNome(String novoNome) {
        this.nome = Validacao.textoObrigatorio(novoNome, "nome");
    }

    public void alterarEmail(String novoEmail) {
        this.email = normalizarEmail(novoEmail);
    }

    public void alterarSenha(String novaSenha) {
        this.senha = validarSenha(novaSenha);
    }

    /** RN04: conta desativada não faz login, mas os dados continuam existindo. */
    public void desativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }

    /** Aparar espaços e usar minúsculas evita que "Ana@x.com " e "ana@x.com" sejam tratados como e-mails diferentes. */
    private static String normalizarEmail(String email) {
        return Validacao.textoObrigatorio(email, "e-mail").toLowerCase();
    }

    /** A senha não é "aparada": espaços são caracteres válidos e contam no tamanho. */
    private static String validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new DadoInvalidoException(
                    "A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        return senha;
    }
}
