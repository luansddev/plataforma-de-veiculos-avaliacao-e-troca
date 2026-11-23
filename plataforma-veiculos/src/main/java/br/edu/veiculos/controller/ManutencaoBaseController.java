package br.edu.veiculos.controller;

import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.service.ManutencaoBaseService;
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
 * Controlador REST para consulta e gestão de Tipos de Problema e Peças (RF13).
 *
 * <ul>
 *   <li>{@code GET /api/tipos-problema} e {@code GET /api/pecas} — Leitura aberta a usuários logados/público</li>
 *   <li>{@code POST, PATCH, DELETE /api/tipos-problema} — Escrita restrita ao Gestor (DELETE realiza soft delete)</li>
 *   <li>{@code POST, PATCH, DELETE /api/pecas} — Escrita restrita ao Gestor (DELETE realiza soft delete)</li>
 * </ul>
 */
@RestController
@SuppressWarnings("null")
public class ManutencaoBaseController {

    private final ManutencaoBaseService manutencaoBaseService;

    public ManutencaoBaseController(ManutencaoBaseService manutencaoBaseService) {
        this.manutencaoBaseService = manutencaoBaseService;
    }

    // =========================================================================
    // TIPOS DE PROBLEMA
    // =========================================================================

    @GetMapping("/api/tipos-problema")
    public ResponseEntity<List<TipoProblemaRequest.Response>> listarTiposProblema() {
        List<TipoProblemaRequest.Response> resposta = manutencaoBaseService.listarTiposProblema()
                .stream()
                .map(TipoProblemaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/tipos-problema/{id}")
    public ResponseEntity<TipoProblemaRequest.Response> buscarTipoProblemaPorId(@PathVariable("id") Long id) {
        TipoProblema tipo = manutencaoBaseService.buscarTipoProblemaPorId(id);
        return ResponseEntity.ok(TipoProblemaRequest.Response.de(tipo));
    }

    @PostMapping("/api/tipos-problema")
    public ResponseEntity<TipoProblemaRequest.Response> criarTipoProblema(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) TipoProblemaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        TipoProblema criado = manutencaoBaseService.criarTipoProblema(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TipoProblemaRequest.Response.de(criado));
    }

    @PatchMapping("/api/tipos-problema/{id}")
    public ResponseEntity<TipoProblemaRequest.Response> atualizarTipoProblemaPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) TipoProblemaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        TipoProblema atualizado = manutencaoBaseService.atualizarTipoProblema(id, request);
        return ResponseEntity.ok(TipoProblemaRequest.Response.de(atualizado));
    }

    @PatchMapping("/api/tipos-problema")
    public ResponseEntity<TipoProblemaRequest.Response> atualizarTipoProblema(
            @RequestParam(value = "id", required = false) Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) TipoProblemaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Long idAlvo = id != null ? id : (request != null ? request.id() : null);
        TipoProblema atualizado = manutencaoBaseService.atualizarTipoProblema(idAlvo, request);
        return ResponseEntity.ok(TipoProblemaRequest.Response.de(atualizado));
    }

    @DeleteMapping("/api/tipos-problema/{id}")
    public ResponseEntity<TipoProblemaRequest.Response> inativarTipoProblemaPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        TipoProblema inativado = manutencaoBaseService.inativarTipoProblema(id);
        return ResponseEntity.ok(TipoProblemaRequest.Response.de(inativado));
    }

    @DeleteMapping("/api/tipos-problema")
    public ResponseEntity<TipoProblemaRequest.Response> inativarTipoProblema(
            @RequestParam("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        TipoProblema inativado = manutencaoBaseService.inativarTipoProblema(id);
        return ResponseEntity.ok(TipoProblemaRequest.Response.de(inativado));
    }

    // =========================================================================
    // PEÇAS
    // =========================================================================

    @GetMapping("/api/pecas")
    public ResponseEntity<List<PecaRequest.Response>> listarPecas() {
        List<PecaRequest.Response> resposta = manutencaoBaseService.listarPecas()
                .stream()
                .map(PecaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/pecas/{id}")
    public ResponseEntity<PecaRequest.Response> buscarPecaPorId(@PathVariable("id") Long id) {
        Peca peca = manutencaoBaseService.buscarPecaPorId(id);
        return ResponseEntity.ok(PecaRequest.Response.de(peca));
    }

    @PostMapping("/api/pecas")
    public ResponseEntity<PecaRequest.Response> criarPeca(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) PecaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Peca criada = manutencaoBaseService.criarPeca(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PecaRequest.Response.de(criada));
    }

    @PatchMapping("/api/pecas/{id}")
    public ResponseEntity<PecaRequest.Response> atualizarPecaPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) PecaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Peca atualizada = manutencaoBaseService.atualizarPeca(id, request);
        return ResponseEntity.ok(PecaRequest.Response.de(atualizada));
    }

    @PatchMapping("/api/pecas")
    public ResponseEntity<PecaRequest.Response> atualizarPeca(
            @RequestParam(value = "id", required = false) Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) PecaRequest request) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Long idAlvo = id != null ? id : (request != null ? request.id() : null);
        Peca atualizada = manutencaoBaseService.atualizarPeca(idAlvo, request);
        return ResponseEntity.ok(PecaRequest.Response.de(atualizada));
    }

    @DeleteMapping("/api/pecas/{id}")
    public ResponseEntity<PecaRequest.Response> inativarPecaPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Peca inativada = manutencaoBaseService.inativarPeca(id);
        return ResponseEntity.ok(PecaRequest.Response.de(inativada));
    }

    @DeleteMapping("/api/pecas")
    public ResponseEntity<PecaRequest.Response> inativarPeca(
            @RequestParam("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        manutencaoBaseService.validarPermissaoGestor(usuarioId, perfilHeader);
        Peca inativada = manutencaoBaseService.inativarPeca(id);
        return ResponseEntity.ok(PecaRequest.Response.de(inativada));
    }
}
