package br.edu.veiculos.dto;

/**
 * Dados de entrada para o cadastro público de usuário (POST /api/auth/register).
 */
public record CadastroUsuarioRequest(
        String nome,
        String email,
        String senha,
        String telefone
) {
    public CadastroUsuarioRequest(String nome, String email, String senha) {
        this(nome, email, senha, null);
    }
}

