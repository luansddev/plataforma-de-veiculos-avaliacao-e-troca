/* AutoVibe | Calibragem dos pneus integrada com:
   - GET /garagem
   - PATCH /garagem/:id/calibragem (pressão recomendada em PSI e alerta lembreteCalibragem === true após 15 dias) */

const CHAVE_CALIBRAGENS = "autovibe.calibragens";
let veiculoIdAtual = null;
let veiculosAtivos = [];

function historicoLocal(idVeic, dataAtualApi) {
  const s = lerArmazenado(CHAVE_CALIBRAGENS, {});
  const lista = Array.isArray(s[idVeic]) ? [...s[idVeic]] : [];
  if (dataAtualApi && !lista.includes(dataAtualApi)) {
    lista.unshift(dataAtualApi);
  }
  return lista;
}

function salvarHistoricoLocal(idVeic, dataIso) {
  const s = lerArmazenado(CHAVE_CALIBRAGENS, {});
  const atual = Array.isArray(s[idVeic]) ? s[idVeic] : [];
  const nova = [dataIso, ...atual.filter((d) => d !== dataIso)].sort().reverse();
  s[idVeic] = nova;
  gravarArmazenado(CHAVE_CALIBRAGENS, s);
}

function atualizarPressaoVisual(dianteiraPsi, traseiraPsi) {
  const d = Number(dianteiraPsi || 32);
  const t = Number(traseiraPsi || 30);
  const textosSvg = document.querySelectorAll(".pressao svg text");
  if (textosSvg.length >= 4) {
    textosSvg[0].textContent = `${d} psi`;
    textosSvg[1].textContent = `${d} psi`;
    textosSvg[2].textContent = `${t} psi`;
    textosSvg[3].textContent = `${t} psi`;
  }
  const eixos = document.querySelectorAll(".pressao .eixos .eixo b");
  if (eixos.length >= 2) {
    eixos[0].textContent = `${d} psi`;
    eixos[1].textContent = `${t} psi`;
  }
}

async function consultarCalibragemAtual() {
  if (!veiculoIdAtual) return;
  const v = veiculosAtivos.find((x) => x.id === veiculoIdAtual);
  if (v && el("nome-veiculo")) {
    el("nome-veiculo").textContent = `${v.marcaNome || v.marca} ${v.modeloNome || v.modelo} · ${v.placa}`;
  }

  try {
    const resp = await AutoVibeAPI.patch(`/garagem/${veiculoIdAtual}/calibragem`, {});
    renderizarEstadoCalibragem(resp);
  } catch (e) {
    const a = el("aviso");
    if (a) a.innerHTML = `<div class="linha1"><span>Erro</span></div><p>${e.message || "Não foi possível consultar a calibragem."}</p>`;
  }
}

function renderizarEstadoCalibragem(resp) {
  if (!resp) return;
  atualizarPressaoVisual(resp.pressaoDianteiraRecomendadaPsi, resp.pressaoTraseiraRecomendadaPsi);

  const a = el("aviso");
  const atrasada = resp.lembreteCalibragem === true;
  const dias = resp.diasDesdeUltimaCalibragem;

  a.className = "aviso-calibrar" + (atrasada ? "" : " ok");
  if (!resp.dataUltimaCalibragem) {
    a.innerHTML = `<div class="linha1"><span>Hora de calibrar · Sem registro</span></div><p>${resp.mensagemLembrete || "Registre a primeira calibragem para ativar o lembrete de 15 dias."}</p>`;
  } else {
    a.innerHTML = `<div class="linha1"><span>${atrasada ? "Hora de calibrar" : "Pneus em dia"}</span></div>
      <div class="dias">${dias !== null && dias !== undefined ? dias : 0} dias</div>
      <p>${resp.mensagemLembrete || "desde a última calibragem · lembrete após 15 dias"}</p>`;
  }

  const h = historicoLocal(veiculoIdAtual, resp.dataUltimaCalibragem);
  el("historico").innerHTML = h.length
    ? h.map((d) => `<div class="hist-linha"><span>${dataBR(d)}</span><span>${resp.pressaoDianteiraRecomendadaPsi} / ${resp.pressaoTraseiraRecomendadaPsi} psi</span></div>`).join("")
    : `<p class="nota-pagina">Nenhuma calibragem registrada.</p>`;

  el("c-data").value = hojeISO();
}

el("form-calibragem").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!veiculoIdAtual) return;

  const d = el("c-data").value;
  const c = document.querySelector('[data-campo="data"]');
  const m = !d ? "Informe a data." : d > hojeISO() ? "A data não pode ser futura." : "";
  c.classList.toggle("erro", !!m);
  c.querySelector(".msg-erro").textContent = m;
  if (m) return;

  const btn = el("form-calibragem").querySelector('button[type="submit"]');
  if (btn) btn.disabled = true;

  try {
    const resp = await AutoVibeAPI.patch(`/garagem/${veiculoIdAtual}/calibragem`, {
      dataUltimaCalibragem: d
    });
    salvarHistoricoLocal(veiculoIdAtual, d);
    renderizarEstadoCalibragem(resp);
  } catch (err) {
    c.classList.add("erro");
    c.querySelector(".msg-erro").textContent = err.message || "Erro ao registrar calibragem.";
  } finally {
    if (btn) btn.disabled = false;
  }
});

document.addEventListener("DOMContentLoaded", async () => {
  const sel = el("seletor-veiculo");
  try {
    const resp = await AutoVibeAPI.get("/garagem");
    veiculosAtivos = (Array.isArray(resp) ? resp : []).filter((v) => v.status === "ATIVO");
    if (!veiculosAtivos.length) {
      sel.innerHTML = `<option value="">Nenhum veículo ativo</option>`;
      el("aviso").innerHTML = `<p>Cadastre um veículo ativo na garagem para acompanhar a calibragem.</p>`;
      return;
    }
    const idUrl = Number(parametro("id"));
    veiculoIdAtual = veiculosAtivos.some((v) => v.id === idUrl) ? idUrl : veiculosAtivos[0].id;
    sel.innerHTML = veiculosAtivos.map((v) =>
      `<option value="${v.id}" ${v.id === veiculoIdAtual ? "selected" : ""}>${v.marcaNome || v.marca} ${v.modeloNome || v.modelo} · ${v.placa}</option>`
    ).join("");
    sel.addEventListener("change", () => {
      veiculoIdAtual = Number(sel.value);
      consultarCalibragemAtual();
    });
    await consultarCalibragemAtual();
  } catch (e) {
    el("aviso").innerHTML = `<p>${e.message || "Erro ao carregar veículos da garagem."}</p>`;
  }
});
