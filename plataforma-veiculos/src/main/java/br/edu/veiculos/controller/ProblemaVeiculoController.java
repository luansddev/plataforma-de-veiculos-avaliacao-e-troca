package br.edu.veiculos.controller;

import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.ProblemaVeiculoRequest;
import br.edu.veiculos.model.ProblemaVeiculo;
import br.edu.veiculos.service.ProblemaVeiculoService;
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

import java.math.BigDecimal;
import java.util.List;

/**
 * Controlador REST para registro de problemas nos veículos do usuário e sugestão de peças (RF19, RF20).
 *
 * <ul>
 *   <li>{@code GET /api/garagem/{id}/problemas} — Lista problemas do veículo (RN03, RN13)</li>
 *   <li>{@code POST /api/garagem/{id}/problemas} — Registra novo problema no veículo (RN03, RN10)</li>
 *   <li>{@code PATCH /api/problemas/{id}} — Resolve ou atualiza problema (RN03)</li>
 *   <li>{@code DELETE /api/problemas/{id}} — Remove problema (RN03)</li>
 *   <li>{@code GET /api/problemas/{id}/pecas-sugeridas} — Retorna o Top 3 peças por custo-benefício (RN03, RN11, RN12)</li>
 * </ul>
 */
@RestController
public class ProblemaVeiculoController {

    private final ProblemaVeiculoService problemaVeiculoService;

    public ProblemaVeiculoController(ProblemaVeiculoService problemaVeiculoService) {
        this.problemaVeiculoService = problemaVeiculoService;
    }

    /**
     * RF19 / RN03 / RN13: Lista os problemas do veículo da garagem do usuário autenticado.
     */
    @GetMapping("/api/garagem/{id}/problemas")
    public ResponseEntity<List<ProblemaVeiculoRequest.Response>> listarProblemasDoVeiculo(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<ProblemaVeiculoRequest.Response> resposta = problemaVeiculoService
                .listarPorVeiculo(id, idUsuario)
                .stream()
                .map(p -> ProblemaVeiculoRequest.Response.de(
                        p,
                        problemaVeiculoService.calcularCustoEstimadoReparo(p)
                ))
                .toList();
        return ResponseEntity.ok(resposta);
    }

    /**
     * RF19 / RN03 / RN10: Registra um novo problema em um veículo da garagem do usuário.
     */
    @PostMapping("/api/garagem/{id}/problemas")
    public ResponseEntity<ProblemaVeiculoRequest.Response> registrarProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) ProblemaVeiculoRequest request) {
        Long idUsuario = resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        ProblemaVeiculo criado = problemaVeiculoService.registrarProblema(id, idUsuario, request);
        BigDecimal custoEstimado = problemaVeiculoService.calcularCustoEstimadoReparo(criado);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ProblemaVeiculoRequest.Response.de(criado, custoEstimado));
    }

    /**
     * RF19 / RN03: Resolve ou atualiza dados de um problema de veículo do usuário.
     */
    @PatchMapping("/api/problemas/{id}")
    public ResponseEntity<ProblemaVeiculoRequest.Response> atualizarOuResolverProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) ProblemaVeiculoRequest request) {
        Long idUsuario = resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        ProblemaVeiculo atualizado = problemaVeiculoService.atualizarOuResolverProblema(id, idUsuario, request);
        BigDecimal custoEstimado = problemaVeiculoService.calcularCustoEstimadoReparo(atualizado);
        return ResponseEntity.ok(ProblemaVeiculoRequest.Response.de(atualizado, custoEstimado));
    }

    /**
     * RF19 / RN03: Remove um problema registrado no veículo do usuário.
     */
    @DeleteMapping("/api/problemas/{id}")
    public ResponseEntity<Void> removerProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        problemaVeiculoService.removerProblema(id, idUsuario);
        return ResponseEntity.noContent().build();
    }

    /**
     * RF20 / RN03 / RN11 / RN12: Retorna as 3 peças com melhor custo-benefício por 1.000 km para o problema.
     */
    @GetMapping("/api/problemas/{id}/pecas-sugeridas")
    public ResponseEntity<List<PecaRequest.Response>> listarPecasSugeridas(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<PecaRequest.Response> resposta = problemaVeiculoService.sugerirMelhoresPecas(id, idUsuario)
                .stream()
                .map(PecaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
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
