package br.edu.veiculos.model;

import br.edu.veiculos.enums.StatusVeiculoUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;

import java.time.LocalDate;

/**
 * Carro que pertence a um {@link Usuario}: é o que aparece na "garagem" e, no futuro,
 * será avaliado para troca.
 *
 * <p>Relacionamentos: o veículo <b>pertence a um</b> usuário e <b>é de um</b> modelo.
 * Ambos são obrigatórios e imutáveis ({@code final}): um carro não troca de dono por esta classe.</p>
 *
 * <p>Regras aplicadas aqui: placa obrigatória (RN09 pede unicidade por usuário, verificada depois
 * por um serviço) e quilometragem que nunca diminui (RN14), garantida por
 * {@link #atualizarQuilometragem(int)}.</p>
 *
 * <p><b>Fica para depois:</b> a passagem de ATIVO para TROCADO, que faz parte da conclusão da troca (RN31).</p>
 */
public class VeiculoUsuario {

    private final Usuario proprietario;
    private final Modelo modelo;
    private final int anoModelo;
    private String cor;
    private int quilometragem;
    private String combustivel;
    private String cambio;
    private final String placa;
    private LocalDate dataUltimaCalibragem;
    private StatusVeiculoUsuario status;

    public VeiculoUsuario(Usuario proprietario,
                          Modelo modelo,
                          int anoModelo,
                          String cor,
                          int quilometragem,
                          String combustivel,
                          String cambio,
                          String placa) {
        this.proprietario = Validacao.objetoObrigatorio(proprietario, "proprietário");
        this.modelo = Validacao.objetoObrigatorio(modelo, "modelo");
        this.anoModelo = Validacao.anoModelo(anoModelo);
        this.cor = Validacao.textoObrigatorio(cor, "cor");
        this.quilometragem = Validacao.quilometragem(quilometragem);
        this.combustivel = Validacao.textoObrigatorio(combustivel, "combustível");
        this.cambio = Validacao.textoObrigatorio(cambio, "câmbio");
        this.placa = Validacao.placa(placa);
        this.dataUltimaCalibragem = null;
        this.status = StatusVeiculoUsuario.ATIVO;
    }

    public Usuario getProprietario() {
        return proprietario;
    }

    public Modelo getModelo() {
        return modelo;
    }

    public int getAnoModelo() {
        return anoModelo;
    }

    public String getCor() {
        return cor;
    }

    public int getQuilometragem() {
        return quilometragem;
    }

    public String getCombustivel() {
        return combustivel;
    }

    public String getCambio() {
        return cambio;
    }

    public String getPlaca() {
        return placa;
    }

    /** É {@code null} enquanto nenhuma calibragem tiver sido registrada. */
    public LocalDate getDataUltimaCalibragem() {
        return dataUltimaCalibragem;
    }

    public StatusVeiculoUsuario getStatus() {
        return status;
    }

    /**
     * RN14: a quilometragem nunca diminui. Não há um "setter" comum de quilometragem:
     * este método é o único caminho e compara o novo valor com o atual.
     * Informar o mesmo valor é aceito (o carro pode não ter rodado).
     */
    public void atualizarQuilometragem(int novaQuilometragem) {
        Validacao.quilometragem(novaQuilometragem);
        if (novaQuilometragem < this.quilometragem) {
            throw new DadoInvalidoException(
                    "A quilometragem não pode diminuir: atual " + this.quilometragem
                            + ", informada " + novaQuilometragem + ".");
        }
        this.quilometragem = novaQuilometragem;
    }

    public void alterarCor(String novaCor) {
        this.cor = Validacao.textoObrigatorio(novaCor, "cor");
    }

    public void registrarCalibragem(LocalDate data) {
        this.dataUltimaCalibragem = Validacao.objetoObrigatorio(data, "data da calibragem");
    }
}
