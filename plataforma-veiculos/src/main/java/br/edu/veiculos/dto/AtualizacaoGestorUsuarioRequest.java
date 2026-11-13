package br.edu.veiculos.dto;

import br.edu.veiculos.enums.PerfilUsuario;

/**
 * Dados de entrada para alteração de status de ativação (RN04) e/ou perfil (RN02)
 * de um usuário pelo gestor (PATCH /api/gestor/usuarios/{id}).
 */
public record AtualizacaoGestorUsuarioRequest(
        Boolean ativo,
        PerfilUsuario perfil
) {
}

