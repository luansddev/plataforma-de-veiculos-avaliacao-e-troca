package br.edu.veiculos.dto;

import br.edu.veiculos.model.TipoProblema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada e saída para {@link TipoProblema} (RF13).
 */
public record TipoProblemaRequest(
        Long id,
        String nome,
        String descricao,
        BigDecimal maoDeObraEstimada,
        Boolean ativo
) {
    public TipoProblemaRequest(String nome, String descricao, BigDecimal maoDeObraEstimada) {
        this(null, nome, descricao, maoDeObraEstimada, null);
    }

    public record Response(
            Long id,
            String nome,
            String descricao,
            BigDecimal maoDeObraEstimada,
            boolean ativo,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(TipoProblema tipo) {
            return new Response(
                    tipo.getId(),
                    tipo.getNome(),
                    tipo.getDescricao(),
                    tipo.getMaoDeObraEstimada(),
                    tipo.isAtivo(),
                    tipo.getCriadoEm(),
                    tipo.getAtualizadoEm()
            );
        }
    }
}
