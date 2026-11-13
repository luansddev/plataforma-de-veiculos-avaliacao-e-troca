package br.edu.veiculos.controller;

import br.edu.veiculos.dto.MarcaRequest;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.service.CadastrosBaseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para os cadastros-base de Marcas e Modelos (RF10, RN07).
 */
@RestController
public class CadastrosBaseController {

    private final CadastrosBaseService cadastrosBaseService;

    public CadastrosBaseController(CadastrosBaseService cadastrosBaseService) {
        this.cadastrosBaseService = cadastrosBaseService;
    }

    @GetMapping("/api/marcas")
    public ResponseEntity<List<MarcaRequest.Response>> listarMarcas() {
        List<MarcaRequest.Response> resposta = cadastrosBaseService.listarMarcas()
                .stream()
                .map(MarcaRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/marcas/{id}/modelos")
    public ResponseEntity<List<ModeloRequest.Response>> listarModelosPorMarca(@PathVariable Long id) {
        List<ModeloRequest.Response> resposta = cadastrosBaseService.listarModelosPorMarca(id)
                .stream()
                .map(ModeloRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/api/marcas")
    public ResponseEntity<MarcaRequest.Response> criarMarca(
            @RequestBody(required = false) MarcaRequest request) {
        Marca criada = cadastrosBaseService.criarMarca(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(MarcaRequest.Response.de(criada));
    }

    @PatchMapping("/api/marcas/{id}")
    public ResponseEntity<MarcaRequest.Response> atualizarMarca(
            @PathVariable Long id,
            @RequestBody(required = false) MarcaRequest request) {
        Marca atualizada = cadastrosBaseService.atualizarMarca(id, request);
        return ResponseEntity.ok(MarcaRequest.Response.de(atualizada));
    }

    /**
     * RN07: DELETE inativa a marca, preservando o registro e os vínculos no banco.
     */
    @DeleteMapping("/api/marcas/{id}")
    public ResponseEntity<MarcaRequest.Response> inativarMarca(@PathVariable Long id) {
        Marca inativada = cadastrosBaseService.excluirOuInativarMarca(id);
        return ResponseEntity.ok(MarcaRequest.Response.de(inativada));
    }

    @GetMapping("/api/modelos")
    public ResponseEntity<List<ModeloRequest.Response>> listarModelos() {
        List<ModeloRequest.Response> resposta = cadastrosBaseService.listarModelos()
                .stream()
                .map(ModeloRequest.Response::de)
                .toList();
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/api/modelos")
    public ResponseEntity<ModeloRequest.Response> criarModelo(
            @RequestBody(required = false) ModeloRequest request) {
        Modelo criado = cadastrosBaseService.criarModelo(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ModeloRequest.Response.de(criado));
    }

    @PatchMapping("/api/modelos/{id}")
    public ResponseEntity<ModeloRequest.Response> atualizarModelo(
            @PathVariable Long id,
            @RequestBody(required = false) ModeloRequest request) {
        Modelo atualizado = cadastrosBaseService.atualizarModelo(id, request);
        return ResponseEntity.ok(ModeloRequest.Response.de(atualizado));
    }

    /**
     * RN07: DELETE inativa o modelo, preservando o registro e os veículos vinculados no banco.
     */
    @DeleteMapping("/api/modelos/{id}")
    public ResponseEntity<ModeloRequest.Response> inativarModelo(@PathVariable Long id) {
        Modelo inativado = cadastrosBaseService.excluirOuInativarModelo(id);
        return ResponseEntity.ok(ModeloRequest.Response.de(inativado));
    }
}

