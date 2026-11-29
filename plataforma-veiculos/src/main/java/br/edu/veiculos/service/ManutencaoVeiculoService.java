package br.edu.veiculos.service;

import br.edu.veiculos.dto.CalibragemRequest;
import br.edu.veiculos.dto.ManutencaoRealizadaRequest;
import br.edu.veiculos.enums.StatusRevisao;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.ManutencaoRealizada;
import br.edu.veiculos.model.PlanoManutencao;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.ManutencaoRealizadaRepository;
import br.edu.veiculos.repository.PlanoManutencaoRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável pelo acompanhamento de revisões, registro de manutenções realizadas
 * e controle de calibragem de pneus dos veículos da garagem (RF21, RF22, RN03, RN15, RN16, RN17).
 */
@Service
public class ManutencaoVeiculoService {

    public static final int MARGEM_PROXIMA_KM = 1_000;
    public static final int MARGEM_PROXIMA_DIAS = 30;
    public static final int LIMITE_DIAS_LEMBRETE_CALIBRAGEM = 15;

    private final ManutencaoRealizadaRepository manutencaoRealizadaRepository;
    private final PlanoManutencaoRepository planoManutencaoRepository;
    private final VeiculoUsuarioRepository veiculoUsuarioRepository;

    public ManutencaoVeiculoService(ManutencaoRealizadaRepository manutencaoRealizadaRepository,
                                    PlanoManutencaoRepository planoManutencaoRepository,
                                    VeiculoUsuarioRepository veiculoUsuarioRepository) {
        this.manutencaoRealizadaRepository = manutencaoRealizadaRepository;
        this.planoManutencaoRepository = planoManutencaoRepository;
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
    }

    /**
     * RF21 / RN03 / RN15 / RN16: Consulta o status de todos os itens do plano de manutenção
     * do modelo do veículo e o histórico de revisões realizadas.
     */
    @Transactional(readOnly = true)
    public ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse consultarManutencoesDoVeiculo(
            Long veiculoId,
            Long usuarioSolicitanteId) {
        return consultarManutencoesDoVeiculo(veiculoId, usuarioSolicitanteId, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse consultarManutencoesDoVeiculo(
            Long veiculoId,
            Long usuarioSolicitanteId,
            LocalDate dataReferencia) {
        VeiculoUsuario veiculo = buscarVeiculoDoProprietario(veiculoId, usuarioSolicitanteId);
        LocalDate ref = dataReferencia != null ? dataReferencia : LocalDate.now();

        List<PlanoManutencao> planosDoModelo = planoManutencaoRepository
                .findByModeloId(veiculo.getModelo().getId());
        List<ManutencaoRealizada> historico = manutencaoRealizadaRepository
                .findByVeiculoUsuarioIdOrderByDataDescIdDesc(veiculo.getId());

        if (planosDoModelo.isEmpty()) {
            return new ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse(
                    veiculo.getId(),
                    veiculo.getPlaca(),
                    veiculo.getQuilometragem(),
                    false,
                    "Não há plano de manutenção cadastrado para o modelo deste veículo (UC05).",
                    List.of(),
                    historico.stream().map(ManutencaoRealizadaRequest.RegistroResponse::de).toList()
            );
        }

        List<ManutencaoRealizadaRequest.StatusItemPlanoResponse> statusItens = new ArrayList<>();
        for (PlanoManutencao itemPlano : planosDoModelo) {
            List<ManutencaoRealizada> realizadasItem = manutencaoRealizadaRepository
                    .findByVeiculoUsuarioIdAndPlanoManutencaoIdOrderByDataDescKmDescIdDesc(
                            veiculo.getId(),
                            itemPlano.getId()
                    );
            ManutencaoRealizada ultima = realizadasItem.isEmpty() ? null : realizadasItem.getFirst();
            statusItens.add(calcularStatusItemPlano(itemPlano, ultima, veiculo.getQuilometragem(), ref));
        }

        return new ManutencaoRealizadaRequest.PainelManutencaoVeiculoResponse(
                veiculo.getId(),
                veiculo.getPlaca(),
                veiculo.getQuilometragem(),
                true,
                "Plano de manutenção consultado com sucesso.",
                statusItens,
                historico.stream().map(ManutencaoRealizadaRequest.RegistroResponse::de).toList()
        );
    }

    /**
     * RN15 e RN16 (Função pura):
     * Calcula a próxima revisão (última + intervalo em km e/ou em meses, valendo o que vencer primeiro)
     * e classifica o status em:
     * <ul>
     *   <li>{@link StatusRevisao#ATRASADA}: quando já venceu por km ({@code kmRestantes < 0}) ou por data ({@code diasRestantes < 0});</li>
     *   <li>{@link StatusRevisao#PROXIMA}: quando faltam {@code <= 1.000 km} ou {@code <= 30 dias};</li>
     *   <li>{@link StatusRevisao#EM_DIA}: quando faltam {@code > 1.000 km} e {@code > 30 dias}.</li>
     * </ul>
     */
    public static ManutencaoRealizadaRequest.StatusItemPlanoResponse calcularStatusItemPlano(
            PlanoManutencao itemPlano,
            ManutencaoRealizada ultimaRealizada,
            int kmAtualVeiculo,
            LocalDate dataReferencia) {
        if (itemPlano == null) {
            throw new DadoInvalidoException("O item do plano de manutenção é obrigatório.");
        }
        LocalDate ref = dataReferencia != null ? dataReferencia : LocalDate.now();

        LocalDate ultimaData = ultimaRealizada != null ? ultimaRealizada.getData() : null;
        Integer ultimoKm = ultimaRealizada != null ? ultimaRealizada.getKm() : null;

        int baseKm = ultimoKm != null ? ultimoKm : 0;
        LocalDate baseData = ultimaData != null ? ultimaData : ref;

        Integer proximaRevisaoKm = null;
        Integer kmRestantes = null;
        StatusRevisao statusPorKm = StatusRevisao.EM_DIA;

        if (itemPlano.getIntervaloKm() != null) {
            proximaRevisaoKm = baseKm + itemPlano.getIntervaloKm();
            kmRestantes = proximaRevisaoKm - kmAtualVeiculo;
            if (kmRestantes < 0) {
                statusPorKm = StatusRevisao.ATRASADA;
            } else if (kmRestantes <= MARGEM_PROXIMA_KM) {
                statusPorKm = StatusRevisao.PROXIMA;
            }
        }

        LocalDate proximaRevisaoData = null;
        Long diasRestantes = null;
        StatusRevisao statusPorData = StatusRevisao.EM_DIA;

        if (itemPlano.getIntervaloMeses() != null) {
            proximaRevisaoData = baseData.plusMonths(itemPlano.getIntervaloMeses());
            diasRestantes = ChronoUnit.DAYS.between(ref, proximaRevisaoData);
            if (diasRestantes < 0) {
                statusPorData = StatusRevisao.ATRASADA;
            } else if (diasRestantes <= MARGEM_PROXIMA_DIAS) {
                statusPorData = StatusRevisao.PROXIMA;
            }
        }

        // RN15: "valendo o que vencer primeiro" -> prevalece o status mais crítico entre km e data
        StatusRevisao statusConsolidado = maisCritico(statusPorKm, statusPorData);

        return new ManutencaoRealizadaRequest.StatusItemPlanoResponse(
                itemPlano.getId(),
                itemPlano.getItem(),
                itemPlano.getIntervaloKm(),
                itemPlano.getIntervaloMeses(),
                itemPlano.getObservacao(),
                ultimaData,
                ultimoKm,
                proximaRevisaoData,
                proximaRevisaoKm,
                diasRestantes,
                kmRestantes,
                statusConsolidado
        );
    }

    /**
     * RF21 / RN03 / RN14: Registra uma nova revisão realizada em um veículo do usuário.
     */
    @Transactional
    public ManutencaoRealizada registrarManutencao(Long veiculoId,
                                                   Long usuarioSolicitanteId,
                                                   ManutencaoRealizadaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados da manutenção realizada são obrigatórios.");
        }
        Long idSolicitante = usuarioSolicitanteId != null ? usuarioSolicitanteId : request.usuarioId();
        VeiculoUsuario veiculo = buscarVeiculoDoProprietario(veiculoId, idSolicitante);

        if (request.planoManutencaoId() == null) {
            throw new DadoInvalidoException("O campo 'planoManutencaoId' é obrigatório.");
        }
        if (request.km() == null) {
            throw new DadoInvalidoException("O campo 'km' da revisão é obrigatório.");
        }
        LocalDate dataRevisao = request.data() != null ? request.data() : LocalDate.now();

        PlanoManutencao plano = planoManutencaoRepository.findById(request.planoManutencaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Plano de manutenção com ID " + request.planoManutencaoId() + " não encontrado."));

        if (!plano.getModelo().getId().equals(veiculo.getModelo().getId())) {
            throw new DadoInvalidoException(
                    "O item do plano de manutenção informado não pertence ao modelo deste veículo.");
        }

        if (manutencaoRealizadaRepository.existsByVeiculoUsuarioIdAndPlanoManutencaoIdAndDataAndKm(
                veiculo.getId(), plano.getId(), dataRevisao, request.km())) {
            throw new ConflitoException("REVISAO_DUPLICADA",
                    "Já existe uma revisão registrada para este item na mesma data e quilometragem.");
        }

        if (request.km() > veiculo.getQuilometragem()) {
            veiculo.atualizarQuilometragem(request.km());
            veiculoUsuarioRepository.save(veiculo);
        }

        ManutencaoRealizada nova = new ManutencaoRealizada(
                veiculo,
                plano,
                dataRevisao,
                request.km(),
                request.observacao()
        );

        return manutencaoRealizadaRepository.save(nova);
    }

    /**
     * RF22 / RN03 / RN17: Registra (ou atualiza) a data da última calibragem e devolve
     * as pressões recomendadas do modelo e a flag {@code lembreteCalibragem} (> 15 dias ou não informada).
     */
    @Transactional
    public CalibragemRequest.Response registrarOuConsultarCalibragem(Long veiculoId,
                                                                     Long usuarioSolicitanteId,
                                                                     CalibragemRequest request) {
        return registrarOuConsultarCalibragem(veiculoId, usuarioSolicitanteId, request, LocalDate.now());
    }

    @Transactional
    public CalibragemRequest.Response registrarOuConsultarCalibragem(Long veiculoId,
                                                                     Long usuarioSolicitanteId,
                                                                     CalibragemRequest request,
                                                                     LocalDate dataReferencia) {
        Long idSolicitante = usuarioSolicitanteId != null
                ? usuarioSolicitanteId
                : (request != null ? request.usuarioId() : null);
        VeiculoUsuario veiculo = buscarVeiculoDoProprietario(veiculoId, idSolicitante);
        LocalDate ref = dataReferencia != null ? dataReferencia : LocalDate.now();

        if (request != null && request.dataUltimaCalibragem() != null) {
            veiculo.registrarCalibragem(request.dataUltimaCalibragem());
            veiculo = veiculoUsuarioRepository.save(veiculo);
        }

        return montarResumoCalibragem(veiculo, ref);
    }

    /**
     * RN17 (Função pura):
     * Avalia a pressão recomendada dos pneus vinda do modelo e define {@code lembreteCalibragem = true}
     * se a última calibragem informada tiver mais de 15 dias (ou nunca tiver sido registrada).
     */
    public static CalibragemRequest.Response montarResumoCalibragem(VeiculoUsuario veiculo, LocalDate dataReferencia) {
        if (veiculo == null) {
            throw new DadoInvalidoException("O veículo é obrigatório.");
        }
        LocalDate ref = dataReferencia != null ? dataReferencia : LocalDate.now();
        LocalDate ultima = veiculo.getDataUltimaCalibragem();

        Long diasDecorridos = null;
        boolean exibirLembrete;
        String mensagem;

        if (ultima == null) {
            exibirLembrete = true;
            mensagem = "Nenhuma calibragem registrada. Recomenda-se calibrar os pneus a cada 15 dias (RN17).";
        } else {
            diasDecorridos = ChronoUnit.DAYS.between(ultima, ref);
            exibirLembrete = diasDecorridos > LIMITE_DIAS_LEMBRETE_CALIBRAGEM;
            if (exibirLembrete) {
                mensagem = "A última calibragem foi há " + diasDecorridos
                        + " dias (mais de 15 dias). Lembrete: calibre os pneus (RN17).";
            } else {
                mensagem = "Calibragem em dia (realizada há " + diasDecorridos + " dias).";
            }
        }

        return new CalibragemRequest.Response(
                veiculo.getId(),
                veiculo.getPlaca(),
                veiculo.getModelo().getNome(),
                veiculo.getModelo().getPressaoDianteiraPsi(),
                veiculo.getModelo().getPressaoTraseiraPsi(),
                ultima,
                diasDecorridos,
                exibirLembrete,
                mensagem
        );
    }

    private static StatusRevisao maisCritico(StatusRevisao s1, StatusRevisao s2) {
        if (s1 == StatusRevisao.ATRASADA || s2 == StatusRevisao.ATRASADA) {
            return StatusRevisao.ATRASADA;
        }
        if (s1 == StatusRevisao.PROXIMA || s2 == StatusRevisao.PROXIMA) {
            return StatusRevisao.PROXIMA;
        }
        return StatusRevisao.EM_DIA;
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
        if (!veiculo.getProprietario().getId().equals(usuarioSolicitanteId)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode gerenciar revisões e calibragem dos seus próprios veículos.");
        }
        return veiculo;
    }
}
