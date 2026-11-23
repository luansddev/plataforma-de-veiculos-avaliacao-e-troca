package br.edu.veiculos.dto;

import java.time.LocalDate;

/**
 * Dados de entrada e saída para registro e consulta de calibragem dos pneus de um veículo da garagem (RF22, RN17).
 */
public record CalibragemRequest(
        Long usuarioId,
        LocalDate dataUltimaCalibragem
) {
    public CalibragemRequest(LocalDate dataUltimaCalibragem) {
        this(null, dataUltimaCalibragem);
    }

    public record Response(
            Long veiculoUsuarioId,
            String placa,
            String modeloNome,
            double pressaoDianteiraRecomendadaPsi,
            double pressaoTraseiraRecomendadaPsi,
            LocalDate dataUltimaCalibragem,
            Long diasDesdeUltimaCalibragem,
            boolean lembreteCalibragem,
            String mensagemLembrete
    ) {
    }
}
