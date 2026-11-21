package br.edu.veiculos.dto;

import br.edu.veiculos.model.VeiculoCatalogo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Representação de um veículo do catálogo sugerido para troca a partir de uma avaliação (RF26, RN25, RN26).
 *
 * <p>RN26: {@code diferenca = precoCatalogo - valorAvaliado}:</p>
 * <ul>
 *   <li>Positiva: o usuário paga a diferença ({@code USUARIO_PAGA}).</li>
 *   <li>Negativa: o usuário recebe saldo ({@code USUARIO_RECEBE}).</li>
 *   <li>Zero: troca direta ({@code TROCA_DIRETA}).</li>
 * </ul>
 */
public record SugestaoTrocaResponse(
        Long veiculoCatalogoId,
        Long modeloId,
        String modeloNome,
        Long marcaId,
        String marcaNome,
        int anoFabricacao,
        int anoModelo,
        String cor,
        int quilometragem,
        String combustivel,
        String cambio,
        String placa,
        BigDecimal precoCatalogo,
        BigDecimal valorAvaliado,
        BigDecimal diferenca,
        BigDecimal distanciaPreco,
        String resultadoFinanceiro
) {
    public static SugestaoTrocaResponse de(VeiculoCatalogo veiculo, BigDecimal valorAvaliado) {
        BigDecimal preco = veiculo.getPreco().setScale(2, RoundingMode.HALF_UP);
        BigDecimal avaliado = valorAvaliado.setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferenca = preco.subtract(avaliado).setScale(2, RoundingMode.HALF_UP);
        BigDecimal distancia = diferenca.abs();

        String resultado;
        if (diferenca.signum() > 0) {
            resultado = "USUARIO_PAGA";
        } else if (diferenca.signum() < 0) {
            resultado = "USUARIO_RECEBE";
        } else {
            resultado = "TROCA_DIRETA";
        }

        return new SugestaoTrocaResponse(
                veiculo.getId(),
                veiculo.getModelo().getId(),
                veiculo.getModelo().getNome(),
                veiculo.getModelo().getMarca().getId(),
                veiculo.getModelo().getMarca().getNome(),
                veiculo.getAnoFabricacao(),
                veiculo.getAnoModelo(),
                veiculo.getCor(),
                veiculo.getQuilometragem(),
                veiculo.getCombustivel(),
                veiculo.getCambio(),
                veiculo.getPlaca(),
                preco,
                avaliado,
                diferenca,
                distancia,
                resultado
        );
    }
}
