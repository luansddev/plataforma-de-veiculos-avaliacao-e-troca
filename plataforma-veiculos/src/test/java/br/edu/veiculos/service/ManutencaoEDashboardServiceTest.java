package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.DashboardGestorResponse;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PropostaTrocaRequest;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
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

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
class ManutencaoEDashboardServiceTest {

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
                                new ModeloRequest(marca.getId(), "Corolla", "Sedã", "26", "1234"));
                carroDaAna = veiculoUsuarioService.cadastrar(
                                ana.getId(),
                                new VeiculoUsuarioRequest(modeloPadrao.getId(), 2022, "Prata", 30_000, "Flex",
                                                "Automático", "abc1d23"));
        }


        @Test
        @DisplayName("RF16: Dashboard do gestor consolida veículos por status, avaliações do mês e propostas pendentes")
        void rf16ConsolidaContadoresDoDashboard() {
                VeiculoCatalogo vDisp1 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                                modeloPadrao.getId(), 2022, 2023, "Preto", 10_000, "Flex", "Automático",
                                new BigDecimal("50000.00"), null, null, "DSP1A11"));
                VeiculoCatalogo vDisp2 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                                modeloPadrao.getId(), 2022, 2023, "Branco", 15_000, "Flex", "Automático",
                                new BigDecimal("52000.00"), null, null, "DSP2B22"));
                VeiculoCatalogo vRes = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                                modeloPadrao.getId(), 2021, 2022, "Prata", 20_000, "Flex", "Automático",
                                new BigDecimal("48000.00"), null, null, "RSV3C33"));
                veiculoCatalogoService.alterarStatus(vRes.getId(), StatusVeiculoCatalogo.RESERVADO);

                VeiculoCatalogo vVend = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                                modeloPadrao.getId(), 2020, 2021, "Azul", 30_000, "Flex", "Automático",
                                new BigDecimal("45000.00"), null, null, "VND4D44"));
                veiculoCatalogoService.alterarStatus(vVend.getId(), StatusVeiculoCatalogo.VENDIDO);

                // Cria 1 avaliação no mês atual e 2 propostas PENDENTE
                Avaliacao avaliacao = avaliacaoService.solicitarAvaliacao(
                                ana.getId(),
                                new AvaliacaoRequest(ana.getId(), carroDaAna.getId(), 30_000, 3, 3, 3, 3, 3, null,
                                                new BigDecimal("55000.00"), "novembro/2026", 2026));
                propostaTrocaService.enviarProposta(avaliacao.getId(), ana.getId(),
                                new PropostaTrocaRequest(vDisp1.getId()));
                propostaTrocaService.enviarProposta(avaliacao.getId(), ana.getId(),
                                new PropostaTrocaRequest(vDisp2.getId()));

                DashboardGestorResponse dashboard = dashboardGestorService.obterContadores();

                assertEquals(2L, dashboard.veiculosDisponiveis());
                assertEquals(1L, dashboard.veiculosReservados());
                assertEquals(1L, dashboard.veiculosVendidos());
                assertEquals(4L, dashboard.totalVeiculosCatalogo());
                assertEquals(1L, dashboard.avaliacoesDoMes());
                assertEquals(2L, dashboard.propostasPendentes());
        }
}
