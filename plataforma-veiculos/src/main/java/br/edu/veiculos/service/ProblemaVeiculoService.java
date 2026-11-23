package br.edu.veiculos.service;

import br.edu.veiculos.dto.ProblemaVeiculoRequest;
import br.edu.veiculos.enums.StatusProblemaVeiculo;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.ProblemaVeiculo;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.PecaRepository;
import br.edu.veiculos.repository.ProblemaVeiculoRepository;
import br.edu.veiculos.repository.TipoProblemaRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Serviço responsável pelo registro de problemas em veículos da garagem e pelo motor
 * de sugestão e ranking de peças por custo-benefício (RF19, RF20).
 *
 * <ul>
 *   <li><b>RN03:</b> Operações restritas ao proprietário do veículo.</li>
 *   <li><b>RN10:</b> Todo problema registrado deve ter tipo, gravidade (BAIXA, MEDIA, ALTA) e status inicial PENDENTE.</li>
 *   <li><b>RN11:</b> Peças sugeridas: mesmo {@link TipoProblema}, compatíveis com o {@code Modelo} do veículo
 *       (ou universais com {@code modelo == null}), {@code ativas} e com {@code notaQualidade >= 3}.</li>
 *   <li><b>RN12:</b> Ranking pelo custo por 1.000 km ({@code Preço / (Vida Útil em km / 1.000)}), ordenado do menor
 *       para o maior, retornando no máximo as 3 melhores peças.</li>
 *   <li><b>RN13:</b> Custo estimado do reparo = preço da melhor peça do ranking + mão de obra estimada do tipo de problema.</li>
 * </ul>
 */
@Service
@SuppressWarnings("null")
public class ProblemaVeiculoService {

    private static final int NOTA_QUALIDADE_MINIMA_SUGESTAO = 3;
    private static final int LIMITE_PECAS_SUGERIDAS = 3;

    private final ProblemaVeiculoRepository problemaVeiculoRepository;
    private final VeiculoUsuarioRepository veiculoUsuarioRepository;
    private final TipoProblemaRepository tipoProblemaRepository;
    private final PecaRepository pecaRepository;

    public ProblemaVeiculoService(ProblemaVeiculoRepository problemaVeiculoRepository,
                                  VeiculoUsuarioRepository veiculoUsuarioRepository,
                                  TipoProblemaRepository tipoProblemaRepository,
                                  PecaRepository pecaRepository) {
        this.problemaVeiculoRepository = problemaVeiculoRepository;
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
        this.tipoProblemaRepository = tipoProblemaRepository;
        this.pecaRepository = pecaRepository;
    }

    /**
     * RF19 / RN03 / RN10: Registra um novo problema em um veículo da garagem do usuário.
     * Nasce sempre com status PENDENTE.
     */
    @Transactional
    public ProblemaVeiculo registrarProblema(Long veiculoId, Long usuarioSolicitanteId, ProblemaVeiculoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do problema são obrigatórios.");
        }
        Long idSolicitante = usuarioSolicitanteId != null ? usuarioSolicitanteId : request.usuarioId();
        VeiculoUsuario veiculo = buscarVeiculoDoProprietario(veiculoId, idSolicitante);

        if (request.tipoProblemaId() == null) {
            throw new DadoInvalidoException("O campo 'tipoProblemaId' é obrigatório.");
        }
        TipoProblema tipoProblema = tipoProblemaRepository.findById(request.tipoProblemaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Tipo de problema com ID " + request.tipoProblemaId() + " não encontrado."));

        ProblemaVeiculo novoProblema = new ProblemaVeiculo(
                veiculo,
                tipoProblema,
                request.gravidade(),
                request.descricao()
        );

        return problemaVeiculoRepository.save(novoProblema);
    }

    /**
     * RF19 / RN03: Lista todos os problemas registrados em um veículo do usuário.
     */
    @Transactional(readOnly = true)
    public List<ProblemaVeiculo> listarPorVeiculo(Long veiculoId, Long usuarioSolicitanteId) {
        VeiculoUsuario veiculo = buscarVeiculoDoProprietario(veiculoId, usuarioSolicitanteId);
        return problemaVeiculoRepository.findByVeiculoUsuarioId(veiculo.getId());
    }

    /**
     * RN03: Busca um problema pelo ID validando que pertence a um veículo do usuário solicitante.
     */
    @Transactional(readOnly = true)
    public ProblemaVeiculo buscarPorIdDoUsuario(Long problemaId, Long usuarioSolicitanteId) {
        if (problemaId == null) {
            throw new DadoInvalidoException("O identificador do problema é obrigatório.");
        }
        if (usuarioSolicitanteId == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }

        ProblemaVeiculo problema = problemaVeiculoRepository.findById(problemaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Problema com ID " + problemaId + " não encontrado."));

        validarPosseDoVeiculo(problema.getVeiculoUsuario(), usuarioSolicitanteId);
        return problema;
    }

    /**
     * RF19 / RN03: Atualiza ou resolve um problema (PATCH /api/problemas/{id}).
     * Se nenhum campo específico de status for enviado no PATCH, marca o problema como RESOLVIDO.
     */
    @Transactional
    public ProblemaVeiculo atualizarOuResolverProblema(Long problemaId,
                                                       Long usuarioSolicitanteId,
                                                       ProblemaVeiculoRequest request) {
        Long idSolicitante = usuarioSolicitanteId != null
                ? usuarioSolicitanteId
                : (request != null ? request.usuarioId() : null);
        ProblemaVeiculo problema = buscarPorIdDoUsuario(problemaId, idSolicitante);

        if (request == null) {
            problema.resolver();
            return problemaVeiculoRepository.save(problema);
        }

        boolean alterouCampo = false;

        if (request.gravidade() != null) {
            problema.alterarGravidade(request.gravidade());
            alterouCampo = true;
        }

        if (request.descricao() != null) {
            problema.alterarDescricao(request.descricao());
            alterouCampo = true;
        }

        if (request.status() != null) {
            problema.alterarStatus(request.status());
            alterouCampo = true;
        } else if (request.resolvido() != null) {
            if (request.resolvido()) {
                problema.resolver();
            } else {
                problema.reabrir();
            }
            alterouCampo = true;
        }

        // Caso o corpo venha vazio ({}) em um PATCH de resolução rápida, marca como RESOLVIDO
        if (!alterouCampo) {
            problema.resolver();
        }

        return problemaVeiculoRepository.save(problema);
    }

    /**
     * RF19 / RN03: Remove um problema de um veículo da garagem do usuário.
     */
    @Transactional
    public void removerProblema(Long problemaId, Long usuarioSolicitanteId) {
        ProblemaVeiculo problema = buscarPorIdDoUsuario(problemaId, usuarioSolicitanteId);
        problemaVeiculoRepository.delete(problema);
    }

    /**
     * RF20 / RN11 / RN12: Retorna as 3 peças com melhor custo-benefício por 1.000 km para o problema informado.
     */
    @Transactional(readOnly = true)
    public List<Peca> sugerirMelhoresPecas(Long problemaId, Long usuarioSolicitanteId) {
        ProblemaVeiculo problema = buscarPorIdDoUsuario(problemaId, usuarioSolicitanteId);
        TipoProblema tipoProblema = problema.getTipoProblema();
        Modelo modelo = problema.getVeiculoUsuario().getModelo();

        List<Peca> candidatasDoTipo = pecaRepository.findByTipoProblemaId(tipoProblema.getId());
        return classificarMelhoresPecas(candidatasDoTipo, tipoProblema, modelo);
    }

    /**
     * RN11 e RN12 (Algoritmo Crítico — função pura e determinística):
     * Filtra as peças candidatas e ordena pelo menor custo por 1.000 km ({@code Preço / (Vida Útil em km / 1.000)}),
     * retornando no máximo as 3 melhores.
     *
     * <p>Critérios de filtragem (RN11):</p>
     * <ol>
     *   <li>Mesmo {@link TipoProblema}</li>
     *   <li>Compatível com o {@link Modelo} do veículo ou universal ({@code modelo == null})</li>
     *   <li>Peça ativa ({@code isAtiva() == true})</li>
     *   <li>Nota de qualidade {@code >= 3}</li>
     * </ol>
     */
    public List<Peca> classificarMelhoresPecas(Collection<Peca> candidatas,
                                               TipoProblema tipoProblemaAlvo,
                                               Modelo modeloVeiculoAlvo) {
        if (candidatas == null || candidatas.isEmpty()) {
            return List.of();
        }

        return candidatas.stream()
                .filter(peca -> peca != null && peca.isAtiva())
                .filter(peca -> peca.getNotaQualidade() >= NOTA_QUALIDADE_MINIMA_SUGESTAO)
                .filter(peca -> correspondeAoTipoProblema(peca, tipoProblemaAlvo))
                .filter(peca -> correspondeAoModeloOuUniversal(peca, modeloVeiculoAlvo))
                .sorted(Comparator
                        .comparing(Peca::calcularCustoPorMilKm)
                        .thenComparing(Comparator.comparingInt(Peca::getNotaQualidade).reversed())
                        .thenComparing(Peca::getPreco))
                .limit(LIMITE_PECAS_SUGERIDAS)
                .toList();
    }

    /**
     * Sobrecarga que filtra por IDs de tipo de problema e modelo.
     */
    public List<Peca> classificarMelhoresPecas(Collection<Peca> candidatas, Long tipoProblemaId, Long modeloId) {
        if (candidatas == null || candidatas.isEmpty()) {
            return List.of();
        }

        return candidatas.stream()
                .filter(peca -> peca != null && peca.isAtiva())
                .filter(peca -> peca.getNotaQualidade() >= NOTA_QUALIDADE_MINIMA_SUGESTAO)
                .filter(peca -> tipoProblemaId == null
                        || (peca.getTipoProblema() != null && tipoProblemaId.equals(peca.getTipoProblema().getId())))
                .filter(peca -> modeloId == null
                        || peca.isUniversal()
                        || (peca.getModelo() != null && modeloId.equals(peca.getModelo().getId())))
                .sorted(Comparator
                        .comparing(Peca::calcularCustoPorMilKm)
                        .thenComparing(Comparator.comparingInt(Peca::getNotaQualidade).reversed())
                        .thenComparing(Peca::getPreco))
                .limit(LIMITE_PECAS_SUGERIDAS)
                .toList();
    }

    /**
     * RN13: Calcula o Custo Estimado do Reparo = preço da melhor peça do ranking (RN12)
     * + mão de obra estimada do tipo de problema.
     * Caso não exista nenhuma peça compatível cadastrada (UC04), considera apenas a mão de obra estimada.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularCustoEstimadoReparo(Long problemaId, Long usuarioSolicitanteId) {
        ProblemaVeiculo problema = buscarPorIdDoUsuario(problemaId, usuarioSolicitanteId);
        return calcularCustoEstimadoReparo(problema);
    }

    /**
     * RN13: Sobrecarga que calcula o custo estimado do reparo diretamente a partir da entidade {@link ProblemaVeiculo}.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularCustoEstimadoReparo(ProblemaVeiculo problema) {
        if (problema == null) {
            throw new DadoInvalidoException("O problema é obrigatório para calcular o custo do reparo.");
        }
        TipoProblema tipo = problema.getTipoProblema();
        Modelo modelo = problema.getVeiculoUsuario().getModelo();
        List<Peca> candidatas = pecaRepository.findByTipoProblemaId(tipo.getId());
        return calcularCustoEstimadoReparo(tipo, modelo, candidatas);
    }

    /**
     * RN13: Função pura para cálculo do custo estimado do reparo a partir do tipo de problema,
     * modelo do veículo e coleção de peças candidatas.
     */
    public BigDecimal calcularCustoEstimadoReparo(TipoProblema tipoProblema,
                                                  Modelo modeloVeiculo,
                                                  Collection<Peca> candidatas) {
        if (tipoProblema == null) {
            throw new DadoInvalidoException("O tipo de problema é obrigatório.");
        }
        BigDecimal maoDeObra = tipoProblema.getMaoDeObraEstimada();
        List<Peca> melhores = classificarMelhoresPecas(candidatas, tipoProblema, modeloVeiculo);

        if (melhores.isEmpty()) {
            return maoDeObra;
        }

        BigDecimal precoMelhorPeca = melhores.getFirst().getPreco();
        return precoMelhorPeca.add(maoDeObra);
    }

    /**
     * Soma o custo estimado de todos os problemas PENDENTE de um veículo (preparação para RN20).
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularCustoTotalProblemasPendentes(Long veiculoId) {
        List<ProblemaVeiculo> pendentes = problemaVeiculoRepository
                .findByVeiculoUsuarioIdAndStatus(veiculoId, StatusProblemaVeiculo.PENDENTE);

        return pendentes.stream()
                .map(this::calcularCustoEstimadoReparo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean correspondeAoTipoProblema(Peca peca, TipoProblema tipoAlvo) {
        if (tipoAlvo == null) {
            return true;
        }
        TipoProblema tipoPeca = peca.getTipoProblema();
        if (tipoPeca == null) {
            return false;
        }
        if (tipoAlvo.getId() != null && tipoPeca.getId() != null) {
            return tipoAlvo.getId().equals(tipoPeca.getId());
        }
        return tipoPeca.equals(tipoAlvo);
    }

    private boolean correspondeAoModeloOuUniversal(Peca peca, Modelo modeloAlvo) {
        if (peca.isUniversal() || modeloAlvo == null) {
            return true;
        }
        Modelo modeloPeca = peca.getModelo();
        if (modeloPeca == null) {
            return true;
        }
        if (modeloAlvo.getId() != null && modeloPeca.getId() != null) {
            return modeloAlvo.getId().equals(modeloPeca.getId());
        }
        return modeloPeca.equals(modeloAlvo);
    }

    private VeiculoUsuario buscarVeiculoDoProprietario(Long veiculoId, Long usuarioSolicitanteId) {
        if (veiculoId == null) {
            throw new DadoInvalidoException("O identificador do veículo é obrigatório.");
        }
        if (usuarioSolicitanteId == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }
        VeiculoUsuario veiculo = veiculoUsuarioRepository.findById(veiculoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Veículo da garagem com ID " + veiculoId + " não encontrado."));
        validarPosseDoVeiculo(veiculo, usuarioSolicitanteId);
        return veiculo;
    }

    private void validarPosseDoVeiculo(VeiculoUsuario veiculo, Long usuarioSolicitanteId) {
        if (!veiculo.getProprietario().getId().equals(usuarioSolicitanteId)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode acessar ou gerenciar problemas dos seus próprios veículos.");
        }
    }
}
