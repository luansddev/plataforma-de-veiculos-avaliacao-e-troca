package br.edu.veiculos.service;

import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelas regras de negócio e operações do Catálogo de Veículos.
 *
 * <ul>
 *   <li><b>RN05:</b> O catálogo público lista apenas veículos com status {@link StatusVeiculoCatalogo#DISPONIVEL}
 *       ou {@link StatusVeiculoCatalogo#RESERVADO}. Os {@link StatusVeiculoCatalogo#VENDIDO} ficam ocultos no catálogo público.</li>
 *   <li><b>RN06:</b> Preço maior que zero, quilometragem maior ou igual a zero, ano do modelo maior ou igual
 *       ao ano de fabricação e limitado ao ano atual + 1.</li>
 *   <li><b>RN08:</b> A placa de um veículo do catálogo deve ser única.</li>
 * </ul>
 */
@Service
@SuppressWarnings("null")
public class VeiculoCatalogoService {

    private static final List<StatusVeiculoCatalogo> STATUS_VISIVEIS_PUBLICO = List.of(
            StatusVeiculoCatalogo.DISPONIVEL,
            StatusVeiculoCatalogo.RESERVADO
    );

    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final ModeloRepository modeloRepository;

    public VeiculoCatalogoService(VeiculoCatalogoRepository veiculoCatalogoRepository,
                                  ModeloRepository modeloRepository) {
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.modeloRepository = modeloRepository;
    }

    /**
     * Cadastra um novo veículo no catálogo validando RN06 e RN08.
     */
    @Transactional
    public VeiculoCatalogo cadastrar(VeiculoCatalogoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do veículo são obrigatórios.");
        }
        if (request.modeloId() == null) {
            throw new DadoInvalidoException("O campo 'modeloId' é obrigatório.");
        }
        if (request.anoFabricacao() == null) {
            throw new DadoInvalidoException("O campo 'anoFabricacao' é obrigatório.");
        }
        if (request.anoModelo() == null) {
            throw new DadoInvalidoException("O campo 'anoModelo' é obrigatório.");
        }
        if (request.quilometragem() == null) {
            throw new DadoInvalidoException("O campo 'quilometragem' é obrigatório.");
        }

        Modelo modelo = buscarModeloExistente(request.modeloId());

        // 1. Instancia a entidade aplicando todas as validações de domínio (RN06) e normalização da placa
        VeiculoCatalogo novoVeiculo = new VeiculoCatalogo(
                modelo,
                request.anoFabricacao(),
                request.anoModelo(),
                request.cor(),
                request.quilometragem(),
                request.combustivel(),
                request.cambio(),
                request.preco(),
                request.descricao(),
                request.fotoUrl(),
                request.placa()
        );

        // 2. RN08: Verifica unicidade global da placa no catálogo
        if (veiculoCatalogoRepository.existsByPlaca(novoVeiculo.getPlaca())) {
            throw new ConflitoException("RN08",
                    "Já existe um veículo cadastrado no catálogo com a placa '" + novoVeiculo.getPlaca() + "'.");
        }

        return veiculoCatalogoRepository.save(novoVeiculo);
    }

    /**
     * Atualiza os dados de um veículo do catálogo (PATCH), revalidando RN06 e RN08.
     */
    @Transactional
    public VeiculoCatalogo atualizar(Long id, VeiculoCatalogoRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização do veículo são obrigatórios.");
        }

        VeiculoCatalogo veiculo = buscarPorId(id);

        if (request.modeloId() != null) {
            Modelo novoModelo = buscarModeloExistente(request.modeloId());
            veiculo.alterarModelo(novoModelo);
        }

        if (request.anoFabricacao() != null || request.anoModelo() != null) {
            int anoFab = request.anoFabricacao() != null ? request.anoFabricacao() : veiculo.getAnoFabricacao();
            int anoMod = request.anoModelo() != null ? request.anoModelo() : veiculo.getAnoModelo();
            veiculo.alterarAnos(anoFab, anoMod);
        }

        if (request.cor() != null) {
            veiculo.alterarCor(request.cor());
        }

        if (request.quilometragem() != null) {
            veiculo.alterarQuilometragem(request.quilometragem());
        }

        if (request.combustivel() != null) {
            veiculo.alterarCombustivel(request.combustivel());
        }

        if (request.cambio() != null) {
            veiculo.alterarCambio(request.cambio());
        }

        if (request.preco() != null) {
            veiculo.alterarPreco(request.preco());
        }

        if (request.descricao() != null) {
            veiculo.alterarDescricao(request.descricao());
        }

        if (request.fotoUrl() != null) {
            veiculo.alterarFotoUrl(request.fotoUrl());
        }

        if (request.placa() != null) {
            String placaNormalizada = VeiculoCatalogo.normalizarPlaca(request.placa());
            if (veiculoCatalogoRepository.existsByPlacaAndIdNot(placaNormalizada, veiculo.getId())) {
                throw new ConflitoException("RN08",
                        "Já existe outro veículo no catálogo cadastrado com a placa '" + placaNormalizada + "'.");
            }
            veiculo.alterarPlaca(placaNormalizada);
        }

        return veiculoCatalogoRepository.save(veiculo);
    }

    /**
     * Altera o status de um veículo do catálogo (DISPONIVEL, RESERVADO ou VENDIDO).
     */
    @Transactional
    public VeiculoCatalogo alterarStatus(Long id, StatusVeiculoCatalogo novoStatus) {
        if (novoStatus == null) {
            throw new DadoInvalidoException("O campo 'status' é obrigatório.");
        }
        VeiculoCatalogo veiculo = buscarPorId(id);
        veiculo.alterarStatus(novoStatus);
        return veiculoCatalogoRepository.save(veiculo);
    }

    /**
     * Remove um veículo do catálogo pelo ID.
     */
    @Transactional
    public void remover(Long id) {
        VeiculoCatalogo veiculo = buscarPorId(id);
        veiculoCatalogoRepository.delete(veiculo);
    }

    /**
     * RN05: Lista com paginação apenas os veículos com status DISPONIVEL ou RESERVADO.
     * Os veículos VENDIDO ficam ocultos na listagem pública.
     *
     * @param pagina número da página (base 1, padrão 1)
     * @param limite quantidade de itens por página (padrão 12 conforme RNF06)
     */
    @Transactional(readOnly = true)
    public Page<VeiculoCatalogo> listarCatalogoPublico(int pagina, int limite) {
        int paginaBaseZero = Math.max(0, pagina - 1);
        int tamanhoPagina = limite > 0 ? limite : 12;
        Pageable pageable = PageRequest.of(paginaBaseZero, tamanhoPagina, Sort.by(Sort.Direction.DESC, "id"));
        return veiculoCatalogoRepository.findByStatusIn(STATUS_VISIVEIS_PUBLICO, pageable);
    }

    /**
     * Sobrecarga para consulta paginada usando {@link Pageable} diretamente.
     */
    @Transactional(readOnly = true)
    public Page<VeiculoCatalogo> listarCatalogoPublico(Pageable pageable) {
        return veiculoCatalogoRepository.findByStatusIn(STATUS_VISIVEIS_PUBLICO, pageable);
    }

    /**
     * Lista todos os veículos do catálogo (incluindo VENDIDO) para visão administrativa do gestor.
     */
    @Transactional(readOnly = true)
    public List<VeiculoCatalogo> listarTodosParaGestor() {
        return veiculoCatalogoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public VeiculoCatalogo buscarPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador do veículo é obrigatório.");
        }
        return veiculoCatalogoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Veículo do catálogo com ID " + id + " não encontrado."));
    }

    private Modelo buscarModeloExistente(Long modeloId) {
        return modeloRepository.findById(modeloId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Modelo com ID " + modeloId + " não encontrado."));
    }
}

