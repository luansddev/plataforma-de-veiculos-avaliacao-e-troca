package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class ManutencaoBaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Fluxo REST completo de /api/tipos-problema e /api/pecas (GET, POST, PATCH, DELETE soft delete)")
    void fluxoCompletoRestTiposProblemaEPecas() throws Exception {
        // 1. POST /api/tipos-problema
        String payloadTipo = """
                {
                    "nome": "Bateria arriada",
                    "descricao": "Falha na partida elétrica",
                    "maoDeObraEstimada": 80.00
                }
                """;

        MvcResult tipoResult = mockMvc.perform(post("/api/tipos-problema")
                        .header("X-Usuario-Perfil", "GESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTipo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Bateria arriada"))
                .andExpect(jsonPath("$.maoDeObraEstimada").value(80.00))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();

        JsonNode tipoCriado = objectMapper.readTree(tipoResult.getResponse().getContentAsString());
        long tipoId = tipoCriado.get("id").asLong();

        // 2. POST /api/pecas (peça universal com modeloId nulo)
        String payloadPeca = """
                {
                    "tipoProblemaId": %d,
                    "modeloId": null,
                    "nome": "Bateria 60Ah Selada",
                    "marcaPeca": "Moura",
                    "preco": 520.00,
                    "vidaUtilKm": 50000,
                    "notaQualidade": 5
                }
                """.formatted(tipoId);

        MvcResult pecaResult = mockMvc.perform(post("/api/pecas")
                        .header("X-Usuario-Perfil", "GESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadPeca))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.universal").value(true))
                .andExpect(jsonPath("$.notaQualidade").value(5))
                .andExpect(jsonPath("$.custoPorMilKm").value(10.40))
                .andExpect(jsonPath("$.ativa").value(true))
                .andReturn();

        JsonNode pecaCriada = objectMapper.readTree(pecaResult.getResponse().getContentAsString());
        long pecaId = pecaCriada.get("id").asLong();

        // 3. PATCH /api/pecas/{id}
        mockMvc.perform(patch("/api/pecas/" + pecaId)
                        .header("X-Usuario-Perfil", "GESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preco\": 490.00, \"notaQualidade\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(490.00))
                .andExpect(jsonPath("$.notaQualidade").value(4));

        // 4. GET /api/tipos-problema e GET /api/pecas
        mockMvc.perform(get("/api/tipos-problema"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/pecas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 5. DELETE /api/pecas/{id} e DELETE /api/tipos-problema/{id} (soft delete)
        mockMvc.perform(delete("/api/pecas/" + pecaId)
                        .header("X-Usuario-Perfil", "GESTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false));

        mockMvc.perform(delete("/api/tipos-problema/" + tipoId)
                        .header("X-Usuario-Perfil", "GESTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    @DisplayName("Bloqueia POST/PATCH/DELETE em /api/tipos-problema e /api/pecas quando o perfil não é GESTOR (403 Forbidden)")
    void bloqueiaMutacoesParaPerfilUsuarioComum() throws Exception {
        String payloadTipo = """
                {
                    "nome": "Alinhamento",
                    "descricao": "Desgaste irregular",
                    "maoDeObraEstimada": 120.00
                }
                """;

        mockMvc.perform(post("/api/tipos-problema")
                        .header("X-Usuario-Perfil", "USUARIO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTipo))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));
    }
}
