package br.edu.veiculos.dto;

import java.time.LocalDate;

/**
 * Dados de entrada para cadastro e atualização parcial (PATCH) de {@link br.edu.veiculos.model.VeiculoUsuario}.
 */
public record VeiculoUsuarioRequest(
        Long usuarioId,
        Long modeloId,
        Integer anoModelo,
        String cor,
        Integer quilometragem,
        String combustivel,
        String cambio,
        String placa,
        LocalDate dataUltimaCalibragem
) {
    public VeiculoUsuarioRequest(Long modeloId,
                                 Integer anoModelo,
                                 String cor,
                                 Integer quilometragem,
                                 String combustivel,
                                 String cambio,
                                 String placa) {
        this(null, modeloId, anoModelo, cor, quilometragem, combustivel, cambio, placa, null);
    }
}

