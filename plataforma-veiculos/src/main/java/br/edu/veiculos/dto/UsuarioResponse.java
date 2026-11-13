package br.edu.veiculos.dto;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;

import java.time.LocalDateTime;

/**
 * Representação pública de saída de um {@link Usuario} na API REST.
 * Nunca expõe a senha ou seu hash (RNF01 / RNF05).
 */
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String telefone,
        PerfilUsuario perfil,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getPerfil(),
                usuario.isAtivo(),
                usuario.getCriadoEm(),
                usuario.getAtualizadoEm()
        );
    }
}

