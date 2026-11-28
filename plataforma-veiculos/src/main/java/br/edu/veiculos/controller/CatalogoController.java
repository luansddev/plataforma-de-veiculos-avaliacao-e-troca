package br.edu.veiculos.controller;

import br.edu.veiculos.dto.AlterarStatusVeiculoCatalogoRequest;
import br.edu.veiculos.dto.FiltroCatalogoRequest;
import br.edu.veiculos.dto.PaginaResponse;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.dto.VeiculoCatalogoResponse;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.service.VeiculoCatalogoService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Controlador REST para o Catálogo de Veículos (listagem pública com filtros avançados e gestão pelo gestor).
 */
@RestController
@SuppressWarnings("null")
public class CatalogoController {

    private final VeiculoCatalogoService veiculoCatalogoService;

    public CatalogoController(VeiculoCatalogoService veiculoCatalogoService) {
        this.veiculoCatalogoService = veiculoCatalogoService;
    }

    @GetMapping("/api/catalogo")
    public ResponseEntity<PaginaResponse<VeiculoCatalogoResponse>> listarCatalogoPublico(
            @RequestParam(value = "pagina", defaultValue = "1") int pagina,
            @RequestParam(value = "limite", defaultValue = "12") int limite,
            @RequestParam(value = "marca", required = false) String marca,
            @RequestParam(value = "modelo", required = false) String modelo,
            @RequestParam(value = "precoMin", required = false) BigDecimal precoMin,
            @RequestParam(value = "precoMax", required = false) BigDecimal precoMax,
            @RequestParam(value = "anoMin", required = false) Integer anoMin,
            @RequestParam(value = "anoMax", required = false) Integer anoMax,
            @RequestParam(value = "kmMax", required = false) Integer kmMax,
            @RequestParam(value = "combustivel", required = false) String combustivel,
            @RequestParam(value = "cambio", required = false) String cambio,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "ordem", required = false) String ordem) {
        FiltroCatalogoRequest filtro = new FiltroCatalogoRequest(
                marca, modelo, precoMin, precoMax, anoMin, anoMax, kmMax, combustivel, cambio, categoria, q, ordem
        );
        Page<VeiculoCatalogo> page = veiculoCatalogoService.listarCatalogoPublico(pagina, limite, filtro);
        return ResponseEntity.ok(PaginaResponse.de(page, VeiculoCatalogoResponse::de));
    }

    @GetMapping("/api/catalogo/{id}")
    public ResponseEntity<VeiculoCatalogoResponse> buscarPorId(@PathVariable("id") Long id) {
        VeiculoCatalogo veiculo = veiculoCatalogoService.buscarPorId(id);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(veiculo));
    }

    @GetMapping("/api/gestor/catalogo")
    public ResponseEntity<List<VeiculoCatalogoResponse>> listarTodosParaGestor() {
        List<VeiculoCatalogoResponse> resposta = veiculoCatalogoService.listarTodosParaGestor()
                .stream()
                .map(VeiculoCatalogoResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/api/gestor/catalogo")
    public ResponseEntity<VeiculoCatalogoResponse> cadastrar(
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        VeiculoCatalogo criado = veiculoCatalogoService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(VeiculoCatalogoResponse.de(criado));
    }

    @PatchMapping("/api/gestor/catalogo/{id}")
    public ResponseEntity<VeiculoCatalogoResponse> atualizarPorId(
            @PathVariable("id") Long id,
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        VeiculoCatalogo atualizado = veiculoCatalogoService.atualizar(id, request);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    @PatchMapping("/api/gestor/catalogo")
    public ResponseEntity<VeiculoCatalogoResponse> atualizar(
            @RequestParam(value = "id", required = false) Long id,
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        Long idAlvo = id != null ? id : (request != null ? request.id() : null);
        VeiculoCatalogo atualizado = veiculoCatalogoService.atualizar(idAlvo, request);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    @PatchMapping("/api/gestor/catalogo/{id}/status")
    public ResponseEntity<VeiculoCatalogoResponse> alterarStatus(
            @PathVariable("id") Long id,
            @RequestBody(required = false) AlterarStatusVeiculoCatalogoRequest request) {
        VeiculoCatalogo atualizado = veiculoCatalogoService.alterarStatus(
                id,
                request != null ? request.status() : null
        );
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    @DeleteMapping("/api/gestor/catalogo/{id}")
    public ResponseEntity<Void> removerPorId(@PathVariable("id") Long id) {
        veiculoCatalogoService.remover(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/gestor/catalogo")
    public ResponseEntity<Void> remover(@RequestParam("id") Long id) {
        veiculoCatalogoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
