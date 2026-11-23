package br.edu.veiculos.service;

import br.edu.veiculos.dto.PecaRequest;
import br.edu.veiculos.dto.TipoProblemaRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.AcessoNegadoException;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.PecaRepository;
import br.edu.veiculos.repository.TipoProblemaRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelo CRUD de {@link TipoProblema} e {@link Peca} (RF13).
 *
 * <ul>
 *   <li>Inativação lógica (soft delete) em vez de exclusão física para preservar histórico e vínculos.</li>
 *   <li>Validação das restrições de negócio e de banco: {@code preco > 0}, {@code vidaUtilKm > 0}
 *       e {@code notaQualidade} entre 1 e 5.</li>
 *   <li>Verificação de permissão de {@link PerfilUsuario#GESTOR} nas operações de escrita.</li>
 * </ul>
 */
@Service
@SuppressWarnings("null")
public class ManutencaoBaseService {

    private final TipoProblemaRepository tipoProblemaRepository;
    private final PecaRepository pecaRepository;
    private final ModeloRepository modeloRepository;
    private final UsuarioRepository usuarioRepository;

    public ManutencaoBaseService(TipoProblemaRepository tipoProblemaRepository,
                                 PecaRepository pecaRepository,
                                 ModeloRepository modeloRepository,
                                 UsuarioRepository usuarioRepository) {
        this.tipoProblemaRepository = tipoProblemaRepository;
        this.pecaRepository = pecaRepository;
        this.modeloRepository = modeloRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Verifica se o solicitante (quando identificado por ID ou perfil) possui perfil GESTOR (RN03).
     */
    @Transactional(readOnly = true)
    public void validarPermissaoGestor(Long usuarioId, String perfilHeader) {
        if (perfilHeader != null && !perfilHeader.isBlank()) {
            if (!PerfilUsuario.GESTOR.name().equalsIgnoreCase(perfilHeader.trim())) {
                throw new AcessoNegadoException("RN03",
                        "Acesso negado: apenas usuários com perfil GESTOR podem gerenciar tipos de problema e peças.");
            }
        }
        if (usuarioId != null) {
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Usuário com ID " + usuarioId + " não encontrado."));
            if (usuario.getPerfil() != PerfilUsuario.GESTOR) {
                throw new AcessoNegadoException("RN03",
                        "Acesso negado: apenas usuários com perfil GESTOR podem gerenciar tipos de problema e peças.");
            }
        }
    }

    // =========================================================================
    // TIPOS DE PROBLEMA
    // =========================================================================

    @Transactional
    public TipoProblema criarTipoProblema(TipoProblemaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados do tipo de problema são obrigatórios.");
        }
        TipoProblema novoTipo = new TipoProblema(
                request.nome(),
                request.descricao(),
                request.maoDeObraEstimada()
        );

        if (tipoProblemaRepository.existsByNomeIgnoreCase(novoTipo.getNome())) {
            throw new ConflitoException("CONFLITO",
                    "Já existe um tipo de problema cadastrado com o nome '" + novoTipo.getNome() + "'.");
        }

        return tipoProblemaRepository.save(novoTipo);
    }

    @Transactional(readOnly = true)
    public List<TipoProblema> listarTiposProblema() {
        return tipoProblemaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<TipoProblema> listarTiposProblemaAtivos() {
        return tipoProblemaRepository.findByAtivoTrue();
    }

    @Transactional(readOnly = true)
    public TipoProblema buscarTipoProblemaPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador do tipo de problema é obrigatório.");
        }
        return tipoProblemaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Tipo de problema com ID " + id + " não encontrado."));
    }

    @Transactional
    public TipoProblema atualizarTipoProblema(Long id, TipoProblemaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização do tipo de problema são obrigatórios.");
        }
        TipoProblema tipo = buscarTipoProblemaPorId(id);

        if (request.nome() != null) {
            String nomeLimpo = request.nome().trim();
            if (tipoProblemaRepository.existsByNomeIgnoreCaseAndIdNot(nomeLimpo, tipo.getId())) {
                throw new ConflitoException("CONFLITO",
                        "Já existe outro tipo de problema com o nome '" + nomeLimpo + "'.");
            }
            tipo.alterarNome(nomeLimpo);
        }

        if (request.descricao() != null) {
            tipo.alterarDescricao(request.descricao());
        }

        if (request.maoDeObraEstimada() != null) {
            tipo.alterarMaoDeObraEstimada(request.maoDeObraEstimada());
        }

        if (request.ativo() != null) {
            if (request.ativo()) {
                tipo.ativar();
            } else {
                tipo.inativar();
            }
        }

        return tipoProblemaRepository.save(tipo);
    }

    /**
     * Realiza a inativação lógica (soft delete) do tipo de problema, preservando vínculos com peças e problemas.
     */
    @Transactional
    public TipoProblema inativarTipoProblema(Long id) {
        TipoProblema tipo = buscarTipoProblemaPorId(id);
        tipo.inativar();
        return tipoProblemaRepository.save(tipo);
    }

    // =========================================================================
    // PEÇAS
    // =========================================================================

    @Transactional
    public Peca criarPeca(PecaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados da peça são obrigatórios.");
        }
        if (request.tipoProblemaId() == null) {
            throw new DadoInvalidoException("O campo 'tipoProblemaId' é obrigatório.");
        }
        if (request.vidaUtilKm() == null) {
            throw new DadoInvalidoException("O campo 'vidaUtilKm' é obrigatório.");
        }
        if (request.notaQualidade() == null) {
            throw new DadoInvalidoException("O campo 'notaQualidade' é obrigatório.");
        }

        TipoProblema tipoProblema = buscarTipoProblemaPorId(request.tipoProblemaId());
        Modelo modelo = request.modeloId() != null ? buscarModeloPorId(request.modeloId()) : null;

        Peca novaPeca = new Peca(
                tipoProblema,
                modelo,
                request.nome(),
                request.marcaPeca(),
                request.preco(),
                request.vidaUtilKm(),
                request.notaQualidade()
        );

        return pecaRepository.save(novaPeca);
    }

    @Transactional(readOnly = true)
    public List<Peca> listarPecas() {
        return pecaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Peca> listarPecasAtivas() {
        return pecaRepository.findByAtivaTrue();
    }

    @Transactional(readOnly = true)
    public Peca buscarPecaPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador da peça é obrigatório.");
        }
        return pecaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Peça com ID " + id + " não encontrada."));
    }

    @Transactional
    public Peca atualizarPeca(Long id, PecaRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados para atualização da peça são obrigatórios.");
        }
        Peca peca = buscarPecaPorId(id);

        if (request.tipoProblemaId() != null) {
            TipoProblema novoTipo = buscarTipoProblemaPorId(request.tipoProblemaId());
            peca.alterarTipoProblema(novoTipo);
        }

        if (Boolean.TRUE.equals(request.universal())) {
            peca.alterarModelo(null);
        } else if (request.modeloId() != null) {
            Modelo novoModelo = buscarModeloPorId(request.modeloId());
            peca.alterarModelo(novoModelo);
        }

        if (request.nome() != null) {
            peca.alterarNome(request.nome());
        }

        if (request.marcaPeca() != null) {
            peca.alterarMarcaPeca(request.marcaPeca());
        }

        if (request.preco() != null) {
            peca.alterarPreco(request.preco());
        }

        if (request.vidaUtilKm() != null) {
            peca.alterarVidaUtilKm(request.vidaUtilKm());
        }

        if (request.notaQualidade() != null) {
            peca.alterarNotaQualidade(request.notaQualidade());
        }

        if (request.ativa() != null) {
            if (request.ativa()) {
                peca.ativar();
            } else {
                peca.inativar();
            }
        }

        return pecaRepository.save(peca);
    }

    /**
     * Realiza a inativação lógica (soft delete) da peça, nunca removendo fisicamente do banco.
     */
    @Transactional
    public Peca inativarPeca(Long id) {
        Peca peca = buscarPecaPorId(id);
        peca.inativar();
        return pecaRepository.save(peca);
    }

    private Modelo buscarModeloPorId(Long modeloId) {
        return modeloRepository.findById(modeloId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Modelo com ID " + modeloId + " não encontrado."));
    }
}
