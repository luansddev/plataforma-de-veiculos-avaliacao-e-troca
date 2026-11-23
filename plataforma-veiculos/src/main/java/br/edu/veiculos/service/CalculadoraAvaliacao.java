package br.edu.veiculos.service;

import br.edu.veiculos.enums.ClasseEstadoAvaliacao;
import br.edu.veiculos.exception.DadoInvalidoException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Função pura de cálculo da Avaliação de Veículos conforme a Seção 6 da documentação (RN20 e RN21).
 *
 * <p>Fórmula principal:</p>
 * <pre>
 * V = min(V_FIPE, max(0, V_FIPE * F_estado * F_km - C_reparos))
 * </pre>
 */
@SuppressWarnings("null")
public final class CalculadoraAvaliacao {

    public record ChecklistEstado(
            int latariaPintura,
            int pneusRodas,
            int motorCambio,
            int interior,
            int documentacao
    ) {
        public ChecklistEstado {
            validarNotaItem(latariaPintura, "lataria e pintura");
            validarNotaItem(pneusRodas, "pneus e rodas");
            validarNotaItem(motorCambio, "motor e câmbio");
            validarNotaItem(interior, "interior");
            validarNotaItem(documentacao, "documentação");
        }

        public int pontuacaoTotal() {
            return latariaPintura + pneusRodas + motorCambio + interior + documentacao;
        }

        /**
         * Cria um checklist válido a partir de uma pontuação total desejada (0 a 15),
         * útil para simulações e testes diretos com a pontuação consolidada.
         */
        public static ChecklistEstado comPontuacaoTotal(int pontuacaoTotal) {
            if (pontuacaoTotal < 0 || pontuacaoTotal > 15) {
                throw new DadoInvalidoException("A pontuação do checklist deve estar entre 0 e 15.");
            }
            int restante = pontuacaoTotal;
            int n1 = Math.min(3, restante);
            restante -= n1;
            int n2 = Math.min(3, restante);
            restante -= n2;
            int n3 = Math.min(3, restante);
            restante -= n3;
            int n4 = Math.min(3, restante);
            restante -= n4;
            int n5 = Math.min(3, restante);
            return new ChecklistEstado(n1, n2, n3, n4, n5);
        }

        private static void validarNotaItem(int nota, String nomeItem) {
            if (nota < 0 || nota > 3) {
                throw new DadoInvalidoException(
                        "A nota do item '" + nomeItem + "' do checklist deve estar entre 0 e 3.");
            }
        }
    }

    public record ParametrosCalculo(
            BigDecimal fatorEstadoExcelente,
            BigDecimal fatorEstadoBom,
            BigDecimal fatorEstadoRegular,
            BigDecimal fatorEstadoRuim,
            int kmEsperadoPorAno,
            BigDecimal perdaPorMilKmExcedente,
            BigDecimal perdaMaximaKm,
            BigDecimal ganhoPorMilKmAbaixo,
            BigDecimal ganhoMaximoKm
    ) {
        public static ParametrosCalculo padrao() {
            return new ParametrosCalculo(
                    new BigDecimal("1.00"),
                    new BigDecimal("0.95"),
                    new BigDecimal("0.88"),
                    new BigDecimal("0.78"),
                    12_000,
                    new BigDecimal("0.005"),
                    new BigDecimal("0.15"),
                    new BigDecimal("0.003"),
                    new BigDecimal("0.05")
            );
        }
    }

    public record ResultadoCalculoAvaliacao(
            BigDecimal valorFipe,
            int pontuacaoEstado,
            ClasseEstadoAvaliacao classeEstado,
            BigDecimal fatorEstado,
            int idadeAnos,
            int kmEsperado,
            int kmAvaliado,
            BigDecimal deltaMilharesKm,
            BigDecimal fatorKm,
            BigDecimal valorAntesReparos,
            BigDecimal custoReparos,
            BigDecimal valorAvaliado
    ) {
    }

    private CalculadoraAvaliacao() {
    }

    /**
     * Calcula o valor avaliado e todo o detalhamento como uma função pura usando os parâmetros padrão.
     */
    public static ResultadoCalculoAvaliacao calcular(BigDecimal valorFipe,
                                                     ChecklistEstado checklist,
                                                     int anoModelo,
                                                     int anoReferencia,
                                                     int quilometragem,
                                                     BigDecimal custoReparos) {
        return calcular(valorFipe, checklist, anoModelo, anoReferencia, quilometragem, custoReparos, ParametrosCalculo.padrao());
    }

    /**
     * Sobrecarga pura que recebe a pontuação total do checklist (0 a 15) diretamente.
     */
    public static ResultadoCalculoAvaliacao calcular(BigDecimal valorFipe,
                                                     int pontuacaoChecklist,
                                                     int anoModelo,
                                                     int anoReferencia,
                                                     int quilometragem,
                                                     BigDecimal custoReparos) {
        return calcular(
                valorFipe,
                ChecklistEstado.comPontuacaoTotal(pontuacaoChecklist),
                anoModelo,
                anoReferencia,
                quilometragem,
                custoReparos,
                ParametrosCalculo.padrao()
        );
    }

    /**
     * Calcula o valor avaliado e o detalhamento completo a partir de todos os dados e parâmetros configuráveis.
     */
    public static ResultadoCalculoAvaliacao calcular(BigDecimal valorFipe,
                                                     ChecklistEstado checklist,
                                                     int anoModelo,
                                                     int anoReferencia,
                                                     int quilometragem,
                                                     BigDecimal custoReparos,
                                                     ParametrosCalculo parametros) {
        if (valorFipe == null || valorFipe.signum() <= 0) {
            throw new DadoInvalidoException("O valor FIPE deve ser maior que zero.");
        }
        if (checklist == null) {
            throw new DadoInvalidoException("O checklist de estado é obrigatório.");
        }
        if (quilometragem < 0) {
            throw new DadoInvalidoException("A quilometragem não pode ser negativa.");
        }
        if (custoReparos == null || custoReparos.signum() < 0) {
            throw new DadoInvalidoException("O custo dos reparos não pode ser negativo.");
        }

        ParametrosCalculo params = parametros != null ? parametros : ParametrosCalculo.padrao();
        BigDecimal fipeFormatado = valorFipe.setScale(2, RoundingMode.HALF_UP);
        BigDecimal reparosFormatado = custoReparos.setScale(2, RoundingMode.HALF_UP);

        // 1. Checklist de estado (0 a 15 pontos)
        int pontuacao = checklist.pontuacaoTotal();
        ClasseEstadoAvaliacao classeEstado = determinarClasseEstado(pontuacao);
        BigDecimal fatorEstado = determinarFatorEstado(classeEstado, params);

        // 2. Idade, quilometragem esperada e F_km
        int idade = Math.max(1, anoReferencia - anoModelo);
        int kmEsperado = idade * params.kmEsperadoPorAno();
        BigDecimal delta = BigDecimal.valueOf(quilometragem - kmEsperado)
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);

        BigDecimal fatorKm;
        if (delta.signum() > 0) {
            BigDecimal perda = params.perdaPorMilKmExcedente()
                    .multiply(delta)
                    .min(params.perdaMaximaKm());
            fatorKm = BigDecimal.ONE.subtract(perda).setScale(4, RoundingMode.HALF_UP);
        } else {
            BigDecimal ganho = params.ganhoPorMilKmAbaixo()
                    .multiply(delta.abs())
                    .min(params.ganhoMaximoKm());
            fatorKm = BigDecimal.ONE.add(ganho).setScale(4, RoundingMode.HALF_UP);
        }

        // 3. Valor antes dos reparos = V_FIPE * F_estado * F_km
        BigDecimal valorAntesReparos = fipeFormatado
                .multiply(fatorEstado)
                .multiply(fatorKm)
                .setScale(2, RoundingMode.HALF_UP);

        // 4. V = min(V_FIPE, max(0, valorAntesReparos - C_reparos)) (RN20 e RN21)
        BigDecimal aposReparos = valorAntesReparos.subtract(reparosFormatado);
        BigDecimal limitadoMinimoZero = aposReparos.max(new BigDecimal("0.00"));
        BigDecimal valorAvaliado = limitadoMinimoZero.min(fipeFormatado).setScale(2, RoundingMode.HALF_UP);

        return new ResultadoCalculoAvaliacao(
                fipeFormatado,
                pontuacao,
                classeEstado,
                fatorEstado,
                idade,
                kmEsperado,
                quilometragem,
                delta.stripTrailingZeros(),
                fatorKm,
                valorAntesReparos,
                reparosFormatado,
                valorAvaliado
        );
    }

    public static ClasseEstadoAvaliacao determinarClasseEstado(int pontuacao) {
        if (pontuacao < 0 || pontuacao > 15) {
            throw new DadoInvalidoException("A pontuação do checklist deve estar entre 0 e 15.");
        }
        if (pontuacao >= 13) {
            return ClasseEstadoAvaliacao.EXCELENTE;
        }
        if (pontuacao >= 10) {
            return ClasseEstadoAvaliacao.BOM;
        }
        if (pontuacao >= 6) {
            return ClasseEstadoAvaliacao.REGULAR;
        }
        return ClasseEstadoAvaliacao.RUIM;
    }

    public static BigDecimal determinarFatorEstado(ClasseEstadoAvaliacao classe, ParametrosCalculo params) {
        return switch (classe) {
            case EXCELENTE -> params.fatorEstadoExcelente();
            case BOM -> params.fatorEstadoBom();
            case REGULAR -> params.fatorEstadoRegular();
            case RUIM -> params.fatorEstadoRuim();
        };
    }
}
