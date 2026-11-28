package br.edu.veiculos.dto;

import java.math.BigDecimal;

/**
 * Parâmetros opcionais de filtragem, busca textual e ordenação para o catálogo público (RF06 e RF07).
 */
public record FiltroCatalogoRequest(
        String marca,
        String modelo,
        BigDecimal precoMin,
        BigDecimal precoMax,
        Integer anoMin,
        Integer anoMax,
        Integer kmMax,
        String combustivel,
        String cambio,
        String categoria,
        String q,
        String ordem
) {
    public static FiltroCatalogoRequest vazio() {
        return new FiltroCatalogoRequest(null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
