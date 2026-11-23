package br.edu.veiculos.enums;

/**
 * Situação de um item do plano de manutenção de um veículo da garagem (RN16).
 *
 * <ul>
 *   <li>{@link #EM_DIA}: faltam mais de 1.000 km e mais de 30 dias para o vencimento.</li>
 *   <li>{@link #PROXIMA}: faltam 1.000 km ou menos, ou 30 dias ou menos para o vencimento.</li>
 *   <li>{@link #ATRASADA}: a revisão já venceu por quilometragem ou por data.</li>
 * </ul>
 */
public enum StatusRevisao {
    EM_DIA,
    PROXIMA,
    ATRASADA
}
