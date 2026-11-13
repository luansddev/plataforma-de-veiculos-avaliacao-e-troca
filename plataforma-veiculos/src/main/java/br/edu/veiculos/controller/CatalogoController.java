package br.edu.veiculos.controller;

import br.edu.veiculos.dto.AlterarStatusVeiculoCatalogoRequest;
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

import java.util.List;

/**
 * Controlador REST para o Catálogo de Veículos (listagem pública e gestão pelo gestor).
 *
 * <ul>
 *   <li>{@code GET /api/catalogo} — Listagem pública com paginação (RN05: apenas DISPONIVEL e RESERVADO)</li>
 *   <li>{@code GET /api/catalogo/{id}} — Detalhes de um veículo do catálogo</li>
 *   <li>{@code GET /api/gestor/catalogo} — Listagem completa para o gestor (inclui VENDIDO)</li>
 *   <li>{@code POST /api/gestor/catalogo} — Cadastro de veículo no catálogo (RN06, RN08)</li>
 *   <li>{@code PATCH /api/gestor/catalogo/{id}} e {@code PATCH /api/gestor/catalogo} — Atualização de veículo</li>
 *   <li>{@code DELETE /api/gestor/catalogo/{id}} e {@code DELETE /api/gestor/catalogo} — Remoção de veículo</li>
 *   <li>{@code PATCH /api/gestor/catalogo/{id}/status} — Alteração de status do veículo</li>
 * </ul>
 */
@RestController
public class CatalogoController {

    private final VeiculoCatalogoService veiculoCatalogoService;

    public CatalogoController(VeiculoCatalogoService veiculoCatalogoService) {
        this.veiculoCatalogoService = veiculoCatalogoService;
    }

    /**
     * RF05 / RN05 / RNF06: Listagem pública paginada de veículos com status DISPONIVEL ou RESERVADO.
     */
    @GetMapping("/api/catalogo")
    public ResponseEntity<PaginaResponse<VeiculoCatalogoResponse>> listarCatalogoPublico(
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(defaultValue = "12") int limite) {
        Page<VeiculoCatalogo> page = veiculoCatalogoService.listarCatalogoPublico(pagina, limite);
        return ResponseEntity.ok(PaginaResponse.de(page, VeiculoCatalogoResponse::de));
    }

    /**
     * RF08: Consulta de detalhes de um veículo do catálogo pelo ID.
     */
    @GetMapping("/api/catalogo/{id}")
    public ResponseEntity<VeiculoCatalogoResponse> buscarPorId(@PathVariable Long id) {
        VeiculoCatalogo veiculo = veiculoCatalogoService.buscarPorId(id);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(veiculo));
    }

    /**
     * RF11: Listagem completa para o gestor (incluindo veículos com status VENDIDO).
     */
    @GetMapping("/api/gestor/catalogo")
    public ResponseEntity<List<VeiculoCatalogoResponse>> listarTodosParaGestor() {
        List<VeiculoCatalogoResponse> resposta = veiculoCatalogoService.listarTodosParaGestor()
                .stream()
                .map(VeiculoCatalogoResponse::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    /**
     * RF11 / RN06 / RN08: Cadastra um novo veículo no catálogo.
     */
    @PostMapping("/api/gestor/catalogo")
    public ResponseEntity<VeiculoCatalogoResponse> cadastrar(
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        VeiculoCatalogo criado = veiculoCatalogoService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(VeiculoCatalogoResponse.de(criado));
    }

    /**
     * RF11 / RN06 / RN08: Atualiza um veículo do catálogo pelo ID na rota.
     */
    @PatchMapping("/api/gestor/catalogo/{id}")
    public ResponseEntity<VeiculoCatalogoResponse> atualizarPorId(
            @PathVariable Long id,
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        VeiculoCatalogo atualizado = veiculoCatalogoService.atualizar(id, request);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    /**
     * RF11 / RN06 / RN08: Sobrecarga que aceita o ID via parâmetro ou no corpo do JSON em PATCH /api/gestor/catalogo.
     */
    @PatchMapping("/api/gestor/catalogo")
    public ResponseEntity<VeiculoCatalogoResponse> atualizar(
            @RequestParam(required = false) Long id,
            @RequestBody(required = false) VeiculoCatalogoRequest request) {
        Long idAlvo = id != null ? id : (request != null ? request.id() : null);
        VeiculoCatalogo atualizado = veiculoCatalogoService.atualizar(idAlvo, request);
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    /**
     * RF11: Altera o status do veículo do catálogo (DISPONIVEL, RESERVADO ou VENDIDO).
     */
    @PatchMapping("/api/gestor/catalogo/{id}/status")
    public ResponseEntity<VeiculoCatalogoResponse> alterarStatus(
            @PathVariable Long id,
            @RequestBody(required = false) AlterarStatusVeiculoCatalogoRequest request) {
        VeiculoCatalogo atualizado = veiculoCatalogoService.alterarStatus(
                id,
                request != null ? request.status() : null
        );
        return ResponseEntity.ok(VeiculoCatalogoResponse.de(atualizado));
    }

    /**
     * RF11: Remove um veículo do catálogo pelo ID na rota.
     */
    @DeleteMapping("/api/gestor/catalogo/{id}")
    public ResponseEntity<Void> removerPorId(@PathVariable Long id) {
        veiculoCatalogoService.remover(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * RF11: Sobrecarga que permite remover via parâmetro ?id= em DELETE /api/gestor/catalogo.
     */
    @DeleteMapping("/api/gestor/catalogo")
    public ResponseEntity<Void> remover(@RequestParam Long id) {
        veiculoCatalogoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}

