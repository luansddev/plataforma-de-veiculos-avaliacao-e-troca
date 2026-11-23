package br.edu.veiculos.config;

import br.edu.veiculos.dto.UsuarioAutenticado;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utilitário para extrair o usuário autenticado a partir do {@link SecurityContextHolder}
 * preenchido pelo {@link JwtAuthenticationFilter}, mantendo suporte a cabeçalhos auxiliares.
 */
@SuppressWarnings("null")
public final class SegurancaUtil {

    private SegurancaUtil() {
    }

    public static UsuarioAutenticado obterUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario;
        }
        return null;
    }

    public static Long resolverUsuarioId(Long headerUsuarioId, Long paramUsuarioId, Long bodyUsuarioId) {
        if (headerUsuarioId != null) {
            return headerUsuarioId;
        }
        if (paramUsuarioId != null) {
            return paramUsuarioId;
        }
        if (bodyUsuarioId != null) {
            return bodyUsuarioId;
        }
        UsuarioAutenticado autenticado = obterUsuarioAutenticado();
        return autenticado != null ? autenticado.id() : null;
    }

    public static String resolverPerfil(String headerPerfil) {
        if (headerPerfil != null && !headerPerfil.isBlank()) {
            return headerPerfil;
        }
        UsuarioAutenticado autenticado = obterUsuarioAutenticado();
        return (autenticado != null && autenticado.perfil() != null) ? autenticado.perfil().name() : null;
    }
}
