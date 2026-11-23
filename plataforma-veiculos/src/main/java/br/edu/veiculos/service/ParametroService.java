package br.edu.veiculos.service;

import br.edu.veiculos.dto.ParametroRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Parametro;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.ParametroRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serviço responsável pela gestão e inicialização (seed) dos parâmetros globais do sistema (RF15, RN20, RN24).
 */
@Service
@SuppressWarnings("null")
public class ParametroService {

    public static final String FATOR_ESTADO_EXCELENTE = "fator_estado_excelente";
    public static final String FATOR_ESTADO_BOM = "fator_estado_bom";
    public static final String FATOR_ESTADO_REGULAR = "fator_estado_regular";
    public static final String FATOR_ESTADO_RUIM = "fator_estado_ruim";
    public static final String KM_ESPERADO_POR_ANO = "km_esperado_por_ano";
    public static final String PERDA_POR_MIL_KM_EXCEDENTE = "perda_por_mil_km_excedente";
    public static final String PERDA_MAXIMA_KM = "perda_maxima_km";
    public static final String GANHO_POR_MIL_KM_ABAIXO = "ganho_por_mil_km_abaixo";
    public static final String GANHO_MAXIMO_KM = "ganho_maximo_km";
    public static final String VALIDADE_AVALIACAO_DIAS = "validade_avaliacao_dias";
    public static final String AJUSTE_MAXIMO_GESTOR_PERCENTUAL = "ajuste_maximo_gestor_percentual";
    public static final String FAIXA_SUGESTAO_MINIMA = "faixa_sugestao_minima";
    public static final String FAIXA_SUGESTAO_MAXIMA = "faixa_sugestao_maxima";
    public static final String MAXIMO_PROPOSTAS_PENDENTES = "maximo_propostas_pendentes";
    public static final String RESERVA_HORAS = "reserva_horas";

    private static final Map<String, String[]> PARAMETROS_PADRAO = new LinkedHashMap<>();

    static {
        PARAMETROS_PADRAO.put(FATOR_ESTADO_EXCELENTE, new String[]{"1.00", "Fator do estado EXCELENTE (13 a 15 pontos) - RN20"});
        PARAMETROS_PADRAO.put(FATOR_ESTADO_BOM, new String[]{"0.95", "Fator do estado BOM (10 a 12 pontos) - RN20"});
        PARAMETROS_PADRAO.put(FATOR_ESTADO_REGULAR, new String[]{"0.88", "Fator do estado REGULAR (6 a 9 pontos) - RN20"});
        PARAMETROS_PADRAO.put(FATOR_ESTADO_RUIM, new String[]{"0.78", "Fator do estado RUIM (0 a 5 pontos) - RN20"});
        PARAMETROS_PADRAO.put(KM_ESPERADO_POR_ANO, new String[]{"12000", "Quilometragem anual esperada por ano de idade do veículo - RN20"});
        PARAMETROS_PADRAO.put(PERDA_POR_MIL_KM_EXCEDENTE, new String[]{"0.005", "Perda percentual (0,5%) por cada 1.000 km acima do esperado - RN20"});
        PARAMETROS_PADRAO.put(PERDA_MAXIMA_KM, new String[]{"0.15", "Perda máxima percentual (15%) por excesso de quilometragem - RN20"});
        PARAMETROS_PADRAO.put(GANHO_POR_MIL_KM_ABAIXO, new String[]{"0.003", "Ganho percentual (0,3%) por cada 1.000 km abaixo do esperado - RN20"});
        PARAMETROS_PADRAO.put(GANHO_MAXIMO_KM, new String[]{"0.05", "Ganho máximo percentual (5%) por baixa quilometragem - RN20"});
        PARAMETROS_PADRAO.put(VALIDADE_AVALIACAO_DIAS, new String[]{"7", "Prazo de validade da avaliação em dias - RN22"});
        PARAMETROS_PADRAO.put(AJUSTE_MAXIMO_GESTOR_PERCENTUAL, new String[]{"0.10", "Percentual máximo (10%) de ajuste manual pelo gestor - RN23"});
        PARAMETROS_PADRAO.put(FAIXA_SUGESTAO_MINIMA, new String[]{"0.60", "Limite mínimo (60%) do valor avaliado para sugestão de troca - RN25"});
        PARAMETROS_PADRAO.put(FAIXA_SUGESTAO_MAXIMA, new String[]{"1.50", "Limite máximo (150%) do valor avaliado para sugestão de troca - RN25"});
        PARAMETROS_PADRAO.put(MAXIMO_PROPOSTAS_PENDENTES, new String[]{"3", "Quantidade máxima de propostas PENDENTE simultâneas por avaliação - RN27"});
        PARAMETROS_PADRAO.put(RESERVA_HORAS, new String[]{"72", "Duração em horas da reserva do veículo do catálogo após aceite - RN29"});
    }

    private final ParametroRepository parametroRepository;
    private final UsuarioRepository usuarioRepository;

    public ParametroService(ParametroRepository parametroRepository, UsuarioRepository usuarioRepository) {
        this.parametroRepository = parametroRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Inicializador automático (seed) com todos os valores padrão definidos na seção 7 da documentação.
     */
    @PostConstruct
    @Transactional
    public void inicializarParametrosPadrao() {
        for (Map.Entry<String, String[]> entry : PARAMETROS_PADRAO.entrySet()) {
            String chave = entry.getKey();
            if (!parametroRepository.existsByChaveIgnoreCase(chave)) {
                parametroRepository.save(new Parametro(chave, entry.getValue()[0], entry.getValue()[1]));
            }
        }
    }

    /**
     * RN24: Verifica permissão de GESTOR quando identificado.
     */
    @Transactional(readOnly = true)
    public void validarPermissaoGestor(Long usuarioId, String perfilHeader) {
        if (perfilHeader != null && !perfilHeader.isBlank()) {
            if (!PerfilUsuario.GESTOR.name().equalsIgnoreCase(perfilHeader.trim())) {
                throw new AcessoNegadoException("RN24",
                        "Acesso negado: apenas usuários com perfil GESTOR podem consultar ou editar parâmetros do sistema.");
            }
        }
        if (usuarioId != null) {
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Usuário com ID " + usuarioId + " não encontrado."));
            if (usuario.getPerfil() != PerfilUsuario.GESTOR) {
                throw new AcessoNegadoException("RN24",
                        "Acesso negado: apenas usuários com perfil GESTOR podem consultar ou editar parâmetros do sistema.");
            }
        }
    }

    @Transactional
    public List<Parametro> listarTodos() {
        inicializarParametrosPadrao();
        return parametroRepository.findAll();
    }

    /**
     * RN24: Atualiza ou cria um parâmetro pela chave.
     */
    @Transactional
    public Parametro salvarOuAtualizar(String chave, String valor, String descricao) {
        inicializarParametrosPadrao();
        if (chave == null || chave.isBlank()) {
            throw new DadoInvalidoException("A chave do parâmetro é obrigatória.");
        }
        if (valor == null || valor.isBlank()) {
            throw new DadoInvalidoException("O valor do parâmetro é obrigatório.");
        }
        String chaveNormalizada = chave.trim().toLowerCase();

        return parametroRepository.findByChaveIgnoreCase(chaveNormalizada)
                .map(existente -> {
                    existente.alterarValor(valor);
                    if (descricao != null) {
                        existente.alterarDescricao(descricao);
                    }
                    return parametroRepository.save(existente);
                })
                .orElseGet(() -> parametroRepository.save(new Parametro(chaveNormalizada, valor, descricao)));
    }

    /**
     * RN24: Atualiza parâmetros via requisição única ou lote de pares chave/valor.
     */
    @Transactional
    public List<Parametro> atualizarEmLote(ParametroRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização dos parâmetros são obrigatórios.");
        }
        inicializarParametrosPadrao();

        boolean atualizou = false;
        if (request.chave() != null && request.valor() != null) {
            salvarOuAtualizar(request.chave(), request.valor(), request.descricao());
            atualizou = true;
        }
        if (request.parametros() != null && !request.parametros().isEmpty()) {
            for (Map.Entry<String, String> entry : request.parametros().entrySet()) {
                salvarOuAtualizar(entry.getKey(), entry.getValue(), null);
            }
            atualizou = true;
        }

        if (!atualizou) {
            throw new DadoInvalidoException("Informe 'chave' e 'valor' ou o mapa 'parametros' para atualização.");
        }

        return parametroRepository.findAll();
    }

    @Transactional(readOnly = true)
    public BigDecimal obterDecimal(String chave, String padrao) {
        return parametroRepository.findByChaveIgnoreCase(chave)
                .map(p -> new BigDecimal(p.getValor().trim()))
                .orElseGet(() -> new BigDecimal(padrao));
    }

    @Transactional(readOnly = true)
    public int obterInteiro(String chave, int padrao) {
        return parametroRepository.findByChaveIgnoreCase(chave)
                .map(p -> Integer.parseInt(p.getValor().trim()))
                .orElse(padrao);
    }

    @Transactional(readOnly = true)
    public CalculadoraAvaliacao.ParametrosCalculo obterParametrosCalculo() {
        return new CalculadoraAvaliacao.ParametrosCalculo(
                obterDecimal(FATOR_ESTADO_EXCELENTE, "1.00"),
                obterDecimal(FATOR_ESTADO_BOM, "0.95"),
                obterDecimal(FATOR_ESTADO_REGULAR, "0.88"),
                obterDecimal(FATOR_ESTADO_RUIM, "0.78"),
                obterInteiro(KM_ESPERADO_POR_ANO, 12_000),
                obterDecimal(PERDA_POR_MIL_KM_EXCEDENTE, "0.005"),
                obterDecimal(PERDA_MAXIMA_KM, "0.15"),
                obterDecimal(GANHO_POR_MIL_KM_ABAIXO, "0.003"),
                obterDecimal(GANHO_MAXIMO_KM, "0.05")
        );
    }

    @Transactional(readOnly = true)
    public int obterValidadeAvaliacaoDias() {
        return obterInteiro(VALIDADE_AVALIACAO_DIAS, 7);
    }

    @Transactional(readOnly = true)
    public BigDecimal obterAjusteMaximoGestorPercentual() {
        return obterDecimal(AJUSTE_MAXIMO_GESTOR_PERCENTUAL, "0.10");
    }
}
