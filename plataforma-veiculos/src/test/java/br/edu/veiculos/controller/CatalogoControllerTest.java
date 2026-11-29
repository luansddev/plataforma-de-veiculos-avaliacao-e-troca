package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.config.DataSeeder;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.repository.PecaRepository;
import br.edu.veiculos.repository.TipoProblemaRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import br.edu.veiculos.service.CadastrosBaseService;
import br.edu.veiculos.service.JwtService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
class CatalogoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CadastrosBaseService cadastrosBaseService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private DataSeeder dataSeeder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private VeiculoCatalogoRepository veiculoCatalogoRepository;

    @Autowired
    private TipoProblemaRepository tipoProblemaRepository;

    @Autowired
    private PecaRepository pecaRepository;

    private final int anoAtual = Year.now().getValue();
    private Modelo modeloPadrao;
    private String bearerGestor;

    @BeforeEach
    void setUp() {
        Marca marca = cadastrosBaseService.criarMarca("Honda");
        modeloPadrao = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Civic", "Sedã", "25", "4321")
        );
        bearerGestor = "Bearer " + jwtService.gerarToken(null, "gestor@sistema.com", PerfilUsuario.GESTOR);
    }

    private String payloadVeiculo(String placa, String preco) {
        return """
                {
                    "modeloId": %d,
                    "anoFabricacao": %d,
                    "anoModelo": %d,
                    "cor": "Preto",
                    "quilometragem": 15000,
                    "combustivel": "Flex",
                    "cambio": "Automático",
                    "preco": %s,
                    "descricao": "Excelente estado",
                    "fotoUrl": "https://exemplo.com/civic.jpg",
                    "placa": "%s"
                }
                """.formatted(modeloPadrao.getId(), anoAtual - 1, anoAtual, preco, placa);
    }

    @Test
    @DisplayName("POST, PATCH, PATCH status, GET paginado público e DELETE em /api/gestor/catalogo e /api/catalogo")
    void fluxoCompletoRestCatalogo() throws Exception {
        // 1. POST /api/gestor/catalogo (autenticado como GESTOR)
        MvcResult createResult = mockMvc.perform(post("/api/gestor/catalogo")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadVeiculo("abc1d23", "120000.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.placa").value("ABC1D23"))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"))
                .andReturn();

        JsonNode criado = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = criado.get("id").asLong();

        // 2. PATCH /api/gestor/catalogo/{id}
        String patchDados = """
                {
                    "preco": 118500.00,
                    "cor": "Cinza"
                }
                """;
        mockMvc.perform(patch("/api/gestor/catalogo/" + id)
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchDados))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(118500.00))
                .andExpect(jsonPath("$.cor").value("Cinza"));

        // 3. GET /api/catalogo (público sem token - RN05)
        mockMvc.perform(get("/api/catalogo?pagina=1&limite=12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(id));

        // 4. PATCH /api/gestor/catalogo/{id}/status -> VENDIDO (deve sair do catálogo público - RN05)
        mockMvc.perform(patch("/api/gestor/catalogo/" + id + "/status")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"VENDIDO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VENDIDO"));

        mockMvc.perform(get("/api/catalogo?pagina=1&limite=12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        // 5. DELETE /api/gestor/catalogo/{id}
        mockMvc.perform(delete("/api/gestor/catalogo/" + id)
                        .header("Authorization", bearerGestor))
                .andExpect(status().isNoContent());

        // 6. DELETE de veículo do seed mesmo quando possui propostas vinculadas (retorna 204 e não 401)
        dataSeeder.executarSeed();
        Long idSeed = veiculoCatalogoRepository.findAll().get(0).getId();
        mockMvc.perform(delete("/api/gestor/catalogo/" + idSeed)
                        .header("Authorization", bearerGestor))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/gestor/catalogo retorna 409 Conflict para placa duplicada (RN08)")
    void retorna409ParaPlacaDuplicada() throws Exception {
        mockMvc.perform(post("/api/gestor/catalogo")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadVeiculo("ABC1D23", "120000.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/gestor/catalogo")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadVeiculo("abc1d23", "110000.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro.codigo").value("RN08"));
    }

    @Test
    @DisplayName("POST /api/gestor/catalogo retorna 400 Bad Request quando viola RN06 (preço <= 0)")
    void retorna400ParaViolacaoRn06() throws Exception {
        mockMvc.perform(post("/api/gestor/catalogo")
                        .header("Authorization", bearerGestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadVeiculo("ABC1D23", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro.codigo").value("DADO_INVALIDO"));
    }

    @Test
    @DisplayName("RF06, RF07 e DataSeeder: Executa seed idempotente e filtra/ordena o catálogo por múltiplos parâmetros")
    void filtraEOrdenaCatalogoAposSeedIdempotente() throws Exception {
        // Executa o seed duas vezes seguidas para provar idempotência
        dataSeeder.executarSeed();
        dataSeeder.executarSeed();

        assertTrue(usuarioRepository.findByEmailIgnoreCase("gestor@veiculos.com").isPresent());
        assertTrue(usuarioRepository.findByEmailIgnoreCase("usuario@veiculos.com").isPresent());
        assertEquals(20, veiculoCatalogoRepository.count());
        assertEquals(10, tipoProblemaRepository.count());
        assertEquals(30, pecaRepository.count());

        // Filtra por marca=Toyota e ordena por menor preço (ordem=preco_asc)
        mockMvc.perform(get("/api/catalogo")
                        .param("marca", "Toyota")
                        .param("ordem", "preco_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.itens[0].modeloNome").value("Corolla"))
                .andExpect(jsonPath("$.itens[0].preco").value(124900.00));

        // Filtra combinando categoria=SUV, precoMin, precoMax, anoMin, kmMax, combustivel, cambio e busca textual q
        mockMvc.perform(get("/api/catalogo")
                        .param("categoria", "SUV")
                        .param("precoMin", "110000")
                        .param("precoMax", "140000")
                        .param("anoMin", "2022")
                        .param("anoMax", "2024")
                        .param("kmMax", "40000")
                        .param("combustivel", "Flex")
                        .param("cambio", "Automático")
                        .param("q", "Turbo")
                        .param("ordem", "km_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.itens[0].quilometragem").value(16000));
    }
}
