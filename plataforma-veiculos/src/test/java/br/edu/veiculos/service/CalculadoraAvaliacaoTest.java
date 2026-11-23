package br.edu.veiculos.service;

import br.edu.veiculos.enums.ClasseEstadoAvaliacao;
import br.edu.veiculos.exception.DadoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SuppressWarnings("null")
class CalculadoraAvaliacaoTest {

    @Test
    @DisplayName("Seção 6 (Obrigatório): Reproduz exatamente o exemplo numérico oficial (FIPE 60.000, ano 2020 em 2026, 90.000 km, checklist 11 pts, reparo 800 -> R$ 51.070,00)")
    void reproduzExemploNumericoOficialDaSecao6() {
        // Checklist com soma 11 pontos (ex.: 2 + 2 + 3 + 2 + 2 = 11 -> BOM -> F_estado = 0,95)
        CalculadoraAvaliacao.ChecklistEstado checklist = new CalculadoraAvaliacao.ChecklistEstado(2, 2, 3, 2, 2);

        CalculadoraAvaliacao.ResultadoCalculoAvaliacao resultado = CalculadoraAvaliacao.calcular(
                new BigDecimal("60000.00"),
                checklist,
                2020,
                2026,
                90_000,
                new BigDecimal("800.00")
        );

        assertEquals(6, resultado.idadeAnos());
        assertEquals(72_000, resultado.kmEsperado());
        assertEquals(0, new BigDecimal("18").compareTo(resultado.deltaMilharesKm()));
        assertEquals(new BigDecimal("0.9100"), resultado.fatorKm());
        assertEquals(11, resultado.pontuacaoEstado());
        assertEquals(ClasseEstadoAvaliacao.BOM, resultado.classeEstado());
        assertEquals(new BigDecimal("0.95"), resultado.fatorEstado());
        assertEquals(new BigDecimal("51870.00"), resultado.valorAntesReparos());
        assertEquals(new BigDecimal("51070.00"), resultado.valorAvaliado());
    }

    @Test
    @DisplayName("RN20 e RN21: Limita ganho de baixa km a 5%, perda de alta km a 15%, teto igual ao valor FIPE e piso igual a zero")
    void respeitaLimitesDeFatorKmTetoFipeEPisoZero() {
        // 1. Carro EXCELENTE (15 pts -> F_estado = 1.00) e baixíssima km (ganho de F_km até 1.05), sem reparos:
        // V_FIPE * 1.00 * 1.05 daria 63.000, mas RN21 limita o máximo ao próprio valor FIPE (60.000)
        CalculadoraAvaliacao.ResultadoCalculoAvaliacao noTeto = CalculadoraAvaliacao.calcular(
                new BigDecimal("60000.00"),
                15,
                2020,
                2026,
                10_000,
                BigDecimal.ZERO
        );
        assertEquals(ClasseEstadoAvaliacao.EXCELENTE, noTeto.classeEstado());
        assertEquals(new BigDecimal("1.0500"), noTeto.fatorKm());
        assertEquals(new BigDecimal("60000.00"), noTeto.valorAvaliado());

        // 2. Carro RUIM (3 pts -> F_estado = 0.78), altíssima km (perda máxima 15% -> F_km = 0.85) e reparos superiores ao valor do carro -> piso 0.00
        CalculadoraAvaliacao.ResultadoCalculoAvaliacao noPiso = CalculadoraAvaliacao.calcular(
                new BigDecimal("20000.00"),
                3,
                2015,
                2026,
                400_000,
                new BigDecimal("50000.00")
        );
        assertEquals(ClasseEstadoAvaliacao.RUIM, noPiso.classeEstado());
        assertEquals(new BigDecimal("0.8500"), noPiso.fatorKm());
        assertEquals(new BigDecimal("0.00"), noPiso.valorAvaliado());
    }

    @Test
    @DisplayName("Valida notas individuais do checklist entre 0 e 3")
    void rejeitaNotasDoChecklistForaDoIntervalo() {
        assertThrows(DadoInvalidoException.class,
                () -> new CalculadoraAvaliacao.ChecklistEstado(4, 2, 2, 2, 2));
        assertThrows(DadoInvalidoException.class,
                () -> new CalculadoraAvaliacao.ChecklistEstado(-1, 2, 2, 2, 2));
    }
}
