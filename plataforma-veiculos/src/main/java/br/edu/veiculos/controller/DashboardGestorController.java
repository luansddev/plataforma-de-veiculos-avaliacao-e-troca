package br.edu.veiculos.controller;

import br.edu.veiculos.dto.DashboardGestorResponse;
import br.edu.veiculos.service.DashboardGestorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para os contadores do Painel do Gestor (RF16).
 */
@RestController
@SuppressWarnings("null")
public class DashboardGestorController {

    private final DashboardGestorService dashboardGestorService;

    public DashboardGestorController(DashboardGestorService dashboardGestorService) {
        this.dashboardGestorService = dashboardGestorService;
    }

    @GetMapping("/api/gestor/dashboard")
    public ResponseEntity<DashboardGestorResponse> obterDashboard() {
        return ResponseEntity.ok(dashboardGestorService.obterContadores());
    }
}
