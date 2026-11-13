package br.edu.veiculos.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Envelope padronizado de paginação da API conforme a seção 9 da documentação:
 * responde com {@code itens}, {@code total} e {@code pagina} (base 1).
 */
public record PaginaResponse<T>(
        List<T> itens,
        long total,
        int pagina,
        int limite,
        int totalPaginas
) {
    public static <E, T> PaginaResponse<T> de(Page<E> page, Function<E, T> mapper) {
        List<T> itens = page.getContent().stream().map(mapper).toList();
        return new PaginaResponse<>(
                itens,
                page.getTotalElements(),
                page.getNumber() + 1,
                page.getSize(),
                page.getTotalPages()
        );
    }
}

