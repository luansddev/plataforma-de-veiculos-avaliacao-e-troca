package br.edu.veiculos.app;

import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.model.VeiculoUsuario;

import java.math.BigDecimal;
import java.time.Year;

/**
 * Demonstração rápida da etapa 1: cria alguns objetos do domínio e mostra uma regra sendo recusada.
 *
 * <p>Toda a saída de console fica aqui, nunca nas entidades do domínio. Não é o sistema final:
 * a interface (API e telas) virá em etapas futuras.</p>
 */
public class Aplicacao {

    public static void main(String[] args) {
        int anoAtual = Year.now().getValue();

        Usuario ana = new Usuario("Ana Souza", "ana@exemplo.com", "senha1234");
        Marca marca = new Marca("Toyota");
        Modelo modelo = new Modelo(marca, "Corolla", "Sedã", 32, 30, "26", "1234");

        VeiculoCatalogo anuncio = new VeiculoCatalogo(
                modelo, anoAtual - 2, anoAtual - 1, "Prata", 30_000, "Flex", "Automático",
                new BigDecimal("98500.00"), "Único dono, revisões em dia.", null, "abc1d23");

        VeiculoUsuario carroDaAna = new VeiculoUsuario(
                ana, modelo, anoAtual - 6, "Preto", 72_000, "Flex", "Manual", "xyz9k87");

        System.out.println("Usuário: " + ana.getNome() + " (" + ana.getPerfil() + ")");
        System.out.println("Catálogo: " + anuncio.getModelo().getMarca().getNome() + " "
                + anuncio.getModelo().getNome() + ", placa " + anuncio.getPlaca()
                + ", R$ " + anuncio.getPreco() + ", status " + anuncio.getStatus());
        System.out.println("Garagem de " + carroDaAna.getProprietario().getNome() + ": "
                + carroDaAna.getModelo().getNome() + ", " + carroDaAna.getQuilometragem() + " km");

        try {
            carroDaAna.atualizarQuilometragem(10_000);
        } catch (DadoInvalidoException e) {
            System.out.println("Regra RN14 aplicada: " + e.getMessage());
        }
    }
}
