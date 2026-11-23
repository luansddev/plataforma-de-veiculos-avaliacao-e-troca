package br.edu.veiculos.exception;

/**
 * Lançada quando as credenciais de login são inválidas ou quando uma operação exige usuário autenticado (RNF02).
 * Corresponde ao status HTTP 401 (Unauthorized).
 */
public class NaoAutenticadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String codigoRegra;

    public NaoAutenticadoException(String codigoRegra, String mensagem) {
        super(mensagem);
        this.codigoRegra = codigoRegra;
    }

    public NaoAutenticadoException(String mensagem) {
        this("NAO_AUTENTICADO", mensagem);
    }

    public String getCodigoRegra() {
        return codigoRegra;
    }
}
