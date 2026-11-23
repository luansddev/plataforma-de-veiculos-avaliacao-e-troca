package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.service.CadastrosBaseService;
import br.edu.veiculos.service.JwtService;
import br.edu.veiculos.service.UsuarioService;
import br.edu.veiculos.service.VeiculoUsuarioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
@SuppressWarnings("null")
class ManutencaoEDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private VeiculoUsuarioService veiculoUsuarioService;

    @Autowired
    private JwtService jwtService;

    private Usuario ana;
    private Usuario gestor;
    private Modelo modeloPadrao;
    private VeiculoUsuario carroDaAna;
    private String bearerAna;
    private String bearerGestor;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senha1234", null);
        gestor = usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);

        bearerAna = "Bearer " + jwtService.gerarToken(ana);
        bearerGestor = "Bearer " + jwtService.gerarToken(gestor);

        Marca marca = cadastrosBaseService.criarMarca("Toyota");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modeloPadrao.getId(), 2022, "Prata", 19_500, "Flex", "Automático", "abc1d23")
        );
    }

    @Test
    @DisplayName("Fluxo REST completo: /api/planos-manutencao, /api/garagem/{id}/manutencoes, /api/garagem/{id}/calibragem e /api/gestor/dashboard")
    void fluxoCompletoRestPlanosRevisoesCalibragemEDashboard() throws Exception {
        // 1. POST /api/planos-manutencao pelo Gestor
        String payloadPlano = """
                {
                    "modeloId": %d,
                    "item": "Troca de óleo e filtro",
                    "intervaloKm": 10000,
                    "intervaloMeses": 12,
                    "observacao": "Óleo sintético"
                }
                """.formatted(modeloPadrao.getId());

        MvcResult planoResult = mockMvc.perform(post("/api/planos-manutencao")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadPlano))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.item").value("Troca de óleo e filtro"))
                .andReturn();
        long planoId = objectMapper.readTree(planoResult.getResponse().getContentAsString()).get("id").asLong();

        // 2. PATCH /api/planos-manutencao/{id} pelo Gestor
        mockMvc.perform(patch("/api/planos-manutencao/" + planoId)
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observacao\": \"Óleo 5W30 sintético\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.observacao").value("Óleo 5W30 sintético"));

        // 3. GET /api/planos-manutencao
        mockMvc.perform(get("/api/planos-manutencao?modeloId=" + modeloPadrao.getId())
                        .header("Authorization", bearerAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. POST /api/garagem/{id}/manutencoes pela Ana (registra revisão feita aos 10.000 km)
        String payloadRevisao = """
                {
                    "planoManutencaoId": %d,
                    "data": "2026-06-01",
                    "km": 10000,
                    "observacao": "Feita na concessionária"
                }
                """.formatted(planoId);

        mockMvc.perform(post("/api/garagem/" + carroDaAna.getId() + "/manutencoes")
                        .header("Authorization", bearerAna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadRevisao))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.km").value(10000));

        // 5. GET /api/garagem/{id}/manutencoes -> carro está com 19.500 km e próxima revisão é aos 20.000 km (faltam 500 km <= 1.000 -> PROXIMA!)
        mockMvc.perform(get("/api/garagem/" + carroDaAna.getId() + "/manutencoes")
                        .header("Authorization", bearerAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.possuiPlanoCadastrado").value(true))
                .andExpect(jsonPath("$.itensPlano[0].status").value("PROXIMA"))
                .andExpect(jsonPath("$.itensPlano[0].kmRestantes").value(500))
                .andExpect(jsonPath("$.historicoRealizadas.length()").value(1));

        // 6. PATCH /api/garagem/{id}/calibragem (RN17)
        mockMvc.perform(patch("/api/garagem/" + carroDaAna.getId() + "/calibragem")
                        .header("Authorization", bearerAna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataUltimaCalibragem\": \"2026-01-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pressaoDianteiraRecomendadaPsi").value(32.0))
                .andExpect(jsonPath("$.pressaoTraseiraRecomendadaPsi").value(30.0))
                .andExpect(jsonPath("$.lembreteCalibragem").value(true));

        // 7. GET /api/gestor/dashboard (RF16 - restrito ao Gestor)
        mockMvc.perform(get("/api/gestor/dashboard")
                        .header("Authorization", bearerGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculosDisponiveis").isNumber())
                .andExpect(jsonPath("$.avaliacoesDoMes").isNumber())
                .andExpect(jsonPath("$.propostasPendentes").isNumber());

        // Usuário comum tentando acessar /api/gestor/dashboard recebe 403 Forbidden
        mockMvc.perform(get("/api/gestor/dashboard")
                        .header("Authorization", bearerAna))
                .andExpect(status().isForbidden());

        // 8. DELETE /api/planos-manutencao/{id}
        var planoExtra = mockMvc.perform(post("/api/planos-manutencao")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modeloId\": " + modeloPadrao.getId() + ", \"item\": \"Filtro de ar\", \"intervaloKm\": 15000}"))
                .andExpect(status().isCreated())
                .andReturn();
        long idExtra = objectMapper.readTree(planoExtra.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/planos-manutencao/" + idExtra)
                        .header("Authorization", bearerGestor))
                .andExpect(status().isNoContent());
    }
}
