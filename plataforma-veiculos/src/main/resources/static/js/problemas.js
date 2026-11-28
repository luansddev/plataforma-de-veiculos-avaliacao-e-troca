/* AutoVibe | Problemas e peças recomendadas integrado com:
   - GET /garagem
   - GET /tipos-problema
   - GET e POST /garagem/:id/problemas
   - PATCH e DELETE /problemas/:id
   - GET /problemas/:id/pecas-sugeridas (Top 3 por menor custo por 1.000 km + custo estimado de reparo) */

let veiculoIdAtual = null;
let filtro = "todos";
let sel = null;
let problemasLista = [];
let tiposProblemaLista = [];

const GRAV = {
  ALTA: ["perigo", "Gravidade alta"],
  MEDIA: ["aviso", "Gravidade média"],
  BAIXA: ["neutro", "Gravidade baixa"],
  alta: ["perigo", "Gravidade alta"],
  media: ["aviso", "Gravidade média"],
  baixa: ["neutro", "Gravidade baixa"]
};

async function carregarSeletorVeiculos() {
  const seletor = el("seletor-veiculo");
  try {
    const resp = await AutoVibeAPI.get("/garagem");
    const ativos = (Array.isArray(resp) ? resp : []).filter((v) => v.status === "ATIVO");
    if (!ativos.length) {
      seletor.innerHTML = `<option value="">Nenhum veículo ativo</option>`;
      el("lista").innerHTML = `<p class="nota-pagina">Cadastre um veículo na garagem para registrar problemas.</p>`;
      el("detalhe").innerHTML = `<p class="nota-pagina">Nenhum veículo ativo na garagem.</p>`;
      if (el("novo")) el("novo").disabled = true;
      return;
    }
    const idUrl = Number(parametro("id"));
    veiculoIdAtual = ativos.some((v) => v.id === idUrl) ? idUrl : ativos[0].id;
    seletor.innerHTML = ativos.map((v) =>
      `<option value="${v.id}" ${v.id === veiculoIdAtual ? "selected" : ""}>${v.marcaNome || v.marca} ${v.modeloNome || v.modelo} · ${v.placa}</option>`
    ).join("");
    seletor.addEventListener("change", () => {
      veiculoIdAtual = Number(seletor.value);
      filtro = "todos";
      sel = null;
      carregarProblemasDoVeiculo();
    });
  } catch (e) {
    el("lista").innerHTML = `<p class="nota-pagina">${e.message || "Erro ao carregar veículos."}</p>`;
  }
}

async function carregarTiposProblema() {
  const selectTipo = el("p-tipo");
  if (!selectTipo) return;
  try {
    const resp = await AutoVibeAPI.get("/tipos-problema", null, { auth: false });
    tiposProblemaLista = (Array.isArray(resp) ? resp : []).filter((t) => t.ativo !== false);
    selectTipo.innerHTML = tiposProblemaLista.map((t) =>
      `<option value="${t.id}">${t.nome} (Mão de obra: ${brl(t.maoDeObraEstimada)})</option>`
    ).join("");
  } catch (e) {
    selectTipo.innerHTML = `<option value="">Não foi possível carregar os tipos de problema</option>`;
  }
}

async function carregarProblemasDoVeiculo() {
  if (!veiculoIdAtual) return;
  el("lista").innerHTML = `<p class="nota-pagina">Carregando problemas...</p>`;
  try {
    const resp = await AutoVibeAPI.get(`/garagem/${veiculoIdAtual}/problemas`);
    problemasLista = Array.isArray(resp) ? resp : [];
    desenhar();
  } catch (e) {
    el("lista").innerHTML = `<p class="nota-pagina">${e.message || "Erro ao carregar problemas do veículo."}</p>`;
  }
}

function desenhar() {
  document.querySelectorAll("#abas .aba").forEach((b) =>
    b.setAttribute("aria-selected", String(b.dataset.filtro === filtro))
  );
  const lista = problemasLista.filter((p) => filtro === "todos" || p.status === filtro);
  if (!lista.some((p) => p.id === sel)) sel = lista.length ? lista[0].id : null;

  const cont = el("lista");
  cont.replaceChildren();
  if (!lista.length) {
    cont.innerHTML = `<p class="nota-pagina">Nenhum problema nesta lista.</p>`;
  }

  lista.forEach((p) => {
    const gravInfo = GRAV[p.gravidade] || GRAV.MEDIA;
    const b = document.createElement("button");
    b.type = "button";
    b.className = "problema-item" + (p.status === "RESOLVIDO" ? " resolvido" : "");
    b.setAttribute("aria-pressed", String(p.id === sel));
    b.innerHTML = `<span class="nome"></span><span class="selos">${BADGE(...gravInfo)}${BADGE(p.status === "PENDENTE" ? "aviso" : "ok", p.status === "PENDENTE" ? "Pendente" : "Resolvido")}</span>`;
    const titulo = p.descricao ? `${p.tipoProblemaNome} · ${p.descricao}` : p.tipoProblemaNome;
    b.querySelector(".nome").textContent = titulo;
    b.onclick = () => {
      sel = p.id;
      desenhar();
    };
    cont.appendChild(b);
  });

  renderizarDetalhe(problemasLista.find((p) => p.id === sel));
}

async function renderizarDetalhe(p) {
  const d = el("detalhe");
  if (!p) {
    d.innerHTML = `<p class="nota-pagina">Registre ou selecione um problema para ver as Top 3 peças recomendadas.</p>`;
    return;
  }

  const gravInfo = GRAV[p.gravidade] || GRAV.MEDIA;
  d.innerHTML = `<p class="nota-pagina">Consultando Top 3 peças com melhor custo por 1.000 km...</p>`;

  let pecas = [];
  try {
    const resp = await AutoVibeAPI.get(`/problemas/${p.id}/pecas-sugeridas`);
    pecas = Array.isArray(resp) ? resp : [];
  } catch (e) {
    pecas = [];
  }

  const melhor = pecas[0];
  const maoObra = Number(p.maoDeObraEstimada || 0);
  const custoTotal = p.custoEstimadoReparo !== undefined && p.custoEstimadoReparo !== null
    ? Number(p.custoEstimadoReparo)
    : (melhor ? Number(melhor.preco) + maoObra : maoObra);

  d.innerHTML = `<div class="cab-int"><div><h2></h2>${p.descricao ? `<p class="sub" id="p-desc-detalhe" style="margin-top:4px"></p>` : ""}<div class="selos" style="margin-top:6px">${BADGE(...gravInfo)}${BADGE(p.status === "PENDENTE" ? "aviso" : "ok", p.status === "PENDENTE" ? "Pendente" : "Resolvido")}</div></div>
    <div style="display:flex;gap:8px"><button class="btn btn-sm btn-contorno" id="alternar">${p.status === "PENDENTE" ? "Marcar como resolvido" : "Reabrir"}</button><button class="btn btn-sm btn-contorno" id="remover">Excluir</button></div></div>
    ${pecas.length ? `<h3 class="card-titulo" style="margin:18px 0 10px">Top 3 peças recomendadas, da mais econômica à mais cara por 1.000 km</h3><div class="pecas">${pecas.map((x, i) => {
      const custoMil = x.custoPorMilKm !== undefined ? Number(x.custoPorMilKm) : (Number(x.preco) / (Number(x.vidaUtilKm) / 1000));
      return `<div class="peca ${i === 0 ? "melhor" : ""}"><span class="pos">${i + 1}</span><div style="flex:1"><div class="nome"></div>${i === 0 ? '<span class="tag">Melhor custo por 1.000 km</span>' : ""}</div><div class="metricas"><div><small>Preço</small>${brl(x.preco)}</div><div><small>Duração</small>${km(x.vidaUtilKm)}</div><div><small>Por 1.000 km</small><span class="custo">${brlCent(custoMil)}</span></div></div></div>`;
    }).join("")}</div>
    <div class="faixa-custo"><span>Custo estimado do reparo (melhor peça ${brl(melhor.preco)} + mão de obra ${brl(maoObra)})</span><b>${brl(custoTotal)}</b></div>` : `<div class="faixa-custo" style="margin-top:16px"><span>Mão de obra estimada (sem peças compatíveis nota ≥ 3 cadastradas)</span><b>${brl(maoObra)}</b></div>`}`;

  d.querySelector("h2").textContent = p.tipoProblemaNome;
  if (p.descricao && el("p-desc-detalhe")) {
    el("p-desc-detalhe").textContent = p.descricao;
  }
  d.querySelectorAll(".peca .nome").forEach((n, i) => {
    const x = pecas[i];
    n.textContent = `${x.nome} (${x.marcaPeca}${x.universal ? " · Universal" : ""})`;
  });

  el("alternar").onclick = async () => {
    const novoStatus = p.status === "PENDENTE" ? "RESOLVIDO" : "PENDENTE";
    try {
      await AutoVibeAPI.patch(`/problemas/${p.id}`, { status: novoStatus });
      await carregarProblemasDoVeiculo();
    } catch (err) {
      alert(err.message || "Não foi possível alterar o status do problema.");
    }
  };

  el("remover").onclick = async () => {
    if (!confirm("Excluir este problema do veículo?")) return;
    try {
      await AutoVibeAPI.delete(`/problemas/${p.id}`);
      await carregarProblemasDoVeiculo();
    } catch (err) {
      alert(err.message || "Não foi possível excluir o problema.");
    }
  };
}

document.getElementById("abas").addEventListener("click", (e) => {
  const b = e.target.closest(".aba");
  if (b) {
    filtro = b.dataset.filtro;
    desenhar();
  }
});

const dlg = el("dialogo");
el("novo").onclick = () => {
  if (el("p-nome")) el("p-nome").value = "";
  const alerta = el("alerta-problema");
  if (alerta) { alerta.textContent = ""; alerta.classList.remove("visivel"); }
  dlg.showModal();
};
el("cancelar").onclick = () => dlg.close();

el("form-problema").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!veiculoIdAtual) return;
  const tipoId = Number(el("p-tipo").value);
  const descricao = el("p-nome").value.trim();
  const gravidade = (el("p-gravidade").value || "MEDIA").toUpperCase();

  if (!tipoId) return;

  const btn = el("form-problema").querySelector('button[type="submit"]');
  if (btn) btn.disabled = true;

  try {
    const criado = await AutoVibeAPI.post(`/garagem/${veiculoIdAtual}/problemas`, {
      tipoProblemaId: tipoId,
      gravidade,
      descricao: descricao || null
    });
    sel = criado ? criado.id : null;
    filtro = "todos";
    dlg.close();
    await carregarProblemasDoVeiculo();
  } catch (err) {
    const alerta = el("alerta-problema");
    if (alerta) {
      alerta.textContent = err.message || "Erro ao registrar problema.";
      alerta.classList.add("visivel");
    }
  } finally {
    if (btn) btn.disabled = false;
  }
});

document.addEventListener("DOMContentLoaded", async () => {
  await Promise.all([carregarSeletorVeiculos(), carregarTiposProblema()]);
  await carregarProblemasDoVeiculo();
});
