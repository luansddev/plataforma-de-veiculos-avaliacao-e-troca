package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class VeiculoUsuarioServiceTest {

    @Autowired
    private VeiculoUsuarioService veiculoUsuarioService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    private final int anoAtual = Year.now().getValue();
    private Usuario ana;
    private Usuario bruno;
    private Modelo modeloPadrao;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        bruno = usuarioService.cadastrar("Bruno Lima", "bruno@exemplo.com", "senha5678", null);
        Marca marca = cadastrosBaseService.criarMarca("Volkswagen");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Polo", "Hatch", 31.0, 29.0, "59", "5678")
        );
    }

    private VeiculoUsuarioRequest criarRequest(int km, String placa) {
        return new VeiculoUsuarioRequest(
                modeloPadrao.getId(),
                anoAtual - 3,
                "Branco",
                km,
                "Flex",
                "Automático",
                placa
        );
    }

    @Test
    @DisplayName("Cadastra veículo na garagem do usuário com relacionamentos N:1 para Usuario e Modelo")
    void cadastraVeiculoValidoNaGaragem() {
        VeiculoUsuario salvo = veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(42_000, "xyz9k87"));

        assertNotNull(salvo.getId());
        assertEquals(ana.getId(), salvo.getProprietario().getId());
        assertEquals(modeloPadrao.getId(), salvo.getModelo().getId());
        assertEquals(42_000, salvo.getQuilometragem());
        assertEquals("XYZ9K87", salvo.getPlaca());
        assertEquals(StatusVeiculoUsuario.ATIVO, salvo.getStatus());
    }

    @Test
    @DisplayName("RN09: Rejeita placa duplicada para o mesmo usuário, mas permite para usuários distintos")
    void rn09ValidaPlacaUnicaPorUsuario() {
        VeiculoUsuario v1Ana = veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(40_000, "abc1d23"));
        VeiculoUsuario v2Ana = veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(15_000, "def4g56"));

        // O mesmo usuário (Ana) não pode cadastrar a mesma placa duas vezes
        ConflitoException erroCadastroMesmoUsuario = assertThrows(ConflitoException.class,
                () -> veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(50_000, "  ABC1D23 ")));
        assertEquals("RN09", erroCadastroMesmoUsuario.getCodigoRegra());

        // O mesmo usuário (Ana) não pode atualizar a placa de outro veículo seu para uma placa já usada por ela
        VeiculoUsuarioRequest patchPlacaRepetida = new VeiculoUsuarioRequest(
                null, null, null, null, null, null, v1Ana.getPlaca()
        );
        ConflitoException erroPatchMesmoUsuario = assertThrows(ConflitoException.class,
                () -> veiculoUsuarioService.atualizar(v2Ana.getId(), ana.getId(), patchPlacaRepetida));
        assertEquals("RN09", erroPatchMesmoUsuario.getCodigoRegra());

        // Outro usuário (Bruno) pode cadastrar a placa na sua própria garagem
        VeiculoUsuario veiculoDoBruno = veiculoUsuarioService.cadastrar(bruno.getId(), criarRequest(60_000, "ABC1D23"));
        assertNotNull(veiculoDoBruno.getId());
        assertEquals(bruno.getId(), veiculoDoBruno.getProprietario().getId());
    }

    @Test
    @DisplayName("RN14: O odômetro nunca sofre regressão na atualização (PATCH)")
    void rn14ImpedeRegressaoDeQuilometragemNoPatch() {
        VeiculoUsuario carro = veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(50_000, "xyz9k87"));

        // Aumentar a quilometragem é permitido
        VeiculoUsuarioRequest patchAumento = new VeiculoUsuarioRequest(
                null, null, null, 52_500, null, null, null
        );
        VeiculoUsuario atualizado = veiculoUsuarioService.atualizar(carro.getId(), ana.getId(), patchAumento);
        assertEquals(52_500, atualizado.getQuilometragem());

        // Manter a mesma quilometragem é permitido
        VeiculoUsuarioRequest patchMesmoKm = new VeiculoUsuarioRequest(
                null, null, "Prata", 52_500, null, null, null
        );
        atualizado = veiculoUsuarioService.atualizar(carro.getId(), ana.getId(), patchMesmoKm);
        assertEquals(52_500, atualizado.getQuilometragem());
        assertEquals("Prata", atualizado.getCor());

        // Diminuir a quilometragem é recusado (RN14)
        VeiculoUsuarioRequest patchRegressao = new VeiculoUsuarioRequest(
                null, null, null, 52_499, null, null, null
        );
        DadoInvalidoException erro = assertThrows(DadoInvalidoException.class,
                () -> veiculoUsuarioService.atualizar(carro.getId(), ana.getId(), patchRegressao));
        assertTrue(erro.getMessage().contains("não pode diminuir"));

        // Garante que o valor anterior permaneceu intacto
        VeiculoUsuario noBanco = veiculoUsuarioService.buscarPorIdDoUsuario(carro.getId(), ana.getId());
        assertEquals(52_500, noBanco.getQuilometragem());
    }

    @Test
    @DisplayName("RN03: O usuário só pode acessar, editar ou remover seus próprios veículos")
    void rn03ImpedeAcessoEdicaoOuRemocaoPorOutroUsuario() {
        VeiculoUsuario carroDaAna = veiculoUsuarioService.cadastrar(ana.getId(), criarRequest(30_000, "ana1a23"));
        veiculoUsuarioService.cadastrar(bruno.getId(), criarRequest(20_000, "bru9b87"));

        // Listagem retorna apenas os veículos do próprio usuário
        List<VeiculoUsuario> garagemDaAna = veiculoUsuarioService.listarPorUsuario(ana.getId());
        assertEquals(1, garagemDaAna.size());
        assertEquals(carroDaAna.getId(), garagemDaAna.getFirst().getId());

        // Bruno tenta visualizar o veículo da Ana -> AcessoNegadoException (RN03)
        AcessoNegadoException erroVisualizar = assertThrows(AcessoNegadoException.class,
                () -> veiculoUsuarioService.buscarPorIdDoUsuario(carroDaAna.getId(), bruno.getId()));
        assertEquals("RN03", erroVisualizar.getCodigoRegra());

        // Bruno tenta editar o veículo da Ana -> AcessoNegadoException (RN03)
        VeiculoUsuarioRequest patchCor = new VeiculoUsuarioRequest(
                null, null, "Vermelho", null, null, null, null
        );
        AcessoNegadoException erroEditar = assertThrows(AcessoNegadoException.class,
                () -> veiculoUsuarioService.atualizar(carroDaAna.getId(), bruno.getId(), patchCor));
        assertEquals("RN03", erroEditar.getCodigoRegra());

        // Bruno tenta remover o veículo da Ana -> AcessoNegadoException (RN03)
        AcessoNegadoException erroRemover = assertThrows(AcessoNegadoException.class,
                () -> veiculoUsuarioService.remover(carroDaAna.getId(), bruno.getId()));
        assertEquals("RN03", erroRemover.getCodigoRegra());
    }
}

