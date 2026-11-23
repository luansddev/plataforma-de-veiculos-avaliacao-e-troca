package br.edu.veiculos.dto;

import br.edu.veiculos.enums.PerfilUsuario;

/**
 * Representa os dados do usuário autenticado extraídos do token JWT e armazenados no SecurityContext.
 */
public record UsuarioAutenticado(
        Long id,
        String email,
        PerfilUsuario perfil
) {
}
