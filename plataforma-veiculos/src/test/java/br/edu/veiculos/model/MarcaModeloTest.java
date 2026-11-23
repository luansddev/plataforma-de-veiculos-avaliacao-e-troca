package br.edu.veiculos.model;

import br.edu.veiculos.exception.DadoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("null")
class MarcaModeloTest {

    @Test
    @DisplayName("4a. Cria uma marca válida, ativa por padrão")
    void criaMarcaValida() {
        Marca marca = new Marca("Toyota");

        assertEquals("Toyota", marca.getNome());
        assertTrue(marca.isAtiva());
    }

    @Test
    @DisplayName("Rejeita marca sem nome")
    void rejeitaMarcaSemNome() {
        assertThrows(DadoInvalidoException.class, () -> new Marca(" "));
        assertThrows(DadoInvalidoException.class, () -> new Marca(null));
    }

    @Test
    @DisplayName("RN07: marca é inativada, não excluída")
    void inativaMarca() {
        Marca marca = new Marca("Toyota");

        marca.inativar();

        assertFalse(marca.isAtiva());
        assertEquals("Toyota", marca.getNome());
    }

    @Test
    @DisplayName("4b. Cria um modelo válido associado à marca")
    void criaModeloValido() {
        Marca marca = new Marca("Toyota");

        Modelo modelo = new Modelo(marca, "Corolla", "Sedã", 32, 30, "26", "1234");

        assertSame(marca, modelo.getMarca());
        assertEquals("Corolla", modelo.getNome());
        assertEquals("Sedã", modelo.getCategoria());
        assertEquals(32, modelo.getPressaoDianteiraPsi());
        assertEquals(30, modelo.getPressaoTraseiraPsi());
        assertEquals("26", modelo.getCodigoFipeMarca());
        assertEquals("1234", modelo.getCodigoFipeModelo());
        assertTrue(modelo.isAtivo());
    }

    @Test
    @DisplayName("Rejeita modelo sem marca, sem nome ou sem categoria")
    void rejeitaModeloIncompleto() {
        Marca marca = new Marca("Toyota");

        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(null, "Corolla", "Sedã", 32, 30, "26", "1234"));
        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, " ", "Sedã", 32, 30, "26", "1234"));
        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, "Corolla", "", 32, 30, "26", "1234"));
    }

    @Test
    @DisplayName("Rejeita pressão de pneus zero ou negativa")
    void rejeitaPressaoInvalida() {
        Marca marca = new Marca("Toyota");

        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, "Corolla", "Sedã", 0, 30, "26", "1234"));
        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, "Corolla", "Sedã", 32, -1, "26", "1234"));
    }

    @Test
    @DisplayName("Rejeita modelo sem identificadores FIPE")
    void rejeitaModeloSemCodigosFipe() {
        Marca marca = new Marca("Toyota");

        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, "Corolla", "Sedã", 32, 30, null, "1234"));
        assertThrows(DadoInvalidoException.class,
                () -> new Modelo(marca, "Corolla", "Sedã", 32, 30, "26", " "));
    }
}
