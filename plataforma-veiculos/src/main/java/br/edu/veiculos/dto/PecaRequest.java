package br.edu.veiculos.dto;

import br.edu.veiculos.model.Peca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada e saída para {@link Peca} (RF13).
 */
public record PecaRequest(
        Long id,
        Long tipoProblemaId,
        Long modeloId,
        Boolean universal,
        String nome,
        String marcaPeca,
        BigDecimal preco,
        Integer vidaUtilKm,
        Integer notaQualidade,
        Boolean ativa
) {
    public PecaRequest(Long tipoProblemaId,
                       Long modeloId,
                       String nome,
                       String marcaPeca,
                       BigDecimal preco,
                       Integer vidaUtilKm,
                       Integer notaQualidade) {
        this(null, tipoProblemaId, modeloId, modeloId == null, nome, marcaPeca, preco, vidaUtilKm, notaQualidade, null);
    }

    public record Response(
            Long id,
            Long tipoProblemaId,
            String tipoProblemaNome,
            Long modeloId,
            String modeloNome,
            boolean universal,
            String nome,
            String marcaPeca,
            BigDecimal preco,
            int vidaUtilKm,
            int notaQualidade,
            BigDecimal custoPorMilKm,
            boolean ativa,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(Peca peca) {
            return new Response(
                    peca.getId(),
                    peca.getTipoProblema().getId(),
                    peca.getTipoProblema().getNome(),
                    peca.getModelo() != null ? peca.getModelo().getId() : null,
                    peca.getModelo() != null ? peca.getModelo().getNome() : null,
                    peca.isUniversal(),
                    peca.getNome(),
                    peca.getMarcaPeca(),
                    peca.getPreco(),
                    peca.getVidaUtilKm(),
                    peca.getNotaQualidade(),
                    peca.calcularCustoPorMilKm(),
                    peca.isAtiva(),
                    peca.getCriadoEm(),
                    peca.getAtualizadoEm()
            );
        }
    }
}
