package br.edu.veiculos.dto;

import br.edu.veiculos.enums.ClasseEstadoAvaliacao;
import br.edu.veiculos.enums.StatusAvaliacao;
import br.edu.veiculos.model.Avaliacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representação detalhada de saída de uma {@link Avaliacao} (RF25, RN19 a RN24).
 */
public record AvaliacaoResponse(
        Long id,
        Long veiculoUsuarioId,
        Long proprietarioId,
        String proprietarioNome,
        String marcaNome,
        String modeloNome,
        int anoModelo,
        String placa,
        BigDecimal valorFipe,
        String mesReferenciaFipe,
        int notaLatariaPintura,
        int notaPneusRodas,
        int notaMotorCambio,
        int notaInterior,
        int notaDocumentacao,
        int pontuacaoEstado,
        ClasseEstadoAvaliacao classeEstado,
        int kmAvaliado,
        BigDecimal fatorEstado,
        BigDecimal fatorKm,
        BigDecimal custoReparos,
        BigDecimal valorCalculado,
        BigDecimal valorFinal,
        String ajusteJustificativa,
        String ajustadoPor,
        LocalDateTime ajustadoEm,
        StatusAvaliacao status,
        LocalDateTime validaAte,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static AvaliacaoResponse de(Avaliacao a) {
        return new AvaliacaoResponse(
                a.getId(),
                a.getVeiculoUsuario().getId(),
                a.getVeiculoUsuario().getProprietario().getId(),
                a.getVeiculoUsuario().getProprietario().getNome(),
                a.getVeiculoUsuario().getModelo().getMarca().getNome(),
                a.getVeiculoUsuario().getModelo().getNome(),
                a.getVeiculoUsuario().getAnoModelo(),
                a.getVeiculoUsuario().getPlaca(),
                a.getValorFipe(),
                a.getMesReferenciaFipe(),
                a.getNotaLatariaPintura(),
                a.getNotaPneusRodas(),
                a.getNotaMotorCambio(),
                a.getNotaInterior(),
                a.getNotaDocumentacao(),
                a.getPontuacaoEstado(),
                a.getClasseEstado(),
                a.getKmAvaliado(),
                a.getFatorEstado(),
                a.getFatorKm(),
                a.getCustoReparos(),
                a.getValorCalculado(),
                a.getValorFinal(),
                a.getAjusteJustificativa(),
                a.getAjustadoPor(),
                a.getAjustadoEm(),
                a.getStatus(),
                a.getValidaAte(),
                a.getCriadoEm(),
                a.getAtualizadoEm()
        );
    }
}
