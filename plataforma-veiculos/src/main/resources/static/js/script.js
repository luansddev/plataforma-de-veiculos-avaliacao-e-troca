/* AutoVibe | Tela Início */

const VEICULOS_DESTAQUE = [
  { id: 2, nome: "Chevrolet Onix LT 1.0",    ano: 2022, km: 31000, preco: 64900, foto: "../../static/img/veiculos/chevrolet-onix.jpg" },
  { id: 3, nome: "Hyundai HB20 Comfort 1.0", ano: 2021, km: 44000, preco: 52000, foto: "../../static/img/veiculos/hyundai-hb20.jpg" },
  { id: 4, nome: "Fiat Argo Drive 1.0",      ano: 2019, km: 58000, preco: 45000, foto: "../../static/img/veiculos/fiat-argo.jpg" },
  { id: 6, nome: "Renault Kwid Zen 1.0",     ano: 2020, km: 49000, preco: 43500, foto: "../../static/img/veiculos/renault-kwid.jpg" }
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
  valor.toLocaleString("pt-BR", { style: "currency", currency: "BRL", minimumFractionDigits: 0, maximumFractionDigits: 0 })
       .replace(/ /g, " ");

const formatarKm = (km) => `${km.toLocaleString("pt-BR")} km`;

function criarCartao(v) {
  const link = document.createElement("a");
  link.className = "card veiculo";
  link.href = `../publico/detalhe.html?id=${v.id}`;
  link.innerHTML = `
    <div class="veiculo-foto sem-foto">${ICONE_CARRO}<img alt="" loading="lazy"><span class="foto-aviso">Foto ilustrativa</span></div>
    <div class="veiculo-corpo">
      <div>
        <div class="veiculo-nome"></div>
        <div class="veiculo-ficha"></div>
      </div>
      <div class="veiculo-linha"><small>Preço</small><span class="veiculo-preco"></span></div>
      <span class="veiculo-ver" aria-hidden="true">Ver detalhes</span>
    </div>`;
  link.querySelector(".veiculo-nome").textContent = v.nome;
  link.querySelector(".veiculo-ficha").replaceChildren(...[v.ano, formatarKm(v.km)].map((t) => Object.assign(document.createElement("span"), { textContent: t })));
  link.querySelector(".veiculo-preco").textContent = formatarPreco(v.preco);
  const caixa = link.querySelector(".veiculo-foto"), img = caixa.querySelector("img");
  img.alt = `${v.nome}, foto ilustrativa`;
  img.addEventListener("load", () => caixa.classList.remove("sem-foto"));
  /* Capa: foto enviada pelo gestor, senão <modelo>/1.jpg, senão <modelo>.jpg */
  let enviada = null;
  try { const t = JSON.parse(localStorage.getItem("autovibe.fotos") || "{}"); enviada = t[v.id] && t[v.id][0]; } catch (e) { /* sem fotos enviadas */ }
  const candidatas = enviada ? [enviada] : [v.foto.replace(".jpg", "/1.jpg"), v.foto];
  img.addEventListener("error", () => { candidatas.shift(); if (candidatas.length) img.src = candidatas[0]; else img.remove(); });
  img.src = candidatas[0];
  return link;
}

function renderizarDestaques() {
  const area = document.getElementById("veiculos");
  if (!area) return;
  area.replaceChildren(...VEICULOS_DESTAQUE.map(criarCartao));
}

function atualizarAno() {
  const ano = document.getElementById("ano");
  if (ano) ano.textContent = new Date().getFullYear();
}

document.addEventListener("DOMContentLoaded", () => {
  renderizarDestaques();
  atualizarAno();
});
