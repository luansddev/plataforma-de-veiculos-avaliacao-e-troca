package br.edu.veiculos.exception;

/**
 * Lançada quando uma operação viola uma restrição de unicidade ou estado conflitante
 * (por exemplo: RN01 - e-mail já cadastrado, RN08/RN09 - placa duplicada).
 * Corresponde ao status HTTP 409 (Conflict).
 */
public class ConflitoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String codigoRegra;

    public ConflitoException(String codigoRegra, String mensagem) {
        super(mensagem);
        this.codigoRegra = codigoRegra;
    }

    public ConflitoException(String mensagem) {
        this("CONFLITO", mensagem);
    }

    public String getCodigoRegra() {
        return codigoRegra;
    }
}

