package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.service.CadastrosBaseService;
import br.edu.veiculos.service.ManutencaoBaseService;
import br.edu.veiculos.service.UsuarioService;
import br.edu.veiculos.service.VeiculoUsuarioService;
import com.fasterxml.jackson.databind.JsonNode;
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

import java.math.BigDecimal;
import java.time.Year;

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
class ProblemaVeiculoControllerTest {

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
    private ManutencaoBaseService manutencaoBaseService;

    private final int anoAtual = Year.now().getValue();
    private Usuario ana;
    private Usuario bruno;
    private VeiculoUsuario carroDaAna;
    private TipoProblema tipoFreio;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        bruno = usuarioService.cadastrar("Bruno Lima", "bruno@exemplo.com", "senha5678", null);

        Marca marca = cadastrosBaseService.criarMarca("Hyundai");
        Modelo modelo = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "HB20", "Hatch", 32.0, 30.0, "26", "5555")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modelo.getId(), anoAtual - 2, "Branco", 30_000, "Flex", "Manual", "hba1b23")
        );

        tipoFreio = manutencaoBaseService.criarTipoProblema(
                new TipoProblemaRequest("Pastilha de freio", "Freio dianteiro", new BigDecimal("120.00"))
        );

        // Cadastra 4 peças elegíveis para verificar o Top 3 na rota /pecas-sugeridas
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modelo.getId(), "Pastilha A (R$ 5/1000km)", "Akebono", new BigDecimal("250.00"), 50_000, 5
        ));
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), null, "Pastilha B Universal (R$ 6/1000km)", "Bosch", new BigDecimal("240.00"), 40_000, 4
        ));
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modelo.getId(), "Pastilha C (R$ 8/1000km)", "Cobreq", new BigDecimal("240.00"), 30_000, 3
        ));
        manutencaoBaseService.criarPeca(new PecaRequest(
                tipoFreio.getId(), modelo.getId(), "Pastilha D (R$ 10/1000km)", "Fras-le", new BigDecimal("200.00"), 20_000, 3
        ));
    }

    @Test
    @DisplayName("Fluxo REST completo de problemas e sugestão de peças (POST, GET, GET pecas-sugeridas, PATCH, DELETE)")
    void fluxoCompletoRestProblemasEPecasSugeridas() throws Exception {
        // 1. POST /api/garagem/{id}/problemas
        String payload = """
                {
                    "tipoProblemaId": %d,
                    "gravidade": "ALTA",
                    "descricao": "Chiado forte ao frear"
                }
                """.formatted(tipoFreio.getId());

        MvcResult createResult = mockMvc.perform(post("/api/garagem/" + carroDaAna.getId() + "/problemas")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.gravidade").value("ALTA"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                // RN13: Melhor peça (250.00) + mão de obra (120.00) = 370.00
                .andExpect(jsonPath("$.custoEstimadoReparo").value(370.00))
                .andReturn();

        JsonNode criado = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long problemaId = criado.get("id").asLong();

        // 2. GET /api/garagem/{id}/problemas
        mockMvc.perform(get("/api/garagem/" + carroDaAna.getId() + "/problemas")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(problemaId));

        // 3. GET /api/problemas/{id}/pecas-sugeridas (Top 3 ordenadas pelo custo por 1.000 km - RN12)
        mockMvc.perform(get("/api/problemas/" + problemaId + "/pecas-sugeridas")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].custoPorMilKm").value(5.00))
                .andExpect(jsonPath("$[1].custoPorMilKm").value(6.00))
                .andExpect(jsonPath("$[2].custoPorMilKm").value(8.00));

        // 4. Outro usuário (Bruno) tentando acessar recebe 403 Forbidden (RN03)
        mockMvc.perform(get("/api/problemas/" + problemaId + "/pecas-sugeridas")
                        .header("X-Usuario-Id", bruno.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));

        // 5. PATCH /api/problemas/{id} para marcar como RESOLVIDO
        mockMvc.perform(patch("/api/problemas/" + problemaId)
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RESOLVIDO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVIDO"))
                .andExpect(jsonPath("$.resolvidoEm").isNotEmpty());

        // 6. DELETE /api/problemas/{id}
        mockMvc.perform(delete("/api/problemas/" + problemaId)
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isNoContent());
    }
}
