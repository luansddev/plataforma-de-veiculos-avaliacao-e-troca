package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.service.CadastrosBaseService;
import br.edu.veiculos.service.UsuarioService;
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
class GaragemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
        Marca marca = cadastrosBaseService.criarMarca("Chevrolet");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Onix", "Hatch", 32.0, 30.0, "23", "9876")
        );
    }

    private String payloadGaragem(int km, String placa) {
        return """
                {
                    "modeloId": %d,
                    "anoModelo": %d,
                    "cor": "Prata",
                    "quilometragem": %d,
                    "combustivel": "Flex",
                    "cambio": "Automático",
                    "placa": "%s"
                }
                """.formatted(modeloPadrao.getId(), anoAtual - 2, km, placa);
    }

    @Test
    @DisplayName("Fluxo REST completo da garagem: POST, GET, PATCH (RN14) e DELETE respeitando a posse (RN03)")
    void fluxoCompletoRestGaragem() throws Exception {
        // 1. POST /api/garagem (Ana cadastra seu veículo)
        MvcResult createResult = mockMvc.perform(post("/api/garagem")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadGaragem(35000, "abc1d23")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.proprietarioId").value(ana.getId()))
                .andExpect(jsonPath("$.placa").value("ABC1D23"))
                .andExpect(jsonPath("$.quilometragem").value(35000))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andReturn();

        JsonNode criado = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long idVeiculo = criado.get("id").asLong();

        // 2. GET /api/garagem (Lista veículos da Ana)
        mockMvc.perform(get("/api/garagem")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idVeiculo));

        // 3. GET /api/garagem/{id} por outro usuário (Bruno) retorna 403 Forbidden (RN03)
        mockMvc.perform(get("/api/garagem/" + idVeiculo)
                        .header("X-Usuario-Id", bruno.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));

        // 4. PATCH /api/garagem/{id} tentando regredir km retorna 400 Bad Request (RN14)
        mockMvc.perform(patch("/api/garagem/" + idVeiculo)
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quilometragem\": 30000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro.codigo").value("DADO_INVALIDO"));

        // 5. PATCH /api/garagem/{id} aumentando km e mudando cor retorna 200 OK
        mockMvc.perform(patch("/api/garagem/" + idVeiculo)
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quilometragem\": 38500, \"cor\": \"Preto\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quilometragem").value(38500))
                .andExpect(jsonPath("$.cor").value("Preto"));

        // 6. DELETE /api/garagem/{id} por outro usuário retorna 403 Forbidden (RN03)
        mockMvc.perform(delete("/api/garagem/" + idVeiculo)
                        .header("X-Usuario-Id", bruno.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));

        // 7. DELETE /api/garagem/{id} pelo proprietário retorna 204 No Content
        mockMvc.perform(delete("/api/garagem/" + idVeiculo)
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/garagem retorna 409 Conflict quando o mesmo usuário cadastra placa duplicada (RN09)")
    void retorna409ParaPlacaDuplicadaDoMesmoUsuario() throws Exception {
        mockMvc.perform(post("/api/garagem")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadGaragem(35000, "ABC1D23")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/garagem")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadGaragem(40000, "abc1d23")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro.codigo").value("RN09"));
    }
}

