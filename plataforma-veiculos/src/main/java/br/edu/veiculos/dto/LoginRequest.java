package br.edu.veiculos.dto;

/**
 * Dados de entrada e saída para login com geração de token JWT (POST /api/auth/login - RF02, RNF02).
 */
public record LoginRequest(
        String email,
        String senha
) {
    public record Response(
            String token,
            UsuarioResponse usuario
    ) {
    }
}
