package br.edu.veiculos.dto;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;

/**
 * Dados de entrada para alteração do status de um veículo do catálogo (PATCH /api/gestor/catalogo/{id}/status).
 */
public record AlterarStatusVeiculoCatalogoRequest(
        StatusVeiculoCatalogo status
) {
}

