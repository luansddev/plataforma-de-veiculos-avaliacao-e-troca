package br.edu.veiculos.exception;

/**
 * Lançada quando um usuário tenta acessar, editar ou remover um recurso pertencente a outro usuário (RN03).
 * Corresponde ao status HTTP 403 (Forbidden).
 */
public class AcessoNegadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String codigoRegra;

    public AcessoNegadoException(String codigoRegra, String mensagem) {
        super(mensagem);
        this.codigoRegra = codigoRegra;
    }

    public AcessoNegadoException(String mensagem) {
        this("RN03", mensagem);
    }

    public String getCodigoRegra() {
        return codigoRegra;
    }
}

