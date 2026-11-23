package br.edu.veiculos.controller;

import br.edu.veiculos.config.SegurancaUtil;
import br.edu.veiculos.dto.CalibragemRequest;
import br.edu.veiculos.dto.ManutencaoRealizadaRequest;
import br.edu.veiculos.dto.PlanoManutencaoRequest;
import br.edu.veiculos.model.ManutencaoRealizada;
import br.edu.veiculos.model.PlanoManutencao;
import br.edu.veiculos.service.ManutencaoVeiculoService;
import br.edu.veiculos.service.PlanoManutencaoService;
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
 * Controlador REST para Planos de Manutenção por Modelo (RF14), Revisões da Garagem (RF21, RN15, RN16)
 * e Calibragem dos Pneus (RF22, RN17).
 */
@RestController
@SuppressWarnings("null")
public class ManutencaoController {

    private final PlanoManutencaoService planoManutencaoService;
    private final ManutencaoVeiculoService manutencaoVeiculoService;

    public ManutencaoController(PlanoManutencaoService planoManutencaoService,
                                ManutencaoVeiculoService manutencaoVeiculoService) {
        this.planoManutencaoService = planoManutencaoService;
        this.manutencaoVeiculoService = manutencaoVeiculoService;
    }

    // =========================================================================
    // PLANOS DE MANUTENÇÃO POR MODELO (RF14)
    // =========================================================================

    @GetMapping("/api/planos-manutencao")
    public ResponseEntity<List<PlanoManutencaoRequest.Response>> listarPlanos(
            @RequestParam(value = "modeloId", required = false) Long modeloId) {
        List<PlanoManutencaoRequest.Response> resposta = planoManutencaoService.listar(modeloId)
                .stream()
                .map(PlanoManutencaoRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/planos-manutencao/{id}")
    public ResponseEntity<PlanoManutencaoRequest.Response> buscarPlanoPorId(@PathVariable("id") Long id) {
        PlanoManutencao plano = planoManutencaoService.buscarPorId(id);
        return ResponseEntity.ok(PlanoManutencaoRequest.Response.de(plano));
    }

    @PostMapping("/api/planos-manutencao")
    public ResponseEntity<PlanoManutencaoRequest.Response> criarPlano(
            @RequestBody(required = false) PlanoManutencaoRequest request) {
        PlanoManutencao criado = planoManutencaoService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PlanoManutencaoRequest.Response.de(criado));
    }

    @PatchMapping("/api/planos-manutencao/{id}")
    public ResponseEntity<PlanoManutencaoRequest.Response> atualizarPlanoPorId(
            @PathVariable("id") Long id,
            @RequestBody(required = false) PlanoManutencaoRequest request) {
        PlanoManutencao atualizado = planoManutencaoService.atualizar(id, request);
        return ResponseEntity.ok(PlanoManutencaoRequest.Response.de(atualizado));
    }

    @PatchMapping("/api/planos-manutencao")
    public ResponseEntity<PlanoManutencaoRequest.Response> atualizarPlano(
            @RequestParam(value = "id", required = false) Long id,
            @RequestBody(required = false) PlanoManutencaoRequest request) {
        Long idAlvo = id != null ? id : (request != null ? request.id() : null);
        PlanoManutencao atualizado = planoManutencaoService.atualizar(idAlvo, request);
        return ResponseEntity.ok(PlanoManutencaoRequest.Response.de(atualizado));
    }

    @DeleteMapping("/api/planos-manutencao/{id}")
    public ResponseEntity<Void> removerPlanoPorId(@PathVariable("id") Long id) {
        planoManutencaoService.remover(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/planos-manutencao")
    public ResponseEntity<Void> removerPlano(@RequestParam("id") Long id) {
        planoManutencaoService.remover(id);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // REVISÕES E CALIBRAGEM DO VEÍCULO NA GARAGEM (RF21, RF22, RN15, RN16, RN17)
    // =========================================================================

    @GetMapping("/api/garagem/{id}/manutencoes")
    public ResponseEntity<ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse> consultarManutencoes(
            @PathVariable("id") Long veiculoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse painel =
                manutencaoVeiculoService.consultarManutencoesDoVeiculo(veiculoId, idUsuario);
        return ResponseEntity.ok(painel);
    }

    @PostMapping("/api/garagem/{id}/manutencoes")
    public ResponseEntity<ManutencaoRealizadaRequest.RegistroResponse> registrarManutencao(
            @PathVariable("id") Long veiculoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) ManutencaoRealizadaRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        ManutencaoRealizada criada = manutencaoVeiculoService.registrarManutencao(veiculoId, idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ManutencaoRealizadaRequest.RegistroResponse.de(criada));
    }

    @PatchMapping("/api/garagem/{id}/calibragem")
    public ResponseEntity<CalibragemRequest.Response> registrarCalibragem(
            @PathVariable("id") Long veiculoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) CalibragemRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        CalibragemRequest.Response resposta =
                manutencaoVeiculoService.registrarOuConsultarCalibragem(veiculoId, idUsuario, request);
        return ResponseEntity.ok(resposta);
    }
}
