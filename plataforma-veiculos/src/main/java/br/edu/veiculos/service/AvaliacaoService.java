package br.edu.veiculos.service;

import br.edu.veiculos.dto.AjusteAvaliacaoRequest;
import br.edu.veiculos.dto.AvaliacaoRequest;
import br.edu.veiculos.dto.FipeConsultaResponse;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.exception.RegraDeNegocioException;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.AvaliacaoRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;

/**
 * Serviço responsável pelo fluxo de Avaliação de Veículos da Garagem (RF24, RF25, RN18 a RN24).
 */
@Service
@SuppressWarnings("null")
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final VeiculoUsuarioRepository veiculoUsuarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProblemaVeiculoService problemaVeiculoService;
    private final FipeService fipeService;
    private final ParametroService parametroService;

    public AvaliacaoService(AvaliacaoRepository avaliacaoRepository,
                            VeiculoUsuarioRepository veiculoUsuarioRepository,
                            UsuarioRepository usuarioRepository,
                            ProblemaVeiculoService problemaVeiculoService,
                            FipeService fipeService,
                            ParametroService parametroService) {
        this.avaliacaoRepository = avaliacaoRepository;
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.problemaVeiculoService = problemaVeiculoService;
        this.fipeService = fipeService;
        this.parametroService = parametroService;
    }

    /**
     * RF24 / RN18 a RN22 / RN24: Solicita e calcula a avaliação completa de um veículo da garagem.
     */
    @Transactional
    public Avaliacao solicitarAvaliacao(Long usuarioSolicitanteId, AvaliacaoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para avaliação são obrigatórios.");
        }
        if (request.veiculoUsuarioId() == null) {
            throw new DadoInvalidoException("O campo 'veiculoUsuarioId' é obrigatório.");
        }

        Long idSolicitante = usuarioSolicitanteId != null ? usuarioSolicitanteId : request.usuarioId();
        if (idSolicitante == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }

        VeiculoUsuario veiculo = veiculoUsuarioRepository.findById(request.veiculoUsuarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Veículo da garagem com ID " + request.veiculoUsuarioId() + " não encontrado."));

        // RN03: Usuário só pode avaliar seu próprio veículo
        if (!veiculo.getProprietario().getId().equals(idSolicitante)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode solicitar avaliação para seus próprios veículos.");
        }

        // RN18: Valida que o veículo possui modelo, ano, km e combustível preenchidos
        validarDadosObrigatoriosParaAvaliacao(veiculo);

        // Se o usuário informou a quilometragem atual no checklist, atualiza o veículo (respeitando RN14)
        if (request.quilometragem() != null) {
            veiculo.atualizarQuilometragem(request.quilometragem());
            veiculoUsuarioRepository.save(veiculo);
        }

        // Monta o checklist dos 5 itens (ou a partir da pontuação consolidada)
        CalculadoraAvaliacao.ChecklistEstado checklist = extrairChecklist(request);

        // RN19: Consulta o valor FIPE via cache/serviço e obtém o mês de referência
        FipeConsultaResponse cotacaoFipe = fipeService.consultarPorModelo(
                veiculo.getModelo(),
                veiculo.getAnoModelo(),
                request.valorFipeManual(),
                request.mesReferenciaFipe()
        );

        // RN13 / RN20: Soma o custo estimado dos problemas PENDENTES do veículo
        BigDecimal custoReparosPendentes = problemaVeiculoService
                .calcularCustoTotalProblemasPendentes(veiculo.getId());

        // RN24: Obtém os parâmetros vigentes no momento do cálculo
        CalculadoraAvaliacao.ParametrosCalculo parametros = parametroService.obterParametrosCalculo();
        int validadeDias = parametroService.obterValidadeAvaliacaoDias();
        int anoReferencia = request.anoReferencia() != null ? request.anoReferencia() : Year.now().getValue();

        // RN20 / RN21: Executa a função pura de cálculo
        CalculadoraAvaliacao.ResultadoCalculoAvaliacao resultado = CalculadoraAvaliacao.calcular(
                cotacaoFipe.valorFipe(),
                checklist,
                veiculo.getAnoModelo(),
                anoReferencia,
                veiculo.getQuilometragem(),
                custoReparosPendentes,
                parametros
        );

        // RN22 / RN24: Salva a avaliação com validade de 7 dias e snapshot dos fatores aplicados
        Avaliacao novaAvaliacao = new Avaliacao(
                veiculo,
                resultado.valorFipe(),
                cotacaoFipe.mesReferencia(),
                checklist.latariaPintura(),
                checklist.pneusRodas(),
                checklist.motorCambio(),
                checklist.interior(),
                checklist.documentacao(),
                resultado.pontuacaoEstado(),
                resultado.classeEstado(),
                resultado.kmAvaliado(),
                resultado.fatorEstado(),
                resultado.fatorKm(),
                resultado.custoReparos(),
                resultado.valorAvaliado(),
                validadeDias
        );

        return avaliacaoRepository.save(novaAvaliacao);
    }

    /**
     * RN03 / RN22: Lista avaliações (o usuário vê apenas as suas; o gestor vê todas).
     * Verifica automaticamente a expiração (RN22) ao consultar.
     */
    @Transactional
    public List<Avaliacao> listarAvaliacoes(Long usuarioSolicitanteId, String perfilHeader) {
        boolean isGestor = verificarSeEhGestor(usuarioSolicitanteId, perfilHeader);

        List<Avaliacao> lista;
        if (isGestor) {
            lista = avaliacaoRepository.findAll();
        } else {
            if (usuarioSolicitanteId == null) {
                throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
            }
            lista = avaliacaoRepository.findByVeiculoUsuarioProprietarioIdOrderByIdDesc(usuarioSolicitanteId);
        }

        LocalDateTime agora = LocalDateTime.now();
        for (Avaliacao avaliacao : lista) {
            if (avaliacao.verificarExpiracao(agora)) {
                avaliacaoRepository.save(avaliacao);
            }
        }
        return lista;
    }

    /**
     * RN03 / RN22: Busca uma avaliação pelo ID (usuário dono ou gestor) e atualiza o status para EXPIRADA se vencida.
     */
    @Transactional
    public Avaliacao buscarPorId(Long avaliacaoId, Long usuarioSolicitanteId, String perfilHeader) {
        if (avaliacaoId == null) {
            throw new DadoInvalidoException("O identificador da avaliação é obrigatório.");
        }

        Avaliacao avaliacao = avaliacaoRepository.findById(avaliacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Avaliação com ID " + avaliacaoId + " não encontrada."));

        boolean isGestor = verificarSeEhGestor(usuarioSolicitanteId, perfilHeader);
        if (!isGestor) {
            if (usuarioSolicitanteId == null
                    || !avaliacao.getVeiculoUsuario().getProprietario().getId().equals(usuarioSolicitanteId)) {
                throw new AcessoNegadoException("RN03",
                        "Acesso negado: o usuário só pode consultar suas próprias avaliações.");
            }
        }

        if (avaliacao.verificarExpiracao(LocalDateTime.now())) {
            avaliacao = avaliacaoRepository.save(avaliacao);
        }

        return avaliacao;
    }

    /**
     * RN23: Permite ao gestor ajustar o valor final da avaliação em até 10% (ou percentual configurado)
     * para mais ou para menos, com justificativa obrigatória, registrando quem ajustou e quando.
     */
    @Transactional
    public Avaliacao ajustarValorPeloGestor(Long avaliacaoId,
                                            AjusteAvaliacaoRequest request,
                                            Long gestorId,
                                            String perfilHeader) {
        if (request == null) {
            throw new RegraDeNegocioException("RN23", "Os dados de ajuste são obrigatórios.");
        }

        parametroService.validarPermissaoGestor(gestorId, perfilHeader);

        Avaliacao avaliacao = avaliacaoRepository.findById(avaliacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Avaliação com ID " + avaliacaoId + " não encontrada."));

        if (avaliacao.verificarExpiracao(LocalDateTime.now())) {
            avaliacaoRepository.save(avaliacao);
            throw new RegraDeNegocioException("RN22",
                    "Não é possível ajustar uma avaliação que já está EXPIRADA.");
        }

        String nomeResponsavel = resolverIdentificadorGestor(gestorId, request.ajustadoPor());
        BigDecimal percentualMaximo = parametroService.obterAjusteMaximoGestorPercentual();

        avaliacao.aplicarAjusteGestor(
                request.valorFinal(),
                request.justificativa(),
                nomeResponsavel,
                percentualMaximo
        );

        return avaliacaoRepository.save(avaliacao);
    }

    private void validarDadosObrigatoriosParaAvaliacao(VeiculoUsuario veiculo) {
        if (veiculo.getModelo() == null
                || veiculo.getAnoModelo() <= 0
                || veiculo.getQuilometragem() < 0
                || veiculo.getCombustivel() == null
                || veiculo.getCombustivel().isBlank()) {
            throw new RegraDeNegocioException("RN18",
                    "Para avaliar, o veículo precisa ter modelo, ano, quilometragem e combustível preenchidos.");
        }
    }

    private CalculadoraAvaliacao.ChecklistEstado extrairChecklist(AvaliacaoRequest request) {
        if (request.latariaPintura() != null
                && request.pneusRodas() != null
                && request.motorCambio() != null
                && request.interior() != null
                && request.documentacao() != null) {
            return new CalculadoraAvaliacao.ChecklistEstado(
                    request.latariaPintura(),
                    request.pneusRodas(),
                    request.motorCambio(),
                    request.interior(),
                    request.documentacao()
            );
        }
        if (request.pontuacaoChecklist() != null) {
            return CalculadoraAvaliacao.ChecklistEstado.comPontuacaoTotal(request.pontuacaoChecklist());
        }
        throw new DadoInvalidoException(
                "Informe as 5 notas do checklist de estado (0 a 3 pontos cada) ou a pontuação do checklist.");
    }

    private boolean verificarSeEhGestor(Long usuarioId, String perfilHeader) {
        if (perfilHeader != null && PerfilUsuario.GESTOR.name().equalsIgnoreCase(perfilHeader.trim())) {
            return true;
        }
        if (usuarioId != null) {
            return usuarioRepository.findById(usuarioId)
                    .map(u -> u.getPerfil() == PerfilUsuario.GESTOR)
                    .orElse(false);
        }
        return false;
    }

    private String resolverIdentificadorGestor(Long gestorId, String ajustadoPorRequest) {
        if (ajustadoPorRequest != null && !ajustadoPorRequest.isBlank()) {
            return ajustadoPorRequest.trim();
        }
        if (gestorId != null) {
            return usuarioRepository.findById(gestorId)
                    .map(Usuario::getNome)
                    .orElse("Gestor #" + gestorId);
        }
        return "GESTOR";
    }
}
