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
import br.edu.veiculos.service.FipeService;
import br.edu.veiculos.service.JwtService;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
@SuppressWarnings("null")
class AvaliacaoControllerTest {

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
    private FipeService fipeService;

    @Autowired
    private JwtService jwtService;

    private Usuario ana;
    private Usuario gestor;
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
        Modelo modelo = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );

        carroDaAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modelo.getId(), 2020, "Prata", 90_000, "Flex", "Automático", "abc1d23")
        );

        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2020, new BigDecimal("60000.00"), "outubro/2026");
    }

    @Test
    @DisplayName("Fluxo REST completo com JWT: /api/parametros, /api/fipe/consulta, /api/avaliacoes e /api/avaliacoes/{id}/ajuste")
    void fluxoCompletoRestAvaliacaoParametrosEFipe() throws Exception {
        // 1. GET /api/parametros (15 parâmetros padrão inicializados)
        mockMvc.perform(get("/api/parametros")
                        .header("Authorization", bearerGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(15));

        // 2. PUT /api/parametros
        mockMvc.perform(put("/api/parametros")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chave\": \"validade_avaliacao_dias\", \"valor\": \"7\"}"))
                .andExpect(status().isOk());

        // 3. GET /api/fipe/consulta (autenticado com JWT)
        mockMvc.perform(get("/api/fipe/consulta?marca=Toyota&modelo=Corolla&ano=2020")
                        .header("Authorization", bearerAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorFipe").value(60000.00))
                .andExpect(jsonPath("$.origemCache").value(true));

        // 4. POST /api/avaliacoes
        String payloadAvaliacao = """
                {
                    "veiculoUsuarioId": %d,
                    "latariaPintura": 2,
                    "pneusRodas": 2,
                    "motorCambio": 3,
                    "interior": 2,
                    "documentacao": 2,
                    "anoReferencia": 2026
                }
                """.formatted(carroDaAna.getId());

        MvcResult createResult = mockMvc.perform(post("/api/avaliacoes")
                        .header("Authorization", bearerAna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadAvaliacao))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.pontuacaoEstado").value(11))
                .andExpect(jsonPath("$.classeEstado").value("BOM"))
                .andExpect(jsonPath("$.valorCalculado").value(51870.00))
                .andExpect(jsonPath("$.valorFinal").value(51870.00))
                .andExpect(jsonPath("$.status").value("VALIDA"))
                .andReturn();

        JsonNode criada = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long avaliacaoId = criada.get("id").asLong();

        // 5. GET /api/avaliacoes e /api/avaliacoes/{id}
        mockMvc.perform(get("/api/avaliacoes")
                        .header("Authorization", bearerAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/avaliacoes/" + avaliacaoId)
                        .header("Authorization", bearerAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(avaliacaoId));

        // 6. PATCH /api/avaliacoes/{id}/ajuste pelo Gestor (RN23)
        String payloadAjuste = """
                {
                    "valorFinal": 54000.00,
                    "justificativa": "Baixo desgaste interno e pneus novos"
                }
                """;
        mockMvc.perform(patch("/api/avaliacoes/" + avaliacaoId + "/ajuste")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadAjuste))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorFinal").value(54000.00))
                .andExpect(jsonPath("$.ajusteJustificativa").value("Baixo desgaste interno e pneus novos"))
                .andExpect(jsonPath("$.ajustadoPor").value("Carlos Gestor"));
    }
}
