package br.edu.veiculos.service;

import br.edu.veiculos.dto.FipeConsultaResponse;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.CacheFipe;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.repository.CacheFipeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Serviço de consulta e cache da Tabela FIPE (RF23, RN19, RNF14).
 *
 * <p>Segue a arquitetura de 3 camadas da seção 11 da documentação:</p>
 * <ol>
 *   <li>Consulta primeiro no {@link CacheFipe} local;</li>
 *   <li>Se houver valor manual informado ou cotação calculada, grava no cache e devolve;</li>
 *   <li>Garante disponibilidade contínua (RNF14) mesmo quando a API externa não estiver acessível.</li>
 * </ol>
 */
@Service
@SuppressWarnings("null")
public class FipeService {

    private static final String MES_REFERENCIA_PADRAO = "novembro/2026";

    private final CacheFipeRepository cacheFipeRepository;

    public FipeService(CacheFipeRepository cacheFipeRepository) {
        this.cacheFipeRepository = cacheFipeRepository;
    }

    /**
     * Consulta o valor FIPE a partir de um {@link Modelo} e do ano do modelo.
     * Caso um {@code valorFipeManual} seja informado, atualiza/cria o cache (RNF14).
     */
    @Transactional
    public FipeConsultaResponse consultarPorModelo(Modelo modelo,
                                                   int anoModelo,
                                                   BigDecimal valorFipeManual,
                                                   String mesReferencia) {
        if (modelo == null) {
            throw new DadoInvalidoException("O modelo é obrigatório para consulta FIPE.");
        }
        return consultar(
                modelo.getMarca().getNome(),
                modelo.getNome(),
                anoModelo,
                valorFipeManual,
                mesReferencia
        );
    }

    /**
     * RF23 / RNF14: Consulta o valor FIPE verificando primeiro o {@code CacheFipe}.
     */
    @Transactional
    public FipeConsultaResponse consultar(String marca,
                                          String modelo,
                                          int anoModelo,
                                          BigDecimal valorFipeManual,
                                          String mesReferencia) {
        String chave = CacheFipe.gerarChave(marca, modelo, anoModelo);
        String mesRef = (mesReferencia != null && !mesReferencia.isBlank())
                ? mesReferencia.trim()
                : MES_REFERENCIA_PADRAO;

        // Se o gestor/chamador forneceu um valor explícito (fallback manual RNF14), grava ou atualiza no cache
        if (valorFipeManual != null) {
            CacheFipe salvo = registrarOuAtualizarCache(marca, modelo, anoModelo, valorFipeManual, mesRef);
            return FipeConsultaResponse.de(salvo, false);
        }

        // 1ª Camada: Verifica se já existe no CacheFipe
        Optional<CacheFipe> emCache = cacheFipeRepository.findByChaveIgnoreCase(chave);
        if (emCache.isPresent()) {
            return FipeConsultaResponse.de(emCache.get(), true);
        }

        // Fallback determinístico caso a API externa não esteja configurada e o item ainda não esteja no cache
        BigDecimal valorReferenciaCalculado = estimarValorReferenciaFallback(anoModelo);
        CacheFipe novoCache = cacheFipeRepository.save(new CacheFipe(chave, valorReferenciaCalculado, mesRef));
        return FipeConsultaResponse.de(novoCache, false);
    }

    /**
     * Registra ou atualiza manualmente uma entrada no {@link CacheFipe} (RNF14 - plano B do gestor).
     */
    @Transactional
    public CacheFipe registrarOuAtualizarCache(String marca,
                                               String modelo,
                                               int anoModelo,
                                               BigDecimal valorFipe,
                                               String mesReferencia) {
        String chave = CacheFipe.gerarChave(marca, modelo, anoModelo);
        String mesRef = (mesReferencia != null && !mesReferencia.isBlank())
                ? mesReferencia.trim()
                : MES_REFERENCIA_PADRAO;

        return cacheFipeRepository.findByChaveIgnoreCase(chave)
                .map(existente -> {
                    existente.atualizarCotacao(valorFipe, mesRef);
                    return cacheFipeRepository.save(existente);
                })
                .orElseGet(() -> cacheFipeRepository.save(new CacheFipe(chave, valorFipe, mesRef)));
    }

    private BigDecimal estimarValorReferenciaFallback(int anoModelo) {
        int anosDesde2010 = Math.max(1, anoModelo - 2010);
        return BigDecimal.valueOf(30_000L + (anosDesde2010 * 3_000L)).setScale(2, RoundingMode.HALF_UP);
    }
}
