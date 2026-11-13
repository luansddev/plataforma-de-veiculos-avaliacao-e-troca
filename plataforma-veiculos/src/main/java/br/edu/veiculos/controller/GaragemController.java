package br.edu.veiculos.controller;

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
 *
 * <ul>
 *   <li>{@code GET /api/garagem} — Lista os veículos do usuário autenticado (RF18, RN03)</li>
 *   <li>{@code POST /api/garagem} — Cadastra um veículo na garagem do usuário (RF18, RN09)</li>
 *   <li>{@code GET /api/garagem/{id}} — Visualiza detalhes do veículo validando a posse (RN03)</li>
 *   <li>{@code PATCH /api/garagem/{id}} — Atualiza dados do veículo validando posse (RN03), placa única (RN09) e não regressão de km (RN14)</li>
 *   <li>{@code DELETE /api/garagem/{id}} — Remove veículo da garagem validando a posse (RN03)</li>
 * </ul>
 */
@RestController
public class GaragemController {

    private final VeiculoUsuarioService veiculoUsuarioService;

    public GaragemController(VeiculoUsuarioService veiculoUsuarioService) {
        this.veiculoUsuarioService = veiculoUsuarioService;
    }

    /**
     * RF18 / RN03: Lista os veículos pertencentes ao usuário autenticado.
     */
    @GetMapping("/api/garagem")
    public ResponseEntity<List<VeiculoUsuarioResponse>> listarVeiculosDoUsuario(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<VeiculoUsuarioResponse> resposta = veiculoUsuarioService.listarPorUsuario(idUsuario)
                .stream()
                .map(VeiculoUsuarioResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    /**
     * RF18 / RN09: Cadastra um novo veículo na garagem do usuário autenticado.
     */
    @PostMapping("/api/garagem")
    public ResponseEntity<VeiculoUsuarioResponse> cadastrar(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) VeiculoUsuarioRequest request) {
        Long idUsuario = resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        VeiculoUsuario criado = veiculoUsuarioService.cadastrar(idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(VeiculoUsuarioResponse.de(criado));
    }

    /**
     * RF18 / RN03: Visualiza um veículo da garagem garantindo que pertença ao usuário solicitante.
     */
    @GetMapping("/api/garagem/{id}")
    public ResponseEntity<VeiculoUsuarioResponse> buscarPorId(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        VeiculoUsuario veiculo = veiculoUsuarioService.buscarPorIdDoUsuario(id, idUsuario);
        return ResponseEntity.ok(VeiculoUsuarioResponse.de(veiculo));
    }

    /**
     * RF18 / RN03 / RN09 / RN14: Edita parcialmente um veículo da garagem, respeitando a posse do usuário,
     * a unicidade da placa por usuário e a proibição de regressão de quilometragem.
     */
    @PatchMapping("/api/garagem/{id}")
    public ResponseEntity<VeiculoUsuarioResponse> atualizar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) VeiculoUsuarioRequest request) {
        Long idUsuario = resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        VeiculoUsuario atualizado = veiculoUsuarioService.atualizar(id, idUsuario, request);
        return ResponseEntity.ok(VeiculoUsuarioResponse.de(atualizado));
    }

    /**
     * RF18 / RN03: Remove um veículo da garagem garantindo que pertença ao usuário solicitante.
     */
    @DeleteMapping("/api/garagem/{id}")
    public ResponseEntity<Void> remover(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        veiculoUsuarioService.remover(id, idUsuario);
        return ResponseEntity.noContent().build();
    }

    private Long resolverUsuarioId(Long headerUsuarioId, Long paramUsuarioId, Long bodyUsuarioId) {
        if (headerUsuarioId != null) {
            return headerUsuarioId;
        }
        if (paramUsuarioId != null) {
            return paramUsuarioId;
        }
        return bodyUsuarioId;
    }
}

