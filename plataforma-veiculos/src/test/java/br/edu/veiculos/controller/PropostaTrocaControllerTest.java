package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.service.AvaliacaoService;
import br.edu.veiculos.service.CadastrosBaseService;
import br.edu.veiculos.service.FipeService;
import br.edu.veiculos.service.UsuarioService;
import br.edu.veiculos.service.VeiculoCatalogoService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
class PropostaTrocaControllerTest {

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
    private VeiculoCatalogoService veiculoCatalogoService;

    @Autowired
    private FipeService fipeService;

    @Autowired
    private AvaliacaoService avaliacaoService;

    private Usuario ana;
    private Usuario gestor;
    private Avaliacao avaliacao;
    private VeiculoCatalogo carroCatalogo1;
    private VeiculoCatalogo carroCatalogo2;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
        gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senha1234", null);
        usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);

        Marca marca = cadastrosBaseService.criarMarca("Toyota");
        Modelo modelo = cadastrosBaseService.criarModelo(
                new ModeloRequest(marca.getId(), "Corolla", "Sedã", 32.0, 30.0, "26", "1234")
        );

        VeiculoUsuario carroAna = veiculoUsuarioService.cadastrar(
                ana.getId(),
                new VeiculoUsuarioRequest(modelo.getId(), 2020, "Prata", 90_000, "Flex", "Automático", "usu1a23")
        );

        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2020, new BigDecimal("60000.00"), "outubro/2026");

        // Valor avaliado = R$ 51.870,00 (faixa 60% a 150%: R$ 31.122,00 a R$ 77.805,00)
        avaliacao = avaliacaoService.solicitarAvaliacao(
                ana.getId(),
                new AvaliacaoRequest(ana.getId(), carroAna.getId(), 90_000, 2, 2, 3, 2, 2, null, null, null, 2026)
        );

        carroCatalogo1 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modelo.getId(), 2021, 2022, "Preto", 30_000, "Flex", "Automático",
                new BigDecimal("60000.00"), "Ótimo estado", null, "cat1a11"
        ));
        carroCatalogo2 = veiculoCatalogoService.cadastrar(new VeiculoCatalogoRequest(
                modelo.getId(), 2019, 2019, "Branco", 50_000, "Flex", "Automático",
                new BigDecimal("45000.00"), "Revisado", null, "cat2b22"
        ));
    }

    @Test
    @DisplayName("Fluxo REST completo de Troca: sugestoes, criar propostas, cancelar, aceitar e concluir")
    void fluxoCompletoRestSugestoesEPropostasDeTroca() throws Exception {
        // 1. GET /api/avaliacoes/{id}/sugestoes
        mockMvc.perform(get("/api/avaliacoes/" + avaliacao.getId() + "/sugestoes")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 2. POST /api/avaliacoes/{id}/propostas (Proposta 1 e Proposta 2)
        MvcResult p1Result = mockMvc.perform(post("/api/avaliacoes/" + avaliacao.getId() + "/propostas")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"veiculoCatalogoId\": " + carroCatalogo1.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.diferenca").value(8130.00))
                .andExpect(jsonPath("$.resultadoFinanceiro").value("USUARIO_PAGA"))
                .andReturn();
        long p1Id = objectMapper.readTree(p1Result.getResponse().getContentAsString()).get("id").asLong();

        MvcResult p2Result = mockMvc.perform(post("/api/avaliacoes/" + avaliacao.getId() + "/propostas")
                        .header("X-Usuario-Id", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"veiculoCatalogoId\": " + carroCatalogo2.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.diferenca").value(-6870.00))
                .andExpect(jsonPath("$.resultadoFinanceiro").value("USUARIO_RECEBE"))
                .andReturn();
        long p2Id = objectMapper.readTree(p2Result.getResponse().getContentAsString()).get("id").asLong();

        // 3. GET /api/propostas
        mockMvc.perform(get("/api/propostas")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 4. PATCH /api/propostas/{id}/aceitar pelo Gestor (reserva por 72h - RN29)
        mockMvc.perform(patch("/api/propostas/" + p1Id + "/aceitar")
                        .header("X-Usuario-Id", gestor.getId())
                        .header("X-Usuario-Perfil", "GESTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITA"))
                .andExpect(jsonPath("$.statusVeiculoCatalogo").value("RESERVADO"))
                .andExpect(jsonPath("$.reservadoAte").isNotEmpty());

        // 5. PATCH /api/propostas/{id}/concluir pelo Gestor (RN31: carro VENDIDO, usuário TROCADO, p2 CANCELADA)
        mockMvc.perform(patch("/api/propostas/" + p1Id + "/concluir")
                        .header("X-Usuario-Id", gestor.getId())
                        .header("X-Usuario-Perfil", "GESTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.statusVeiculoCatalogo").value("VENDIDO"))
                .andExpect(jsonPath("$.statusVeiculoUsuario").value("TROCADO"));

        // 6. Tentar cancelar p2 que já foi automaticamente cancelada retorna 422 (RN28)
        mockMvc.perform(patch("/api/propostas/" + p2Id + "/cancelar")
                        .header("X-Usuario-Id", ana.getId()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro.codigo").value("RN28"));
    }
}
