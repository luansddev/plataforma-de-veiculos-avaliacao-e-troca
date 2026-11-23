package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.ProblemaVeiculoRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.GravidadeProblema;
import br.edu.veiculos.enums.StatusProblemaVeiculo;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.ProblemaVeiculo;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class ProblemaVeiculoServiceTest {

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

    private final int anoAtual = Year.now().getValue();
    private Usuario ana;
    private Usuario bruno;
    private Modelo modeloCorolla;
    private Modelo modeloCivic;
    private VeiculoUsuario carroDaAna;
    private TipoProblema tipoFreio;
    private TipoProblema tipoSuspensao;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        bruno = usuarioService.cadastrar("Bruno Lima", "bruno@exemplo.com", "senha5678", null);

        Marca toyota = cadastrosBaseService.criarMarca("Toyota");
        Marca honda = cadastrosBaseService.criarMarca("Honda");

        modeloCorolla = cadastrosBaseService.criarModelo(
                new ModeloRequest(toyota.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );
        modeloCivic = cadastrosBaseService.criarModelo(
                new ModeloRequest(honda.getId(), "Civic", "Sedã", 32.0, 30.0, "25", "4321")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modeloCorolla.getId(), anoAtual - 3, "Prata", 45_000, "Flex", "Automático", "abc1d23")
        );

        tipoFreio = manutencaoBaseService.criarTipoProblema(
                new TipoProblemaRequest("Desgaste de Freio", "Pastilhas gastas", new BigDecimal("150.00"))
        );
        tipoSuspensao = manutencaoBaseService.criarTipoProblema(
                new TipoProblemaRequest("Amortecedor estourado", "Vazamento no amortecedor", new BigDecimal("250.00"))
        );
    }

    @Test
    @DisplayName("RN10: Todo problema registrado exige tipo e gravidade e nasce com status PENDENTE")
    void rn10CriaProblemaComStatusInicialPendente() {
        ProblemaVeiculo problema = problemaVeiculoService.registrarProblema(
                carroDaAna.getId(),
                ana.getId(),
                new ProblemaVeiculoRequest(tipoFreio.getId(), GravidadeProblema.ALTA, "Ruído ao frear")
        );

        assertNotNull(problema.getId());
        assertEquals(StatusProblemaVeiculo.PENDENTE, problema.getStatus());
        assertEquals(GravidadeProblema.ALTA, problema.getGravidade());
        assertNull(problema.getResolvidoEm());

        // Rejeita problema sem tipo ou sem gravidade
        assertThrows(DadoInvalidoException.class,
                () -> problemaVeiculoService.registrarProblema(
                        carroDaAna.getId(),
                        ana.getId(),
                        new ProblemaVeiculoRequest(null, GravidadeProblema.MEDIA, "Sem tipo")
                ));
        assertThrows(DadoInvalidoException.class,
                () -> problemaVeiculoService.registrarProblema(
                        carroDaAna.getId(),
                        ana.getId(),
                        new ProblemaVeiculoRequest(tipoFreio.getId(), null, "Sem gravidade")
                ));
    }

    @Test
    @DisplayName("RN11 e RN12 (Unidade pura): Filtra peças elegíveis e retorna apenas o Top 3 ordenado pelo menor custo por 1.000 km")
    void rn11ERn12FiltraEOrdenaTop3PecasEmMemoria() {
        Marca toyota = new Marca("Toyota");
        Modelo corolla = new Modelo(toyota, "Corolla", "Sedã", 32, 30, "26", "1234");
        Modelo civic = new Modelo(new Marca("Honda"), "Civic", "Sedã", 32, 30, "25", "4321");
        TipoProblema freio = new TipoProblema("Freio", "Freio dianteiro", new BigDecimal("150.00"));
        TipoProblema outroTipo = new TipoProblema("Motor", "Falha motor", new BigDecimal("500.00"));

        // Peça 1 (Elegível - Específica Corolla): R$ 300 / (60.000 / 1.000) = R$ 5,00 / 1.000 km (1º lugar!)
        Peca top1 = new Peca(freio, corolla, "Pastilha Cerâmica Premium", "Akebono", new BigDecimal("300.00"), 60_000, 5);

        // Peça 2 (Elegível - Universal): R$ 240 / (40.000 / 1.000) = R$ 6,00 / 1.000 km (2º lugar!)
        Peca top2 = new Peca(freio, null, "Pastilha Universal Pro", "Bosch", new BigDecimal("240.00"), 40_000, 4);

        // Peça 3 (Elegível - Específica Corolla): R$ 210 / (30.000 / 1.000) = R$ 7,00 / 1.000 km (3º lugar!)
        Peca top3 = new Peca(freio, corolla, "Pastilha Standard", "Cobreq", new BigDecimal("210.00"), 30_000, 3);

        // Peça 4 (Elegível - Universal, porém pior custo-benefício): R$ 200 / (20.000 / 1.000) = R$ 10,00 / 1.000 km (4º lugar - fica fora do Top 3!)
        Peca quartoLugar = new Peca(freio, null, "Pastilha Básica", "Fras-le", new BigDecimal("200.00"), 20_000, 3);

        // Peça 5 (INELEGÍVEL - RN11: nota de qualidade < 3, mesmo tendo custo baixíssimo de R$ 2,00 / 1.000 km)
        Peca notaBaixa = new Peca(freio, corolla, "Pastilha Segunda Linha", "Genérica", new BigDecimal("80.00"), 40_000, 2);

        // Peça 6 (INELEGÍVEL - RN11: peça inativa, mesmo com excelente custo de R$ 3,00 / 1.000 km)
        Peca inativa = new Peca(freio, corolla, "Pastilha Fora de Linha", "TRW", new BigDecimal("150.00"), 50_000, 5);
        inativa.inativar();

        // Peça 7 (INELEGÍVEL - RN11: modelo incompatível - Civic em vez de Corolla)
        Peca outroModelo = new Peca(freio, civic, "Pastilha Civic", "Honda OEM", new BigDecimal("180.00"), 60_000, 5);

        // Peça 8 (INELEGÍVEL - RN11: outro tipo de problema)
        Peca pecaOutroTipo = new Peca(outroTipo, corolla, "Vela Ignição", "NGK", new BigDecimal("90.00"), 60_000, 5);

        List<Peca> candidatas = List.of(quartoLugar, notaBaixa, top3, inativa, top1, outroModelo, pecaOutroTipo, top2);

        List<Peca> ranking = problemaVeiculoService.classificarMelhoresPecas(candidatas, freio, corolla);

        assertEquals(3, ranking.size());
        assertEquals("Pastilha Cerâmica Premium", ranking.get(0).getNome());
        assertEquals(new BigDecimal("5.00"), ranking.get(0).calcularCustoPorMilKm());

        assertEquals("Pastilha Universal Pro", ranking.get(1).getNome());
        assertEquals(new BigDecimal("6.00"), ranking.get(1).calcularCustoPorMilKm());

        assertEquals("Pastilha Standard", ranking.get(2).getNome());
        assertEquals(new BigDecimal("7.00"), ranking.get(2).calcularCustoPorMilKm());

        // RN13 em memória: Preço da melhor peça (R$ 300,00) + mão de obra do tipo (R$ 150,00) = R$ 450,00
        BigDecimal custoEstimado = problemaVeiculoService.calcularCustoEstimadoReparo(freio, corolla, candidatas);
        assertEquals(new BigDecimal("450.00"), custoEstimado);
    }

    @Test
    @DisplayName("RN11, RN12 e RN13 (Integração com Banco): Filtra por tipo, modelo/universal, ativa, nota >= 3 e calcula custo do reparo")
    void rn11Rn12Rn13IntegradoComBanco() {
        // Cadastra 8 peças no banco para testar todos os filtros da RN11 e o ranking da RN12
        // 1. Top 1 (Corolla): R$ 300 / 60k = R$ 5,00/1000km (nota 5)
        Peca p1 = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCorolla.getId(), "Pastilha Top 1", "Akebono", new BigDecimal("300.00"), 60_000, 5
        ));
        // 2. Top 2 (Universal): R$ 240 / 40k = R$ 6,00/1000km (nota 4)
        Peca p2 = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), null, "Pastilha Universal Top 2", "Bosch", new BigDecimal("240.00"), 40_000, 4
        ));
        // 3. Top 3 (Corolla): R$ 210 / 30k = R$ 7,00/1000km (nota 3)
        Peca p3 = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCorolla.getId(), "Pastilha Top 3", "Cobreq", new BigDecimal("210.00"), 30_000, 3
        ));
        // 4. 4º lugar (Corolla): R$ 250 / 25k = R$ 10,00/1000km (nota 4) -> cortada pelo limite de 3
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCorolla.getId(), "Pastilha 4º Lugar", "Fras-le", new BigDecimal("250.00"), 25_000, 4
        ));
        // 5. Nota < 3 (nota 2): R$ 50 / 50k = R$ 1,00/1000km -> ignorada pela RN11
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCorolla.getId(), "Pastilha Nota 2", "BaixaQualidade", new BigDecimal("50.00"), 50_000, 2
        ));
        // 6. Outro modelo (Civic): R$ 100 / 50k = R$ 2,00/1000km -> ignorada pela RN11
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCivic.getId(), "Pastilha Civic", "Honda", new BigDecimal("100.00"), 50_000, 5
        ));
        // 7. Peça inativa: R$ 90 / 60k = R$ 1,50/1000km -> ignorada pela RN11
        Peca pInativa = manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modeloCorolla.getId(), "Pastilha Inativa", "TRW", new BigDecimal("90.00"), 60_000, 5
        ));
        manutencaoBaseService.inativarPeca(pInativa.getId());
        // 8. Outro tipo de problema (Suspensão): ignorada pela RN11
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoSuspensao.getId(), modeloCorolla.getId(), "Amortecedor", "Cofap", new BigDecimal("120.00"), 60_000, 5
        ));

        ProblemaVeiculo problema = problemaVeiculoService.registrarProblema(
                carroDaAna.getId(),
                ana.getId(),
                new ProblemaVeiculoRequest(tipoFreio.getId(), GravidadeProblema.MEDIA, "Freio baixo")
        );

        List<Peca> sugeridas = problemaVeiculoService.sugerirMelhoresPecas(problema.getId(), ana.getId());

        assertEquals(3, sugeridas.size());
        assertEquals(p1.getId(), sugeridas.get(0).getId());
        assertEquals(p2.getId(), sugeridas.get(1).getId());
        assertEquals(p3.getId(), sugeridas.get(2).getId());

        // RN13: Preço da melhor peça (R$ 300,00) + mão de obra do tipoFreio (R$ 150,00) = R$ 450,00
        BigDecimal custoReparo = problemaVeiculoService.calcularCustoEstimadoReparo(problema.getId(), ana.getId());
        assertEquals(new BigDecimal("450.00"), custoReparo);
    }

    @Test
    @DisplayName("RN03: Impede que outro usuário acesse, resolva, remova ou consulte peças de problema alheio")
    void rn03BloqueiaOutroUsuario() {
        ProblemaVeiculo problemaDaAna = problemaVeiculoService.registrarProblema(
                carroDaAna.getId(),
                ana.getId(),
                new ProblemaVeiculoRequest(tipoFreio.getId(), GravidadeProblema.ALTA, "Freio")
        );

        assertThrows(AcessoNegadoException.class,
                () -> problemaVeiculoService.listarPorVeiculo(carroDaAna.getId(), bruno.getId()));
        assertThrows(AcessoNegadoException.class,
                () -> problemaVeiculoService.sugerirMelhoresPecas(problemaDaAna.getId(), bruno.getId()));
        assertThrows(AcessoNegadoException.class,
                () -> problemaVeiculoService.atualizarOuResolverProblema(problemaDaAna.getId(), bruno.getId(), null));
        assertThrows(AcessoNegadoException.class,
                () -> problemaVeiculoService.removerProblema(problemaDaAna.getId(), bruno.getId()));
    }
}
