package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.CalibragemRequest;
import br.edu.veiculos.dto.DashboardGestorResponse;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PropostaTrocaRequest;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.StatusRevisao;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.ManutencaoRealizada;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.PlanoManutencao;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.model.VeiculoUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class ManutencaoEDashboardServiceTest {

    @Autowired
    private ManutencaoVeiculoService manutencaoVeiculoService;

    @Autowired
    private DashboardGestorService dashboardGestorService;

    @Autowired
    private VeiculoCatalogoService veiculoCatalogoService;

    @Autowired
    private VeiculoUsuarioService veiculoUsuarioService;

    @Autowired
    private AvaliacaoService avaliacaoService;

    @Autowired
    private PropostaTrocaService propostaTrocaService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario ana;
    private Modelo modeloPadrao;
    private VeiculoUsuario carroDaAna;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        Marca marca = cadastrosBaseService.criarMarca("Toyota");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );
        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modeloPadrao.getId(), 2022, "Prata", 30_000, "Flex", "Automático", "abc1d23")
        );
    }

    @Test
    @DisplayName("RN15 e RN16: Classifica revisões em EM_DIA, PROXIMA (<= 1.000 km ou <= 30 dias) e ATRASADA, valendo o que vencer primeiro")
    void rn15ERn16ClassificaStatusDeRevisaoPorKmEPorData() {
        Marca marca = new Marca("Toyota");
        Modelo modelo = new Modelo(marca, "Corolla", "Sedã", 32, 30, "26", "1234");
        Usuario dono = new Usuario("Ana", "ana@teste.com", "senha1234");
        VeiculoUsuario veiculo = new VeiculoUsuario(dono, modelo, 2022, "Prata", 20_000, "Flex", "Automático", "AAA1A11");

        // Item do plano: a cada 10.000 km ou 12 meses
        PlanoManutencao itemOleo = new PlanoManutencao(modelo, "Troca de Óleo", 10_000, 12, "Óleo 5W30");
        LocalDate dataUltima = LocalDate.of(2026, 1, 1);
        ManutencaoRealizada ultima = new ManutencaoRealizada(veiculo, itemOleo, dataUltima, 10_000, "Revisão 10k");
        // Próxima revisão esperada: 20.000 km ou 2027-01-01

        // 1. EM_DIA: Veículo com 15.000 km (faltam 5.000 km > 1.000) em 2026-06-01 (faltam > 30 dias)
        var emDia = ManutencaoVeiculoService.calcularStatusItemPlano(
                itemOleo, ultima, 15_000, LocalDate.of(2026, 6, 1)
        );
        assertEquals(StatusRevisao.EM_DIA, emDia.status());
        assertEquals(5_000, emDia.kmRestantes());

        // 2. PROXIMA por KM (faltam exatos 1.000 km, mesmo faltando 6 meses pela data -> vale o que vencer primeiro!)
        var proximaPorKm = ManutencaoVeiculoService.calcularStatusItemPlano(
                itemOleo, ultima, 19_000, LocalDate.of(2026, 6, 1)
        );
        assertEquals(StatusRevisao.PROXIMA, proximaPorKm.status());
        assertEquals(1_000, proximaPorKm.kmRestantes());

        // 3. PROXIMA por DATA (faltam 20 dias <= 30 dias, mesmo faltando 6.000 km pelo odômetro!)
        var proximaPorData = ManutencaoVeiculoService.calcularStatusItemPlano(
                itemOleo, ultima, 14_000, LocalDate.of(2026, 12, 12)
        );
        assertEquals(StatusRevisao.PROXIMA, proximaPorData.status());
        assertEquals(20L, proximaPorData.diasRestantes());

        // 4. ATRASADA por KM (veículo com 20.001 km -> kmRestantes = -1, mesmo dentro do prazo de meses)
        var atrasadaPorKm = ManutencaoVeiculoService.calcularStatusItemPlano(
                itemOleo, ultima, 20_001, LocalDate.of(2026, 6, 1)
        );
        assertEquals(StatusRevisao.ATRASADA, atrasadaPorKm.status());

        // 5. ATRASADA por DATA (em 2027-01-02 -> diasRestantes = -1, mesmo com baixa quilometragem)
        var atrasadaPorData = ManutencaoVeiculoService.calcularStatusItemPlano(
                itemOleo, ultima, 12_000, LocalDate.of(2027, 1, 2)
        );
        assertEquals(StatusRevisao.ATRASADA, atrasadaPorData.status());
    }

    @Test
    @DisplayName("RN17: Exibe lembrete de calibragem quando nunca calibrado ou quando tem mais de 15 dias, e oculta quando <= 15 dias")
    void rn17ValidaLembreteDeCalibragemDe15Dias() {
        LocalDate hoje = LocalDate.of(2026, 11, 22);

        // 1. Sem calibragem prévia -> lembreteCalibragem = true
        CalibragemRequest.Response semCalibragem = manutencaoVeiculoService
                .registrarOuConsultarCalibragem(carroDaAna.getId(), ana.getId(), null, hoje);
        assertTrue(semCalibragem.lembreteCalibragem());
        assertEquals(32.0, semCalibragem.pressaoDianteiraRecomendadaPsi());
        assertEquals(30.0, semCalibragem.pressaoTraseiraRecomendadaPsi());

        // 2. Calibrado há exatos 15 dias -> lembreteCalibragem = false
        CalibragemRequest.Response quinzeDias = manutencaoVeiculoService.registrarOuConsultarCalibragem(
                carroDaAna.getId(),
                ana.getId(),
                new CalibragemRequest(hoje.minusDays(15)),
                hoje
        );
        assertFalse(quinzeDias.lembreteCalibragem());
        assertEquals(15L, quinzeDias.diasDesdeUltimaCalibragem());

        // 3. Calibrado há 16 dias (> 15 dias) -> lembreteCalibragem = true
        CalibragemRequest.Response dezesseisDias = manutencaoVeiculoService.registrarOuConsultarCalibragem(
                carroDaAna.getId(),
                ana.getId(),
                new CalibragemRequest(hoje.minusDays(16)),
                hoje
        );
        assertTrue(dezesseisDias.lembreteCalibragem());
        assertEquals(16L, dezesseisDias.diasDesdeUltimaCalibragem());
    }

    @Test
    @DisplayName("RF16: Dashboard do gestor consolida veículos por status, avaliações do mês e propostas pendentes")
    void rf16ConsolidaContadoresDoDashboard() {
        VeiculoCatalogo vDisp1 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modeloPadrao.getId(), 2022, 2023, "Preto", 10_000, "Flex", "Automático",
                new BigDecimal("50000.00"), null, null, "DSP1A11"
        ));
        VeiculoCatalogo vDisp2 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modeloPadrao.getId(), 2022, 2023, "Branco", 15_000, "Flex", "Automático",
                new BigDecimal("52000.00"), null, null, "DSP2B22"
        ));
        VeiculoCatalogo vRes = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modeloPadrao.getId(), 2021, 2022, "Prata", 20_000, "Flex", "Automático",
                new BigDecimal("48000.00"), null, null, "RSV3C33"
        ));
        veiculoCatalogoService.alterarStatus(vRes.getId(), StatusVeiculoCatalogo.RESERVADO);

        VeiculoCatalogo vVend = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modeloPadrao.getId(), 2020, 2021, "Azul", 30_000, "Flex", "Automático",
                new BigDecimal("45000.00"), null, null, "VND4D44"
        ));
        veiculoCatalogoService.alterarStatus(vVend.getId(), StatusVeiculoCatalogo.VENDIDO);

        // Cria 1 avaliação no mês atual e 2 propostas PENDENTE
        Avaliacao avaliacao = avaliacaoService.solicitarAvaliacao(
                ana.getId(),
                new AvaliacaoRequest(ana.getId(), carroDaAna.getId(), 30_000, 3, 3, 3, 3, 3, null, new BigDecimal("55000.00"), "novembro/2026", 2026)
        );
        propostaTrocaService.enviarProposta(avaliacao.getId(), ana.getId(), new PropostaTrocaRequest(vDisp1.getId()));
        propostaTrocaService.enviarProposta(avaliacao.getId(), ana.getId(), new PropostaTrocaRequest(vDisp2.getId()));

        DashboardGestorResponse dashboard = dashboardGestorService.obterContadores();

        assertEquals(2L, dashboard.veiculosDisponiveis());
        assertEquals(1L, dashboard.veiculosReservados());
        assertEquals(1L, dashboard.veiculosVendidos());
        assertEquals(4L, dashboard.totalVeiculosCatalogo());
        assertEquals(1L, dashboard.avaliacoesDoMes());
        assertEquals(2L, dashboard.propostasPendentes());
    }
}
