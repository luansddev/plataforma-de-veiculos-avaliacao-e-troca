package br.edu.veiculos.dto;

import br.edu.veiculos.model.Parametro;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Dados de entrada e saída para {@link Parametro} (RF15, RN24).
 */
public record ParametroRequest(
        String chave,
        String valor,
        String descricao,
        Map<String, String> parametros
) {
    public ParametroRequest(String chave, String valor, String descricao) {
        this(chave, valor, descricao, null);
    }

    public ParametroRequest(String chave, String valor) {
        this(chave, valor, null, null);
    }

    public record Response(
            Long id,
            String chave,
            String valor,
            String descricao,
            LocalDateTime atualizadoEm
    ) {
        public static Response de(Parametro parametro) {
            return new Response(
                    parametro.getId(),
                    parametro.getChave(),
                    parametro.getValor(),
                    parametro.getDescricao(),
                    parametro.getAtualizadoEm()
            );
        }
    }
}
