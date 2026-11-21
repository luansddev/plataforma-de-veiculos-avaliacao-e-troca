package br.edu.veiculos.dto;

import br.edu.veiculos.model.CacheFipe;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Resposta de consulta do valor de referência da Tabela FIPE (RF23, RN19, RNF14).
 */
public record FipeConsultaResponse(
        String chave,
        BigDecimal valorFipe,
        String mesReferencia,
        boolean origemCache,
        LocalDateTime consultadoEm
) {
    public static FipeConsultaResponse de(CacheFipe cache, boolean origemCache) {
        return new FipeConsultaResponse(
                cache.getChave(),
                cache.getValorFipe(),
                cache.getMesReferencia(),
                origemCache,
                cache.getConsultadoEm()
        );
    }
}
