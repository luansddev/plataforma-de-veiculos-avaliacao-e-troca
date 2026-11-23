package br.edu.veiculos.controller;

import br.edu.veiculos.config.SegurancaUtil;
import br.edu.veiculos.dto.PropostaTrocaRequest;
import br.edu.veiculos.dto.SugestaoTrocaResponse;
import br.edu.veiculos.model.PropostaTroca;
import br.edu.veiculos.service.PropostaTrocaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
 * Controlador REST para Sugestões de Troca e Fluxo de Propostas (RF26 a RF30, RN25 a RN31).
 */
@RestController
@SuppressWarnings("null")
public class PropostaTrocaController {

    private final PropostaTrocaService propostaTrocaService;

    public PropostaTrocaController(PropostaTrocaService propostaTrocaService) {
        this.propostaTrocaService = propostaTrocaService;
    }

    @GetMapping("/api/avaliacoes/{id}/sugestoes")
    public ResponseEntity<List<SugestaoTrocaResponse>> listarSugestoes(
            @PathVariable("id") Long avaliacaoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<SugestaoTrocaResponse> sugestoes = propostaTrocaService.sugerirVeiculosParaTroca(avaliacaoId, idUsuario);
        return ResponseEntity.ok(sugestoes);
    }

    @PostMapping("/api/avaliacoes/{id}/propostas")
    public ResponseEntity<PropostaTrocaRequest.Response> enviarProposta(
            @PathVariable("id") Long avaliacaoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) PropostaTrocaRequest request) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        PropostaTroca criada = propostaTrocaService.enviarProposta(avaliacaoId, idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PropostaTrocaRequest.Response.de(criada));
    }

    @GetMapping("/api/propostas")
    public ResponseEntity<List<PropostaTrocaRequest.Response>> listarPropostas(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        String perfil = SegurancaUtil.resolverPerfil(perfilHeader);
        List<PropostaTrocaRequest.Response> resposta = propostaTrocaService
                .listarPropostas(idUsuario, perfil)
                .stream()
                .map(PropostaTrocaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PatchMapping("/api/propostas/{id}/cancelar")
    public ResponseEntity<PropostaTrocaRequest.Response> cancelarProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = SegurancaUtil.resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        PropostaTroca cancelada = propostaTrocaService.cancelarPropostaPeloUsuario(propostaId, idUsuario);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(cancelada));
    }

    @PatchMapping("/api/propostas/{id}/aceitar")
    public ResponseEntity<PropostaTrocaRequest.Response> aceitarProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        Long idGestor = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        String perfil = SegurancaUtil.resolverPerfil(perfilHeader);
        PropostaTroca aceita = propostaTrocaService.aceitarPropostaPeloGestor(propostaId, idGestor, perfil);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(aceita));
    }

    @PatchMapping("/api/propostas/{id}/recusar")
    public ResponseEntity<PropostaTrocaRequest.Response> recusarProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        Long idGestor = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        String perfil = SegurancaUtil.resolverPerfil(perfilHeader);
        PropostaTroca recusada = propostaTrocaService.recusarPropostaPeloGestor(propostaId, idGestor, perfil);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(recusada));
    }

    @PatchMapping("/api/propostas/{id}/concluir")
    public ResponseEntity<PropostaTrocaRequest.Response> concluirProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        Long idGestor = SegurancaUtil.resolverUsuarioId(headerUsuarioId, null, null);
        String perfil = SegurancaUtil.resolverPerfil(perfilHeader);
        PropostaTroca concluida = propostaTrocaService.concluirPropostaPeloGestor(propostaId, idGestor, perfil);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(concluida));
    }
}
