package br.edu.veiculos.exception;

/**
 * Lançada quando uma entidade solicitada por identificador não é encontrada no banco de dados.
 * Corresponde ao status HTTP 404 (Not Found).
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}

