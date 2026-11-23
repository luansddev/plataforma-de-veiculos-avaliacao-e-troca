package br.edu.veiculos.service;

import br.edu.veiculos.dto.VeiculoUsuarioRequest;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoUsuario;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Serviço responsável pelas regras de negócio e operações da Garagem do Usuário ({@link VeiculoUsuario}).
 *
 * <ul>
 *   <li><b>RN03:</b> O usuário só pode acessar, editar ou remover seus próprios veículos.</li>
 *   <li><b>RN09:</b> Placa única por usuário (o usuário não cadastra a mesma placa duas vezes na sua garagem).</li>
 *   <li><b>RN14:</b> O odômetro nunca sofre regressão; atualizações com quilometragem menor que a atual são recusadas.</li>
 * </ul>
 */
@Service
@SuppressWarnings("null")
public class VeiculoUsuarioService {

    private final VeiculoUsuarioRepository veiculoUsuarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ModeloRepository modeloRepository;

    public VeiculoUsuarioService(VeiculoUsuarioRepository veiculoUsuarioRepository,
                                 UsuarioRepository usuarioRepository,
                                 ModeloRepository modeloRepository) {
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.modeloRepository = modeloRepository;
    }

    /**
     * Cadastra um novo veículo na garagem do usuário autenticado (RF18, RN09).
     */
    @Transactional
    public VeiculoUsuario cadastrar(Long usuarioId, VeiculoUsuarioRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do veículo são obrigatórios.");
        }
        Long idProprietario = usuarioId != null ? usuarioId : request.usuarioId();
        if (idProprietario == null) {
            throw new DadoInvalidoException("O identificador do usuário proprietário é obrigatório.");
        }
        if (request.modeloId() == null) {
            throw new DadoInvalidoException("O campo 'modeloId' é obrigatório.");
        }
        if (request.anoModelo() == null) {
            throw new DadoInvalidoException("O campo 'anoModelo' é obrigatório.");
        }
        if (request.quilometragem() == null) {
            throw new DadoInvalidoException("O campo 'quilometragem' é obrigatório.");
        }

        Usuario proprietario = buscarUsuarioExistente(idProprietario);
        Modelo modelo = buscarModeloExistente(request.modeloId());

        // 1. Instancia a entidade validando campos obrigatórios, ano do modelo, km >= 0 e normalizando a placa
        VeiculoUsuario novoVeiculo = new VeiculoUsuario(
                proprietario,
                modelo,
                request.anoModelo(),
                request.cor(),
                request.quilometragem(),
                request.combustivel(),
                request.cambio(),
                request.placa()
        );

        if (request.dataUltimaCalibragem() != null) {
            novoVeiculo.registrarCalibragem(request.dataUltimaCalibragem());
        }

        // 2. RN09: Verifica se o mesmo usuário já cadastrou a placa informada
        if (veiculoUsuarioRepository.existsByProprietarioIdAndPlaca(proprietario.getId(), novoVeiculo.getPlaca())) {
            throw new ConflitoException("RN09",
                    "O usuário já possui um veículo cadastrado na garagem com a placa '" + novoVeiculo.getPlaca() + "'.");
        }

        return veiculoUsuarioRepository.save(novoVeiculo);
    }

    /**
     * RN03: Lista apenas os veículos pertencentes ao usuário autenticado.
     */
    @Transactional(readOnly = true)
    public List<VeiculoUsuario> listarPorUsuario(Long usuarioId) {
        if (usuarioId == null) {
            throw new DadoInvalidoException("O identificador do usuário autenticado é obrigatório.");
        }
        buscarUsuarioExistente(usuarioId);
        return veiculoUsuarioRepository.findByProprietarioId(usuarioId);
    }

    /**
     * RN03: Busca um veículo da garagem pelo ID garantindo que pertença ao usuário solicitante.
     */
    @Transactional(readOnly = true)
    public VeiculoUsuario buscarPorIdDoUsuario(Long veiculoId, Long usuarioSolicitanteId) {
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

    /**
     * Atualiza parcialmente um veículo da garagem (PATCH), garantindo RN03 (posse),
     * RN09 (placa única por usuário) e RN14 (odômetro nunca regride).
     */
    @Transactional
    public VeiculoUsuario atualizar(Long veiculoId, Long usuarioSolicitanteId, VeiculoUsuarioRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização do veículo são obrigatórios.");
        }

        Long idSolicitante = usuarioSolicitanteId != null ? usuarioSolicitanteId : request.usuarioId();
        VeiculoUsuario veiculo = buscarPorIdDoUsuario(veiculoId, idSolicitante);

        if (request.modeloId() != null) {
            Modelo novoModelo = buscarModeloExistente(request.modeloId());
            veiculo.alterarModelo(novoModelo);
        }

        if (request.anoModelo() != null) {
            veiculo.alterarAnoModelo(request.anoModelo());
        }

        if (request.cor() != null) {
            veiculo.alterarCor(request.cor());
        }

        // RN14: A quilometragem nunca sofre regressão
        if (request.quilometragem() != null) {
            veiculo.atualizarQuilometragem(request.quilometragem());
        }

        if (request.combustivel() != null) {
            veiculo.alterarCombustivel(request.combustivel());
        }

        if (request.cambio() != null) {
            veiculo.alterarCambio(request.cambio());
        }

        // RN09: Valida unicidade da placa dentro da garagem do mesmo usuário
        if (request.placa() != null) {
            String placaNormalizada = VeiculoUsuario.normalizarPlaca(request.placa());
            if (veiculoUsuarioRepository.existsByProprietarioIdAndPlacaAndIdNot(
                    veiculo.getProprietario().getId(), placaNormalizada, veiculo.getId())) {
                throw new ConflitoException("RN09",
                        "O usuário já possui outro veículo na garagem com a placa '" + placaNormalizada + "'.");
            }
            veiculo.alterarPlaca(placaNormalizada);
        }

        if (request.dataUltimaCalibragem() != null) {
            veiculo.registrarCalibragem(request.dataUltimaCalibragem());
        }

        return veiculoUsuarioRepository.save(veiculo);
    }

    /**
     * Registra uma nova data de calibragem para o veículo do usuário (RF22, RN03).
     */
    @Transactional
    public VeiculoUsuario registrarCalibragem(Long veiculoId, Long usuarioSolicitanteId, LocalDate dataCalibragem) {
        VeiculoUsuario veiculo = buscarPorIdDoUsuario(veiculoId, usuarioSolicitanteId);
        veiculo.registrarCalibragem(dataCalibragem);
        return veiculoUsuarioRepository.save(veiculo);
    }

    /**
     * RN03: Remove um veículo da garagem garantindo que pertença ao usuário solicitante.
     */
    @Transactional
    public void remover(Long veiculoId, Long usuarioSolicitanteId) {
        VeiculoUsuario veiculo = buscarPorIdDoUsuario(veiculoId, usuarioSolicitanteId);
        veiculoUsuarioRepository.delete(veiculo);
    }

    private void validarPosseDoVeiculo(VeiculoUsuario veiculo, Long usuarioSolicitanteId) {
        if (!veiculo.getProprietario().getId().equals(usuarioSolicitanteId)) {
            throw new AcessoNegadoException("RN03",
                    "Acesso negado: o usuário só pode acessar, editar ou remover seus próprios veículos.");
        }
    }

    private Usuario buscarUsuarioExistente(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Usuário com ID " + usuarioId + " não encontrado."));
    }

    private Modelo buscarModeloExistente(Long modeloId) {
        return modeloRepository.findById(modeloId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Modelo com ID " + modeloId + " não encontrado."));
    }
}

