package br.edu.veiculos.service;

import br.edu.veiculos.dto.UsuarioAutenticado;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Serviço responsável pela geração, assinatura e validação de tokens JWT (RF02, RNF02).
 *
 * <p>O token armazena {@code id}, {@code email} e {@code perfil} ({@code USUARIO} ou {@code GESTOR})
 * e possui tempo de expiração configurável.</p>
 */
@Service
@SuppressWarnings("null")
public class JwtService {

    private final SecretKey chaveAssinatura;
    private final long expiracaoMs;

    public JwtService(
            @Value("${app.jwt.secret}") String segredo,
            @Value("${app.jwt.expiration-ms:86400000}") long expiracaoMs) {
        byte[] bytesSegredo = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytesSegredo.length < 32) {
            byte[] expandido = new byte[32];
            System.arraycopy(bytesSegredo, 0, expandido, 0, bytesSegredo.length);
            bytesSegredo = expandido;
        }
        this.chaveAssinatura = Keys.hmacShaKeyFor(bytesSegredo);
        this.expiracaoMs = expiracaoMs > 0 ? expiracaoMs : 86_400_000L;
    }

    /**
     * Gera um token JWT assinado contendo id, email e perfil do usuário.
     */
    public String gerarToken(Usuario usuario) {
        return gerarToken(usuario.getId(), usuario.getEmail(), usuario.getPerfil());
    }

    /**
     * Sobrecarga para gerar token JWT diretamente a partir de id, email e perfil.
     */
    public String gerarToken(Long id, String email, PerfilUsuario perfil) {
        Date agora = new Date();
        Date expiracao = new Date(agora.getTime() + expiracaoMs);

        return Jwts.builder()
                .subject(email)
                .claim("id", id)
                .claim("email", email)
                .claim("perfil", perfil.name())
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(chaveAssinatura)
                .compact();
    }

    /**
     * Valida a assinatura e a expiração do token JWT e extrai os dados do usuário autenticado.
     */
    public UsuarioAutenticado extrairUsuarioAutenticado(String token) {
        Claims claims = extrairClaims(token);
        Number idNumber = claims.get("id", Number.class);
        Long id = idNumber != null ? idNumber.longValue() : null;
        String email = claims.get("email", String.class);
        if (email == null) {
            email = claims.getSubject();
        }
        String perfilStr = claims.get("perfil", String.class);
        PerfilUsuario perfil = PerfilUsuario.valueOf(perfilStr);
        return new UsuarioAutenticado(id, email, perfil);
    }

    public boolean tokenValido(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = extrairClaims(token);
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims extrairClaims(String token) {
        return Jwts.parser()
                .verifyWith(chaveAssinatura)
                .build()
                .parseSignedClaims(token.trim())
                .getPayload();
    }
}
