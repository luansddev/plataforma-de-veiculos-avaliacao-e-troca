package br.edu.veiculos.enums;

/**
 * Situação de validade de uma avaliação de veículo (RN22).
 *
 * <p>Toda avaliação nasce {@link #VALIDA} por 7 dias; após esse prazo passa para {@link #EXPIRADA}.</p>
 */
public enum StatusAvaliacao {
    VALIDA,
    EXPIRADA
}
