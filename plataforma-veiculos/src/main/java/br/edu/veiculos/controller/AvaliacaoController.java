package br.edu.veiculos.controller;

import br.edu.veiculos.dto.AjusteAvaliacaoRequest;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.AvaliacaoResponse;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.service.AvaliacaoService;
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
 * Controlador REST para Avaliação de Veículos (RF24, RF25, RN18 a RN24).
 *
 * <ul>
 *   <li>{@code POST /api/avaliacoes} — Cria avaliação com checklist e retorna detalhamento completo (Usuário)</li>
 *   <li>{@code GET /api/avaliacoes} — Lista avaliações (Usuário vê as suas, Gestor vê todas - RN03)</li>
 *   <li>{@code GET /api/avaliacoes/{id}} — Detalhamento de uma avaliação (Usuário dono ou Gestor - RN03)</li>
 *   <li>{@code PATCH /api/avaliacoes/{id}/ajuste} — Ajuste de valor em até 10% com justificativa (Gestor - RN23)</li>
 * </ul>
 */
@RestController
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    public AvaliacaoController(AvaliacaoService avaliacaoService) {
        this.avaliacaoService = avaliacaoService;
    }

    @PostMapping("/api/avaliacoes")
    public ResponseEntity<AvaliacaoResponse> criarAvaliacao(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId,
            @RequestBody(required = false) AvaliacaoRequest request) {
        Long idUsuario = resolverUsuarioId(
                headerUsuarioId,
                paramUsuarioId,
                request != null ? request.usuarioId() : null
        );
        Avaliacao criada = avaliacaoService.solicitarAvaliacao(idUsuario, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(AvaliacaoResponse.de(criada));
    }

    @GetMapping("/api/avaliacoes")
    public ResponseEntity<List<AvaliacaoResponse>> listarAvaliacoes(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        List<AvaliacaoResponse> resposta = avaliacaoService.listarAvaliacoes(idUsuario, perfilHeader)
                .stream()
                .map(AvaliacaoResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/avaliacoes/{id}")
    public ResponseEntity<AvaliacaoResponse> buscarPorId(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestParam(value = "usuarioId", required = false) Long paramUsuarioId) {
        Long idUsuario = resolverUsuarioId(headerUsuarioId, paramUsuarioId, null);
        Avaliacao avaliacao = avaliacaoService.buscarPorId(id, idUsuario, perfilHeader);
        return ResponseEntity.ok(AvaliacaoResponse.de(avaliacao));
    }

    @PatchMapping("/api/avaliacoes/{id}/ajuste")
    public ResponseEntity<AvaliacaoResponse> ajustarValor(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long headerUsuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) AjusteAvaliacaoRequest request) {
        Avaliacao ajustada = avaliacaoService.ajustarValorPeloGestor(id, request, headerUsuarioId, perfilHeader);
        return ResponseEntity.ok(AvaliacaoResponse.de(ajustada));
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
