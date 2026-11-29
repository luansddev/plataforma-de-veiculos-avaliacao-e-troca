package br.edu.veiculos.dto;

import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.model.PropostaTroca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada e saída para {@link PropostaTroca} (RF27 a RF30, RN26 a RN31).
 */
public record PropostaTrocaRequest(
        Long usuarioId,
        Long veiculoCatalogoId
) {
    public PropostaTrocaRequest(Long veiculoCatalogoId) {
        this(null, veiculoCatalogoId);
    }

    public record Response(
            Long id,
            Long avaliacaoId,
            Long proprietarioId,
            String proprietarioNome,
            Long veiculoUsuarioId,
            String marcaVeiculoUsuario,
            String modeloVeiculoUsuario,
            String placaVeiculoUsuario,
            StatusVeiculoUsuario statusVeiculoUsuario,
            Long veiculoCatalogoId,
            String modeloVeiculoCatalogo,
            String marcaVeiculoCatalogo,
            String placaVeiculoCatalogo,
            String fotoUrlVeiculoCatalogo,
            StatusVeiculoCatalogo statusVeiculoCatalogo,
            LocalDateTime reservadoAte,
            BigDecimal precoCatalogo,
            BigDecimal valorAvaliado,
            BigDecimal diferenca,
            String resultadoFinanceiro,
            StatusPropostaTroca status,
            String decididoPor,
            LocalDateTime decididoEm,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(PropostaTroca p) {
            BigDecimal dif = p.getDiferenca();
            String resultado;
            if (dif.signum() > 0) {
                resultado = "USUARIO_PAGA";
            } else if (dif.signum() < 0) {
                resultado = "USUARIO_RECEBE";
            } else {
                resultado = "TROCA_DIRETA";
            }

            return new Response(
                    p.getId(),
                    p.getAvaliacao().getId(),
                    p.getAvaliacao().getVeiculoUsuario().getProprietario().getId(),
                    p.getAvaliacao().getVeiculoUsuario().getProprietario().getNome(),
                    p.getAvaliacao().getVeiculoUsuario().getId(),
                    p.getAvaliacao().getVeiculoUsuario().getModelo().getMarca().getNome(),
                    p.getAvaliacao().getVeiculoUsuario().getModelo().getNome(),
                    p.getAvaliacao().getVeiculoUsuario().getPlaca(),
                    p.getAvaliacao().getVeiculoUsuario().getStatus(),
                    p.getVeiculoCatalogo().getId(),
                    p.getVeiculoCatalogo().getModelo().getNome(),
                    p.getVeiculoCatalogo().getModelo().getMarca().getNome(),
                    p.getVeiculoCatalogo().getPlaca(),
                    p.getVeiculoCatalogo().getFotoUrl(),
                    p.getVeiculoCatalogo().getStatus(),
                    p.getVeiculoCatalogo().getReservadoAte(),
                    p.getPrecoCatalogo(),
                    p.getValorAvaliado(),
                    dif,
                    resultado,
                    p.getStatus(),
                    p.getDecididoPor(),
                    p.getDecididoEm(),
                    p.getCriadoEm(),
                    p.getAtualizadoEm()
            );
        }
    }
}
