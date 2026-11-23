package br.edu.veiculos.dto;

import br.edu.veiculos.enums.StatusRevisao;
import br.edu.veiculos.model.ManutencaoRealizada;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados de entrada e saída para revisões realizadas e status do plano de manutenção de um veículo (RF21, RN15, RN16).
 */
public record ManutencaoRealizadaRequest(
        Long usuarioId,
        Long planoManutencaoId,
        LocalDate data,
        Integer km,
        String observacao
) {
    public ManutencaoRealizadaRequest(Long planoManutencaoId, LocalDate data, Integer km, String observacao) {
        this(null, planoManutencaoId, data, km, observacao);
    }

    public record RegistroResponse(
            Long id,
            Long veiculoUsuarioId,
            Long planoManutencaoId,
            String itemPlano,
            LocalDate data,
            int km,
            String observacao,
            LocalDateTime criadoEm
    ) {
        public static RegistroResponse de(ManutencaoRealizada m) {
            return new RegistroResponse(
                    m.getId(),
                    m.getVeiculoUsuario().getId(),
                    m.getPlanoManutencao().getId(),
                    m.getPlanoManutencao().getItem(),
                    m.getData(),
                    m.getKm(),
                    m.getObservacao(),
                    m.getCriadoEm()
            );
        }
    }

    public record StatusItemPlanoResponse(
            Long planoManutencaoId,
            String item,
            Integer intervaloKm,
            Integer intervaloMeses,
            String observacaoPlano,
            LocalDate ultimaRevisaoData,
            Integer ultimaRevisaoKm,
            LocalDate proximaRevisaoData,
            Integer proximaRevisaoKm,
            Long diasRestantes,
            Integer kmRestantes,
            StatusRevisao status
    ) {
    }

    public record PainelManutencaoVeiculoResponse(
            Long veiculoUsuarioId,
            String placa,
            int quilometragemAtual,
            boolean possuiPlanoCadastrado,
            String mensagem,
            List<StatusItemPlanoResponse> itensPlano,
            List<RegistroResponse> historicoRealizadas
    ) {
    }
}
