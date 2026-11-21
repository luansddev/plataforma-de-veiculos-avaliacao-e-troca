package br.edu.veiculos.dto;

import br.edu.veiculos.enums.GravidadeProblema;
import br.edu.veiculos.enums.StatusProblemaVeiculo;
import br.edu.veiculos.model.ProblemaVeiculo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada e saída para {@link ProblemaVeiculo} (RF19, RN10, RN13).
 */
public record ProblemaVeiculoRequest(
        Long usuarioId,
        Long tipoProblemaId,
        GravidadeProblema gravidade,
        String descricao,
        StatusProblemaVeiculo status,
        Boolean resolvido
) {
    public ProblemaVeiculoRequest(Long tipoProblemaId, GravidadeProblema gravidade, String descricao) {
        this(null, tipoProblemaId, gravidade, descricao, null, null);
    }

    public record Response(
            Long id,
            Long veiculoUsuarioId,
            String placaVeiculo,
            Long tipoProblemaId,
            String tipoProblemaNome,
            BigDecimal maoDeObraEstimada,
            BigDecimal custoEstimadoReparo,
            GravidadeProblema gravidade,
            String descricao,
            StatusProblemaVeiculo status,
            LocalDateTime resolvidoEm,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(ProblemaVeiculo problema, BigDecimal custoEstimadoReparo) {
            return new Response(
                    problema.getId(),
                    problema.getVeiculoUsuario().getId(),
                    problema.getVeiculoUsuario().getPlaca(),
                    problema.getTipoProblema().getId(),
                    problema.getTipoProblema().getNome(),
                    problema.getTipoProblema().getMaoDeObraEstimada(),
                    custoEstimadoReparo,
                    problema.getGravidade(),
                    problema.getDescricao(),
                    problema.getStatus(),
                    problema.getResolvidoEm(),
                    problema.getCriadoEm(),
                    problema.getAtualizadoEm()
            );
        }
    }
}
