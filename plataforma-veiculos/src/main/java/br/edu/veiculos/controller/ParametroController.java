package br.edu.veiculos.controller;

import br.edu.veiculos.dto.ParametroRequest;
import br.edu.veiculos.service.ParametroService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para leitura e edição dos Parâmetros Globais do sistema pelo Gestor (RF15, RN24).
 */
@RestController
@SuppressWarnings("null")
public class ParametroController {

    private final ParametroService parametroService;

    public ParametroController(ParametroService parametroService) {
        this.parametroService = parametroService;
    }

    @GetMapping("/api/parametros")
    public ResponseEntity<List<ParametroRequest.Response>> listarParametros(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader) {
        parametroService.validarPermissaoGestor(usuarioId, perfilHeader);
        List<ParametroRequest.Response> resposta = parametroService.listarTodos()
                .stream()
                .map(ParametroRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PutMapping("/api/parametros")
    public ResponseEntity<List<ParametroRequest.Response>> atualizarParametros(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
            @RequestHeader(value = "X-Usuario-Perfil", required = false) String perfilHeader,
            @RequestBody(required = false) ParametroRequest request) {
        parametroService.validarPermissaoGestor(usuarioId, perfilHeader);
        List<ParametroRequest.Response> resposta = parametroService.atualizarEmLote(request)
                .stream()
                .map(ParametroRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }
}
