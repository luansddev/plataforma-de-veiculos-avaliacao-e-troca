package br.edu.veiculos.exception;

/**
 * Lançada quando uma operação viola uma regra de negócio específica (ex.: RN22, RN23, RN24).
 * Estende {@link DadoInvalidoException} para manter polimorfismo nos testes de domínio/serviço
 * e permitir mapeamento HTTP específico na API REST.
 */
public class RegraDeNegocioException extends DadoInvalidoException {

    private static final long serialVersionUID = 1L;

    private final String codigoRegra;

    public RegraDeNegocioException(String codigoRegra, String mensagem) {
        super(mensagem);
        this.codigoRegra = codigoRegra;
    }

    public String getCodigoRegra() {
        return codigoRegra;
    }
}
