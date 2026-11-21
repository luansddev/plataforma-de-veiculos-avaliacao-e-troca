package br.edu.veiculos.dto;

import java.math.BigDecimal;

/**
 * Dados de entrada para ajuste do valor da avaliação pelo gestor (PATCH /api/avaliacoes/{id}/ajuste - RN23).
 */
public record AjusteAvaliacaoRequest(
        BigDecimal valorFinal,
        String justificativa,
        String ajustadoPor
) {
    public AjusteAvaliacaoRequest(BigDecimal valorFinal, String justificativa) {
        this(valorFinal, justificativa, null);
    }
}
