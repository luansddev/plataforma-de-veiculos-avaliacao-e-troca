package br.edu.veiculos.controller;

import br.edu.veiculos.config.SegurancaUtil;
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
 */
@RestController
@SuppressWarnings("null")
public class ProblemaVeiculoController {

    private final ProblemaVeiculoService problemaVeiculoService;

    public ProblemaVeiculoController(ProblemaVeiculoService problemaVeiculoService) {
        this.problemaVeiculoService = problemaVeiculoService;
    }

    @GetMapping("/api/garagem/{id}/problemas")
    public ResponseEntity<List<ProblemaVeiculoRequest.Response>> listarProblemasDoVeiculo(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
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

    @PostMapping("/api/garagem/{id}/problemas")
    public ResponseEntity<ProblemaVeiculoRequest.Response> registrarProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) ProblemaVeiculoRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        ProblemaVeiculo criado = problemaVeiculoService.registrarProblema(id, idUsuario, request);
        BigDecimal custoEstimado = problemaVeiculoService.calcularCustoEstimadoReparo(criado);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ProblemaVeiculoRequest.Response.de(criado, custoEstimado));
    }

    @PatchMapping("/api/problemas/{id}")
    public ResponseEntity<ProblemaVeiculoRequest.Response> atualizarOuResolverProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) ProblemaVeiculoRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        ProblemaVeiculo atualizado = problemaVeiculoService.atualizarOuResolverProblema(id, idUsuario, request);
        BigDecimal custoEstimado = problemaVeiculoService.calcularCustoEstimadoReparo(atualizado);
        return ResponseEntity.ok(ProblemaVeiculoRequest.Response.de(atualizado, custoEstimado));
    }

    @DeleteMapping("/api/problemas/{id}")
    public ResponseEntity<Void> removerProblema(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        problemaVeiculoService.removerProblema(id, idUsuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/problemas/{id}/pecas-sugeridas")
    public ResponseEntity<List<PecaRequest.Response>> listarPecasSugeridas(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<PecaRequest.Response> resposta = problemaVeiculoService.sugerirMelhoresPecas(id, idUsuario)
                .stream()
                .map(PecaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }
}
