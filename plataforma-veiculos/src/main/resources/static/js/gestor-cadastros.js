/* AutoVibe | Cadastros-base do gestor integrados com a API REST:
   - CRUD /marcas e /modelos (DELETE realiza inativação lógica RN07)
   - CRUD /tipos-problema e /pecas (DELETE realiza inativação lógica)
   - CRUD /planos-manutencao */

let marcasLista = [];
let modelosLista = [];
let marcaSelId = null;

let tiposProblemaLista = [];
let pecasLista = [];
let tipoProbSelId = null;

let planosLista = [];

const erroEm = (id, msg) => {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
};

const toast = (m, erro = false) => {
  const t = el("toast");
  if (!t) return;
  t.textContent = m;
  t.className = erro ? "alerta-form visivel toast" : "alerta-sucesso toast";
  t.hidden = false;
  clearTimeout(toast.t);
  toast.t = setTimeout(() => (t.hidden = true), 3800);
};

function trocarAbaCad(aba) {
  document.querySelectorAll("#abas-cad .aba").forEach((b) =>
    b.setAttribute("aria-selected", String(b.dataset.aba === aba))
  );
  el("sec-marcas-modelos").hidden = aba !== "marcas-modelos";
  el("sec-problemas-pecas").hidden = aba !== "problemas-pecas";
  el("sec-planos").hidden = aba !== "planos";
}

document.getElementById("abas-cad").addEventListener("click", (e) => {
  const b = e.target.closest(".aba");
  if (b) trocarAbaCad(b.dataset.aba);
});

// ============================================================================
// 1. MARCAS E MODELOS (/marcas e /modelos)
// ============================================================================

async function carregarMarcasEModelos() {
  try {
    const [mResp, modResp] = await Promise.all([
      AutoVibeAPI.get("/marcas"),
      AutoVibeAPI.get("/modelos")
    ]);
    marcasLista = (Array.isArray(mResp) ? mResp : []).filter((m) => m.ativa !== false);
    modelosLista = (Array.isArray(modResp) ? modResp : []).filter((m) => m.ativo !== false);
    if (!marcasLista.some((m) => m.id === marcaSelId)) {
      marcaSelId = marcasLista[0] ? marcasLista[0].id : null;
    }
    desenharMarcasEModelos();
    popularSelectsModelos();
  } catch (e) {
    toast(e.message || "Erro ao carregar marcas e modelos.", true);
  }
}

function popularSelectsModelos() {
  const opcoes = modelosLista
    .slice()
    .sort((a, b) => `${a.marcaNome} ${a.nome}`.localeCompare(`${b.marcaNome} ${b.nome}`, "pt-BR"))
    .map((m) => `<option value="${m.id}">${m.marcaNome} ${m.nome}</option>`)
    .join("");
  if (el("pc-modelo")) {
    el("pc-modelo").innerHTML = `<option value="">Universal (todos os modelos)</option>` + opcoes;
  }
  if (el("pl-modelo")) {
    const atual = el("pl-modelo").value;
    el("pl-modelo").innerHTML = opcoes;
    if (atual && modelosLista.some((m) => String(m.id) === atual)) {
      el("pl-modelo").value = atual;
    }
  }
}

function desenharMarcasEModelos() {
  const ulMarcas = el("marcas");
  const ulModelos = el("modelos");
  ulMarcas.replaceChildren();
  ulModelos.replaceChildren();

  marcasLista.forEach((m) => {
    const qtd = modelosLista.filter((mo) => mo.marcaId === m.id).length;
    const li = document.createElement("li");
    li.className = m.id === marcaSelId ? "ativo" : "";
    li.innerHTML = `<button type="button" class="sel"></button><span class="qtd">${qtd}</span><button type="button" class="link-acao" data-ed>Editar</button><button type="button" class="link-acao link-perigo" data-ex>Inativar</button>`;
    li.querySelector(".sel").textContent = m.nome;
    li.querySelector(".sel").onclick = () => {
      marcaSelId = m.id;
      desenharMarcasEModelos();
    };
    li.querySelector("[data-ed]").onclick = async () => {
      const novoNome = prompt("Novo nome para a marca:", m.nome);
      if (!novoNome || !novoNome.trim() || novoNome.trim() === m.nome) return;
      try {
        await AutoVibeAPI.patch(`/marcas/${m.id}`, { nome: novoNome.trim() });
        toast("Marca atualizada.");
        await carregarMarcasEModelos();
      } catch (err) {
        toast(err.message || "Erro ao editar marca.", true);
      }
    };
    li.querySelector("[data-ex]").onclick = async () => {
      if (!confirm(`Inativar/excluir a marca ${m.nome} (RN07)?`)) return;
      try {
        await AutoVibeAPI.delete(`/marcas/${m.id}`);
        toast(`Marca ${m.nome} inativada com sucesso (RN07).`);
        await carregarMarcasEModelos();
      } catch (err) {
        toast(err.message || "Erro ao inativar marca.", true);
      }
    };
    ulMarcas.appendChild(li);
  });

  const marcaObj = marcasLista.find((m) => m.id === marcaSelId);
  el("tit-modelos").textContent = marcaObj ? `Modelos de ${marcaObj.nome}` : "Modelos";

  const modelosDaMarca = modelosLista.filter((mo) => mo.marcaId === marcaSelId);
  modelosDaMarca.forEach((mo) => {
    const li = document.createElement("li");
    li.innerHTML = `<span class="nome"></span><div style="display:flex;gap:10px"><button type="button" class="link-acao" data-ed>Editar</button><button type="button" class="link-acao link-perigo" data-ex>Inativar</button></div>`;
    li.querySelector(".nome").textContent = `${mo.nome} · ${mo.categoria} (${mo.pressaoDianteiraPsi}/${mo.pressaoTraseiraPsi} psi)`;
    li.querySelector("[data-ed]").onclick = async () => {
      const novoNome = prompt("Nome do modelo:", mo.nome);
      if (!novoNome || !novoNome.trim()) return;
      try {
        await AutoVibeAPI.patch(`/modelos/${mo.id}`, {
          marcaId: mo.marcaId,
          nome: novoNome.trim(),
          categoria: mo.categoria,
          pressaoDianteiraPsi: mo.pressaoDianteiraPsi,
          pressaoTraseiraPsi: mo.pressaoTraseiraPsi
        });
        toast("Modelo atualizado.");
        await carregarMarcasEModelos();
      } catch (err) {
        toast(err.message || "Erro ao atualizar modelo.", true);
      }
    };
    li.querySelector("[data-ex]").onclick = async () => {
      if (!confirm(`Inativar/excluir o modelo ${mo.nome} (RN07)?`)) return;
      try {
        await AutoVibeAPI.delete(`/modelos/${mo.id}`);
        toast(`Modelo ${mo.nome} inativado com sucesso (RN07).`);
        await carregarMarcasEModelos();
      } catch (err) {
        toast(err.message || "Erro ao inativar modelo.", true);
      }
    };
    ulModelos.appendChild(li);
  });

  if (!modelosDaMarca.length) {
    ulModelos.innerHTML = `<li class="vazio-li">Nenhum modelo ativo nesta marca.</li>`;
  }
}

el("form-marca").addEventListener("submit", async (e) => {
  e.preventDefault();
  const n = el("nova-marca").value.trim();
  erroEm("marca", n.length < 2 ? "Informe o nome da marca." : "");
  if (n.length < 2) return;
  try {
    const criada = await AutoVibeAPI.post("/marcas", { nome: n });
    marcaSelId = criada ? criada.id : marcaSelId;
    el("nova-marca").value = "";
    toast("Marca adicionada.");
    await carregarMarcasEModelos();
  } catch (err) {
    erroEm("marca", err.message || "Erro ao criar marca.");
  }
});

el("form-modelo").addEventListener("submit", async (e) => {
  e.preventDefault();
  const n = el("novo-modelo").value.trim();
  erroEm("modelo", !marcaSelId ? "Selecione uma marca." : n.length < 2 ? "Informe o nome do modelo." : "");
  if (!marcaSelId || n.length < 2) return;
  try {
    await AutoVibeAPI.post("/modelos", {
      marcaId: marcaSelId,
      nome: n,
      categoria: el("mod-cat").value,
      pressaoDianteiraPsi: Number(el("mod-psi-d").value || 32),
      pressaoTraseiraPsi: Number(el("mod-psi-t").value || 30),
      codigoFipeMarca: String(marcaSelId),
      codigoFipeModelo: String(Date.now()).slice(-4)
    });
    el("novo-modelo").value = "";
    toast("Modelo adicionado.");
    await carregarMarcasEModelos();
  } catch (err) {
    erroEm("modelo", err.message || "Erro ao criar modelo.");
  }
});

// ============================================================================
// 2. TIPOS DE PROBLEMA E PEÇAS (/tipos-problema e /pecas)
// ============================================================================

async function carregarProblemasEPecas() {
  try {
    const [tpResp, pcResp] = await Promise.all([
      AutoVibeAPI.get("/tipos-problema"),
      AutoVibeAPI.get("/pecas")
    ]);
    tiposProblemaLista = (Array.isArray(tpResp) ? tpResp : []).filter((t) => t.ativo !== false);
    pecasLista = (Array.isArray(pcResp) ? pcResp : []).filter((p) => p.ativa !== false);
    if (!tiposProblemaLista.some((t) => t.id === tipoProbSelId)) {
      tipoProbSelId = tiposProblemaLista[0] ? tiposProblemaLista[0].id : null;
    }
    desenharProblemasEPecas();
  } catch (e) {
    toast(e.message || "Erro ao carregar tipos de problema e peças.", true);
  }
}

function desenharProblemasEPecas() {
  const ulTipos = el("lista-tipos-problema");
  const ulPecas = el("lista-pecas");
  ulTipos.replaceChildren();
  ulPecas.replaceChildren();

  tiposProblemaLista.forEach((t) => {
    const qtd = pecasLista.filter((p) => p.tipoProblemaId === t.id).length;
    const li = document.createElement("li");
    li.className = t.id === tipoProbSelId ? "ativo" : "";
    li.innerHTML = `<button type="button" class="sel"></button><span class="qtd">${qtd}</span><button type="button" class="link-acao" data-ed>Editar</button><button type="button" class="link-acao link-perigo" data-ex>Inativar</button>`;
    li.querySelector(".sel").textContent = `${t.nome} (${brl(t.maoDeObraEstimada)})`;
    li.querySelector(".sel").onclick = () => {
      tipoProbSelId = t.id;
      desenharProblemasEPecas();
    };
    li.querySelector("[data-ed]").onclick = async () => {
      const novaMao = prompt(`Mão de obra estimada para "${t.nome}" (R$):`, t.maoDeObraEstimada);
      if (novaMao === null || novaMao.trim() === "") return;
      try {
        await AutoVibeAPI.patch(`/tipos-problema/${t.id}`, {
          nome: t.nome,
          maoDeObraEstimada: Number(novaMao)
        });
        toast("Tipo de problema atualizado.");
        await carregarProblemasEPecas();
      } catch (err) {
        toast(err.message || "Erro ao atualizar tipo de problema.", true);
      }
    };
    li.querySelector("[data-ex]").onclick = async () => {
      if (!confirm(`Inativar o tipo de problema "${t.nome}"?`)) return;
      try {
        await AutoVibeAPI.delete(`/tipos-problema/${t.id}`);
        toast("Tipo de problema inativado.");
        await carregarProblemasEPecas();
      } catch (err) {
        toast(err.message || "Erro ao inativar tipo de problema.", true);
      }
    };
    ulTipos.appendChild(li);
  });

  const tipoObj = tiposProblemaLista.find((t) => t.id === tipoProbSelId);
  el("tit-pecas").textContent = tipoObj ? `Peças para ${tipoObj.nome}` : "Peças de reposição";

  const pecasDoTipo = pecasLista.filter((p) => p.tipoProblemaId === tipoProbSelId);
  pecasDoTipo.forEach((p) => {
    const li = document.createElement("li");
    li.innerHTML = `<span class="nome"></span><div style="display:flex;gap:10px"><button type="button" class="link-acao" data-ed>Editar</button><button type="button" class="link-acao link-perigo" data-ex>Inativar</button></div>`;
    li.querySelector(".nome").textContent = `${p.nome} (${p.marcaPeca}) · ${brl(p.preco)} · ${km(p.vidaUtilKm)} · Nota ${p.notaQualidade} · ${p.universal ? "Universal" : (p.modeloNome || "Específica")}`;
    li.querySelector("[data-ed]").onclick = async () => {
      const novoPreco = prompt(`Novo preço para "${p.nome}" (R$):`, p.preco);
      if (novoPreco === null || novoPreco.trim() === "") return;
      try {
        await AutoVibeAPI.patch(`/pecas/${p.id}`, { preco: Number(novoPreco) });
        toast("Peça atualizada.");
        await carregarProblemasEPecas();
      } catch (err) {
        toast(err.message || "Erro ao atualizar peça.", true);
      }
    };
    li.querySelector("[data-ex]").onclick = async () => {
      if (!confirm(`Inativar a peça "${p.nome}"?`)) return;
      try {
        await AutoVibeAPI.delete(`/pecas/${p.id}`);
        toast("Peça inativada.");
        await carregarProblemasEPecas();
      } catch (err) {
        toast(err.message || "Erro ao inativar peça.", true);
      }
    };
    ulPecas.appendChild(li);
  });

  if (!pecasDoTipo.length) {
    ulPecas.innerHTML = `<li class="vazio-li">Nenhuma peça ativa para este tipo de problema.</li>`;
  }
}

el("form-tipo-problema").addEventListener("submit", async (e) => {
  e.preventDefault();
  const nome = el("tp-nome").value.trim();
  const mao = Number(el("tp-mao").value);
  erroEm("tp-nome", nome.length < 3 ? "Informe o nome do problema." : "");
  erroEm("tp-mao", !(mao >= 0) || el("tp-mao").value === "" ? "Informe a mão de obra." : "");
  if (nome.length < 3 || el("tp-mao").value === "" || mao < 0) return;
  try {
    const criado = await AutoVibeAPI.post("/tipos-problema", {
      nome,
      descricao: nome,
      maoDeObraEstimada: mao
    });
    tipoProbSelId = criado ? criado.id : tipoProbSelId;
    el("tp-nome").value = "";
    el("tp-mao").value = "";
    toast("Tipo de problema cadastrado.");
    await carregarProblemasEPecas();
  } catch (err) {
    erroEm("tp-nome", err.message || "Erro ao criar tipo de problema.");
  }
});

el("form-peca").addEventListener("submit", async (e) => {
  e.preventDefault();
  const nome = el("pc-nome").value.trim();
  const marcaPeca = el("pc-marca").value.trim();
  const preco = Number(el("pc-preco").value);
  const vidaUtilKm = Number(el("pc-vida").value);
  const notaQualidade = Number(el("pc-nota").value);
  const modeloVal = el("pc-modelo").value;

  erroEm("pc-nome", !tipoProbSelId ? "Selecione um tipo de problema." : nome.length < 2 ? "Informe o nome." : "");
  erroEm("pc-marca", marcaPeca.length < 2 ? "Informe o fabricante." : "");
  erroEm("pc-preco", !(preco > 0) ? "Preço > 0." : "");
  erroEm("pc-vida", !(vidaUtilKm > 0) ? "Vida útil > 0." : "");
  if (!tipoProbSelId || nome.length < 2 || marcaPeca.length < 2 || !(preco > 0) || !(vidaUtilKm > 0)) return;

  try {
    await AutoVibeAPI.post("/pecas", {
      tipoProblemaId: tipoProbSelId,
      modeloId: modeloVal ? Number(modeloVal) : null,
      universal: !modeloVal,
      nome,
      marcaPeca,
      preco,
      vidaUtilKm,
      notaQualidade
    });
    el("pc-nome").value = "";
    el("pc-marca").value = "";
    el("pc-preco").value = "";
    el("pc-vida").value = "";
    toast("Peça adicionada.");
    await carregarProblemasEPecas();
  } catch (err) {
    toast(err.message || "Erro ao cadastrar peça.", true);
  }
});

// ============================================================================
// 3. PLANOS DE MANUTENÇÃO (/planos-manutencao)
// ============================================================================

async function carregarPlanos() {
  try {
    const resp = await AutoVibeAPI.get("/planos-manutencao");
    planosLista = Array.isArray(resp) ? resp : [];
    desenharPlanos();
  } catch (e) {
    toast(e.message || "Erro ao carregar planos de manutenção.", true);
  }
}

function desenharPlanos() {
  const ul = el("lista-planos");
  if (!ul) return;
  ul.replaceChildren();

  const modeloFiltro = el("pl-modelo") ? Number(el("pl-modelo").value) : null;
  const filtrados = modeloFiltro
    ? planosLista.filter((p) => p.modeloId === modeloFiltro)
    : planosLista;

  filtrados.forEach((p) => {
    const li = document.createElement("li");
    const intervalos = [];
    if (p.intervaloKm) intervalos.push(km(p.intervaloKm));
    if (p.intervaloMeses) intervalos.push(`${p.intervaloMeses} meses`);
    li.innerHTML = `<span class="nome"></span><div style="display:flex;gap:10px"><button type="button" class="link-acao" data-ed>Editar</button><button type="button" class="link-acao link-perigo" data-ex>Excluir</button></div>`;
    li.querySelector(".nome").textContent = `${p.marcaNome || ""} ${p.modeloNome || ""} · ${p.item} (${intervalos.join(" ou ")})`;
    li.querySelector("[data-ed]").onclick = async () => {
      const novoKm = prompt(`Novo intervalo em km para "${p.item}":`, p.intervaloKm || 10000);
      if (!novoKm) return;
      try {
        await AutoVibeAPI.patch(`/planos-manutencao/${p.id}`, {
          intervaloKm: Number(novoKm)
        });
        toast("Item do plano atualizado.");
        await carregarPlanos();
      } catch (err) {
        toast(err.message || "Erro ao atualizar item do plano.", true);
      }
    };
    li.querySelector("[data-ex]").onclick = async () => {
      if (!confirm(`Remover "${p.item}" do plano de manutenção?`)) return;
      try {
        await AutoVibeAPI.delete(`/planos-manutencao/${p.id}`);
        toast("Item removido do plano.");
        await carregarPlanos();
      } catch (err) {
        toast(err.message || "Erro ao remover item do plano.", true);
      }
    };
    ul.appendChild(li);
  });

  if (!filtrados.length) {
    ul.innerHTML = `<li class="vazio-li">Nenhum item de revisão cadastrado para este modelo.</li>`;
  }
}

if (el("pl-modelo")) {
  el("pl-modelo").addEventListener("change", desenharPlanos);
}

el("form-plano").addEventListener("submit", async (e) => {
  e.preventDefault();
  const modeloId = Number(el("pl-modelo").value);
  const item = el("pl-item").value.trim();
  const intervaloKm = el("pl-km").value ? Number(el("pl-km").value) : null;
  const intervaloMeses = el("pl-meses").value ? Number(el("pl-meses").value) : null;

  erroEm("pl-item", item.length < 3 ? "Informe a descrição do item." : "");
  erroEm("pl-km", !intervaloKm && !intervaloMeses ? "Informe o intervalo em km ou meses (RN15)." : "");
  if (!modeloId || item.length < 3 || (!intervaloKm && !intervaloMeses)) return;

  try {
    await AutoVibeAPI.post("/planos-manutencao", {
      modeloId,
      item,
      intervaloKm,
      intervaloMeses,
      observacao: null
    });
    el("pl-item").value = "";
    el("pl-km").value = "";
    el("pl-meses").value = "";
    toast("Item adicionado ao plano de manutenção.");
    await carregarPlanos();
  } catch (err) {
    toast(err.message || "Erro ao cadastrar item do plano.", true);
  }
});

document.addEventListener("DOMContentLoaded", async () => {
  await carregarMarcasEModelos();
  await Promise.all([carregarProblemasEPecas(), carregarPlanos()]);
});
