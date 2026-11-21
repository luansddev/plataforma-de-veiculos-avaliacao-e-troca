package br.edu.veiculos.controller;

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
 *
 * <ul>
 *   <li>{@code GET /api/avaliacoes/{id}/sugestoes} — Sugestões de carros para troca (Usuário dono - RN25, RN26)</li>
 *   <li>{@code POST /api/avaliacoes/{id}/propostas} — Envio de proposta de troca (Usuário dono - RN27)</li>
 *   <li>{@code GET /api/propostas} — Lista de propostas (Usuário vê as suas, Gestor vê todas - RN03, RN30)</li>
 *   <li>{@code PATCH /api/propostas/{id}/cancelar} — Cancelar proposta pendente (Usuário dono - RN28)</li>
 *   <li>{@code PATCH /api/propostas/{id}/aceitar} — Aceitar proposta e reservar por 72h (Gestor - RN28, RN29)</li>
 *   <li>{@code PATCH /api/propostas/{id}/recusar} — Recusar proposta pendente (Gestor - RN28)</li>
 *   <li>{@code PATCH /api/propostas/{id}/concluir} — Concluir troca atomicamente (Gestor - RN28, RN30, RN31)</li>
 * </ul>
 */
@RestController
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
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<SugestaoTrocaResponse> sugestoes = propostaTrocaService.sugerirVeiculosParaTroca(avaliacaoId, idUsuario);
        return ResponseEntity.ok(sugestoes);
    }

    @PostMapping("/api/avaliacoes/{id}/propostas")
    public ResponseEntity<PropostaTrocaRequest.Response> enviarProposta(
            @PathVariable("id") Long avaliacaoId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) PropostaTrocaRequest request) {
        Long idUsuario = resolverUsuarioId(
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
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<PropostaTrocaRequest.Response> resposta = propostaTrocaService
                .listarPropostas(idUsuario, perfilHeader)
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
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        PropostaTroca cancelada = propostaTrocaService.cancelarPropostaPeloUsuario(propostaId, idUsuario);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(cancelada));
    }

    @PatchMapping("/api/propostas/{id}/aceitar")
    public ResponseEntity<PropostaTrocaRequest.Response> aceitarProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        PropostaTroca aceita = propostaTrocaService.aceitarPropostaPeloGestor(propostaId, headerUsuarioId, perfilHeader);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(aceita));
    }

    @PatchMapping("/api/propostas/{id}/recusar")
    public ResponseEntity<PropostaTrocaRequest.Response> recusarProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        PropostaTroca recusada = propostaTrocaService.recusarPropostaPeloGestor(propostaId, headerUsuarioId, perfilHeader);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(recusada));
    }

    @PatchMapping("/api/propostas/{id}/concluir")
    public ResponseEntity<PropostaTrocaRequest.Response> concluirProposta(
            @PathVariable("id") Long propostaId,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        PropostaTroca concluida = propostaTrocaService.concluirPropostaPeloGestor(propostaId, headerUsuarioId, perfilHeader);
        return ResponseEntity.ok(PropostaTrocaRequest.Response.de(conluidaOuValida(concluida)));
    }

    private PropostaTroca conluidaOuValida(PropostaTroca proposta) {
        return proposta;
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
