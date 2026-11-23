package br.edu.veiculos.service;

import br.edu.veiculos.dto.MarcaRequest;
import br.edu.veiculos.dto.ModeloRequest;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.repository.MarcaRepository;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import br.edu.veiculos.repository.VeiculoUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelos cadastros-base do catálogo ({@link Marca} e {@link Modelo}).
 *
 * <p><b>RN07:</b> Marcas ou modelos vinculados a veículos não podem ser excluídos fisicamente,
 * apenas inativados.</p>
 */
@Service
@SuppressWarnings("null")
public class CadastrosBaseService {

    private final MarcaRepository marcaRepository;
    private final ModeloRepository modeloRepository;
    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final VeiculoUsuarioRepository veiculoUsuarioRepository;

    public CadastrosBaseService(MarcaRepository marcaRepository,
                                ModeloRepository modeloRepository,
                                VeiculoCatalogoRepository veiculoCatalogoRepository,
                                VeiculoUsuarioRepository veiculoUsuarioRepository) {
        this.marcaRepository = marcaRepository;
        this.modeloRepository = modeloRepository;
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.veiculoUsuarioRepository = veiculoUsuarioRepository;
    }

    // =========================================================================
    // MARCAS
    // =========================================================================

    @Transactional
    public Marca criarMarca(String nome) {
        Marca novaMarca = new Marca(nome);
        if (marcaRepository.existsByNomeIgnoreCase(novaMarca.getNome())) {
            throw new ConflitoException("CONFLITO", "Já existe uma marca cadastrada com o nome '" + novaMarca.getNome() + "'.");
        }
        return marcaRepository.save(novaMarca);
    }

    @Transactional
    public Marca criarMarca(MarcaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados da marca são obrigatórios.");
        }
        return criarMarca(request.nome());
    }

    @Transactional(readOnly = true)
    public List<Marca> listarMarcas() {
        return marcaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Marca> listarMarcasAtivas() {
        return marcaRepository.findByAtivaTrue();
    }

    @Transactional(readOnly = true)
    public Marca buscarMarcaPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador da marca é obrigatório.");
        }
        return marcaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Marca com ID " + id + " não encontrada."));
    }

    @Transactional
    public Marca atualizarMarca(Long id, MarcaRequest request) {
        if (request == null || (request.nome() == null && request.ativa() == null)) {
            throw new DadoInvalidoException("Informe ao menos um campo para atualizar a marca.");
        }
        Marca marca = buscarMarcaPorId(id);

        if (request.nome() != null) {
            String nomeFormatado = request.nome().trim();
            if (marcaRepository.existsByNomeIgnoreCaseAndIdNot(nomeFormatado, id)) {
                throw new ConflitoException("CONFLITO", "Já existe outra marca com o nome '" + nomeFormatado + "'.");
            }
            marca.alterarNome(nomeFormatado);
        }

        if (request.ativa() != null) {
            if (request.ativa()) {
                marca.ativar();
            } else {
                marca.inativar();
            }
        }

        return marcaRepository.save(marca);
    }

    /**
     * RN07: Marcas vinculadas a veículos (do catálogo ou da garagem) ou modelos não podem ser
     * excluídas fisicamente, sendo apenas inativadas.
     */
    @Transactional
    public Marca excluirOuInativarMarca(Long id) {
        Marca marca = buscarMarcaPorId(id);
        boolean possuiVinculos = veiculoCatalogoRepository.existsByModeloMarcaId(id)
                || veiculoUsuarioRepository.existsByModeloMarcaId(id)
                || modeloRepository.existsByMarcaId(id);

        if (possuiVinculos) {
            marca.inativar();
            return marcaRepository.save(marca);
        }

        marca.inativar();
        return marcaRepository.save(marca);
    }

    // =========================================================================
    // MODELOS
    // =========================================================================

    @Transactional
    public Modelo criarModelo(ModeloRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do modelo são obrigatórios.");
        }
        if (request.pressaoDianteiraPsi() == null || request.pressaoTraseiraPsi() == null) {
            throw new DadoInvalidoException("As pressões recomendadas dos pneus dianteiros e traseiros são obrigatórias.");
        }

        Marca marca = buscarMarcaPorId(request.marcaId());
        Modelo novoModelo = new Modelo(
                marca,
                request.nome(),
                request.categoria(),
                request.pressaoDianteiraPsi(),
                request.pressaoTraseiraPsi(),
                request.codigoFipeMarca(),
                request.codigoFipeModelo()
        );

        if (modeloRepository.existsByMarcaIdAndNomeIgnoreCase(marca.getId(), novoModelo.getNome())) {
            throw new ConflitoException("CONFLITO",
                    "Já existe o modelo '" + novoModelo.getNome() + "' cadastrado para a marca '" + marca.getNome() + "'.");
        }

        return modeloRepository.save(novoModelo);
    }

    @Transactional(readOnly = true)
    public List<Modelo> listarModelos() {
        return modeloRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Modelo> listarModelosPorMarca(Long marcaId) {
        buscarMarcaPorId(marcaId);
        return modeloRepository.findByMarcaId(marcaId);
    }

    @Transactional(readOnly = true)
    public Modelo buscarModeloPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador do modelo é obrigatório.");
        }
        return modeloRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Modelo com ID " + id + " não encontrado."));
    }

    @Transactional
    public Modelo atualizarModelo(Long id, ModeloRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização do modelo são obrigatórios.");
        }
        Modelo modelo = buscarModeloPorId(id);

        if (request.nome() != null) {
            modelo.alterarNome(request.nome());
        }
        if (request.categoria() != null) {
            modelo.alterarCategoria(request.categoria());
        }
        if (request.pressaoDianteiraPsi() != null || request.pressaoTraseiraPsi() != null) {
            double dianteira = request.pressaoDianteiraPsi() != null
                    ? request.pressaoDianteiraPsi()
                    : modelo.getPressaoDianteiraPsi();
            double traseira = request.pressaoTraseiraPsi() != null
                    ? request.pressaoTraseiraPsi()
                    : modelo.getPressaoTraseiraPsi();
            modelo.alterarPressaoPneus(dianteira, traseira);
        }
        if (request.codigoFipeMarca() != null || request.codigoFipeModelo() != null) {
            String codMarca = request.codigoFipeMarca() != null
                    ? request.codigoFipeMarca()
                    : modelo.getCodigoFipeMarca();
            String codModelo = request.codigoFipeModelo() != null
                    ? request.codigoFipeModelo()
                    : modelo.getCodigoFipeModelo();
            modelo.alterarCodigosFipe(codMarca, codModelo);
        }
        if (request.ativo() != null) {
            if (request.ativo()) {
                modelo.ativar();
            } else {
                modelo.inativar();
            }
        }

        return modeloRepository.save(modelo);
    }

    /**
     * RN07: Modelos vinculados a veículos (do catálogo ou da garagem) não podem ser excluídos fisicamente,
     * apenas inativados.
     */
    @Transactional
    public Modelo excluirOuInativarModelo(Long id) {
        Modelo modelo = buscarModeloPorId(id);
        boolean possuiVeiculosVinculados = veiculoCatalogoRepository.existsByModeloId(id)
                || veiculoUsuarioRepository.existsByModeloId(id);

        if (possuiVeiculosVinculados) {
            modelo.inativar();
            return modeloRepository.save(modelo);
        }

        modelo.inativar();
        return modeloRepository.save(modelo);
    }
}
