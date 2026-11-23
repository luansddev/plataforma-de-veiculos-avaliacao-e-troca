package br.edu.veiculos.dto;

import br.edu.veiculos.model.PlanoManutencao;

import java.time.LocalDateTime;

/**
 * Dados de entrada e saída para {@link PlanoManutencao} (RF14, RN15).
 */
public record PlanoManutencaoRequest(
        Long id,
        Long modeloId,
        String item,
        Integer intervaloKm,
        Integer intervaloMeses,
        String observacao
) {
    public PlanoManutencaoRequest(Long modeloId,
                                  String item,
                                  Integer intervaloKm,
                                  Integer intervaloMeses,
                                  String observacao) {
        this(null, modeloId, item, intervaloKm, intervaloMeses, observacao);
    }

    public record Response(
            Long id,
            Long modeloId,
            String modeloNome,
            String marcaNome,
            String item,
            Integer intervaloKm,
            Integer intervaloMeses,
            String observacao,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(PlanoManutencao plano) {
            return new Response(
                    plano.getId(),
                    plano.getModelo().getId(),
                    plano.getModelo().getNome(),
                    plano.getModelo().getMarca().getNome(),
                    plano.getItem(),
                    plano.getIntervaloKm(),
                    plano.getIntervaloMeses(),
                    plano.getObservacao(),
                    plano.getCriadoEm(),
                    plano.getAtualizadoEm()
            );
        }
    }
}
