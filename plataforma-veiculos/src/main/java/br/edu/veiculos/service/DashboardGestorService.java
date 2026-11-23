package br.edu.veiculos.service;

import br.edu.veiculos.dto.DashboardGestorResponse;
import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.repository.AvaliacaoRepository;
import br.edu.veiculos.repository.PropostaTrocaRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

/**
 * Serviço responsável por consolidar os contadores do Painel do Gestor (RF16).
 */
@Service
@SuppressWarnings("null")
public class DashboardGestorService {

    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final PropostaTrocaRepository propostaTrocaRepository;
    private final PropostaTrocaService propostaTrocaService;

    public DashboardGestorService(VeiculoCatalogoRepository veiculoCatalogoRepository,
                                  AvaliacaoRepository avaliacaoRepository,
                                  PropostaTrocaRepository propostaTrocaRepository,
                                  PropostaTrocaService propostaTrocaService) {
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.avaliacaoRepository = avaliacaoRepository;
        this.propostaTrocaRepository = propostaTrocaRepository;
        this.propostaTrocaService = propostaTrocaService;
    }

    /**
     * RF16: Retorna os contadores de veículos no catálogo por status (DISPONIVEL, RESERVADO, VENDIDO),
     * total de avaliações realizadas no mês atual e total de propostas PENDENTE.
     */
    @Transactional
    public DashboardGestorResponse obterContadores() {
        return obterContadores(YearMonth.now());
    }

    @Transactional
    public DashboardGestorResponse obterContadores(YearMonth mesReferencia) {
        propostaTrocaService.processarReservasExpiradas();

        YearMonth ref = mesReferencia != null ? mesReferencia : YearMonth.now();

        long disponiveis = veiculoCatalogoRepository
                .findByStatusIn(List.of(StatusVeiculoCatalogo.DISPONIVEL))
                .size();
        long reservados = veiculoCatalogoRepository
                .findByStatusIn(List.of(StatusVeiculoCatalogo.RESERVADO))
                .size();
        long vendidos = veiculoCatalogoRepository
                .findByStatusIn(List.of(StatusVeiculoCatalogo.VENDIDO))
                .size();
        long totalCatalogo = disponiveis + reservados + vendidos;

        long avaliacoesDoMes = avaliacaoRepository.findAll()
                .stream()
                .filter(a -> a.getCriadoEm() != null && YearMonth.from(a.getCriadoEm()).equals(ref))
                .count();

        long propostasPendentes = propostaTrocaRepository
                .findByStatus(StatusPropostaTroca.PENDENTE)
                .size();

        return new DashboardGestorResponse(
                disponiveis,
                reservados,
                vendidos,
                totalCatalogo,
                avaliacoesDoMes,
                propostasPendentes
        );
    }
}
