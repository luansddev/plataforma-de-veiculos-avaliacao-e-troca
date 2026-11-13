package br.edu.veiculos.dto;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.model.VeiculoCatalogo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representação de saída de um {@link VeiculoCatalogo} na API REST.
 */
public record VeiculoCatalogoResponse(
        Long id,
        Long modeloId,
        String modeloNome,
        Long marcaId,
        String marcaNome,
        String categoria,
        int anoFabricacao,
        int anoModelo,
        String cor,
        int quilometragem,
        String combustivel,
        String cambio,
        BigDecimal preco,
        String descricao,
        String fotoUrl,
        String placa,
        StatusVeiculoCatalogo status,
        LocalDateTime reservadoAte,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static VeiculoCatalogoResponse de(VeiculoCatalogo veiculo) {
        return new VeiculoCatalogoResponse(
                veiculo.getId(),
                veiculo.getModelo().getId(),
                veiculo.getModelo().getNome(),
                veiculo.getModelo().getMarca().getId(),
                veiculo.getModelo().getMarca().getNome(),
                veiculo.getModelo().getCategoria(),
                veiculo.getAnoFabricacao(),
                veiculo.getAnoModelo(),
                veiculo.getCor(),
                veiculo.getQuilometragem(),
                veiculo.getCombustivel(),
                veiculo.getCambio(),
                veiculo.getPreco(),
                veiculo.getDescricao(),
                veiculo.getFotoUrl(),
                veiculo.getPlaca(),
                veiculo.getStatus(),
                veiculo.getReservadoAte(),
                veiculo.getCriadoEm(),
                veiculo.getAtualizadoEm()
        );
    }
}

