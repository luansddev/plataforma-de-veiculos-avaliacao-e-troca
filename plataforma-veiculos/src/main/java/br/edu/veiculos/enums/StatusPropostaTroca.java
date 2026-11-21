package br.edu.veiculos.enums;

/**
 * Estados do ciclo de vida de uma proposta de troca (RN28).
 *
 * <ul>
 *   <li>{@code PENDENTE} pode transicionar para {@code ACEITA}, {@code RECUSADA} ou {@code CANCELADA}.</li>
 *   <li>{@code ACEITA} pode transicionar para {@code CONCLUIDA} ou {@code EXPIRADA}.</li>
 * </ul>
 */
public enum StatusPropostaTroca {
    PENDENTE,
    ACEITA,
    RECUSADA,
    CANCELADA,
    CONCLUIDA,
    EXPIRADA
}
