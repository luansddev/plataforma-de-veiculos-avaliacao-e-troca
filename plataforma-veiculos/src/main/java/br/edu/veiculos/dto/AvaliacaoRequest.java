package br.edu.veiculos.dto;

import java.math.BigDecimal;

/**
 * Dados de entrada para solicitar a avaliação de um veículo da garagem (POST /api/avaliacoes - RF24, RN18 a RN22).
 */
public record AvaliacaoRequest(
        Long usuarioId,
        Long veiculoUsuarioId,
        Integer quilometragem,
        Integer latariaPintura,
        Integer pneusRodas,
        Integer motorCambio,
        Integer interior,
        Integer documentacao,
        Integer pontuacaoChecklist,
        BigDecimal valorFipeManual,
        String mesReferenciaFipe,
        Integer anoReferencia
) {
    public AvaliacaoRequest(Long veiculoUsuarioId,
                            Integer latariaPintura,
                            Integer pneusRodas,
                            Integer motorCambio,
                            Integer interior,
                            Integer documentacao) {
        this(null, veiculoUsuarioId, null, latariaPintura, pneusRodas, motorCambio, interior, documentacao, null, null, null, null);
    }
}
