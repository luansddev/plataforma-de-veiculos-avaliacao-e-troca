package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.repository.MarcaRepository;
import br.edu.veiculos.repository.ModeloRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class VeiculoCatalogoServiceTest {

    @Autowired
    private VeiculoCatalogoService veiculoCatalogoService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private ModeloRepository modeloRepository;

    private final int anoAtual = Year.now().getValue();
    private Marca marcaPadrao;
    private Modelo modeloPadrao;

    @BeforeEach
    void setUp() {
        marcaPadrao = cadastrosBaseService.criarMarca("Toyota");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marcaPadrao.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );
    }

    private VeiculoCatalogoRequest criarRequest(int anoFabricacao,
                                                int anoModelo,
                                                int quilometragem,
                                                BigDecimal preco,
                                                String placa) {
        return new VeiculoCatalogoRequest(
                modeloPadrao.getId(),
                anoFabricacao,
                anoModelo,
                "Prata",
                quilometragem,
                "Flex",
                "Automático",
                preco,
                "Único dono",
                "https://exemplo.com/corolla.jpg",
                placa
        );
    }

    @Test
    @DisplayName("RN06: Cadastra veículo no catálogo com dados válidos e relacionamento N:1 com Modelo e Marca")
    void cadastraVeiculoValido() {
        VeiculoCatalogo salvo = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 2, anoAtual - 1, 25_000, new BigDecimal("115000.00"), "abc1d23")
        );

        assertNotNull(salvo.getId());
        assertEquals(modeloPadrao.getId(), salvo.getModelo().getId());
        assertEquals("Toyota", salvo.getModelo().getMarca().getNome());
        assertEquals(anoAtual - 2, salvo.getAnoFabricacao());
        assertEquals(anoAtual - 1, salvo.getAnoModelo());
        assertEquals(25_000, salvo.getQuilometragem());
        assertEquals(new BigDecimal("115000.00"), salvo.getPreco());
        assertEquals("ABC1D23", salvo.getPlaca());
        assertEquals(StatusVeiculoCatalogo.DISPONIVEL, salvo.getStatus());
    }

    @ParameterizedTest(name = "RN06: Rejeita preço inválido ({0}) no cadastro e na atualização")
    @ValueSource(strings = {"0", "0.00", "-1", "-50000.00", "0.001"})
    void rn06RejeitaPrecoZeroOuNegativo(String valorPreco) {
        BigDecimal precoInvalido = new BigDecimal(valorPreco);

        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.cadastrar(
                        criarRequest(anoAtual - 1, anoAtual - 1, 10_000, precoInvalido, "ABC1D23")
                ));

        VeiculoCatalogo existente = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual - 1, 10_000, new BigDecimal("80000"), "ABC1D23")
        );

        VeiculoCatalogoRequest patchPrecoInvalido = new VeiculoCatalogoRequest(
                null, null, null, null, null, null, null, precoInvalido, null, null, null
        );
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.atualizar(existente.getId(), patchPrecoInvalido));
    }

    @Test
    @DisplayName("RN06: Rejeita quilometragem negativa e aceita zero km")
    void rn06ValidaQuilometragem() {
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.cadastrar(
                        criarRequest(anoAtual, anoAtual, -1, new BigDecimal("90000"), "ABC1D23")
                ));

        VeiculoCatalogo zeroKm = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual, anoAtual, 0, new BigDecimal("90000"), "ABC1D23")
        );
        assertEquals(0, zeroKm.getQuilometragem());

        VeiculoCatalogoRequest patchKmNegativa = new VeiculoCatalogoRequest(
                null, null, null, null, -10, null, null, null, null, null, null
        );
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.atualizar(zeroKm.getId(), patchKmNegativa));
    }

    @Test
    @DisplayName("RN06: Rejeita ano do modelo anterior ao ano de fabricação ou superior ao ano atual + 1")
    void rn06ValidaRegrasDeAno() {
        // Ano modelo < ano fabricação
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.cadastrar(
                        criarRequest(anoAtual, anoAtual - 1, 0, new BigDecimal("90000"), "ABC1D23")
                ));

        // Ano modelo > ano atual + 1
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.cadastrar(
                        criarRequest(anoAtual, anoAtual + 2, 0, new BigDecimal("90000"), "XYZ9K87")
                ));

        // Aceita exatamente ano atual + 1
        VeiculoCatalogo validoLimite = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual, anoAtual + 1, 0, new BigDecimal("90000"), "LIM1A23")
        );
        assertEquals(anoAtual + 1, validoLimite.getAnoModelo());

        // Também valida na atualização (PATCH)
        VeiculoCatalogoRequest patchAnoInvalido = new VeiculoCatalogoRequest(
                null, anoAtual, anoAtual - 1, null, null, null, null, null, null, null, null
        );
        assertThrows(DadoInvalidoException.class,
                () -> veiculoCatalogoService.atualizar(validoLimite.getId(), patchAnoInvalido));
    }

    @Test
    @DisplayName("RN08: Rejeita placa duplicada no cadastro e na atualização de veículo do catálogo")
    void rn08RejeitaPlacaDuplicada() {
        VeiculoCatalogo v1 = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual, 15_000, new BigDecimal("95000"), "abc1d23")
        );
        VeiculoCatalogo v2 = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual, 20_000, new BigDecimal("92000"), "xyz9k87")
        );

        // Tentativa de cadastrar novo veículo com a mesma placa (mesmo com espaços e minúsculas)
        ConflitoException erroCadastro = assertThrows(ConflitoException.class,
                () -> veiculoCatalogoService.cadastrar(
                        criarRequest(anoAtual, anoAtual, 0, new BigDecimal("110000"), "  abc1d23 ")
                ));
        assertEquals("RN08", erroCadastro.getCodigoRegra());

        // Tentativa de atualizar a placa de v2 para a placa já pertencente a v1
        VeiculoCatalogoRequest patchPlacaDuplicada = new VeiculoCatalogoRequest(
                null, null, null, null, null, null, null, null, null, null, v1.getPlaca()
        );
        ConflitoException erroAtualizacao = assertThrows(ConflitoException.class,
                () -> veiculoCatalogoService.atualizar(v2.getId(), patchPlacaDuplicada));
        assertEquals("RN08", erroAtualizacao.getCodigoRegra());
    }

    @Test
    @DisplayName("RN05: Catálogo público lista apenas veículos DISPONIVEL ou RESERVADO e oculta VENDIDO")
    void rn05FiltraApenasDisponivelEReservadoNoCatalogoPublico() {
        VeiculoCatalogo disponivel = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual, 10_000, new BigDecimal("90000"), "AAA1A11")
        );
        VeiculoCatalogo reservado = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual, 20_000, new BigDecimal("95000"), "BBB2B22")
        );
        VeiculoCatalogo vendido = veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 2, anoAtual - 1, 30_000, new BigDecimal("85000"), "CCC3C33")
        );

        veiculoCatalogoService.alterarStatus(reservado.getId(), StatusVeiculoCatalogo.RESERVADO);
        veiculoCatalogoService.alterarStatus(vendido.getId(), StatusVeiculoCatalogo.VENDIDO);

        Page<VeiculoCatalogo> paginaPublica = veiculoCatalogoService.listarCatalogoPublico(1, 12);

        assertEquals(2, paginaPublica.getTotalElements());
        assertTrue(paginaPublica.getContent().stream()
                .noneMatch(v -> v.getStatus() == StatusVeiculoCatalogo.VENDIDO));
        assertTrue(paginaPublica.getContent().stream()
                .anyMatch(v -> v.getId().equals(disponivel.getId())));
        assertTrue(paginaPublica.getContent().stream()
                .anyMatch(v -> v.getId().equals(reservado.getId())));
    }

    @Test
    @DisplayName("RN07: Marcas e modelos vinculados a veículos são apenas inativados, nunca excluídos fisicamente")
    void rn07InativaMarcaEModeloSemExcluirDoBanco() {
        veiculoCatalogoService.cadastrar(
                criarRequest(anoAtual - 1, anoAtual, 10_000, new BigDecimal("90000"), "AAA1A11")
        );

        Modelo modeloInativado = cadastrosBaseService.excluirOuInativarModelo(modeloPadrao.getId());
        Marca marcaInativada = cadastrosBaseService.excluirOuInativarMarca(marcaPadrao.getId());

        assertFalse(modeloInativado.isAtivo());
        assertFalse(marcaInativada.isAtiva());

        // Ambos continuam existindo fisicamente no banco de dados
        assertTrue(modeloRepository.existsById(modeloPadrao.getId()));
        assertTrue(marcaRepository.existsById(marcaPadrao.getId()));
    }
}

