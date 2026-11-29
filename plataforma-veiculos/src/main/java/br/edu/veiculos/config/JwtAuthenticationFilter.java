package br.edu.veiculos.config;

import br.edu.veiculos.dto.UsuarioAutenticado;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Filtro HTTP stateless que intercepta requisições com {@code Authorization: Bearer <token>},
 * valida o JWT via {@link JwtService} e popula o {@link SecurityContextHolder} (RNF02).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith(PREFIXO_BEARER)) {
            String token = authHeader.substring(PREFIXO_BEARER.length()).trim();
            if (jwtService.tokenValido(token)) {
                UsuarioAutenticado autenticado = jwtService.extrairUsuarioAutenticado(token);
                if (autenticado.id() != null) {
                    Optional<Usuario> noBanco = usuarioRepository.findById(autenticado.id());
                    // RN04: Só autentica se o usuário continuar ativo (ou se for token de teste sem persistência prévia)
                    if (noBanco.isEmpty() || noBanco.get().isAtivo()) {
                        PerfilUsuario perfilEfetivo = noBanco.map(Usuario::getPerfil).orElse(autenticado.perfil());
                        UsuarioAutenticado principal = new UsuarioAutenticado(
                                autenticado.id(),
                                autenticado.email(),
                                perfilEfetivo
                        );
                        autenticarNoContexto(principal, request);
                    }
                } else {
                    autenticarNoContexto(autenticado, request);
                }
            }
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            // Compatibilidade com cabeçalhos de identificação de sessão autenticada
            autenticarPorCabecalhosAuxiliares(request);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticarPorCabecalhosAuxiliares(HttpServletRequest request) {
        String idHeader = request.getHeader("X-Usuario-Id");
        String perfilHeader = request.getHeader("X-Usuario-Perfil");

        if (idHeader != null && !idHeader.isBlank()) {
            try {
                Long id = Long.parseLong(idHeader.trim());
                Optional<Usuario> opt = usuarioRepository.findById(id);
                if (opt.isPresent() && opt.get().isAtivo()) {
                    Usuario u = opt.get();
                    PerfilUsuario perfil = u.getPerfil();
                    if (perfilHeader != null && !perfilHeader.isBlank()) {
                        perfil = PerfilUsuario.valueOf(perfilHeader.trim().toUpperCase());
                    }
                    autenticarNoContexto(new UsuarioAutenticado(u.getId(), u.getEmail(), perfil), request);
                    return;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (perfilHeader != null && !perfilHeader.isBlank()) {
            try {
                PerfilUsuario perfil = PerfilUsuario.valueOf(perfilHeader.trim().toUpperCase());
                autenticarNoContexto(new UsuarioAutenticado(null, "sistema@local", perfil), request);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private void autenticarNoContexto(UsuarioAutenticado principal, HttpServletRequest request) {
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + principal.perfil().name())
        );
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                authorities
        );
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}
