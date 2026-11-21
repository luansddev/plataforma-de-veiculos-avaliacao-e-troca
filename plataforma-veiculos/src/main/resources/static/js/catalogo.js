/* AutoVibe | Catálogo: busca, filtros e ordenação sobre a lista de veículos. */

function cartaoCarro(v) {
  const reservado = v.status === "RESERVADO";
  const a = document.createElement("a");
  a.className = "card carro-card";
  a.href = `../publico/detalhe.html?id=${v.id}`;
  a.innerHTML = `
    <div class="carro-foto">${SVG_CARRO(132, 2.4)}<span class="foto-aviso">Foto ilustrativa</span>${BADGE(reservado ? "info" : "ok", reservado ? "Reservado" : "Disponível")}</div>
    <div class="carro-corpo">
      <span class="carro-nome"></span>
      <div class="carro-ficha"></div>
      <div class="carro-rodape"><span class="carro-preco"></span><span class="carro-ver">Ver detalhes</span></div>
    </div>`;
  a.querySelector(".carro-nome").textContent = `${v.marca} ${v.modelo}`;
  a.querySelector(".carro-ficha").replaceChildren(...[v.anoModelo, km(v.km), v.combustivel, v.cambio].map((t) => Object.assign(document.createElement("span"), { textContent: t })));
  anexarFoto(a.querySelector(".carro-foto"), v);
  a.querySelector(".carro-preco").textContent = brl(v.preco);
  return a;
}

function numero(id) { const n = parseFloat(el(id).value); return Number.isNaN(n) ? null : n; }

function filtrar() {
  const termo = el("busca").value.trim().toLowerCase();
  const marca = el("f-marca").value, modelo = el("f-modelo").value;
  const pMin = numero("f-preco-min"), pMax = numero("f-preco-max");
  const aMin = numero("f-ano-min"), aMax = numero("f-ano-max"), kmMax = numero("f-km");

  let lista = CATALOGO.filter((v) => v.status !== "VENDIDO" &&
    (!termo || `${v.marca} ${v.modelo} ${v.cor}`.toLowerCase().includes(termo)) &&
    (!marca || v.marca === marca) && (!modelo || v.modelo === modelo) &&
    (pMin === null || v.preco >= pMin) && (pMax === null || v.preco <= pMax) &&
    (aMin === null || v.anoModelo >= aMin) && (aMax === null || v.anoModelo <= aMax) &&
    (kmMax === null || v.km <= kmMax));

  const ordem = el("ordem").value;
  if (ordem === "menor-preco") lista.sort((a, b) => a.preco - b.preco);
  if (ordem === "maior-preco") lista.sort((a, b) => b.preco - a.preco);
  if (ordem === "menor-km") lista.sort((a, b) => a.km - b.km);
  if (ordem === "recentes") lista.sort((a, b) => a.id - b.id);

  const grade = el("grade");
  grade.replaceChildren();
  if (!lista.length) {
    grade.innerHTML = `<div class="card vazio"><h2>Nenhum veículo encontrado</h2><p>Ajuste os filtros ou limpe a busca para ver todos os carros.</p><button class="btn btn-contorno btn-pequeno" type="button" id="vazio-limpar">Limpar filtros</button></div>`;
    el("vazio-limpar").addEventListener("click", limpar);
  } else {
    grade.append(...lista.map(cartaoCarro));
  }
  el("contagem").innerHTML = `<b>${lista.length} ${lista.length === 1 ? "veículo" : "veículos"}</b> ${lista.length === 1 ? "encontrado" : "encontrados"}`;
}

function preencherModelos() {
  const marca = el("f-marca").value;
  const modelos = [...new Set(CATALOGO.filter((v) => !marca || v.marca === marca).map((v) => v.modelo))].sort();
  el("f-modelo").innerHTML = `<option value="">Todos os modelos</option>` + modelos.map((m) => `<option>${m}</option>`).join("");
}
function limpar() {
  el("filtros").reset();
  el("busca").value = "";
  preencherModelos();
  filtrar();
}

document.addEventListener("DOMContentLoaded", () => {
  el("icone-busca").innerHTML = icone("search", "currentColor", 18);
  const marcas = [...new Set(CATALOGO.map((v) => v.marca))].sort();
  el("f-marca").innerHTML = `<option value="">Todas as marcas</option>` + marcas.map((m) => `<option>${m}</option>`).join("");
  preencherModelos();
  el("f-marca").addEventListener("change", () => { preencherModelos(); filtrar(); });
  el("filtros").addEventListener("submit", (e) => { e.preventDefault(); filtrar(); });
  el("limpar").addEventListener("click", (e) => { e.preventDefault(); limpar(); });
  ["busca", "ordem", "f-modelo"].forEach((id) => el(id).addEventListener("input", filtrar));
  filtrar();
});
