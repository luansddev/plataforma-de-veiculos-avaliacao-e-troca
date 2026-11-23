package br.edu.veiculos.service;

import br.edu.veiculos.dto.PropostaTrocaRequest;
import br.edu.veiculos.dto.SugestaoTrocaResponse;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.enums.StatusAvaliacao;
import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.exception.RegraDeNegocioException;
import br.edu.veiculos.model.Avaliacao;
import br.edu.veiculos.model.PropostaTroca;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.AvaliacaoRepository;
import br.edu.veiculos.repository.PropostaTrocaRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Serviço responsável pelo Motor de Sugestões de Troca e pelo Fluxo de Propostas (RF26 a RF30, RN25 a RN31).
 */
@Service
@SuppressWarnings("null")
public class PropostaTrocaService {

    private static final int LIMITE_MAXIMO_SUGESTOES = 10;

    private final PropostaTrocaRepository propostaTrocaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final VeiculoUsuarioRepository veiculoUsuarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ParametroService parametroService;

    public PropostaTrocaService(PropostaTrocaRepository propostaTrocaRepository,
                                AvaliacaoRepository avaliacaoRepository,
                                VeiculoCatalogoRepository veiculoCatalogoRepository,
                                VeiculoUsuarioRepository veiculoUsuarioRepository,
                                UsuarioRepository usuarioRepository,
                                ParametroService parametroService) {
        this.propostaTrocaRepository = propostaTrocaRepository;
        this.avaliacaoRepository = avaliacaoRepository;
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.parametroService = parametroService;
    }

    /**
     * RN30 (Expiração sob demanda, sem tarefa agendada/cron):
     * Verifica propostas ACEITA cuja reserva do veículo do catálogo já venceu ({@code reservadoAte < agora}).
     * Quando vencida:
     * <ul>
     *   <li>Devolve o {@link VeiculoCatalogo} para {@link StatusVeiculoCatalogo#DISPONIVEL} (limpando {@code reservadoAte});</li>
     *   <li>Altera a {@link PropostaTroca} para {@link StatusPropostaTroca#EXPIRADA}.</li>
     * </ul>
     *
     * @return quantidade de propostas/reservas expiradas na verificação.
     */
    @Transactional
    public int processarReservasExpiradas() {
        return processarReservasExpiradas(LocalDateTime.now());
    }

    @Transactional
    public int processarReservasExpiradas(LocalDateTime instanteReferencia) {
        LocalDateTime agora = instanteReferencia != null ? instanteReferencia : LocalDateTime.now();
        int expiradas = 0;

        List<PropostaTroca> propostasAceitas = propostaTrocaRepository.findByStatus(StatusPropostaTroca.ACEITA);
        for (PropostaTroca proposta : propostasAceitas) {
            VeiculoCatalogo carro = proposta.getVeiculoCatalogo();
            if (carro.getReservadoAte() != null && agora.isAfter(carro.getReservadoAte())) {
                carro.alterarStatus(StatusVeiculoCatalogo.DISPONIVEL);
                veiculoCatalogoRepository.save(carro);

                proposta.expirar();
                propostaTrocaRepository.save(proposta);
                expiradas++;
            }
        }

        // Também libera qualquer veículo RESERVADO órfão cuja data limite já tenha vencido
        List<VeiculoCatalogo> reservados = veiculoCatalogoRepository.findByStatusIn(List.of(StatusVeiculoCatalogo.RESERVADO));
        for (VeiculoCatalogo carro : reservados) {
            if (carro.getReservadoAte() != null && agora.isAfter(carro.getReservadoAte())) {
                carro.alterarStatus(StatusVeiculoCatalogo.DISPONIVEL);
                veiculoCatalogoRepository.save(carro);
            }
        }

        return expiradas;
    }

    /**
     * RF26 / RN25 / RN26 / RN30:
     * Dada uma avaliação VALIDA do usuário, lista até 10 veículos DISPONIVEL com preço entre 60% e 150%
     * do {@code valorFinal} da avaliação, ordenados pela menor distância absoluta de preço.
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public List<SugestaoTrocaResponse> sugerirVeiculosParaTroca(Long avaliacaoId, Long usuarioSolicitanteId) {
        processarReservasExpiradas();

        Avaliacao avaliacao = buscarAvaliacaoDoProprietario(avaliacaoId, usuarioSolicitanteId);
        if (avaliacao.verificarExpiracao(LocalDateTime.now())) {
            avaliacaoRepository.save(avaliacao);
        }
        if (avaliacao.getStatus() == StatusAvaliacao.EXPIRADA) {
            throw new RegraDeNegocioException("RN22",
                    "A avaliação está EXPIRADA e não pode gerar sugestões de troca.");
        }

        BigDecimal valorAvaliado = avaliacao.getValorFinal();
        BigDecimal faixaMinima = parametroService.obterDecimal(ParametroService.FAIXA_SUGESTAO_MINIMA, "0.60");
        BigDecimal faixaMaxima = parametroService.obterDecimal(ParametroService.FAIXA_SUGESTAO_MAXIMA, "1.50");

        BigDecimal precoMinimo = valorAvaliado.multiply(faixaMinima).setScale(2, RoundingMode.HALF_UP);
        BigDecimal precoMaximo = valorAvaliado.multiply(faixaMaxima).setScale(2, RoundingMode.HALF_UP);

        List<VeiculoCatalogo> disponiveis = veiculoCatalogoRepository
                .findByStatusIn(List.of(StatusVeiculoCatalogo.DISPONIVEL));

        return disponiveis.stream()
                .filter(v -> v.getPreco().compareTo(precoMinimo) >= 0 && v.getPreco().compareTo(precoMaximo) <= 0)
                .sorted(Comparator
                        .comparing((VeiculoCatalogo v) -> v.getPreco().subtract(valorAvaliado).abs())
                        .thenComparing(VeiculoCatalogo::getPreco)
                        .thenComparing(VeiculoCatalogo::getId))
                .limit(LIMITE_MAXIMO_SUGESTOES)
                .map(v -> SugestaoTrocaResponse.de(v, valorAvaliado))
                .toList();
    }

    /**
     * RF27 / RN22 / RN26 / RN27 / RN30:
     * Envia uma proposta de troca vinculada a uma avaliação válida do usuário.
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public PropostaTroca enviarProposta(Long avaliacaoId,
                                        Long usuarioSolicitanteId,
                                        PropostaTrocaRequest request) {
        if (request == null || request.veiculoCatalogoId() == null) {
            throw new DadoInvalidoException("O campo 'veiculoCatalogoId' é obrigatório para enviar a proposta.");
        }

        processarReservasExpiradas();

        Long idSolicitante = usuarioSolicitanteId != null ? usuarioSolicitanteId : request.usuarioId();
        Avaliacao avaliacao = buscarAvaliacaoDoProprietario(avaliacaoId, idSolicitante);

        // RN22 / RN27: Avaliação expirada não gera novas propostas
        if (avaliacao.verificarExpiracao(LocalDateTime.now())) {
            avaliacaoRepository.save(avaliacao);
        }
        if (avaliacao.getStatus() == StatusAvaliacao.EXPIRADA) {
            throw new RegraDeNegocioException("RN27",
                    "Não é possível enviar proposta: a avaliação está EXPIRADA (RN22/RN27).");
        }

        // RN27: Cada avaliação válida aceita até 3 propostas PENDENTE ao mesmo tempo
        int limitePendentes = parametroService.obterInteiro(ParametroService.MAXIMO_PROPOSTAS_PENDENTES, 3);
        long pendentesAtuais = propostaTrocaRepository
                .countByAvaliacaoIdAndStatus(avaliacao.getId(), StatusPropostaTroca.PENDENTE);
        if (pendentesAtuais >= limitePendentes) {
            throw new RegraDeNegocioException("RN27",
                    "Limite atingido: cada avaliação válida aceita até " + limitePendentes
                            + " propostas PENDENTE ao mesmo tempo.");
        }

        VeiculoCatalogo veiculoCatalogo = veiculoCatalogoRepository.findById(request.veiculoCatalogoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Veículo do catálogo com ID " + request.veiculoCatalogoId() + " não encontrado."));

        if (veiculoCatalogo.getStatus() != StatusVeiculoCatalogo.DISPONIVEL) {
            throw new RegraDeNegocioException("RN29",
                    "O veículo do catálogo selecionado não está DISPONIVEL para receber propostas.");
        }

        PropostaTroca novaProposta = new PropostaTroca(avaliacao, veiculoCatalogo);
        return propostaTrocaRepository.save(novaProposta);
    }

    /**
     * RF30 / RN03 / RN30:
     * Lista propostas de troca (o usuário vê apenas as suas; o gestor vê todas).
     */
    @Transactional
    public List<PropostaTroca> listarPropostas(Long usuarioSolicitanteId, String perfilHeader) {
        processarReservasExpiradas();

        boolean isGestor = verificarSeEhGestor(usuarioSolicitanteId, perfilHeader);
        if (isGestor) {
            return propostaTrocaRepository.findAll();
        }
        if (usuarioSolicitanteId == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }
        return propostaTrocaRepository.findByAvaliacaoVeiculoUsuarioProprietarioIdOrderByIdDesc(usuarioSolicitanteId);
    }

    /**
     * RN03 / RN28 / RN30:
     * Permite ao usuário dono cancelar uma proposta que ainda esteja PENDENTE.
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public PropostaTroca cancelarPropostaPeloUsuario(Long propostaId, Long usuarioSolicitanteId) {
        processarReservasExpiradas();

        PropostaTroca proposta = buscarPropostaExistente(propostaId);
        if (usuarioSolicitanteId == null
                || !proposta.getAvaliacao().getVeiculoUsuario().getProprietario().getId().equals(usuarioSolicitanteId)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode cancelar suas próprias propostas de troca.");
        }

        String nomeUsuario = proposta.getAvaliacao().getVeiculoUsuario().getProprietario().getNome();
        proposta.cancelar(nomeUsuario);
        return propostaTrocaRepository.save(proposta);
    }

    /**
     * RF28 / RN28 / RN29 / RN30:
     * Permite ao gestor aceitar uma proposta PENDENTE, reservando o veículo do catálogo por 72 horas.
     * Um veículo do catálogo só pode ter 1 proposta ACEITA por vez.
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public PropostaTroca aceitarPropostaPeloGestor(Long propostaId, Long gestorId, String perfilHeader) {
        parametroService.validarPermissaoGestor(gestorId, perfilHeader);
        processarReservasExpiradas();

        PropostaTroca proposta = buscarPropostaExistente(propostaId);
        VeiculoCatalogo carroCatalogo = proposta.getVeiculoCatalogo();

        // RN28: Verifica primeiro se a proposta está PENDENTE
        if (proposta.getStatus() != StatusPropostaTroca.PENDENTE) {
            proposta.aceitar(resolverIdentificadorGestor(gestorId)); // Lança RN28
        }

        // RN29: Um carro só pode ter uma proposta aceita por vez e precisa estar DISPONIVEL
        if (carroCatalogo.getStatus() != StatusVeiculoCatalogo.DISPONIVEL
                || propostaTrocaRepository.existsByVeiculoCatalogoIdAndStatus(
                        carroCatalogo.getId(), StatusPropostaTroca.ACEITA)) {
            throw new RegraDeNegocioException("RN29",
                    "O veículo do catálogo já possui uma proposta aceita/reserva ativa ou não está DISPONIVEL.");
        }

        int horasReserva = parametroService.obterInteiro(ParametroService.RESERVA_HORAS, 72);
        LocalDateTime reservadoAte = LocalDateTime.now().plusHours(horasReserva);

        carroCatalogo.reservarAte(reservadoAte);
        veiculoCatalogoRepository.save(carroCatalogo);

        proposta.aceitar(resolverIdentificadorGestor(gestorId));
        return propostaTrocaRepository.save(proposta);
    }

    /**
     * RF28 / RN28 / RN30:
     * Permite ao gestor recusar uma proposta PENDENTE.
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public PropostaTroca recusarPropostaPeloGestor(Long propostaId, Long gestorId, String perfilHeader) {
        parametroService.validarPermissaoGestor(gestorId, perfilHeader);
        processarReservasExpiradas();

        PropostaTroca proposta = buscarPropostaExistente(propostaId);
        proposta.recusar(resolverIdentificadorGestor(gestorId));
        return propostaTrocaRepository.save(proposta);
    }

    /**
     * RF29 / RN28 / RN30 / RN31:
     * Conclui uma proposta ACEITA em transação atômica:
     * <ul>
     *   <li>Se a reserva de 72h já venceu (RN30), expira a proposta, devolve o carro a DISPONIVEL e recusa a conclusão;</li>
     *   <li>Caso contrário (RN31): {@code VeiculoCatalogo} vira {@code VENDIDO}, {@code VeiculoUsuario} vira {@code TROCADO},
     *       a proposta vira {@code CONCLUIDA} e todas as demais propostas pendentes da mesma avaliação são {@code CANCELADA}.</li>
     * </ul>
     */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public PropostaTroca concluirPropostaPeloGestor(Long propostaId, Long gestorId, String perfilHeader) {
        parametroService.validarPermissaoGestor(gestorId, perfilHeader);

        PropostaTroca proposta = buscarPropostaExistente(propostaId);
        VeiculoCatalogo carroCatalogo = proposta.getVeiculoCatalogo();

        // RN30: Verifica se a reserva da proposta ACEITA já venceu antes de concluir
        if (proposta.getStatus() == StatusPropostaTroca.ACEITA
                && carroCatalogo.getReservadoAte() != null
                && LocalDateTime.now().isAfter(carroCatalogo.getReservadoAte())) {
            carroCatalogo.alterarStatus(StatusVeiculoCatalogo.DISPONIVEL);
            veiculoCatalogoRepository.save(carroCatalogo);

            proposta.expirar();
            propostaTrocaRepository.save(proposta);

            throw new RegraDeNegocioException("RN30",
                    "A reserva de 72 horas venceu sem conclusão: o veículo voltou para DISPONIVEL e a proposta foi marcada como EXPIRADA.");
        }

        // RN28: Garante que a proposta está ACEITA e transiciona para CONCLUIDA
        String gestorResponsavel = resolverIdentificadorGestor(gestorId);
        proposta.concluir(gestorResponsavel);

        // RN31: 1. Carro do catálogo vira VENDIDO
        carroCatalogo.alterarStatus(StatusVeiculoCatalogo.VENDIDO);
        veiculoCatalogoRepository.save(carroCatalogo);

        // RN31: 2. Veículo do usuário vira TROCADO
        VeiculoUsuario carroUsuario = proposta.getAvaliacao().getVeiculoUsuario();
        carroUsuario.alterarStatus(StatusVeiculoUsuario.TROCADO);
        veiculoUsuarioRepository.save(carroUsuario);

        // RN31: 3. Cancela automaticamente todas as outras propostas PENDENTE daquela avaliação
        List<PropostaTroca> outrasDaAvaliacao = propostaTrocaRepository
                .findByAvaliacaoId(proposta.getAvaliacao().getId());
        for (PropostaTroca outra : outrasDaAvaliacao) {
            if (!outra.getId().equals(proposta.getId()) && outra.getStatus() == StatusPropostaTroca.PENDENTE) {
                outra.cancelar("Cancelada automaticamente pela conclusão da troca na proposta #" + proposta.getId() + " (RN31)");
                propostaTrocaRepository.save(outra);
            }
        }

        return propostaTrocaRepository.save(proposta);
    }

    private Avaliacao buscarAvaliacaoDoProprietario(Long avaliacaoId, Long usuarioSolicitanteId) {
        if (avaliacaoId == null) {
            throw new DadoInvalidoException("O identificador da avaliação é obrigatório.");
        }
        if (usuarioSolicitanteId == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }
        Avaliacao avaliacao = avaliacaoRepository.findById(avaliacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Avaliação com ID " + avaliacaoId + " não encontrada."));

        if (!avaliacao.getVeiculoUsuario().getProprietario().getId().equals(usuarioSolicitanteId)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode simular ou enviar propostas a partir de suas próprias avaliações.");
        }
        return avaliacao;
    }

    private PropostaTroca buscarPropostaExistente(Long propostaId) {
        if (propostaId == null) {
            throw new DadoInvalidoException("O identificador da proposta é obrigatório.");
        }
        return propostaTrocaRepository.findById(propostaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Proposta de troca com ID " + propostaId + " não encontrada."));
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

    private String resolverIdentificadorGestor(Long gestorId) {
        if (gestorId != null) {
            return usuarioRepository.findById(gestorId)
                    .map(Usuario::getNome)
                    .orElse("Gestor #" + gestorId);
        }
        return "GESTOR";
    }
}
