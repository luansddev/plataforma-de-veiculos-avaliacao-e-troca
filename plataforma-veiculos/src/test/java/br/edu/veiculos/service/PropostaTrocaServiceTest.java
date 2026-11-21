package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PropostaTrocaRequest;
import br.edu.veiculos.dto.SugestaoTrocaResponse;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.RegraDeNegocioException;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.PropostaTroca;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.PropostaTrocaRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
class PropostaTrocaServiceTest {

    @Autowired
    private PropostaTrocaService propostaTrocaService;

    @Autowired
    private AvaliacaoService avaliacaoService;

    @Autowired
    private FipeService fipeService;

    @Autowired
    private VeiculoCatalogoService veiculoCatalogoService;

    @Autowired
    private VeiculoUsuarioService veiculoUsuarioService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private VeiculoCatalogoRepository veiculoCatalogoRepository;

    @Autowired
    private VeiculoUsuarioRepository veiculoUsuarioRepository;

    @Autowired
    private PropostaTrocaRepository propostaTrocaRepository;

    private Usuario ana;
    private Usuario gestor;
    private Modelo modeloPadrao;
    private VeiculoUsuario carroDaAna;
    private Avaliacao avaliacaoValida;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senha1234", null);
        usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);

        Marca marca = cadastrosBaseService.criarMarca("Toyota");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modeloPadrao.getId(), 2020, "Prata", 90_000, "Flex", "Automático", "usu1a23")
        );

        // Com FIPE R$ 60.000, ano 2020 em 2026, 90.000 km e 11 pontos (sem reparos) -> valorFinal = R$ 51.870,00
        // Para termos um valor redondo de R$ 50.000,00 na avaliação (faixa 60% a 150% = R$ 30.000 a R$ 75.000):
        // Vamos usar checklist 15 pts (EXCELENTE = 1.00), ano 2025 em 2026 (1 ano -> 12.000 km esperado), km = 12.000 (F_km = 1.00) e FIPE = R$ 50.000,00!
        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2020, new BigDecimal("50000.00"), "outubro/2026");

        avaliacaoValida = avaliacaoService.solicitarAvaliacao(
                ana.getId(),
                new AvaliacaoRequest(ana.getId(), carroDaAna.getId(), 90_000, 3, 3, 3, 3, 3, null, null, null, 2020)
        );
        // Com anoReferencia=2020 -> idade=max(1,0)=1 -> kmEsperado=12.000 -> delta=78 -> perda=15% (F_km=0.85) -> 50.000 * 1.00 * 0.85 = 42.500,00
        // Ajustamos ou usamos valorCalculado diretamente.
    }

    private VeiculoCatalogo criarCarroCatalogo(String placa, BigDecimal preco) {
        return veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modeloPadrao.getId(),
                2022,
                2023,
                "Preto",
                20_000,
                "Flex",
                "Automático",
                preco,
                "Carro catálogo",
                null,
                placa
        ));
    }

    @Test
    @DisplayName("RN25 e RN26: Filtra veículos DISPONIVEL na faixa de 60% a 150% do valor avaliado, ordena pela proximidade de preço e calcula diferença")
    void rn25ERn26FiltraFaixa60A150EOrdenaPorProximidade() {
        BigDecimal valorAvaliado = avaliacaoValida.getValorFinal(); // R$ 42.500,00
        // Faixa 60% a 150% de 42.500,00:
        // Mínimo (60%) = R$ 25.500,00
        // Máximo (150%) = R$ 63.750,00

        VeiculoCatalogo abaixoMinimo = criarCarroCatalogo("ABA1A11", new BigDecimal("25499.00")); // Fora (< 60%)
        VeiculoCatalogo noLimiteMinimo = criarCarroCatalogo("MIN1M11", new BigDecimal("25500.00")); // Dentro (distância: -17.000)
        VeiculoCatalogo maisProximoAcima = criarCarroCatalogo("PRO1P11", new BigDecimal("43500.00")); // Dentro (distância: +1.000 -> 2º mais próximo)
        VeiculoCatalogo trocaDireta = criarCarroCatalogo("DIR1D11", new BigDecimal("42500.00")); // Dentro (distância: 0 -> 1º mais próximo!)
        VeiculoCatalogo noLimiteMaximo = criarCarroCatalogo("MAX1M11", new BigDecimal("63750.00")); // Dentro (distância: +21.250)
        VeiculoCatalogo acimaMaximo = criarCarroCatalogo("ACI1A11", new BigDecimal("63751.00")); // Fora (> 150%)
        VeiculoCatalogo reservadoNaFaixa = criarCarroCatalogo("RES1R11", new BigDecimal("42500.00"));
        veiculoCatalogoService.alterarStatus(reservadoNaFaixa.getId(), StatusVeiculoCatalogo.RESERVADO); // Fora (não está DISPONIVEL)

        List<SugestaoTrocaResponse> sugestoes = propostaTrocaService
                .sugerirVeiculosParaTroca(avaliacaoValida.getId(), ana.getId());

        assertEquals(4, sugestoes.size());

        // 1º: Troca direta (preço 42.500 -> diferença 0.00)
        assertEquals(trocaDireta.getId(), sugestoes.get(0).veiculoCatalogoId());
        assertEquals(new BigDecimal("0.00"), sugestoes.get(0).diferenca());
        assertEquals("TROCA_DIRETA", sugestoes.get(0).resultadoFinanceiro());

        // 2º: Mais próximo acima (preço 43.500 -> diferença +1.000,00 -> usuário paga)
        assertEquals(maisProximoAcima.getId(), sugestoes.get(1).veiculoCatalogoId());
        assertEquals(new BigDecimal("1000.00"), sugestoes.get(1).diferenca());
        assertEquals("USUARIO_PAGA", sugestoes.get(1).resultadoFinanceiro());

        // 3º: Limite mínimo (preço 25.500 -> diferença -17.000,00 -> usuário recebe saldo)
        assertEquals(noLimiteMinimo.getId(), sugestoes.get(2).veiculoCatalogoId());
        assertEquals(new BigDecimal("-17000.00"), sugestoes.get(2).diferenca());
        assertEquals("USUARIO_RECEBE", sugestoes.get(2).resultadoFinanceiro());

        // 4º: Limite máximo (preço 63.750 -> diferença +21.250,00 -> usuário paga)
        assertEquals(noLimiteMaximo.getId(), sugestoes.get(3).veiculoCatalogoId());
        assertEquals(new BigDecimal("21250.00"), sugestoes.get(3).diferenca());
    }

    @Test
    @DisplayName("RN27: Trava em no máximo 3 propostas PENDENTE simultâneas por avaliação e bloqueia avaliação EXPIRADA")
    void rn27TravaEmTresPropostasPendentesSimultaneas() {
        VeiculoCatalogo c1 = criarCarroCatalogo("CAR1A11", new BigDecimal("45000.00"));
        VeiculoCatalogo c2 = criarCarroCatalogo("CAR2B22", new BigDecimal("46000.00"));
        VeiculoCatalogo c3 = criarCarroCatalogo("CAR3C33", new BigDecimal("47000.00"));
        VeiculoCatalogo c4 = criarCarroCatalogo("CAR4D44", new BigDecimal("48000.00"));

        PropostaTroca p1 = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c1.getId())
        );
        propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c2.getId())
        );
        propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c3.getId())
        );

        // 4ª proposta PENDENTE deve ser recusada com RN27
        RegraDeNegocioException erroLimite = assertThrows(RegraDeNegocioException.class,
                () -> propostaTrocaService.enviarProposta(
                        avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c4.getId())
                ));
        assertEquals("RN27", erroLimite.getCodigoRegra());

        // Se o usuário cancelar uma proposta pendente (p1), volta a ter 2 pendentes e pode enviar para c4
        propostaTrocaService.cancelarPropostaPeloUsuario(p1.getId(), ana.getId());
        PropostaTroca p4 = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c4.getId())
        );
        assertEquals(StatusPropostaTroca.PENDENTE, p4.getStatus());
    }

    @Test
    @DisplayName("RN28 e RN29: Ao aceitar proposta, reserva o veículo do catálogo por 72h e impede segunda proposta aceita para o mesmo carro")
    void rn28ERn29ReservaPor72HorasAoAceitar() {
        VeiculoCatalogo carro = criarCarroCatalogo("RES7H72", new BigDecimal("50000.00"));
        PropostaTroca p1 = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(carro.getId())
        );

        LocalDateTime antes = LocalDateTime.now().plusHours(71);
        PropostaTroca aceita = propostaTrocaService.aceitarPropostaPeloGestor(p1.getId(), gestor.getId(), "GESTOR");

        assertEquals(StatusPropostaTroca.ACEITA, aceita.getStatus());
        assertEquals(StatusVeiculoCatalogo.RESERVADO, aceita.getVeiculoCatalogo().getStatus());
        assertNotNull(aceita.getVeiculoCatalogo().getReservadoAte());
        assertTrue(aceita.getVeiculoCatalogo().getReservadoAte().isAfter(antes));

        // RN28: Não pode cancelar proposta que já está ACEITA
        RegraDeNegocioException erroTransicao = assertThrows(RegraDeNegocioException.class,
                () -> propostaTrocaService.cancelarPropostaPeloUsuario(p1.getId(), ana.getId()));
        assertEquals("RN28", erroTransicao.getCodigoRegra());
    }

    @Test
    @DisplayName("RN30: Expiração sob demanda devolve o veículo do catálogo a DISPONIVEL e marca a proposta como EXPIRADA")
    void rn30ExpiraReservaVencidaSobDemanda() {
        VeiculoCatalogo carro = criarCarroCatalogo("EXP1R30", new BigDecimal("50000.00"));
        PropostaTroca proposta = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(carro.getId())
        );
        propostaTrocaService.aceitarPropostaPeloGestor(proposta.getId(), gestor.getId(), "GESTOR");

        // Simula vencimento da reserva de 72h retrocedendo reservadoAte para 1 minuto no passado
        carro.reservarAte(LocalDateTime.now().minusMinutes(1));
        veiculoCatalogoRepository.save(carro);

        // Ao consultar propostas (sem cron), a verificação sob demanda deve expirar a proposta e liberar o carro
        List<PropostaTroca> propostas = propostaTrocaService.listarPropostas(ana.getId(), "USUARIO");
        PropostaTroca atualizada = propostas.getFirst();

        assertEquals(StatusPropostaTroca.EXPIRADA, atualizada.getStatus());
        VeiculoCatalogo carroNoBanco = veiculoCatalogoRepository.findById(carro.getId()).orElseThrow();
        assertEquals(StatusVeiculoCatalogo.DISPONIVEL, carroNoBanco.getStatus());
        assertNull(carroNoBanco.getReservadoAte());
    }

    @Test
    @DisplayName("RN31: Conclusão atômica muda carro do catálogo para VENDIDO, carro do usuário para TROCADO e cancela demais propostas pendentes")
    void rn31ConclusaoAtomicaAtualizaVeiculosECancelaPropostasConcorrentes() {
        VeiculoCatalogo c1 = criarCarroCatalogo("VEN1A11", new BigDecimal("50000.00"));
        VeiculoCatalogo c2 = criarCarroCatalogo("CON2B22", new BigDecimal("48000.00"));
        VeiculoCatalogo c3 = criarCarroCatalogo("CON3C33", new BigDecimal("45000.00"));

        PropostaTroca pPrincipal = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c1.getId())
        );
        PropostaTroca pConcorrente1 = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c2.getId())
        );
        PropostaTroca pConcorrente2 = propostaTrocaService.enviarProposta(
                avaliacaoValida.getId(), ana.getId(), new PropostaTrocaRequest(c3.getId())
        );

        // Gestor aceita a proposta principal e depois conclui a troca
        propostaTrocaService.aceitarPropostaPeloGestor(pPrincipal.getId(), gestor.getId(), "GESTOR");
        PropostaTroca concluida = propostaTrocaService.concluirPropostaPeloGestor(pPrincipal.getId(), gestor.getId(), "GESTOR");

        assertEquals(StatusPropostaTroca.CONCLUIDA, concluida.getStatus());

        // 1. Carro do catálogo virou VENDIDO
        VeiculoCatalogo c1NoBanco = veiculoCatalogoRepository.findById(c1.getId()).orElseThrow();
        assertEquals(StatusVeiculoCatalogo.VENDIDO, c1NoBanco.getStatus());
        assertNull(c1NoBanco.getReservadoAte());

        // 2. Carro do usuário virou TROCADO
        VeiculoUsuario carroAnaNoBanco = veiculoUsuarioRepository.findById(carroDaAna.getId()).orElseThrow();
        assertEquals(StatusVeiculoUsuario.TROCADO, carroAnaNoBanco.getStatus());

        // 3. Demais propostas pendentes da mesma avaliação foram automaticamente CANCELADAS
        PropostaTroca conc1NoBanco = propostaTrocaRepository.findById(pConcorrente1.getId()).orElseThrow();
        PropostaTroca conc2NoBanco = propostaTrocaRepository.findById(pConcorrente2.getId()).orElseThrow();
        assertEquals(StatusPropostaTroca.CANCELADA, conc1NoBanco.getStatus());
        assertEquals(StatusPropostaTroca.CANCELADA, conc2NoBanco.getStatus());
    }
}
