package br.edu.veiculos.dto;

import br.edu.veiculos.model.Modelo;

/**
 * Dados de entrada e saída para {@link Modelo}.
 */
public record ModeloRequest(
        Long marcaId,
        String nome,
        String categoria,
        Double pressaoDianteiraPsi,
        Double pressaoTraseiraPsi,
        String codigoFipeMarca,
        String codigoFipeModelo,
        Boolean ativo
) {
    public ModeloRequest(Long marcaId,
                         String nome,
                         String categoria,
                         Double pressaoDianteiraPsi,
                         Double pressaoTraseiraPsi,
                         String codigoFipeMarca,
                         String codigoFipeModelo) {
        this(marcaId, nome, categoria, pressaoDianteiraPsi, pressaoTraseiraPsi, codigoFipeMarca, codigoFipeModelo, null);
    }

    public record Response(
            Long id,
            Long marcaId,
            String marcaNome,
            String nome,
            String categoria,
            double pressaoDianteiraPsi,
            double pressaoTraseiraPsi,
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
                    modelo.getPressaoDianteiraPsi(),
                    modelo.getPressaoTraseiraPsi(),
                    modelo.getCodigoFipeMarca(),
                    modelo.getCodigoFipeModelo(),
                    modelo.isAtivo()
            );
        }
    }
}

