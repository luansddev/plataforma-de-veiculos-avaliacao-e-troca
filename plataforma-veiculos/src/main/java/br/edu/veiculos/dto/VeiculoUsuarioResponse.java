package br.edu.veiculos.dto;

import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.model.VeiculoUsuario;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representação de saída de um {@link VeiculoUsuario} na API REST.
 */
public record VeiculoUsuarioResponse(
        Long id,
        Long proprietarioId,
        String proprietarioNome,
        Long modeloId,
        String modeloNome,
        Long marcaId,
        String marcaNome,
        int anoModelo,
        String cor,
        int quilometragem,
        String combustivel,
        String cambio,
        String placa,
        LocalDate dataUltimaCalibragem,
        double pressaoDianteiraRecomendadaPsi,
        double pressaoTraseiraRecomendadaPsi,
        StatusVeiculoUsuario status,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static VeiculoUsuarioResponse de(VeiculoUsuario veiculo) {
        return new VeiculoUsuarioResponse(
                veiculo.getId(),
                veiculo.getProprietario().getId(),
                veiculo.getProprietario().getNome(),
                veiculo.getModelo().getId(),
                veiculo.getModelo().getNome(),
                veiculo.getModelo().getMarca().getId(),
                veiculo.getModelo().getMarca().getNome(),
                veiculo.getAnoModelo(),
                veiculo.getCor(),
                veiculo.getQuilometragem(),
                veiculo.getCombustivel(),
                veiculo.getCambio(),
                veiculo.getPlaca(),
                veiculo.getDataUltimaCalibragem(),
                veiculo.getModelo().getPressaoDianteiraPsi(),
                veiculo.getModelo().getPressaoTraseiraPsi(),
                veiculo.getStatus(),
                veiculo.getCriadoEm(),
                veiculo.getAtualizadoEm()
        );
    }
}

