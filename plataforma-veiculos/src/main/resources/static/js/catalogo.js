/* AutoVibe | Catálogo público integrado com a API REST:
   - GET /catalogo (pagina, limite=12, marca, modelo, precoMin, precoMax, anoMin, anoMax, kmMax, combustivel, cambio, categoria, q, ordem)
   - GET /marcas e GET /marcas/:id/modelos (ou /modelos) */

const LIMITE_PAGINA = 12;
let paginaAtual = 1;
let totalPaginas = 1;
let marcasCarregadas = [];
let debounceBusca = null;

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
  a.querySelector(".carro-ficha").replaceChildren(
    ...[v.anoModelo, km(v.km), v.combustivel, v.cambio].map((t) =>
      Object.assign(document.createElement("span"), { textContent: t })
    )
  );
  anexarFoto(a.querySelector(".carro-foto"), v);
  a.querySelector(".carro-preco").textContent = brl(v.preco);
  return a;
}

function numero(id) {
  const campo = el(id);
  if (!campo || !campo.value.trim()) return null;
  const n = parseFloat(campo.value);
  return Number.isNaN(n) ? null : n;
}

function textoFiltro(id) {
  const campo = el(id);
  return campo && campo.value ? campo.value.trim() : "";
}

function normalizarOrdem(valor) {
  const map = {
    "menor-preco": "preco_asc",
    "maior-preco": "preco_desc",
    "menor-km": "km_asc",
    "recentes": ""
  };
  return map[valor] !== undefined ? map[valor] : (valor || "");
}

function renderizarLoading() {
  const grade = el("grade");
  const paginacao = el("paginacao");
  if (paginacao) paginacao.hidden = true;
  if (el("contagem")) el("contagem").innerHTML = "<span>Carregando catálogo...</span>";
  if (grade) {
    grade.innerHTML = `<div class="card vazio"><h2>Carregando veículos...</h2><p>Consultando o catálogo atualizado da plataforma.</p></div>`;
  }
}

function renderizarErro(mensagem) {
  const grade = el("grade");
  const paginacao = el("paginacao");
  if (paginacao) paginacao.hidden = true;
  if (el("contagem")) el("contagem").innerHTML = "<b>Erro ao carregar o catálogo</b>";
  if (grade) {
    grade.innerHTML = `<div class="card vazio"><h2>Não foi possível carregar os veículos</h2><p>${mensagem}</p><button class="btn btn-contorno btn-pequeno" type="button" id="erro-tentar">Tentar novamente</button></div>`;
    const btn = el("erro-tentar");
    if (btn) btn.addEventListener("click", () => carregarCatalogo(paginaAtual));
  }
}

function renderizarPaginacao() {
  const box = el("paginacao");
  if (!box) return;
  if (totalPaginas <= 1) {
    box.hidden = true;
    box.replaceChildren();
    return;
  }
  box.hidden = false;
  box.innerHTML = `
    <button type="button" class="btn btn-contorno btn-pequeno" id="pag-ant" ${paginaAtual <= 1 ? "disabled" : ""}>Anterior</button>
    <span>Página <b>${paginaAtual}</b> de <b>${totalPaginas}</b></span>
    <button type="button" class="btn btn-contorno btn-pequeno" id="pag-prox" ${paginaAtual >= totalPaginas ? "disabled" : ""}>Próxima</button>
  `;
  const ant = el("pag-ant");
  const prox = el("pag-prox");
  if (ant) ant.addEventListener("click", () => { if (paginaAtual > 1) carregarCatalogo(paginaAtual - 1); });
  if (prox) prox.addEventListener("click", () => { if (paginaAtual < totalPaginas) carregarCatalogo(paginaAtual + 1); });
}

async function carregarCatalogo(pagina = 1) {
  paginaAtual = pagina;
  renderizarLoading();

  const params = {
    pagina: paginaAtual,
    limite: LIMITE_PAGINA,
    marca: textoFiltro("f-marca"),
    modelo: textoFiltro("f-modelo"),
    categoria: textoFiltro("f-categoria"),
    precoMin: numero("f-preco-min"),
    precoMax: numero("f-preco-max"),
    anoMin: numero("f-ano-min"),
    anoMax: numero("f-ano-max"),
    kmMax: numero("f-km"),
    combustivel: textoFiltro("f-combustivel"),
    cambio: textoFiltro("f-cambio"),
    q: textoFiltro("busca"),
    ordem: normalizarOrdem(textoFiltro("ordem"))
  };

  try {
    const resposta = await AutoVibeAPI.get("/catalogo", params, { auth: false });
    const itensBrutos = Array.isArray(resposta) ? resposta : (resposta && Array.isArray(resposta.itens) ? resposta.itens : []);
    const lista = itensBrutos.map(AutoVibeAPI.normalizarVeiculoCatalogo).filter(Boolean);
    const total = (resposta && typeof resposta.total === "number") ? resposta.total : lista.length;
    totalPaginas = (resposta && typeof resposta.totalPaginas === "number") ? Math.max(1, resposta.totalPaginas) : 1;

    const grade = el("grade");
    grade.replaceChildren();

    if (!lista.length) {
      grade.innerHTML = `<div class="card vazio"><h2>Nenhum veículo encontrado</h2><p>Ajuste os filtros ou limpe a busca para ver todos os carros.</p><button class="btn btn-contorno btn-pequeno" type="button" id="vazio-limpar">Limpar filtros</button></div>`;
      const btnLimpar = el("vazio-limpar");
      if (btnLimpar) btnLimpar.addEventListener("click", limpar);
    } else {
      grade.append(...lista.map(cartaoCarro));
    }

    el("contagem").innerHTML = `<b>${total} ${total === 1 ? "veículo" : "veículos"}</b> ${total === 1 ? "encontrado" : "encontrados"}`;
    renderizarPaginacao();
  } catch (erro) {
    renderizarErro(erro.message || "Falha ao consultar a API do catálogo.");
  }
}

async function carregarMarcas() {
  const selectMarca = el("f-marca");
  if (!selectMarca) return;
  try {
    const lista = await AutoVibeAPI.get("/marcas", null, { auth: false });
    marcasCarregadas = Array.isArray(lista) ? lista.filter((m) => m.ativa !== false) : [];
    marcasCarregadas.sort((a, b) => String(a.nome).localeCompare(String(b.nome), "pt-BR"));
    selectMarca.innerHTML = `<option value="">Todas as marcas</option>` +
      marcasCarregadas.map((m) => `<option value="${m.nome}" data-id="${m.id}">${m.nome}</option>`).join("");
  } catch (e) {
    const marcasFallback = [...new Set(CATALOGO.map((v) => v.marca))].sort();
    selectMarca.innerHTML = `<option value="">Todas as marcas</option>` +
      marcasFallback.map((m) => `<option value="${m}">${m}</option>`).join("");
  }
}

async function preencherModelos() {
  const selectMarca = el("f-marca");
  const selectModelo = el("f-modelo");
  if (!selectModelo) return;

  const nomeMarca = selectMarca ? selectMarca.value : "";
  const marcaObj = marcasCarregadas.find((m) => m.nome === nomeMarca || String(m.id) === nomeMarca);

  try {
    const endpoint = marcaObj ? `/marcas/${marcaObj.id}/modelos` : "/modelos";
    const lista = await AutoVibeAPI.get(endpoint, null, { auth: false });
    const modelosAtivos = Array.isArray(lista) ? lista.filter((m) => m.ativo !== false) : [];
    const nomesUnicos = [...new Set(modelosAtivos.map((m) => m.nome))].sort((a, b) => a.localeCompare(b, "pt-BR"));
    selectModelo.innerHTML = `<option value="">Todos os modelos</option>` +
      nomesUnicos.map((nome) => `<option value="${nome}">${nome}</option>`).join("");
  } catch (e) {
    const modelosFallback = [...new Set(CATALOGO.filter((v) => !nomeMarca || v.marca === nomeMarca).map((v) => v.modelo))].sort();
    selectModelo.innerHTML = `<option value="">Todos os modelos</option>` +
      modelosFallback.map((m) => `<option value="${m}">${m}</option>`).join("");
  }
}

async function limpar() {
  el("filtros").reset();
  el("busca").value = "";
  await preencherModelos();
  await carregarCatalogo(1);
}

document.addEventListener("DOMContentLoaded", async () => {
  if (el("icone-busca")) el("icone-busca").innerHTML = icone("search", "currentColor", 18);

  await carregarMarcas();
  await preencherModelos();

  el("f-marca").addEventListener("change", async () => {
    await preencherModelos();
    carregarCatalogo(1);
  });

  el("filtros").addEventListener("submit", (e) => {
    e.preventDefault();
    carregarCatalogo(1);
  });

  el("limpar").addEventListener("click", (e) => {
    e.preventDefault();
    limpar();
  });

  ["ordem", "f-modelo", "f-categoria", "f-combustivel", "f-cambio"].forEach((id) => {
    if (el(id)) el(id).addEventListener("change", () => carregarCatalogo(1));
  });

  if (el("busca")) {
    el("busca").addEventListener("input", () => {
      clearTimeout(debounceBusca);
      debounceBusca = setTimeout(() => carregarCatalogo(1), 300);
    });
  }

  carregarCatalogo(1);
});
