package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SuppressWarnings("null")
class VeiculoUsuarioTest {

    private final int anoAtual = Year.now().getValue();
    private final Usuario ana = new Usuario("Ana", "ana@exemplo.com", "senha1234");
    private final Usuario bruno = new Usuario("Bruno", "bruno@exemplo.com", "senha5678");
    private final Modelo modelo = new Modelo(new Marca("Toyota"), "Corolla", "Sedã", 32, 30, "26", "1234");

    private VeiculoUsuario criarDe(Usuario dono) {
        return new VeiculoUsuario(dono, modelo, anoAtual - 6, "Preto", 72_000, "Flex", "Manual", "xyz9k87");
    }

    @Test
    @DisplayName("10. Cria veículo de usuário associado ao proprietário e ao modelo corretos")
    void criaVeiculoAssociadoAoProprietarioCorreto() {
        VeiculoUsuario carroDaAna = criarDe(ana);
        VeiculoUsuario carroDoBruno = criarDe(bruno);

        assertSame(ana, carroDaAna.getProprietario());
        assertSame(bruno, carroDoBruno.getProprietario());
        assertSame(modelo, carroDaAna.getModelo());
        assertEquals(anoAtual - 6, carroDaAna.getAnoModelo());
        assertEquals("Preto", carroDaAna.getCor());
        assertEquals(72_000, carroDaAna.getQuilometragem());
        assertEquals("Flex", carroDaAna.getCombustivel());
        assertEquals("Manual", carroDaAna.getCambio());
        assertEquals("XYZ9K87", carroDaAna.getPlaca());
        assertEquals(StatusVeiculoUsuario.ATIVO, carroDaAna.getStatus());
        assertNull(carroDaAna.getDataUltimaCalibragem());
    }

    @Test
    @DisplayName("Rejeita veículo sem proprietário ou sem modelo")
    void rejeitaVeiculoSemProprietarioOuModelo() {
        assertThrows(DadoInvalidoException.class,
                () -> new VeiculoUsuario(null, modelo, anoAtual, "Preto", 0, "Flex", "Manual", "xyz9k87"));
        assertThrows(DadoInvalidoException.class,
                () -> new VeiculoUsuario(ana, null, anoAtual, "Preto", 0, "Flex", "Manual", "xyz9k87"));
    }

    @Test
    @DisplayName("Rejeita placa vazia, quilometragem negativa e ano do modelo no futuro distante")
    void rejeitaDadosInvalidos() {
        assertThrows(DadoInvalidoException.class,
                () -> new VeiculoUsuario(ana, modelo, anoAtual, "Preto", 0, "Flex", "Manual", " "));
        assertThrows(DadoInvalidoException.class,
                () -> new VeiculoUsuario(ana, modelo, anoAtual, "Preto", -5, "Flex", "Manual", "xyz9k87"));
        assertThrows(DadoInvalidoException.class,
                () -> new VeiculoUsuario(ana, modelo, anoAtual + 2, "Preto", 0, "Flex", "Manual", "xyz9k87"));
    }

    @Test
    @DisplayName("RN14: a quilometragem aumenta ou se mantém, mas nunca diminui")
    void quilometragemNuncaDiminui() {
        VeiculoUsuario carro = criarDe(ana);

        carro.atualizarQuilometragem(75_000);
        assertEquals(75_000, carro.getQuilometragem());

        carro.atualizarQuilometragem(75_000);
        assertEquals(75_000, carro.getQuilometragem());

        DadoInvalidoException erro = assertThrows(DadoInvalidoException.class,
                () -> carro.atualizarQuilometragem(74_999));
        assertEquals("A quilometragem não pode diminuir: atual 75000, informada 74999.", erro.getMessage());
        assertEquals(75_000, carro.getQuilometragem());

        assertThrows(DadoInvalidoException.class, () -> carro.atualizarQuilometragem(-1));
    }

    @Test
    @DisplayName("Registra a data da última calibragem e recusa data ausente")
    void registraCalibragem() {
        VeiculoUsuario carro = criarDe(ana);
        LocalDate data = LocalDate.of(2026, 10, 1);

        carro.registrarCalibragem(data);
        assertEquals(data, carro.getDataUltimaCalibragem());

        assertThrows(DadoInvalidoException.class, () -> carro.registrarCalibragem(null));
        assertEquals(data, carro.getDataUltimaCalibragem());
    }
}
