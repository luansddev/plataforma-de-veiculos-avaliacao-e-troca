package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.repository.PecaRepository;
import br.edu.veiculos.repository.TipoProblemaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class ManutencaoBaseServiceTest {

    @Autowired
    private ManutencaoBaseService manutencaoBaseService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private TipoProblemaRepository tipoProblemaRepository;

    @Autowired
    private PecaRepository pecaRepository;

    private TipoProblema tipoProblemaPadrao;
    private Modelo modeloPadrao;

    @BeforeEach
    void setUp() {
        tipoProblemaPadrao = manutencaoBaseService.criarTipoProblema(
                new TipoProblemaRequest("Pastilha de freio gasta", "Desgaste no sistema de freio dianteiro", new BigDecimal("180.00"))
        );
        Marca marca = cadastrosBaseService.criarMarca("Fiat");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Argo", "Hatch", 32.0, 30.0, "21", "7890")
        );
    }

    @Test
    @DisplayName("Cadastra peça específica para um modelo e peça universal (modeloId nulo)")
    void cadastraPecaEspecificaEPecaUniversal() {
        Peca especifica = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Jogo de Pastilhas Cerâmica",
                "Cobreq",
                new BigDecimal("240.00"),
                40_000,
                5
        ));

        assertNotNull(especifica.getId());
        assertFalse(especifica.isUniversal());
        assertEquals(modeloPadrao.getId(), especifica.getModelo().getId());
        assertEquals(new BigDecimal("6.00"), especifica.calcularCustoPorMilKm()); // 240 / (40000 / 1000) = 6.00

        Peca universal = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                null,
                "Fluido de Freio DOT 4",
                "Bosch",
                new BigDecimal("45.00"),
                30_000,
                4
        ));

        assertNotNull(universal.getId());
        assertTrue(universal.isUniversal());
        assertNull(universal.getModelo());
        assertTrue(universal.isAtiva());
    }

    @ParameterizedTest(name = "Rejeita peça com preço inválido ({0}) no cadastro e na atualização")
    @ValueSource(strings = {"0", "0.00", "-1", "-150.50", "0.001"})
    void rejeitaPecaComPrecoZeroOuNegativo(String valorPreco) {
        BigDecimal precoInvalido = new BigDecimal(valorPreco);

        assertThrows(DadoInvalidoException.class, () -> manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Pastilha Dianteira",
                "Bosch",
                precoInvalido,
                30_000,
                4
        )));

        Peca valida = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Pastilha Dianteira",
                "Bosch",
                new BigDecimal("200.00"),
                30_000,
                4
        ));

        PecaRequest patchPrecoInvalido = new PecaRequest(
                null, null, null, null, null, null, precoInvalido, null, null, null
        );
        assertThrows(DadoInvalidoException.class,
                () -> manutencaoBaseService.atualizarPeca(valida.getId(), patchPrecoInvalido));
    }

    @ParameterizedTest(name = "Rejeita peça com nota de qualidade fora do intervalo 1 a 5 (nota = {0})")
    @ValueSource(ints = {-2, 0, 6, 10})
    void rejeitaPecaComNotaDeQualidadeForaDoIntervalo(int notaInvalida) {
        assertThrows(DadoInvalidoException.class, () -> manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Disco de Freio",
                "Fremax",
                new BigDecimal("350.00"),
                60_000,
                notaInvalida
        )));

        Peca valida = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Disco de Freio",
                "Fremax",
                new BigDecimal("350.00"),
                60_000,
                5
        ));

        PecaRequest patchNotaInvalida = new PecaRequest(
                null, null, null, null, null, null, null, null, notaInvalida, null
        );
        assertThrows(DadoInvalidoException.class,
                () -> manutencaoBaseService.atualizarPeca(valida.getId(), patchNotaInvalida));
    }

    @ParameterizedTest(name = "Aceita todas as notas de qualidade válidas entre 1 e 5 (nota = {0})")
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void aceitaNotasDeQualidadeEntreUmECinco(int notaValida) {
        Peca peca = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                null,
                "Peça Teste " + notaValida,
                "Marca",
                new BigDecimal("100.00"),
                20_000,
                notaValida
        ));
        assertEquals(notaValida, peca.getNotaQualidade());
    }

    @ParameterizedTest(name = "Rejeita peça com vida útil menor ou igual a zero ({0})")
    @ValueSource(ints = {0, -1, -20000})
    void rejeitaPecaComVidaUtilInvalida(int vidaUtilInvalida) {
        assertThrows(DadoInvalidoException.class, () -> manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Amortecedor",
                "Cofap",
                new BigDecimal("420.00"),
                vidaUtilInvalida,
                4
        )));
    }

    @Test
    @DisplayName("Realiza inativação lógica (soft delete) de TipoProblema e Peca sem remover do banco")
    void realizaSoftDeleteDeTipoProblemaEPeca() {
        Peca peca = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblemaPadrao.getId(),
                modeloPadrao.getId(),
                "Pastilha Freio",
                "Cobreq",
                new BigDecimal("190.00"),
                35_000,
                4
        ));

        Peca pecaInativada = manutencaoBaseService.inativarPeca(peca.getId());
        TipoProblema tipoInativado = manutencaoBaseService.inativarTipoProblema(tipoProblemaPadrao.getId());

        assertFalse(pecaInativada.isAtiva());
        assertFalse(tipoInativado.isAtivo());

        // Confirma que os registros continuam existindo fisicamente no banco
        assertTrue(pecaRepository.existsById(peca.getId()));
        assertTrue(tipoProblemaRepository.existsById(tipoProblemaPadrao.getId()));
    }
}
