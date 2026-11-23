package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.exception.DadoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Os testes de ano usam o ano do sistema (Year.now()) em vez de um número fixo,
 * para continuarem corretos nos próximos anos.
 */
@SuppressWarnings("null")
class VeiculoCatalogoTest {

    private final int anoAtual = Year.now().getValue();
    private final Modelo modelo = new Modelo(new Marca("Toyota"), "Corolla", "Sedã", 32, 30, "26", "1234");

    private VeiculoCatalogo criar(int anoFabricacao, int anoModelo, int quilometragem, BigDecimal preco) {
        return new VeiculoCatalogo(modelo, anoFabricacao, anoModelo, "Prata", quilometragem,
                "Flex", "Automático", preco, "Único dono.", "https://exemplo.com/foto.jpg", "abc1d23");
    }

    @Test
    @DisplayName("5. Cria um veículo do catálogo com dados válidos")
    void criaVeiculoValido() {
        VeiculoCatalogo veiculo = criar(anoAtual - 2, anoAtual - 1, 30_000, new BigDecimal("98500"));

        assertSame(modelo, veiculo.getModelo());
        assertEquals(anoAtual - 2, veiculo.getAnoFabricacao());
        assertEquals(anoAtual - 1, veiculo.getAnoModelo());
        assertEquals("Prata", veiculo.getCor());
        assertEquals(30_000, veiculo.getQuilometragem());
        assertEquals("Flex", veiculo.getCombustivel());
        assertEquals("Automático", veiculo.getCambio());
        assertEquals(new BigDecimal("98500.00"), veiculo.getPreco());
        assertEquals("ABC1D23", veiculo.getPlaca());
        assertEquals(StatusVeiculoCatalogo.DISPONIVEL, veiculo.getStatus());
        assertNull(veiculo.getReservadoAte());
    }

    @Test
    @DisplayName("Descrição e foto são opcionais")
    void descricaoEFotoSaoOpcionais() {
        VeiculoCatalogo veiculo = new VeiculoCatalogo(modelo, anoAtual, anoAtual, "Branco", 0,
                "Flex", "Manual", new BigDecimal("70000"), null, "  ", "xyz9k87");

        assertNull(veiculo.getDescricao());
        assertNull(veiculo.getFotoUrl());
    }

    @ParameterizedTest(name = "6. Rejeita preço {0}")
    @ValueSource(strings = {"0", "0.00", "-1", "-98500.50", "0.001"})
    void rejeitaPrecoZeroOuNegativo(String preco) {
        assertThrows(DadoInvalidoException.class,
                () -> criar(anoAtual - 1, anoAtual - 1, 10_000, new BigDecimal(preco)));
    }

    @Test
    @DisplayName("Rejeita preço ausente")
    void rejeitaPrecoNulo() {
        assertThrows(DadoInvalidoException.class,
                () -> criar(anoAtual - 1, anoAtual - 1, 10_000, null));
    }

    @Test
    @DisplayName("7. Rejeita quilometragem negativa e aceita zero")
    void rejeitaQuilometragemNegativa() {
        assertThrows(DadoInvalidoException.class,
                () -> criar(anoAtual - 1, anoAtual - 1, -1, new BigDecimal("50000")));

        VeiculoCatalogo zeroKm = criar(anoAtual, anoAtual, 0, new BigDecimal("50000"));
        assertEquals(0, zeroKm.getQuilometragem());
    }

    @Test
    @DisplayName("8. Rejeita ano do modelo anterior ao ano de fabricação")
    void rejeitaAnoModeloAnteriorAoDeFabricacao() {
        DadoInvalidoException erro = assertThrows(DadoInvalidoException.class,
                () -> criar(anoAtual, anoAtual - 1, 10_000, new BigDecimal("50000")));

        assertEquals("O ano do modelo (" + (anoAtual - 1) + ") não pode ser anterior ao ano de fabricação ("
                + anoAtual + ").", erro.getMessage());
    }

    @Test
    @DisplayName("9. Rejeita ano do modelo superior ao ano atual + 1, e aceita exatamente ano atual + 1")
    void rejeitaAnoModeloMuitoNoFuturo() {
        assertThrows(DadoInvalidoException.class,
                () -> criar(anoAtual, anoAtual + 2, 0, new BigDecimal("50000")));

        VeiculoCatalogo limite = criar(anoAtual, anoAtual + 1, 0, new BigDecimal("50000"));
        assertEquals(anoAtual + 1, limite.getAnoModelo());
    }

    @Test
    @DisplayName("Rejeita campos obrigatórios ausentes")
    void rejeitaCamposObrigatoriosAusentes() {
        BigDecimal preco = new BigDecimal("50000");

        assertThrows(DadoInvalidoException.class, () -> new VeiculoCatalogo(null, anoAtual, anoAtual,
                "Prata", 0, "Flex", "Manual", preco, null, null, "abc1d23"));
        assertThrows(DadoInvalidoException.class, () -> new VeiculoCatalogo(modelo, anoAtual, anoAtual,
                " ", 0, "Flex", "Manual", preco, null, null, "abc1d23"));
        assertThrows(DadoInvalidoException.class, () -> new VeiculoCatalogo(modelo, anoAtual, anoAtual,
                "Prata", 0, "", "Manual", preco, null, null, "abc1d23"));
        assertThrows(DadoInvalidoException.class, () -> new VeiculoCatalogo(modelo, anoAtual, anoAtual,
                "Prata", 0, "Flex", null, preco, null, null, "abc1d23"));
        assertThrows(DadoInvalidoException.class, () -> new VeiculoCatalogo(modelo, anoAtual, anoAtual,
                "Prata", 0, "Flex", "Manual", preco, null, null, " "));
    }

    @Test
    @DisplayName("Alterar o preço usa a mesma validação e preserva o valor anterior se falhar")
    void alterarPrecoValida() {
        VeiculoCatalogo veiculo = criar(anoAtual - 1, anoAtual - 1, 10_000, new BigDecimal("50000"));

        assertThrows(DadoInvalidoException.class, () -> veiculo.alterarPreco(BigDecimal.ZERO));
        assertEquals(new BigDecimal("50000.00"), veiculo.getPreco());

        veiculo.alterarPreco(new BigDecimal("47500.5"));
        assertEquals(new BigDecimal("47500.50"), veiculo.getPreco());
    }
}
