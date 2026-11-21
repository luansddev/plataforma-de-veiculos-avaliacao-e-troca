package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AjusteAvaliacaoRequest;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.ProblemaVeiculoRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.GravidadeProblema;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.enums.StatusAvaliacao;
import br.edu.veiculos.exception.RegraDeNegocioException;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.AvaliacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
class AvaliacaoServiceTest {

    @Autowired
    private AvaliacaoService avaliacaoService;

    @Autowired
    private FipeService fipeService;

    @Autowired
    private ParametroService parametroService;

    @Autowired
    private ProblemaVeiculoService problemaVeiculoService;

    @Autowired
    private ManutencaoBaseService manutencaoBaseService;

    @Autowired
    private VeiculoUsuarioService veiculoUsuarioService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    private Usuario ana;
    private Usuario gestor;
    private Modelo modeloCorolla;
    private VeiculoUsuario carroDaAna;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senha1234", null);
        usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);

        Marca toyota = cadastrosBaseService.criarMarca("Toyota");
        modeloCorolla = cadastrosBaseService.criarModelo(
                new ModeloRequest(toyota.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modeloCorolla.getId(), 2020, "Prata", 90_000, "Flex", "Automático", "abc1d23")
        );

        // Registra valor FIPE no CacheFipe (R$ 60.000,00)
        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2020, new BigDecimal("60000.00"), "outubro/2026");

        // Registra um problema pendente cujo reparo estimado soma R$ 800,00 (peça R$ 600 + mão de obra R$ 200)
        var tipoProblema = manutencaoBaseService.criarTipoProblema(
                new TipoProblemaRequest("Amortecedor dianteiro", "Troca do par", new BigDecimal("200.00"))
        );
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoProblema.getId(), modeloCorolla.getId(), "Par Amortecedor", "Cofap", new BigDecimal("600.00"), 60_000, 5
        ));
        problemaVeiculoService.registrarProblema(
                carroDaAna.getId(),
                ana.getId(),
                new ProblemaVeiculoRequest(tipoProblema.getId(), GravidadeProblema.MEDIA, "Desgaste")
        );
    }

    @Test
    @DisplayName("RN18 a RN22: Solicita avaliação integrando CacheFipe, problemas pendentes (RN13) e parâmetros globais")
    void solicitaAvaliacaoCompletaComPrecisao() {
        AvaliacaoRequest request = new AvaliacaoRequest(
                ana.getId(),
                carroDaAna.getId(),
                90_000,
                2, 2, 3, 2, 2, // 11 pontos -> BOM (0.95)
                null,
                null,
                null,
                2026
        );

        Avaliacao avaliacao = avaliacaoService.solicitarAvaliacao(ana.getId(), request);

        assertNotNull(avaliacao.getId());
        assertEquals(new BigDecimal("60000.00"), avaliacao.getValorFipe());
        assertEquals("outubro/2026", avaliacao.getMesReferenciaFipe());
        assertEquals(11, avaliacao.getPontuacaoEstado());
        assertEquals(new BigDecimal("800.00"), avaliacao.getCustoReparos());
        assertEquals(new BigDecimal("51070.00"), avaliacao.getValorCalculado());
        assertEquals(new BigDecimal("51070.00"), avaliacao.getValorFinal());
        assertEquals(StatusAvaliacao.VALIDA, avaliacao.getStatus());
    }

    @Test
    @DisplayName("RN23: Permite ajuste do gestor dentro do limite de 10% com justificativa e rejeita acima de 10% ou sem justificativa")
    void rn23ValidaLimiteDe10PorCentoEJustificativaObrigatoria() {
        Avaliacao avaliacao = avaliacaoService.solicitarAvaliacao(
                ana.getId(),
                new AvaliacaoRequest(ana.getId(), carroDaAna.getId(), 90_000, 2, 2, 3, 2, 2, null, null, null, 2026)
        );
        // Valor calculado = R$ 51.070,00 -> limite de +10% = R$ 56.177,00 e -10% = R$ 45.963,00

        // 1. Rejeita ajuste sem justificativa
        RegraDeNegocioException erroSemJustificativa = assertThrows(RegraDeNegocioException.class,
                () -> avaliacaoService.ajustarValorPeloGestor(
                        avaliacao.getId(),
                        new AjusteAvaliacaoRequest(new BigDecimal("53000.00"), "   "),
                        gestor.getId(),
                        "GESTOR"
                ));
        assertEquals("RN23", erroSemJustificativa.getCodigoRegra());

        // 2. Rejeita ajuste acima de +10% (ex.: R$ 56.177,01)
        RegraDeNegocioException erroAcima10 = assertThrows(RegraDeNegocioException.class,
                () -> avaliacaoService.ajustarValorPeloGestor(
                        avaliacao.getId(),
                        new AjusteAvaliacaoRequest(new BigDecimal("56177.01"), "Pneus novos"),
                        gestor.getId(),
                        "GESTOR"
                ));
        assertEquals("RN23", erroAcima10.getCodigoRegra());

        // 3. Rejeita ajuste abaixo de -10% (ex.: R$ 45.962,99)
        RegraDeNegocioException erroAbaixo10 = assertThrows(RegraDeNegocioException.class,
                () -> avaliacaoService.ajustarValorPeloGestor(
                        avaliacao.getId(),
                        new AjusteAvaliacaoRequest(new BigDecimal("45962.99"), "Riscos profundos"),
                        gestor.getId(),
                        "GESTOR"
                ));
        assertEquals("RN23", erroAbaixo10.getCodigoRegra());

        // 4. Aceita ajuste exatamente no limite de +10% (R$ 56.177,00) com justificativa
        Avaliacao ajustada = avaliacaoService.ajustarValorPeloGestor(
                avaliacao.getId(),
                new AjusteAvaliacaoRequest(new BigDecimal("56177.00"), "Veículo com revisões na concessionária"),
                gestor.getId(),
                "GESTOR"
        );

        assertEquals(new BigDecimal("51070.00"), ajustada.getValorCalculado());
        assertEquals(new BigDecimal("56177.00"), ajustada.getValorFinal());
        assertEquals("Veículo com revisões na concessionária", ajustada.getAjusteJustificativa());
        assertEquals("Carlos Gestor", ajustada.getAjustadoPor());
        assertNotNull(ajustada.getAjustadoEm());
    }

    @Test
    @DisplayName("RN22: Atualiza automaticamente o status da avaliação para EXPIRADA ao consultar após o vencimento")
    void rn22ExpiraAvaliacaoVencidaAoConsultar() {
        Avaliacao avaliacao = avaliacaoService.solicitarAvaliacao(
                ana.getId(),
                new AvaliacaoRequest(ana.getId(), carroDaAna.getId(), 90_000, 2, 2, 3, 2, 2, null, null, null, 2026)
        );
        avaliacao.definirValidaAte(LocalDateTime.now().minusMinutes(1));
        avaliacaoRepository.save(avaliacao);

        Avaliacao consultada = avaliacaoService.buscarPorId(avaliacao.getId(), ana.getId(), "USUARIO");
        assertEquals(StatusAvaliacao.EXPIRADA, consultada.getStatus());
    }
}
