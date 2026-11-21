package br.edu.veiculos.model;

import br.edu.veiculos.exception.DadoInvalidoException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;

/**
 * Validações compartilhadas pelas entidades do domínio.
 */
final class Validacao {

    private Validacao() {
        // Classe utilitária: não deve ser instanciada.
    }

    /** Exige texto não nulo e não vazio. Devolve o texto sem espaços nas pontas. */
    static String textoObrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DadoInvalidoException("O campo '" + campo + "' é obrigatório.");
        }
        return valor.trim();
    }

    /** Texto opcional: devolve {@code null} se vier nulo ou vazio; senão, o texto sem espaços nas pontas. */
    static String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    /** Exige que o objeto associado exista (não seja nulo). */
    static <T> T objetoObrigatorio(T valor, String campo) {
        if (valor == null) {
            throw new DadoInvalidoException("O campo '" + campo + "' é obrigatório.");
        }
        return valor;
    }

    /** Exige valor numérico maior que zero. */
    static double positivo(double valor, String campo) {
        if (!(valor > 0)) {
            throw new DadoInvalidoException("O campo '" + campo + "' deve ser maior que zero.");
        }
        return valor;
    }

    /** Exige valor inteiro estritamente maior que zero. */
    static int inteiroPositivo(int valor, String campo) {
        if (valor <= 0) {
            throw new DadoInvalidoException("O campo '" + campo + "' deve ser maior que zero.");
        }
        return valor;
    }

    /** Exige nota de qualidade entre 1 e 5 (inclusive). */
    static int notaQualidade(int nota) {
        if (nota < 1 || nota > 5) {
            throw new DadoInvalidoException("A nota de qualidade deve estar entre 1 e 5.");
        }
        return nota;
    }

    /** RN06: quilometragem maior ou igual a zero. */
    static int quilometragem(int valor) {
        if (valor < 0) {
            throw new DadoInvalidoException("A quilometragem não pode ser negativa.");
        }
        return valor;
    }

    /**
     * RN06: preço maior que zero. O valor é guardado com 2 casas decimais; a checagem
     * acontece depois do arredondamento, para que 0,001 (que viraria 0,00) seja recusado.
     */
    static BigDecimal preco(BigDecimal valor) {
        objetoObrigatorio(valor, "preço");
        BigDecimal arredondado = valor.setScale(2, RoundingMode.HALF_UP);
        if (arredondado.signum() <= 0) {
            throw new DadoInvalidoException("O preço deve ser maior que zero.");
        }
        return arredondado;
    }

    /**
     * Exige valor monetário maior ou igual a zero (ex.: mão de obra estimada), com 2 casas decimais.
     */
    static BigDecimal valorMonetarioNaoNegativo(BigDecimal valor, String campo) {
        objetoObrigatorio(valor, campo);
        BigDecimal arredondado = valor.setScale(2, RoundingMode.HALF_UP);
        if (arredondado.signum() < 0) {
            throw new DadoInvalidoException("O campo '" + campo + "' não pode ser negativo.");
        }
        return arredondado;
    }

    /** RN06: o ano do modelo pode ser, no máximo, o ano atual + 1. */
    static int anoModelo(int anoModelo) {
        int limite = Year.now().getValue() + 1;
        if (anoModelo > limite) {
            throw new DadoInvalidoException(
                    "O ano do modelo não pode ser superior a " + limite + " (ano atual + 1).");
        }
        return anoModelo;
    }

    /** RN06: o ano do modelo não pode ser anterior ao ano de fabricação. */
    static void anoModeloNaoAnteriorAoDeFabricacao(int anoFabricacao, int anoModelo) {
        if (anoModelo < anoFabricacao) {
            throw new DadoInvalidoException(
                    "O ano do modelo (" + anoModelo + ") não pode ser anterior ao ano de fabricação ("
                            + anoFabricacao + ").");
        }
    }

    /**
     * Normaliza a placa (sem espaços nas pontas e em maiúsculas) para que a verificação
     * futura de unicidade (RN08 e RN09) não seja enganada por "abc1d23" versus "ABC1D23".
     */
    static String placa(String valor) {
        return textoObrigatorio(valor, "placa").toUpperCase();
    }
}
