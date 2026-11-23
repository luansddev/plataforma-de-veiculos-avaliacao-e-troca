package br.edu.veiculos.dto;

/**
 * Dados de entrada para edição do próprio perfil (PATCH /api/me) e troca de senha (PATCH /api/me/senha) (RF03).
 */
public record PerfilContaRequest(
        String nome,
        String telefone
) {
    public record AlterarSenha(
            String senhaAtual,
            String novaSenha
    ) {
    }
}
