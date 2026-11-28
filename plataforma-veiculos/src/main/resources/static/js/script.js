/* AutoVibe | Tela Início integrada com GET /catalogo */

const VEICULOS_DESTAQUE = [
  { id: 2, marca: "Chevrolet", modelo: "Onix LT 1.0",    anoModelo: 2022, km: 31000, preco: 64900, foto: "../../static/img/veiculos/chevrolet-onix.jpg" },
  { id: 3, marca: "Hyundai",   modelo: "HB20 Comfort 1.0", anoModelo: 2021, km: 44000, preco: 52000, foto: "../../static/img/veiculos/hyundai-hb20.jpg" },
  { id: 4, marca: "Fiat",      modelo: "Argo Drive 1.0",      anoModelo: 2019, km: 58000, preco: 45000, foto: "../../static/img/veiculos/fiat-argo.jpg" },
  { id: 6, marca: "Renault",   modelo: "Kwid Zen 1.0",     anoModelo: 2020, km: 49000, preco: 43500, foto: "../../static/img/veiculos/renault-kwid.jpg" }
];

const ICONE_CARRO = `
  <svg width="120" height="45" viewBox="0 0 240 90" fill="none" stroke="#C9A24B"
       stroke-width="3" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">
    <path d="M14 64 L18 50 Q22 42 34 40 L70 36 Q84 18 106 16 L146 16 Q168 18 182 36 L210 42 Q226 46 228 60 L228 64 L210 64 M182 64 L70 64 M42 64 L14 64"/>
    <circle cx="56" cy="66" r="14"/>
    <circle cx="196" cy="66" r="14"/>
    <path d="M84 36 L96 22 L142 22 L158 36 Z"/>
  </svg>`;

const formatarPreco = (valor) =>
  Number(valor || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL", minimumFractionDigits: 0, maximumFractionDigits: 0 })
       .replace(/\u00a0/g, " ");

const formatarKm = (valorKm) => `${Number(valorKm || 0).toLocaleString("pt-BR")} km`;

function criarCartao(v) {
  const nome = v.nome || `${v.marca} ${v.modelo}`;
  const ano = v.anoModelo || v.ano;
  const link = document.createElement("a");
  link.className = "card veiculo";
  link.href = `../publico/detalhe.html?id=${v.id}`;
  link.innerHTML = `
    <div class="veiculo-foto sem-foto">${ICONE_CARRO}<span class="foto-aviso">Foto ilustrativa</span></div>
    <div class="veiculo-corpo">
      <div>
        <div class="veiculo-nome"></div>
        <div class="veiculo-ficha"></div>
      </div>
      <div class="veiculo-linha"><small>Preço</small><span class="veiculo-preco"></span></div>
      <span class="veiculo-ver" aria-hidden="true">Ver detalhes</span>
    </div>`;
  link.querySelector(".veiculo-nome").textContent = nome;
  link.querySelector(".veiculo-ficha").replaceChildren(...[ano, formatarKm(v.km)].map((t) => Object.assign(document.createElement("span"), { textContent: t })));
  link.querySelector(".veiculo-preco").textContent = formatarPreco(v.preco);

  const caixa = link.querySelector(".veiculo-foto");
  if (typeof anexarFoto === "function") {
    anexarFoto(caixa, v);
  }
  return link;
}

async function renderizarDestaques() {
  const area = document.getElementById("veiculos");
  if (!area) return;

  if (window.AutoVibeAPI) {
    try {
      const pagina = await AutoVibeAPI.get("/catalogo", { pagina: 1, limite: 4 }, { auth: false });
      const itens = (pagina && Array.isArray(pagina.itens) ? pagina.itens : [])
        .map(AutoVibeAPI.normalizarVeiculoCatalogo)
        .filter(Boolean);
      if (itens.length > 0) {
        area.replaceChildren(...itens.slice(0, 4).map(criarCartao));
        return;
      }
    } catch (e) { /* fallback para destaques locais se offline */ }
  }

  area.replaceChildren(...VEICULOS_DESTAQUE.map(criarCartao));
}

function atualizarTopoHome() {
  if (!window.AutoVibeAPI) return;
  const token = AutoVibeAPI.obterToken();
  const sessao = AutoVibeAPI.obterUsuarioSessao();
  const acoes = document.querySelector("header.topo .acoes");
  if (!acoes || !token || !sessao) return;
  const destino = sessao.perfil === "GESTOR" ? "../gestor/painel.html" : "../usuario/garagem.html";
  const rotulo = sessao.perfil === "GESTOR" ? "Painel do gestor" : "Minha garagem";
  acoes.innerHTML = `<a class="link-entrar" href="${destino}">${rotulo}</a><button type="button" class="btn btn-contorno btn-sm" id="btn-sair-home">Sair</button>`;
  const btn = document.getElementById("btn-sair-home");
  if (btn) {
    btn.addEventListener("click", () => {
      AutoVibeAPI.limparSessao();
      window.location.reload();
    });
  }
}

function atualizarAno() {
  const ano = document.getElementById("ano");
  if (ano) ano.textContent = new Date().getFullYear();
}

document.addEventListener("DOMContentLoaded", () => {
  atualizarTopoHome();
  renderizarDestaques();
  atualizarAno();
});
