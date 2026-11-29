package br.edu.veiculos.service;

import br.edu.veiculos.dto.FiltroCatalogoRequest;
import br.edu.veiculos.dto.VeiculoCatalogoRequest;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.PropostaTroca;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.PropostaTrocaRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Serviço responsável pelas regras de negócio e operações do Catálogo de Veículos.
 *
 * <ul>
 *   <li><b>RN05:</b> O catálogo público lista apenas veículos com status {@link StatusVeiculoCatalogo#DISPONIVEL}
 *       ou {@link StatusVeiculoCatalogo#RESERVADO}. Os {@link StatusVeiculoCatalogo#VENDIDO} ficam ocultos no catálogo público.</li>
 *   <li><b>RN06:</b> Preço maior que zero, quilometragem maior ou igual a zero, ano do modelo maior ou igual
 *       ao ano de fabricação e limitado ao ano atual + 1.</li>
 *   <li><b>RN08:</b> A placa de um veículo do catálogo deve ser única.</li>
 *   <li><b>RF06 e RF07:</b> Suporte a filtros combinados (marca, modelo, preço, ano, km, combustível, câmbio, categoria),
 *       busca textual ({@code q}) e ordenação ({@code ordem}) mantendo a paginação.</li>
 * </ul>
 */
@Service
public class VeiculoCatalogoService {

    private static final List<StatusVeiculoCatalogo> STATUS_VISIVEIS_PUBLICO = List.of(
            StatusVeiculoCatalogo.DISPONIVEL,
            StatusVeiculoCatalogo.RESERVADO
    );

    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final ModeloRepository modeloRepository;
    private final PropostaTrocaRepository propostaTrocaRepository;

    public VeiculoCatalogoService(VeiculoCatalogoRepository veiculoCatalogoRepository,
                                  ModeloRepository modeloRepository,
                                  PropostaTrocaRepository propostaTrocaRepository) {
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.modeloRepository = modeloRepository;
        this.propostaTrocaRepository = propostaTrocaRepository;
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
     * Remove um veículo do catálogo pelo ID, removendo propostas vinculadas para evitar violação de chave estrangeira.
     */
    @Transactional
    public void remover(Long id) {
        VeiculoCatalogo veiculo = buscarPorId(id);
        List<PropostaTroca> propostasVinculadas = propostaTrocaRepository.findByVeiculoCatalogoId(veiculo.getId());
        if (!propostasVinculadas.isEmpty()) {
            propostaTrocaRepository.deleteAll(propostasVinculadas);
            propostaTrocaRepository.flush();
        }
        veiculoCatalogoRepository.delete(veiculo);
        veiculoCatalogoRepository.flush();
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
        return listarCatalogoPublico(pagina, limite, FiltroCatalogoRequest.vazio());
    }

    /**
     * RF06, RF07 e RN05: Lista o catálogo público com filtros avançados, busca textual, ordenação e paginação.
     */
    @Transactional(readOnly = true)
    public Page<VeiculoCatalogo> listarCatalogoPublico(int pagina, int limite, FiltroCatalogoRequest filtro) {
        int paginaBaseZero = Math.max(0, pagina - 1);
        int tamanhoPagina = limite > 0 ? limite : 12;
        FiltroCatalogoRequest filtroEfetivo = filtro != null ? filtro : FiltroCatalogoRequest.vazio();

        Sort sort = resolverOrdenacao(filtroEfetivo.ordem());
        Pageable pageable = PageRequest.of(paginaBaseZero, tamanhoPagina, sort);
        Specification<VeiculoCatalogo> spec = construirSpecification(filtroEfetivo);

        return veiculoCatalogoRepository.findAll(spec, pageable);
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

    private Sort resolverOrdenacao(String ordem) {
        if (ordem == null || ordem.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "id");
        }
        String chave = ordem.trim().toLowerCase(Locale.ROOT);
        return switch (chave) {
            case "preco", "preco_asc", "menor_preco" -> Sort.by(Sort.Direction.ASC, "preco");
            case "preco_desc", "maior_preco" -> Sort.by(Sort.Direction.DESC, "preco");
            case "ano", "ano_desc", "mais_novo" -> Sort.by(Sort.Direction.DESC, "anoModelo");
            case "ano_asc", "mais_antigo" -> Sort.by(Sort.Direction.ASC, "anoModelo");
            case "km", "km_asc", "menor_km" -> Sort.by(Sort.Direction.ASC, "quilometragem");
            case "km_desc", "maior_km" -> Sort.by(Sort.Direction.DESC, "quilometragem");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };
    }

    private Specification<VeiculoCatalogo> construirSpecification(FiltroCatalogoRequest filtro) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // RN05: Apenas veículos DISPONIVEL ou RESERVADO
            predicates.add(root.get("status").in(STATUS_VISIVEIS_PUBLICO));

            Join<VeiculoCatalogo, Modelo> modeloJoin = root.join("modelo");
            Join<Modelo, Marca> marcaJoin = modeloJoin.join("marca");

            // Filtro por marca (aceita ID numérico ou nome da marca case-insensitive)
            if (temTexto(filtro.marca())) {
                String valorMarca = filtro.marca().trim();
                Long marcaId = tentarConverterLong(valorMarca);
                if (marcaId != null) {
                    predicates.add(cb.equal(marcaJoin.get("id"), marcaId));
                } else {
                    predicates.add(cb.like(
                            cb.lower(marcaJoin.get("nome")),
                            "%" + valorMarca.toLowerCase(Locale.ROOT) + "%"
                    ));
                }
            }

            // Filtro por modelo (aceita ID numérico ou nome do modelo case-insensitive)
            if (temTexto(filtro.modelo())) {
                String valorModelo = filtro.modelo().trim();
                Long modeloId = tentarConverterLong(valorModelo);
                if (modeloId != null) {
                    predicates.add(cb.equal(modeloJoin.get("id"), modeloId));
                } else {
                    predicates.add(cb.like(
                            cb.lower(modeloJoin.get("nome")),
                            "%" + valorModelo.toLowerCase(Locale.ROOT) + "%"
                    ));
                }
            }

            // Filtro por faixa de preço
            if (filtro.precoMin() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("preco"), filtro.precoMin()));
            }
            if (filtro.precoMax() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("preco"), filtro.precoMax()));
            }

            // Filtro por faixa de ano do modelo
            if (filtro.anoMin() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("anoModelo"), filtro.anoMin()));
            }
            if (filtro.anoMax() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("anoModelo"), filtro.anoMax()));
            }

            // Filtro por quilometragem máxima
            if (filtro.kmMax() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("quilometragem"), filtro.kmMax()));
            }

            // Filtro por combustível
            if (temTexto(filtro.combustivel())) {
                predicates.add(cb.like(
                        cb.lower(root.get("combustivel")),
                        "%" + filtro.combustivel().trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }

            // Filtro por câmbio
            if (temTexto(filtro.cambio())) {
                predicates.add(cb.like(
                        cb.lower(root.get("cambio")),
                        "%" + filtro.cambio().trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }

            // Filtro por categoria do modelo
            if (temTexto(filtro.categoria())) {
                predicates.add(cb.like(
                        cb.lower(modeloJoin.get("categoria")),
                        "%" + filtro.categoria().trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }

            // Busca textual livre (q) em marca, modelo, categoria, descrição, cor, combustível ou câmbio
            if (temTexto(filtro.q())) {
                String termo = "%" + filtro.q().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(marcaJoin.get("nome")), termo),
                        cb.like(cb.lower(modeloJoin.get("nome")), termo),
                        cb.like(cb.lower(modeloJoin.get("categoria")), termo),
                        cb.like(cb.lower(cb.coalesce(root.get("descricao"), "")), termo),
                        cb.like(cb.lower(root.get("cor")), termo),
                        cb.like(cb.lower(root.get("combustivel")), termo),
                        cb.like(cb.lower(root.get("cambio")), termo)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private static Long tentarConverterLong(String valor) {
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Modelo buscarModeloExistente(Long modeloId) {
        return modeloRepository.findById(modeloId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Modelo com ID " + modeloId + " não encontrado."));
    }
}
