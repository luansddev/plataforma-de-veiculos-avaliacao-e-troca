package br.edu.veiculos.config;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Marca;
import br.edu.veiculos.model.Modelo;
import br.edu.veiculos.model.Peca;
import br.edu.veiculos.model.PlanoManutencao;
import br.edu.veiculos.model.TipoProblema;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.model.VeiculoCatalogo;
import br.edu.veiculos.repository.MarcaRepository;
import br.edu.veiculos.repository.ModeloRepository;
import br.edu.veiculos.repository.PecaRepository;
import br.edu.veiculos.repository.PlanoManutencaoRepository;
import br.edu.veiculos.repository.TipoProblemaRepository;
import br.edu.veiculos.repository.UsuarioRepository;
import br.edu.veiculos.repository.VeiculoCatalogoRepository;
import br.edu.veiculos.service.FipeService;
import br.edu.veiculos.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seed de dados de demonstração controlado pela flag {@code app.seed.enabled}.
 *
 * <p>Executa na inicialização apenas quando {@code app.seed.enabled=true} e é 100% idempotente
 * (não duplica registros caso já existam no banco).</p>
 */
@Component
@SuppressWarnings("null")
public class DataSeeder implements CommandLineRunner {

    private final boolean seedEnabled;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final MarcaRepository marcaRepository;
    private final ModeloRepository modeloRepository;
    private final VeiculoCatalogoRepository veiculoCatalogoRepository;
    private final TipoProblemaRepository tipoProblemaRepository;
    private final PecaRepository pecaRepository;
    private final PlanoManutencaoRepository planoManutencaoRepository;
    private final FipeService fipeService;

    public DataSeeder(@Value("${app.seed.enabled:false}") boolean seedEnabled,
                      UsuarioRepository usuarioRepository,
                      UsuarioService usuarioService,
                      MarcaRepository marcaRepository,
                      ModeloRepository modeloRepository,
                      VeiculoCatalogoRepository veiculoCatalogoRepository,
                      TipoProblemaRepository tipoProblemaRepository,
                      PecaRepository pecaRepository,
                      PlanoManutencaoRepository planoManutencaoRepository,
                      FipeService fipeService) {
        this.seedEnabled = seedEnabled;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.marcaRepository = marcaRepository;
        this.modeloRepository = modeloRepository;
        this.veiculoCatalogoRepository = veiculoCatalogoRepository;
        this.tipoProblemaRepository = tipoProblemaRepository;
        this.pecaRepository = pecaRepository;
        this.planoManutencaoRepository = planoManutencaoRepository;
        this.fipeService = fipeService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        executarSeed();
    }

    /**
     * Popula os dados de demonstração de forma idempotente.
     */
    @Transactional
    public void executarSeed() {
        // 1. Usuários de demonstração (GESTOR e USUARIO)
        garantirUsuario("Gestor da Plataforma", "gestor@veiculos.com", "Gestor@123", "(11) 98888-0001", PerfilUsuario.GESTOR);
        garantirUsuario("Usuário Demonstração", "usuario@veiculos.com", "Usuario@123", "(11) 97777-0002", PerfilUsuario.USUARIO);

        // 2. Marcas e modelos populares (com pressões de pneus e códigos FIPE)
        Marca toyota = garantirMarca("Toyota");
        Marca volkswagen = garantirMarca("Volkswagen");
        Marca chevrolet = garantirMarca("Chevrolet");
        Marca honda = garantirMarca("Honda");
        Marca fiat = garantirMarca("Fiat");
        Marca hyundai = garantirMarca("Hyundai");

        Modelo corolla = garantirModelo(toyota, "Corolla", "Sedã", 32.0, 30.0, "56", "5012");
        Modelo hilux = garantirModelo(toyota, "Hilux", "Picape", 35.0, 38.0, "56", "5044");
        Modelo polo = garantirModelo(volkswagen, "Polo", "Hatch", 31.0, 29.0, "59", "8123");
        Modelo tcross = garantirModelo(volkswagen, "T-Cross", "SUV", 32.0, 32.0, "59", "8510");
        Modelo onix = garantirModelo(chevrolet, "Onix", "Hatch", 32.0, 30.0, "23", "6201");
        Modelo tracker = garantirModelo(chevrolet, "Tracker", "SUV", 33.0, 33.0, "23", "9102");
        Modelo civic = garantirModelo(honda, "Civic", "Sedã", 32.0, 31.0, "34", "4108");
        Modelo hrv = garantirModelo(honda, "HR-V", "SUV", 32.0, 30.0, "34", "7110");
        Modelo strada = garantirModelo(fiat, "Strada", "Picape", 33.0, 36.0, "21", "5400");
        Modelo pulse = garantirModelo(fiat, "Pulse", "SUV", 32.0, 30.0, "21", "9320");
        Modelo hb20 = garantirModelo(hyundai, "HB20", "Hatch", 32.0, 30.0, "26", "6100");
        Modelo creta = garantirModelo(hyundai, "Creta", "SUV", 33.0, 33.0, "26", "7820");

        // 3. Cache FIPE para os modelos e anos de referência
        String refFipe = "novembro/2026";
        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2022, new BigDecimal("125000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Toyota", "Corolla", 2024, new BigDecimal("148000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Toyota", "Hilux", 2021, new BigDecimal("210000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Toyota", "Hilux", 2023, new BigDecimal("245000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Volkswagen", "Polo", 2021, new BigDecimal("72000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Volkswagen", "Polo", 2024, new BigDecimal("88000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Volkswagen", "T-Cross", 2022, new BigDecimal("118000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Volkswagen", "T-Cross", 2024, new BigDecimal("136000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Chevrolet", "Onix", 2020, new BigDecimal("64000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Chevrolet", "Onix", 2023, new BigDecimal("79000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Chevrolet", "Tracker", 2022, new BigDecimal("114000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Chevrolet", "Tracker", 2024, new BigDecimal("132000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Honda", "Civic", 2020, new BigDecimal("112000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Honda", "Civic", 2021, new BigDecimal("124000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Honda", "HR-V", 2021, new BigDecimal("116000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Honda", "HR-V", 2023, new BigDecimal("142000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Fiat", "Strada", 2022, new BigDecimal("95000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Fiat", "Strada", 2024, new BigDecimal("110000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Fiat", "Pulse", 2023, new BigDecimal("98000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Hyundai", "HB20", 2021, new BigDecimal("68000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Hyundai", "HB20", 2023, new BigDecimal("78000.00"), refFipe);
        fipeService.registrarOuAtualizarCache("Hyundai", "Creta", 2022, new BigDecimal("115000.00"), refFipe);

        // 4. 20 Veículos variados no catálogo (todos com status DISPONIVEL)
        garantirVeiculoCatalogo(corolla, 2021, 2022, "Prata", 38_000, "Flex", "Automático", new BigDecimal("124900.00"), "Toyota Corolla XEi 2.0 revisado na concessionária", null, "DEM1A01");
        garantirVeiculoCatalogo(corolla, 2023, 2024, "Branco", 14_500, "Híbrido", "CVT", new BigDecimal("149900.00"), "Corolla Altis Hybrid único dono", null, "DEM1A02");
        garantirVeiculoCatalogo(hilux, 2021, 2021, "Preto", 62_000, "Diesel", "Automático", new BigDecimal("209000.00"), "Hilux SRV 4x4 Turbo Diesel", null, "DEM1A03");
        garantirVeiculoCatalogo(hilux, 2023, 2023, "Branco", 28_000, "Diesel", "Automático", new BigDecimal("244000.00"), "Hilux SRX 4x4 impecável", null, "DEM1A04");
        garantirVeiculoCatalogo(polo, 2021, 2021, "Cinza", 45_000, "Flex", "Manual", new BigDecimal("71500.00"), "VW Polo 1.6 MSI econômico", null, "DEM1A05");
        garantirVeiculoCatalogo(polo, 2023, 2024, "Vermelho", 18_000, "Flex", "Automático", new BigDecimal("87900.00"), "VW Polo Highline TSI", null, "DEM1A06");
        garantirVeiculoCatalogo(tcross, 2022, 2022, "Azul", 34_000, "Flex", "Automático", new BigDecimal("117500.00"), "T-Cross Comfortline 200 TSI", null, "DEM1A07");
        garantirVeiculoCatalogo(tcross, 2024, 2024, "Branco", 9_800, "Flex", "Automático", new BigDecimal("135900.00"), "T-Cross Highline 250 TSI teto solar", null, "DEM1A08");
        garantirVeiculoCatalogo(onix, 2020, 2020, "Prata", 58_000, "Flex", "Manual", new BigDecimal("63500.00"), "Chevrolet Onix LT 1.0 completo", null, "DEM1A09");
        garantirVeiculoCatalogo(onix, 2022, 2023, "Preto", 26_000, "Flex", "Automático", new BigDecimal("78900.00"), "Onix Premier Turbo", null, "DEM1A10");
        garantirVeiculoCatalogo(tracker, 2022, 2022, "Cinza", 39_000, "Flex", "Automático", new BigDecimal("113900.00"), "Tracker LTZ Turbo", null, "DEM1A11");
        garantirVeiculoCatalogo(tracker, 2023, 2024, "Azul", 16_000, "Flex", "Automático", new BigDecimal("131500.00"), "Tracker Premier 1.2 Turbo", null, "DEM1A12");
        garantirVeiculoCatalogo(civic, 2019, 2020, "Preto", 64_000, "Flex", "CVT", new BigDecimal("111900.00"), "Honda Civic EXL 2.0 bancos em couro", null, "DEM1A13");
        garantirVeiculoCatalogo(civic, 2021, 2021, "Cinza", 41_000, "Gasolina", "CVT", new BigDecimal("123900.00"), "Honda Civic Touring 1.5 Turbo", null, "DEM1A14");
        garantirVeiculoCatalogo(hrv, 2021, 2021, "Prata", 49_000, "Flex", "CVT", new BigDecimal("115500.00"), "Honda HR-V EXL 1.8", null, "DEM1A15");
        garantirVeiculoCatalogo(hrv, 2023, 2023, "Branco", 21_000, "Flex", "CVT", new BigDecimal("141900.00"), "Novo HR-V Advance Turbo", null, "DEM1A16");
        garantirVeiculoCatalogo(strada, 2022, 2022, "Vermelho", 44_000, "Flex", "Manual", new BigDecimal("94500.00"), "Fiat Strada Volcano Cabine Dupla", null, "DEM1A17");
        garantirVeiculoCatalogo(pulse, 2022, 2023, "Cinza", 25_000, "Flex", "CVT", new BigDecimal("97900.00"), "Fiat Pulse Audace Turbo 200", null, "DEM1A18");
        garantirVeiculoCatalogo(hb20, 2021, 2021, "Branco", 51_000, "Flex", "Manual", new BigDecimal("67500.00"), "Hyundai HB20 Vision 1.0", null, "DEM1A19");
        garantirVeiculoCatalogo(creta, 2022, 2022, "Prata", 36_000, "Flex", "Automático", new BigDecimal("114900.00"), "Hyundai Creta Platinum 1.0 TGDI", null, "DEM1A20");

        // 5. 10 Tipos de Problema e 30 Peças (específicas e universais)
        TipoProblema tpFreio = garantirTipoProblema("Pastilha e disco de freio dianteiro", "Desgaste nas pastilhas ou empenamento dos discos de freio dianteiros", new BigDecimal("180.00"));
        TipoProblema tpAmortecedor = garantirTipoProblema("Amortecedor dianteiro", "Vazamento ou perda de ação nos amortecedores da suspensão dianteira", new BigDecimal("260.00"));
        TipoProblema tpEmbreagem = garantirTipoProblema("Kit de embreagem", "Patinação ou pedal duro no conjunto platô, disco e rolamento", new BigDecimal("450.00"));
        TipoProblema tpCorreia = garantirTipoProblema("Correia dentada e tensor", "Substituição preventiva ou ruído no conjunto de sincronismo", new BigDecimal("320.00"));
        TipoProblema tpBateria = garantirTipoProblema("Bateria automotiva 60Ah", "Dificuldade na partida a frio ou perda de carga elétrica", new BigDecimal("60.00"));
        TipoProblema tpPneus = garantirTipoProblema("Jogo de pneus desgastados", "Sulcos próximos ao TWI exigindo substituição do par", new BigDecimal("120.00"));
        TipoProblema tpIgnicao = garantirTipoProblema("Velas e bobina de ignição", "Falha de combustão, engasgos ou aumento de consumo", new BigDecimal("150.00"));
        TipoProblema tpArrefecimento = garantirTipoProblema("Bomba d'água e válvula termostática", "Superaquecimento ou vazamento no sistema de arrefecimento", new BigDecimal("280.00"));
        TipoProblema tpOleo = garantirTipoProblema("Vazamento ou troca de óleo e filtros", "Substituição do óleo sintético, filtro de óleo e anel de vedação", new BigDecimal("100.00"));
        TipoProblema tpArCondicionado = garantirTipoProblema("Filtro de cabine e higienização do A/C", "Baixa eficiência ou odor no sistema de climatização", new BigDecimal("90.00"));

        // 30 Peças (3 para cada um dos 10 tipos de problema, mesclando específicas e universais)
        // 1. Freio (3 peças)
        garantirPeca(tpFreio, corolla, "Jogo Pastilhas Cerâmica Corolla", "Fras-le", new BigDecimal("240.00"), 45_000, 5);
        garantirPeca(tpFreio, null, "Jogo Pastilhas Dianteiras Universal Premium", "Cobreq", new BigDecimal("180.00"), 35_000, 4);
        garantirPeca(tpFreio, null, "Kit Pastilha + Disco Ventilado Universal", "Fremax", new BigDecimal("490.00"), 70_000, 5);
        // 2. Amortecedor (3 peças)
        garantirPeca(tpAmortecedor, corolla, "Par Amortecedor Pressurizado Corolla", "Kayaba (KYB)", new BigDecimal("820.00"), 80_000, 5);
        garantirPeca(tpAmortecedor, null, "Par Amortecedor Turbogás Universal", "Cofap", new BigDecimal("680.00"), 65_000, 4);
        garantirPeca(tpAmortecedor, null, "Par Amortecedor OESpectrum Universal", "Monroe", new BigDecimal("740.00"), 75_000, 5);
        // 3. Embreagem (3 peças)
        garantirPeca(tpEmbreagem, onix, "Kit Embreagem Onix 1.0", "Luk", new BigDecimal("620.00"), 80_000, 5);
        garantirPeca(tpEmbreagem, polo, "Kit Embreagem Polo MSI", "Sachs", new BigDecimal("690.00"), 85_000, 5);
        garantirPeca(tpEmbreagem, null, "Kit Embreagem Revestimento Orgânico Universal", "Valeo", new BigDecimal("540.00"), 65_000, 4);
        // 4. Correia dentada (3 peças)
        garantirPeca(tpCorreia, onix, "Kit Correia Dentada + Tensor Onix", "Continental", new BigDecimal("360.00"), 60_000, 5);
        garantirPeca(tpCorreia, null, "Kit Correia Sincronizadora + Rolamento Universal", "Gates", new BigDecimal("310.00"), 55_000, 4);
        garantirPeca(tpCorreia, null, "Kit Correia High Tenacity Universal", "Dayco", new BigDecimal("280.00"), 50_000, 4);
        // 5. Bateria (3 peças universais)
        garantirPeca(tpBateria, null, "Bateria 60Ah Livre de Manutenção", "Moura", new BigDecimal("520.00"), 60_000, 5);
        garantirPeca(tpBateria, null, "Bateria 60Ah Super Free", "Heliar", new BigDecimal("510.00"), 60_000, 5);
        garantirPeca(tpBateria, null, "Bateria 60Ah Silver", "Bosch", new BigDecimal("460.00"), 50_000, 4);
        // 6. Pneus (3 peças)
        garantirPeca(tpPneus, corolla, "Par Pneus 205/55 R16 Primacy 4", "Michelin", new BigDecimal("1380.00"), 70_000, 5);
        garantirPeca(tpPneus, null, "Par Pneus Cinturato P7 Universal", "Pirelli", new BigDecimal("1180.00"), 55_000, 4);
        garantirPeca(tpPneus, null, "Par Pneus PowerContact 2 Universal", "Continental", new BigDecimal("1120.00"), 60_000, 5);
        // 7. Ignição (3 peças)
        garantirPeca(tpIgnicao, civic, "Jogo 4 Velas Iridium Civic", "NGK", new BigDecimal("340.00"), 80_000, 5);
        garantirPeca(tpIgnicao, null, "Jogo 4 Velas Dupla Platina Universal", "Bosch", new BigDecimal("260.00"), 60_000, 4);
        garantirPeca(tpIgnicao, null, "Jogo 4 Velas Standard Nickel Universal", "Denso", new BigDecimal("160.00"), 35_000, 3);
        // 8. Arrefecimento (3 peças)
        garantirPeca(tpArrefecimento, polo, "Bomba d'água Alumínio + Termostática Polo", "Urba", new BigDecimal("390.00"), 70_000, 5);
        garantirPeca(tpArrefecimento, null, "Kit Bomba d'água + Válvula Universal", "Schadek", new BigDecimal("350.00"), 65_000, 4);
        garantirPeca(tpArrefecimento, null, "Bomba d'água Reforçada Universal", "Indisa", new BigDecimal("290.00"), 55_000, 4);
        // 9. Óleo e filtros (3 peças universais)
        garantirPeca(tpOleo, null, "Kit 4L Óleo 5W30 100% Sintético + Filtro", "Mobil", new BigDecimal("240.00"), 10_000, 5);
        garantirPeca(tpOleo, null, "Kit 4L Óleo Magnatec 5W30 + Filtro", "Castrol", new BigDecimal("250.00"), 10_000, 5);
        garantirPeca(tpOleo, null, "Kit 4L Óleo Helix HX8 5W30 + Filtro", "Shell", new BigDecimal("215.00"), 10_000, 4);
        // 10. Ar-condicionado (3 peças universais)
        garantirPeca(tpArCondicionado, null, "Filtro de Cabine Carvão Ativado", "Mann-Filter", new BigDecimal("85.00"), 15_000, 5);
        garantirPeca(tpArCondicionado, null, "Filtro Antipólen Antibacteriano", "Tecfil", new BigDecimal("58.00"), 12_000, 4);
        garantirPeca(tpArCondicionado, null, "Filtro de Cabine Micromesh", "Mahle", new BigDecimal("72.00"), 15_000, 5);

        // 6. Planos de manutenção preventiva para os modelos principais
        List<Modelo> modelosPrincipais = List.of(
                corolla, hilux, polo, tcross, onix, tracker, civic, hrv, strada, pulse, hb20, creta
        );
        for (Modelo mod : modelosPrincipais) {
            garantirPlanoManutencao(mod, "Troca de óleo e filtro do motor", 10_000, 12, "Utilizar óleo 100% sintético conforme especificação do fabricante");
            garantirPlanoManutencao(mod, "Substituição dos filtros de ar e combustível", 20_000, 24, "Inspecionar corpo de borboleta e linha de combustível");
            garantirPlanoManutencao(mod, "Revisão do sistema de freios e fluido DOT 4", 30_000, 24, "Medir espessura das pastilhas e discos dianteiros/traseiros");
            garantirPlanoManutencao(mod, "Alinhamento, balanceamento e rodízio de pneus", 10_000, 6, "Calibrar pneus conforme pressão recomendada em PSI do modelo");
        }
    }

    private Usuario garantirUsuario(String nome, String email, String senha, String telefone, PerfilUsuario perfil) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    Usuario criado = usuarioService.cadastrar(nome, email, senha, telefone);
                    if (perfil == PerfilUsuario.GESTOR) {
                        criado = usuarioService.alterarPerfil(criado.getId(), PerfilUsuario.GESTOR);
                    }
                    return criado;
                });
    }

    private Marca garantirMarca(String nome) {
        return marcaRepository.findByNomeIgnoreCase(nome)
                .orElseGet(() -> marcaRepository.save(new Marca(nome)));
    }

    private Modelo garantirModelo(Marca marca,
                                  String nome,
                                  String categoria,
                                  double pressaoDianteiraPsi,
                                  double pressaoTraseiraPsi,
                                  String codigoFipeMarca,
                                  String codigoFipeModelo) {
        return modeloRepository.findByMarcaIdAndNomeIgnoreCase(marca.getId(), nome)
                .orElseGet(() -> modeloRepository.save(new Modelo(
                        marca, nome, categoria, pressaoDianteiraPsi, pressaoTraseiraPsi, codigoFipeMarca, codigoFipeModelo
                )));
    }

    private void garantirVeiculoCatalogo(Modelo modelo,
                                         int anoFab,
                                         int anoMod,
                                         String cor,
                                         int km,
                                         String combustivel,
                                         String cambio,
                                         BigDecimal preco,
                                         String descricao,
                                         String fotoUrl,
                                         String placa) {
        String placaNormalizada = VeiculoCatalogo.normalizarPlaca(placa);
        if (!veiculoCatalogoRepository.existsByPlaca(placaNormalizada)) {
            veiculoCatalogoRepository.save(new VeiculoCatalogo(
                    modelo, anoFab, anoMod, cor, km, combustivel, cambio, preco, descricao, fotoUrl, placaNormalizada
            ));
        }
    }

    private TipoProblema garantirTipoProblema(String nome, String descricao, BigDecimal maoDeObra) {
        return tipoProblemaRepository.findByNomeIgnoreCase(nome)
                .orElseGet(() -> tipoProblemaRepository.save(new TipoProblema(nome, descricao, maoDeObra)));
    }

    private void garantirPeca(TipoProblema tipoProblema,
                              Modelo modelo,
                              String nome,
                              String marcaPeca,
                              BigDecimal preco,
                              int vidaUtilKm,
                              int notaQualidade) {
        if (!pecaRepository.existsByTipoProblemaIdAndNomeIgnoreCaseAndMarcaPecaIgnoreCase(
                tipoProblema.getId(), nome, marcaPeca)) {
            pecaRepository.save(new Peca(tipoProblema, modelo, nome, marcaPeca, preco, vidaUtilKm, notaQualidade));
        }
    }

    private void garantirPlanoManutencao(Modelo modelo,
                                         String item,
                                         Integer intervaloKm,
                                         Integer intervaloMeses,
                                         String observacao) {
        if (!planoManutencaoRepository.existsByModeloIdAndItemIgnoreCase(modelo.getId(), item)) {
            planoManutencaoRepository.save(new PlanoManutencao(modelo, item, intervaloKm, intervaloMeses, observacao));
        }
    }
}
