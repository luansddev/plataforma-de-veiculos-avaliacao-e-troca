package br.edu.veiculos.model;

import br.edu.veiculos.enums.ClasseEstadoAvaliacao;
import br.edu.veiculos.enums.StatusAvaliacao;
import br.edu.veiculos.exception.RegraDeNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Avaliação completa de um {@link VeiculoUsuario} contendo o snapshot dos fatores,
 * checklist de estado, valor FIPE, custo de reparos e eventual ajuste pelo gestor (RN18 a RN24).
 *
 * <p>Mapeada para a tabela {@code avaliacoes} conforme a seção 7 da documentação.</p>
 */
@Entity
@Table(name = "avaliacoes")
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "veiculo_usuario_id", nullable = false)
    private VeiculoUsuario veiculoUsuario;

    @Column(name = "valor_fipe", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorFipe;

    @Column(name = "mes_referencia_fipe", nullable = false)
    private String mesReferenciaFipe;

    @Column(name = "nota_lataria_pintura", nullable = false)
    private int notaLatariaPintura;

    @Column(name = "nota_pneus_rodas", nullable = false)
    private int notaPneusRodas;

    @Column(name = "nota_motor_cambio", nullable = false)
    private int notaMotorCambio;

    @Column(name = "nota_interior", nullable = false)
    private int notaInterior;

    @Column(name = "nota_documentacao", nullable = false)
    private int notaDocumentacao;

    @Column(name = "checklist", columnDefinition = "TEXT", nullable = false)
    private String checklist;

    @Column(name = "pontuacao_estado", nullable = false)
    private int pontuacaoEstado;

    @Enumerated(EnumType.STRING)
    @Column(name = "classe_estado", nullable = false)
    private ClasseEstadoAvaliacao classeEstado;

    @Column(name = "km_avaliado", nullable = false)
    private int kmAvaliado;

    @Column(name = "fator_estado", nullable = false, precision = 6, scale = 4)
    private BigDecimal fatorEstado;

    @Column(name = "fator_km", nullable = false, precision = 6, scale = 4)
    private BigDecimal fatorKm;

    @Column(name = "custo_reparos", nullable = false, precision = 12, scale = 2)
    private BigDecimal custoReparos;

    @Column(name = "valor_calculado", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorCalculado;

    @Column(name = "valor_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorFinal;

    @Column(name = "ajuste_justificativa", columnDefinition = "TEXT")
    private String ajusteJustificativa;

    @Column(name = "ajustado_por")
    private String ajustadoPor;

    @Column(name = "ajustado_em")
    private LocalDateTime ajustadoEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusAvaliacao status;

    @Column(name = "valida_ate", nullable = false)
    private LocalDateTime validaAte;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    /** Construtor padrão exigido pelo JPA. */
    protected Avaliacao() {
    }

    public Avaliacao(VeiculoUsuario veiculoUsuario,
                     BigDecimal valorFipe,
                     String mesReferenciaFipe,
                     int notaLatariaPintura,
                     int notaPneusRodas,
                     int notaMotorCambio,
                     int notaInterior,
                     int notaDocumentacao,
                     int pontuacaoEstado,
                     ClasseEstadoAvaliacao classeEstado,
                     int kmAvaliado,
                     BigDecimal fatorEstado,
                     BigDecimal fatorKm,
                     BigDecimal custoReparos,
                     BigDecimal valorCalculado,
                     int validadeDias) {
        this.veiculoUsuario = Validacao.objetoObrigatorio(veiculoUsuario, "veículo do usuário");
        this.valorFipe = Validacao.preco(valorFipe);
        this.mesReferenciaFipe = Validacao.textoObrigatorio(mesReferenciaFipe, "mês de referência FIPE");
        this.notaLatariaPintura = notaLatariaPintura;
        this.notaPneusRodas = notaPneusRodas;
        this.notaMotorCambio = notaMotorCambio;
        this.notaInterior = notaInterior;
        this.notaDocumentacao = notaDocumentacao;
        this.checklist = String.format(
                "{\"latariaPintura\":%d,\"pneusRodas\":%d,\"motorCambio\":%d,\"interior\":%d,\"documentacao\":%d}",
                notaLatariaPintura, notaPneusRodas, notaMotorCambio, notaInterior, notaDocumentacao
        );
        this.pontuacaoEstado = pontuacaoEstado;
        this.classeEstado = Validacao.objetoObrigatorio(classeEstado, "classe do estado");
        this.kmAvaliado = Validacao.quilometragem(kmAvaliado);
        this.fatorEstado = Validacao.objetoObrigatorio(fatorEstado, "fator de estado");
        this.fatorKm = Validacao.objetoObrigatorio(fatorKm, "fator de quilometragem");
        this.custoReparos = Validacao.valorMonetarioNaoNegativo(custoReparos, "custo de reparos");
        this.valorCalculado = Validacao.valorMonetarioNaoNegativo(valorCalculado, "valor calculado");
        this.valorFinal = this.valorCalculado;
        this.status = StatusAvaliacao.VALIDA;
        LocalDateTime agora = LocalDateTime.now();
        this.validaAte = agora.plusDays(validadeDias > 0 ? validadeDias : 7);
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    @PrePersist
    protected void aoPersistir() {
        LocalDateTime agora = LocalDateTime.now();
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        this.atualizadoEm = agora;
    }

    @PreUpdate
    protected void aoAtualizar() {
        this.atualizadoEm = LocalDateTime.now();
    }

    /**
     * RN22: Verifica se a avaliação já ultrapassou a data de validade e, em caso positivo,
     * atualiza seu status para {@link StatusAvaliacao#EXPIRADA}.
     *
     * @return {@code true} se o status mudou para EXPIRADA nesta verificação.
     */
    public boolean verificarExpiracao(LocalDateTime instanteReferencia) {
        LocalDateTime ref = instanteReferencia != null ? instanteReferencia : LocalDateTime.now();
        if (this.status == StatusAvaliacao.VALIDA && ref.isAfter(this.validaAte)) {
            this.status = StatusAvaliacao.EXPIRADA;
            this.atualizadoEm = ref;
            return true;
        }
        return false;
    }

    /**
     * RN23: Permite ao gestor ajustar o valor final da avaliação em até o percentual máximo permitido
     * (padrão 10% para mais ou para menos sobre o {@code valorCalculado}), exigindo justificativa
     * e registrando quem ajustou e quando.
     */
    public void aplicarAjusteGestor(BigDecimal novoValorFinal,
                                    String justificativa,
                                    String gestorResponsavel,
                                    BigDecimal percentualMaximoAjuste) {
        if (novoValorFinal == null) {
            throw new RegraDeNegocioException("RN23", "O novo valor final do ajuste é obrigatório.");
        }
        if (justificativa == null || justificativa.isBlank()) {
            throw new RegraDeNegocioException("RN23",
                    "A justificativa é obrigatória para ajustar o valor da avaliação (RN23).");
        }
        String responsavel = (gestorResponsavel != null && !gestorResponsavel.isBlank())
                ? gestorResponsavel.trim()
                : "GESTOR";

        BigDecimal limitePercentual = (percentualMaximoAjuste != null && percentualMaximoAjuste.signum() > 0)
                ? percentualMaximoAjuste
                : new BigDecimal("0.10");

        BigDecimal valorArredondado = novoValorFinal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal margemMaxima = this.valorCalculado.multiply(limitePercentual).setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorMinimoPermitido = this.valorCalculado.subtract(margemMaxima).max(BigDecimal.ZERO);
        BigDecimal valorMaximoPermitido = this.valorCalculado.add(margemMaxima);

        if (valorArredondado.compareTo(valorMinimoPermitido) < 0
                || valorArredondado.compareTo(valorMaximoPermitido) > 0) {
            throw new RegraDeNegocioException("RN23",
                    String.format("O ajuste do gestor não pode ultrapassar 10%% do valor calculado (intervalo permitido: R$ %s a R$ %s).",
                            valorMinimoPermitido, valorMaximoPermitido));
        }

        this.valorFinal = valorArredondado;
        this.ajusteJustificativa = justificativa.trim();
        this.ajustadoPor = responsavel;
        LocalDateTime agora = LocalDateTime.now();
        this.ajustadoEm = agora;
        this.atualizadoEm = agora;
    }

    /** Permite definir uma data limite específica (útil para testes de expiração RN22). */
    public void definirValidaAte(LocalDateTime novaDataValidade) {
        this.validaAte = Validacao.objetoObrigatorio(novaDataValidade, "data de validade");
        this.atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public VeiculoUsuario getVeiculoUsuario() {
        return veiculoUsuario;
    }

    public BigDecimal getValorFipe() {
        return valorFipe;
    }

    public String getMesReferenciaFipe() {
        return mesReferenciaFipe;
    }

    public int getNotaLatariaPintura() {
        return notaLatariaPintura;
    }

    public int getNotaPneusRodas() {
        return notaPneusRodas;
    }

    public int getNotaMotorCambio() {
        return notaMotorCambio;
    }

    public int getNotaInterior() {
        return notaInterior;
    }

    public int getNotaDocumentacao() {
        return notaDocumentacao;
    }

    public String getChecklist() {
        return checklist;
    }

    public int getPontuacaoEstado() {
        return pontuacaoEstado;
    }

    public ClasseEstadoAvaliacao getClasseEstado() {
        return classeEstado;
    }

    public int getKmAvaliado() {
        return kmAvaliado;
    }

    public BigDecimal getFatorEstado() {
        return fatorEstado;
    }

    public BigDecimal getFatorKm() {
        return fatorKm;
    }

    public BigDecimal getCustoReparos() {
        return custoReparos;
    }

    public BigDecimal getValorCalculado() {
        return valorCalculado;
    }

    public BigDecimal getValorFinal() {
        return valorFinal;
    }

    public String getAjusteJustificativa() {
        return ajusteJustificativa;
    }

    public String getAjustadoPor() {
        return ajustadoPor;
    }

    public LocalDateTime getAjustadoEm() {
        return ajustadoEm;
    }

    public StatusAvaliacao getStatus() {
        return status;
    }

    public LocalDateTime getValidaAte() {
        return validaAte;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
