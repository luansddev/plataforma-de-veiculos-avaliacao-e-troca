package br.edu.veiculos.dto;

/**
 * Contadores consolidados do Painel do Gestor (GET /api/gestor/dashboard - RF16).
 */
public record DashboardGestorResponse(
        long veiculosDisponiveis,
        long veiculosReservados,
        long veiculosVendidos,
        long totalVeiculosCatalogo,
        long avaliacoesDoMes,
        long propostasPendentes
) {
}
