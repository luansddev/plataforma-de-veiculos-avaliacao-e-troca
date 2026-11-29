package br.edu.veiculos.dto;

import br.edu.veiculos.model.Modelo;

/**
 * Dados de entrada e saída para {@link Modelo} (RF10, RN07).
 */
public record ModeloRequest(
        Long marcaId,
        String nome,
        String categoria,
        String codigoFipeMarca,
        String codigoFipeModelo,
        Boolean ativo
) {
    public ModeloRequest(Long marcaId,
                         String nome,
                         String categoria,
                         String codigoFipeMarca,
                         String codigoFipeModelo) {
        this(marcaId, nome, categoria, codigoFipeMarca, codigoFipeModelo, null);
    }

    public record Response(
            Long id,
            Long marcaId,
            String marcaNome,
            String nome,
            String categoria,
            String codigoFipeMarca,
            String codigoFipeModelo,
            boolean ativo
    ) {
        public static Response de(Modelo modelo) {
            return new Response(
                    modelo.getId(),
                    modelo.getMarca().getId(),
                    modelo.getMarca().getNome(),
                    modelo.getNome(),
                    modelo.getCategoria(),
                    modelo.getCodigoFipeMarca(),
                    modelo.getCodigoFipeModelo(),
                    modelo.isAtivo()
            );
        }
    }
}

