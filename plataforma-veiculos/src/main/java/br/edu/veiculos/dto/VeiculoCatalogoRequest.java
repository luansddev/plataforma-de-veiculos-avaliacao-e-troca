package br.edu.veiculos.dto;

import java.math.BigDecimal;

/**
 * Dados de entrada para criação e atualização parcial (PATCH) de {@link br.edu.veiculos.model.VeiculoCatalogo}.
 */
public record VeiculoCatalogoRequest(
        Long id,
        Long modeloId,
        Integer anoFabricacao,
        Integer anoModelo,
        String cor,
        Integer quilometragem,
        String combustivel,
        String cambio,
        BigDecimal preco,
        String descricao,
        String fotoUrl,
        String placa
) {
    public VeiculoCatalogoRequest(Long modeloId,
                                  Integer anoFabricacao,
                                  Integer anoModelo,
                                  String cor,
                                  Integer quilometragem,
                                  String combustivel,
                                  String cambio,
                                  BigDecimal preco,
                                  String descricao,
                                  String fotoUrl,
                                  String placa) {
        this(null, modeloId, anoFabricacao, anoModelo, cor, quilometragem, combustivel, cambio, preco, descricao, fotoUrl, placa);
    }
}

