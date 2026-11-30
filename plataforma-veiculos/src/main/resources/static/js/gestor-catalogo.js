/* AutoVibe | Catálogo de veículos do gestor integrado com:
   - GET, POST, PATCH, DELETE /gestor/catalogo
   - PATCH /gestor/catalogo/:id/status
   - GET /marcas e GET /marcas/:id/modelos */

let editando = null;
let listaCatalogoGestor = [];
let marcasGestor = [];
const dlg = el("dialogo");

const erroEm = (id, msg) => {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
};

const opcTexto = (s, l, vazio) => {
  s.innerHTML = (vazio ? `<option value="">${vazio}</option>` : "") +
    l.map((x) => `<option value="${x}">${x}</option>`).join("");
};

opcTexto(el("c-comb"), COMBUSTIVEIS);
opcTexto(el("c-cambio"), CAMBIOS);
const envioFotos = montarEnvioFotos(el("fotos-envio"), []);

async function carregarMarcasSelect() {
  const s = el("c-marca");
  try {
    const resp = await AutoVibeAPI.get("/marcas");
    marcasGestor = (Array.isArray(resp) ? resp : []).filter((m) => m.ativa !== false);
    marcasGestor.sort((a, b) => String(a.nome).localeCompare(String(b.nome), "pt-BR"));
    s.innerHTML = `<option value="">Selecione</option>` +
      marcasGestor.map((m) => `<option value="${m.id}">${m.nome}</option>`).join("");
  } catch (e) {
    s.innerHTML = `<option value="">Selecione</option>`;
  }
}

async function carregarModelosDaMarca(marcaId, modeloSelecionadoId = null) {
  const s = el("c-modelo");
  if (!marcaId) {
    s.innerHTML = `<option value="">Selecione</option>`;
    return;
  }
  try {
    const resp = await AutoVibeAPI.get(`/marcas/${marcaId}/modelos`);
    const modelos = (Array.isArray(resp) ? resp : []).filter((m) => m.ativo !== false);
    modelos.sort((a, b) => String(a.nome).localeCompare(String(b.nome), "pt-BR"));
    s.innerHTML = `<option value="">Selecione</option>` +
      modelos.map((m) => `<option value="${m.id}" ${modeloSelecionadoId && m.id === Number(modeloSelecionadoId) ? "selected" : ""}>${m.nome}</option>`).join("");
  } catch (e) {
    s.innerHTML = `<option value="">Selecione</option>`;
  }
}

el("c-marca").addEventListener("change", () => carregarModelosDaMarca(el("c-marca").value));

async function carregarCatalogoGestor() {
  try {
    const resp = await AutoVibeAPI.get("/gestor/catalogo");
    listaCatalogoGestor = (Array.isArray(resp) ? resp : [])
      .map(AutoVibeAPI.normalizarVeiculoCatalogo)
      .filter(Boolean)
      .sort((a, b) => b.id - a.id);
    desenhar();
  } catch (e) {
    el("contagem").textContent = e.message || "Erro ao carregar catálogo.";
  }
}

function desenhar() {
  const q = el("busca").value.trim().toLowerCase();
  const st = el("f-status").value;
  const lista = listaCatalogoGestor.filter(
    (c) => (!st || c.status === st) && `${c.marca} ${c.modelo} ${c.placa} ${c.cor}`.toLowerCase().includes(q)
  );
  el("contagem").textContent = `${lista.length} de ${listaCatalogoGestor.length} veículos`;
  el("vazio").hidden = lista.length > 0;

  const tb = el("tabela");
  tb.replaceChildren();

  lista.forEach((c) => {
    const [t, x] = rotuloStatusCat[c.status] || ["neutro", c.status];
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><b style="font-weight:600"></b><br><span class="sub-linha"></span></td>
      <td>${c.cor}</td>
      <td>${km(c.km)}</td>
      <td><b style="font-weight:600">${brl(c.preco)}</b></td>
      <td>${BADGE(t, x)}</td>
      <td class="acao"><button class="link-acao" type="button" data-ed>Editar</button> <button class="link-acao link-perigo" type="button" data-ex>Excluir</button></td>`;
    tr.querySelector("b").textContent = `${c.marca} ${c.modelo} · ${c.placa}`;
    tr.querySelector("span").textContent = `${c.anoFabricacao}/${c.anoModelo} · ${c.combustivel} · ${c.cambio}`;
    comMiniFoto(tr.children[0], "cat", c.id, `${c.marca} ${c.modelo}`, c.fotoUrl);
    tr.querySelector("[data-ed]").onclick = () => abrir(c);
    tr.querySelector("[data-ex]").onclick = () => excluir(c);
    tb.appendChild(tr);
  });
}

async function abrir(c) {
  editando = c || null;
  el("form-dialogo").querySelector("h2").textContent = c ? "Editar veículo" : "Cadastrar veículo";
  document.querySelectorAll("#form-dialogo .campo").forEach((x) => x.classList.remove("erro"));
  el("alerta-dialogo").classList.remove("visivel");

  await carregarMarcasSelect();
  if (c && c.marcaId) {
    el("c-marca").value = String(c.marcaId);
    await carregarModelosDaMarca(c.marcaId, c.modeloId);
  } else {
    el("c-marca").value = "";
    el("c-modelo").innerHTML = `<option value="">Selecione</option>`;
  }

  if (el("c-placa")) el("c-placa").value = c ? c.placa : "";
  el("c-cor").value = c ? c.cor : "";
  el("c-fab").value = c ? c.anoFabricacao : "";
  el("c-ano").value = c ? c.anoModelo : "";
  el("c-km").value = c ? c.km : "";
  el("c-comb").value = c ? c.combustivel : COMBUSTIVEIS[0];
  el("c-cambio").value = c ? c.cambio : CAMBIOS[0];
  el("c-preco").value = c ? c.preco : "";
  el("c-status").value = c ? c.status : "DISPONIVEL";
  if (el("c-desc")) el("c-desc").value = c && c.descricao ? c.descricao : "";
  envioFotos.definir(c ? fotosEnviadas(String(c.id), CHAVE_FOTOS) : [], false);
  dlg.showModal();
}

async function excluir(c) {
  if (!confirm(`Excluir ${c.marca} ${c.modelo} (${c.placa}) do catálogo?`)) return;
  try {
    await AutoVibeAPI.delete(`/gestor/catalogo/${c.id}`, { redirectOn401: false });
    gravarFotosEnviadas(String(c.id), [], CHAVE_FOTOS);
    await carregarCatalogoGestor();
  } catch (err) {
    alert(err.message || "Não foi possível excluir o veículo do catálogo.");
  }
}

el("novo").onclick = () => abrir(null);
el("cancelar").onclick = () => dlg.close();

el("form-dialogo").addEventListener("submit", async (e) => {
  e.preventDefault();
  const anoMax = new Date().getFullYear() + 1;
  const placa = el("c-placa") ? el("c-placa").value.trim().toUpperCase().replace("-", "") : "";
  const v = {
    marcaId: Number(el("c-marca").value),
    modeloId: Number(el("c-modelo").value),
    placa,
    cor: el("c-cor").value.trim(),
    anoFabricacao: Number(el("c-fab").value),
    anoModelo: Number(el("c-ano").value),
    quilometragem: Number(el("c-km").value),
    combustivel: el("c-comb").value,
    cambio: el("c-cambio").value,
    preco: Number(el("c-preco").value),
    descricao: el("c-desc") ? (el("c-desc").value.trim() || null) : null,
    status: el("c-status").value
  };

  const er = {};
  if (!v.marcaId) er["c-marca"] = "Selecione a marca.";
  if (!v.modeloId) er["c-modelo"] = "Selecione o modelo.";
  if (!v.placa || !/^[A-Z]{3}\d[A-Z0-9]\d{2}$/.test(v.placa)) er["c-placa"] = "Placa inválida (ex.: ABC1D23).";
  if (!v.cor) er["c-cor"] = "Informe a cor.";
  if (!v.anoFabricacao || v.anoFabricacao < 1950) er["c-fab"] = "Informe o ano de fabricação.";
  if (!v.anoModelo) er["c-ano"] = "Informe o ano do modelo.";
  else if (v.anoModelo > anoMax) er["c-ano"] = `O ano do modelo não pode passar de ${anoMax}.`;
  else if (v.anoModelo < v.anoFabricacao) er["c-ano"] = "Não pode ser anterior à fabricação.";
  if (el("c-km").value === "" || v.quilometragem < 0) er["c-km"] = "Informe uma quilometragem >= 0.";
  if (!(v.preco > 0)) er["c-preco"] = "Informe um preço maior que zero.";

  ["c-marca", "c-modelo", "c-placa", "c-cor", "c-fab", "c-ano", "c-km", "c-preco"].forEach((id) => erroEm(id, er[id]));
  const a = el("alerta-dialogo");
  a.classList.toggle("visivel", Object.keys(er).length > 0);
  a.textContent = "Corrija os campos destacados.";
  if (Object.keys(er).length) return;

  const btn = el("form-dialogo").querySelector('button[type="submit"]');
  if (btn) btn.disabled = true;

  try {
    const fotosSelecionadas = typeof envioFotos.obterAsync === "function"
      ? await envioFotos.obterAsync()
      : envioFotos.obter();
    let salvo;
    if (editando) {
      const idEditado = String(editando.id);
      salvo = await AutoVibeAPI.patch(`/gestor/catalogo/${idEditado}`, v);
      if (v.status && v.status !== editando.status) {
        salvo = await AutoVibeAPI.patch(`/gestor/catalogo/${idEditado}/status`, { status: v.status });
      }
      if (envioFotos.foiAlterado()) {
        const okFoto = gravarFotosEnviadas(idEditado, fotosSelecionadas, CHAVE_FOTOS);
        if (fotosSelecionadas.length > 0 && !okFoto) {
          const msgQuota = "Limite de armazenamento do navegador atingido (QuotaExceededError). Remova algumas fotos.";
          envioFotos.erro(msgQuota);
          throw new Error(msgQuota);
        }
      }
    } else {
      salvo = await AutoVibeAPI.post("/gestor/catalogo", v);
      const idCriado = salvo && salvo.id !== undefined && salvo.id !== null ? String(salvo.id) : null;
      if (idCriado && v.status && v.status !== "DISPONIVEL") {
        salvo = await AutoVibeAPI.patch(`/gestor/catalogo/${idCriado}/status`, { status: v.status });
      }
      if (idCriado && fotosSelecionadas.length > 0) {
        const okFoto = gravarFotosEnviadas(idCriado, fotosSelecionadas, CHAVE_FOTOS);
        if (!okFoto) {
          const msgQuota = "O veículo foi salvo, mas o armazenamento do navegador atingiu o limite para guardar a foto.";
          envioFotos.erro(msgQuota);
          alert(msgQuota);
        }
      }
    }
    dlg.close();
    await carregarCatalogoGestor();
  } catch (err) {
    if (err.codigo === "RN08" || /placa/i.test(err.message)) {
      erroEm("c-placa", err.message);
    }
    a.textContent = err.message || "Erro ao salvar veículo no catálogo.";
    a.classList.add("visivel");
  } finally {
    if (btn) btn.disabled = false;
  }
});

el("busca").addEventListener("input", desenhar);
el("f-status").addEventListener("change", desenhar);

document.addEventListener("DOMContentLoaded", carregarCatalogoGestor);
