package br.edu.veiculos.service;

import br.edu.veiculos.dto.PlanoManutencaoRequest;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.PlanoManutencao;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.PlanoManutencaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelo CRUD do Plano de Manutenção por Modelo (RF14, RN15).
 */
@Service
@SuppressWarnings("null")
public class PlanoManutencaoService {

    private final PlanoManutencaoRepository planoManutencaoRepository;
    private final ModeloRepository modeloRepository;

    public PlanoManutencaoService(PlanoManutencaoRepository planoManutencaoRepository,
                                  ModeloRepository modeloRepository) {
        this.planoManutencaoRepository = planoManutencaoRepository;
        this.modeloRepository = modeloRepository;
    }

    @Transactional
    public PlanoManutencao criar(PlanoManutencaoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do plano de manutenção são obrigatórios.");
        }
        if (request.modeloId() == null) {
            throw new DadoInvalidoException("O campo 'modeloId' é obrigatório.");
        }
        Modelo modelo = buscarModeloExistente(request.modeloId());

        PlanoManutencao novoPlano = new PlanoManutencao(
                modelo,
                request.item(),
                request.intervaloKm(),
                request.intervaloMeses(),
                request.observacao()
        );

        return planoManutencaoRepository.save(novoPlano);
    }

    @Transactional(readOnly = true)
    public List<PlanoManutencao> listar(Long modeloId) {
        if (modeloId != null) {
            return planoManutencaoRepository.findByModeloId(modeloId);
        }
        return planoManutencaoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PlanoManutencao buscarPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador do plano de manutenção é obrigatório.");
        }
        return planoManutencaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Plano de manutenção com ID " + id + " não encontrado."));
    }

    @Transactional
    public PlanoManutencao atualizar(Long id, PlanoManutencaoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização do plano de manutenção são obrigatórios.");
        }
        PlanoManutencao plano = buscarPorId(id);
        plano.atualizarDados(
                request.item(),
                request.intervaloKm(),
                request.intervaloMeses(),
                request.observacao()
        );
        return planoManutencaoRepository.save(plano);
    }

    @Transactional
    public void remover(Long id) {
        PlanoManutencao plano = buscarPorId(id);
        planoManutencaoRepository.delete(plano);
    }

    private Modelo buscarModeloExistente(Long modeloId) {
        return modeloRepository.findById(modeloId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Modelo com ID " + modeloId + " não encontrado."));
    }
}
