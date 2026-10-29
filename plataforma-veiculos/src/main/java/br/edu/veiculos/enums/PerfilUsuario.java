package br.edu.veiculos.enums;

/**
 * Perfis de acesso do sistema (seção 2 da documentação).
 *
 * <p>O cadastro público cria sempre {@link #USUARIO}. A promoção para {@link #GESTOR}
 * será feita futuramente por um serviço próprio, não pela entidade.</p>
 */
public enum PerfilUsuario {
    USUARIO,
    GESTOR
}
