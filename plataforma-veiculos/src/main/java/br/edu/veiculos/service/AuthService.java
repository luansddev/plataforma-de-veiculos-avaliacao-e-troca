package br.edu.veiculos.service;

import br.edu.veiculos.dto.LoginRequest;
import br.edu.veiculos.dto.UsuarioResponse;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.NaoAutenticadoException;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço responsável pela autenticação de usuários e emissão de tokens JWT (RF02, RN04, RNF01, RNF02).
 */
@Service
@SuppressWarnings("null")
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * RF02 / RN04 / RNF02: Valida e-mail e senha com BCrypt, bloqueia usuário desativado (RN04)
     * e devolve o token JWT junto aos dados do usuário.
     */
    @Transactional(readOnly = true)
    public LoginRequest.Response autenticar(LoginRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.senha() == null || request.senha().isBlank()) {
            throw new DadoInvalidoException("E-mail e senha são obrigatórios para login.");
        }

        String emailNormalizado = Usuario.normalizarEmail(request.email());
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new NaoAutenticadoException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
            throw new NaoAutenticadoException("E-mail ou senha inválidos.");
        }

        // RN04: Usuário desativado não faz login, mas seus dados são preservados
        if (!usuario.isAtivo()) {
            throw new AcessoNegadoException("RN04",
                    "Esta conta está desativada e não pode realizar login (RN04).");
        }

        String token = jwtService.gerarToken(usuario);
        return new LoginRequest.Response(token, UsuarioResponse.de(usuario));
    }
}
