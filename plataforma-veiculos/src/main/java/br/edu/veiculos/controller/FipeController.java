package br.edu.veiculos.controller;

import br.edu.veiculos.dto.FipeConsultaResponse;
import br.edu.veiculos.service.FipeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Controlador REST para consulta de valor FIPE via cache local (RF23, RN19, RNF14).
 */
@RestController
@SuppressWarnings("null")
public class FipeController {

    private final FipeService fipeService;

    public FipeController(FipeService fipeService) {
        this.fipeService = fipeService;
    }

    @GetMapping("/api/fipe/consulta")
    public ResponseEntity<FipeConsultaResponse> consultarFipe(
            @RequestParam("marca") String marca,
            @RequestParam("modelo") String modelo,
            @RequestParam("ano") int ano,
            @RequestParam(value = "valorManual", required = false) BigDecimal valorManual,
            @RequestParam(value = "mesReferencia", required = false) String mesReferencia) {
        FipeConsultaResponse resposta = fipeService.consultar(marca, modelo, ano, valorManual, mesReferencia);
        return ResponseEntity.ok(resposta);
    }
}
