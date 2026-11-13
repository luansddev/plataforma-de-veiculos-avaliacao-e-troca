package br.edu.veiculos.dto;

import br.edu.veiculos.model.Marca;

/**
 * Dados de entrada e saída para {@link Marca}.
 */
public record MarcaRequest(
        String nome,
        Boolean ativa
) {
    public MarcaRequest(String nome) {
        this(nome, null);
    }

    public record Response(
            Long id,
            String nome,
            boolean ativa
    ) {
        public static Response de(Marca marca) {
            return new Response(marca.getId(), marca.getNome(), marca.isAtiva());
        }
    }
}

