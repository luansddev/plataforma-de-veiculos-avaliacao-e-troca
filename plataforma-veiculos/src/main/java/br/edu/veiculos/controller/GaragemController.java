package br.edu.veiculos.controller;

import br.edu.veiculos.config.SegurancaUtil;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.dto.VeiculoUsuarioResponse;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.service.VeiculoUsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para a Garagem do Usuário (veículos privados).
 */
@RestController
@SuppressWarnings("null")
public class GaragemController {

    private final VeiculoUsuarioService veiculoUsuarioService;

    public GaragemController(VeiculoUsuarioService veiculoUsuarioService) {
        this.veiculoUsuarioService = veiculoUsuarioService;
    }

    @GetMapping("/api/garagem")
    public ResponseEntity<List<VeiculoUsuarioResponse>> listarVeiculosDoUsuario(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<VeiculoUsuarioResponse> resposta = veiculoUsuarioService.listarPorUsuario(idUsuario)
                .stream()
                .map(VeiculoUsuarioResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/api/garagem")
    public ResponseEntity<VeiculoUsuarioResponse> cadastrar(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) VeiculoUsuarioRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        VeiculoUsuario criado = veiculoUsuarioService.cadastrar(idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(VeiculoUsuarioResponse.de(criado));
    }

    @GetMapping("/api/garagem/{id}")
    public ResponseEntity<VeiculoUsuarioResponse> buscarPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        VeiculoUsuario veiculo = veiculoUsuarioService.buscarPorIdDoUsuario(id, idUsuario);
        return ResponseEntity.ok(VeiculoUsuarioResponse.de(veiculo));
    }

    @PatchMapping("/api/garagem/{id}")
    public ResponseEntity<VeiculoUsuarioResponse> atualizar(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) VeiculoUsuarioRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        VeiculoUsuario atualizado = veiculoUsuarioService.atualizar(id, idUsuario, request);
        return ResponseEntity.ok(VeiculoUsuarioResponse.de(atualizado));
    }

    @DeleteMapping("/api/garagem/{id}")
    public ResponseEntity<Void> remover(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        veiculoUsuarioService.remover(id, idUsuario);
        return ResponseEntity.noContent().build();
    }
}
