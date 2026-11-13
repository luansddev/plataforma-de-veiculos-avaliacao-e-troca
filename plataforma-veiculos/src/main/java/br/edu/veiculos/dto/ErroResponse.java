package br.edu.veiculos.dto;

import java.util.List;

/**
 * Formato único de erro da API conforme a seção 9 da documentação:
 * {@code { "erro": { "codigo": "RN01", "mensagem": "...", "detalhes": [] } }}.
 */
public record ErroResponse(DetalheErro erro) {

    public record DetalheErro(
            String codigo,
            String mensagem,
            List<String> detalhes
    ) {
    }

    public static ErroResponse criar(String codigo, String mensagem) {
        return new ErroResponse(new DetalheErro(codigo, mensagem, List.of()));
    }

    public static ErroResponse criar(String codigo, String mensagem, List<String> detalhes) {
        return new ErroResponse(new DetalheErro(codigo, mensagem, detalhes != null ? detalhes : List.of()));
    }
}

