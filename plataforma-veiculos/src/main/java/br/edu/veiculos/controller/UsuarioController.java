package br.edu.veiculos.controller;

import br.edu.veiculos.dto.AtualizacaoGestorUsuarioRequest;
import br.edu.veiculos.dto.CadastroUsuarioRequest;
import br.edu.veiculos.dto.UsuarioResponse;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para cadastro público e gestão administrativa de usuários.
 *
 * <ul>
 *   <li>{@code POST /api/auth/register} — Cadastro público de usuário (RF01, RN01, RN02)</li>
 *   <li>{@code GET /api/gestor/usuarios} — Listagem de usuários para o gestor (RF12)</li>
 *   <li>{@code PATCH /api/gestor/usuarios/{id}} — Inativação/ativação (RN04) e mudança de perfil (RN02)</li>
 * </ul>
 */
@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /**
     * RF01: Cadastro público de usuário. Cria sempre com perfil USUARIO (RN02) e senha com hash BCrypt (RN01).
     */
    @PostMapping("/api/auth/register")
    public ResponseEntity<UsuarioResponse> cadastrar(@RequestBody CadastroUsuarioRequest request) {
        Usuario criado = usuarioService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.de(criado));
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
            @PathVariable Long id,
            @RequestBody(required = false) AtualizacaoGestorUsuarioRequest request) {
        Usuario atualizado = usuarioService.atualizarPeloGestor(id, request);
        return ResponseEntity.ok(UsuarioResponse.de(atualizado));
    }
}

