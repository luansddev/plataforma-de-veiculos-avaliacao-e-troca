package br.edu.veiculos.exception;

/**
 * Lançada quando um dado informado viola uma regra do domínio
 * (por exemplo: nome vazio, preço menor ou igual a zero, quilometragem negativa).
 *
 * <p>É uma exceção não verificada (unchecked): representa um erro de uso das classes
 * do domínio, não uma situação que o chamador precise tratar em todo ponto de chamada.
 * A mensagem é escrita em português para ser exibida ao usuário nas etapas futuras.</p>
 */
public class DadoInvalidoException extends RuntimeException {

    // Exceções são Serializable; declarar a versão evita aviso do compilador.
    private static final long serialVersionUID = 1L;

    public DadoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
