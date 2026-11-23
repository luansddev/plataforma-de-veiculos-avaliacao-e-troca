package br.edu.veiculos.controller;

import br.edu.veiculos.config.SegurancaUtil;
import br.edu.veiculos.dto.AtualizacaoGestorUsuarioRequest;
import br.edu.veiculos.dto.CadastroUsuarioRequest;
import br.edu.veiculos.dto.LoginRequest;
import br.edu.veiculos.dto.PerfilContaRequest;
import br.edu.veiculos.dto.UsuarioResponse;
import br.edu.veiculos.exception.NaoAutenticadoException;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.service.AuthService;
import br.edu.veiculos.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para autenticação, conta do usuário logado e gestão administrativa de usuários.
 *
 * <ul>
 *   <li>{@code POST /api/auth/register} — Cadastro público de usuário (RF01, RN01, RN02)</li>
 *   <li>{@code POST /api/auth/login} — Autenticação com emissão de token JWT (RF02, RN04, RNF02)</li>
 *   <li>{@code GET /api/auth/me} — Dados do usuário logado (RF02)</li>
 *   <li>{@code PATCH /api/me} — Editar nome e telefone do próprio perfil (RF03)</li>
 *   <li>{@code PATCH /api/me/senha} — Trocar a própria senha validando a senha atual (RF03, RN01)</li>
 *   <li>{@code GET /api/gestor/usuarios} — Listagem de usuários para o gestor (RF12)</li>
 *   <li>{@code PATCH /api/gestor/usuarios/{id}} — Inativação/ativação (RN04) e mudança de perfil (RN02)</li>
 * </ul>
 */
@RestController
@SuppressWarnings("null")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AuthService authService;

    public UsuarioController(UsuarioService usuarioService, AuthService authService) {
        this.usuarioService = usuarioService;
        this.authService = authService;
    }

    /**
     * RF01: Cadastro público de usuário. Cria sempre com perfil USUARIO (RN02) e senha com hash BCrypt (RN01).
     */
    @PostMapping("/api/auth/register")
    public ResponseEntity<UsuarioResponse> cadastrar(@RequestBody(required = false) CadastroUsuarioRequest request) {
        Usuario criado = usuarioService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.de(criado));
    }

    /**
     * RF02 / RN04 / RNF02: Login com validação BCrypt e geração de token JWT.
     */
    @PostMapping("/api/auth/login")
    public ResponseEntity<LoginRequest.Response> login(@RequestBody(required = false) LoginRequest request) {
        LoginRequest.Response resposta = authService.autenticar(request);
        return ResponseEntity.ok(resposta);
    }

    /**
     * RF02: Retorna os dados do usuário autenticado (sem senha).
     */
    @GetMapping("/api/auth/me")
    public ResponseEntity<UsuarioResponse> obterUsuarioLogado(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        if (idUsuario == null) {
            throw new NaoAutenticadoException("Usuário não autenticado.");
        }
        Usuario usuario = usuarioService.buscarPorId(idUsuario);
        return ResponseEntity.ok(UsuarioResponse.de(usuario));
    }

    /**
     * RF03: Permite ao usuário autenticado editar nome e telefone do seu perfil.
     */
    @PatchMapping("/api/me")
    public ResponseEntity<UsuarioResponse> editarProprioPerfil(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestBody(required = false) PerfilContaRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        Usuario atualizado = usuarioService.editarProprioPerfil(idUsuario, request);
        return ResponseEntity.ok(UsuarioResponse.de(atualizado));
    }

    /**
     * RF03 / RN01: Permite ao usuário autenticado trocar sua senha exigindo a senha atual correta.
     */
    @PatchMapping("/api/me/senha")
    public ResponseEntity<UsuarioResponse> alterarPropriaSenha(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestBody(required = false) PerfilContaRequest.AlterarSenha request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        Usuario atualizado = usuarioService.alterarPropriaSenha(idUsuario, request);
        return ResponseEntity.ok(UsuarioResponse.de(atualizado));
    }

    /**
     * RF12: Lista todos os usuários cadastrados (ativos e inativos) para o gestor.
     */
    @GetMapping("/api/gestor/usuarios")
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        List<UsuarioResponse> resposta = usuarioService.listarTodos()
                .stream()
                .map(UsuarioResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    /**
     * RF12 / RN02 / RN04: Permite ao gestor desativar/reativar a conta (soft delete) e/ou alterar o perfil.
     */
    @PatchMapping("/api/gestor/usuarios/{id}")
    public ResponseEntity<UsuarioResponse> atualizarUsuarioGestor(
            @PathVariable("id") Long id,
            @RequestBody(required = false) AtualizacaoGestorUsuarioRequest request) {
        Usuario atualizado = usuarioService.atualizarPeloGestor(id, request);
        return ResponseEntity.ok(UsuarioResponse.de(atualizado));
    }
}
