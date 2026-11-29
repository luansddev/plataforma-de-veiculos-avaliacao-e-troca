/* AutoVibe | Revisões e manutenção integradas com:
   - GET /garagem
   - GET /garagem/:id/manutencoes (status EM_DIA, PROXIMA, ATRASADA)
   - POST /garagem/:id/manutencoes */

let veiculoIdAtual = null;
let painelAtual = null;

function mapearBadgeStatus(item) {
  const st = item.status;
  if (st === "ATRASADA") {
    const detalheKm = item.kmRestantes !== null && item.kmRestantes < 0
      ? ` · venceu há ${Math.abs(item.kmRestantes).toLocaleString("pt-BR")} km`
      : item.diasRestantes !== null && item.diasRestantes < 0
        ? ` · venceu há ${Math.abs(item.diasRestantes)} dias`
        : "";
    return { tipo: "perigo", texto: `Atrasada${detalheKm}` };
  }
  if (st === "PROXIMA") {
    const detalheKm = item.kmRestantes !== null && item.kmRestantes <= 1000
      ? ` · faltam ${item.kmRestantes.toLocaleString("pt-BR")} km`
      : item.diasRestantes !== null
        ? ` · faltam ${item.diasRestantes} dias`
        : "";
    return { tipo: "aviso", texto: `Próxima${detalheKm}` };
  }
  return { tipo: "ok", texto: "Em dia" };
}

function regraFormatada(item) {
  const partes = [];
  if (item.intervaloKm) partes.push(`a cada ${Number(item.intervaloKm).toLocaleString("pt-BR")} km`);
  if (item.intervaloMeses) partes.push(`${item.intervaloMeses} meses`);
  return partes.length ? `Revisar ${partes.join(" ou ")}` : (item.observacaoPlano || "Revisão periódica");
}

function erro(c, m) {
  const x = document.querySelector(`[data-campo="${c}"]`);
  if (!x) return;
  x.classList.toggle("erro", !!m);
  const span = x.querySelector(".msg-erro");
  if (span) span.textContent = m || "";
}

async function carregarVeiculosNoSeletor() {
  const sel = el("seletor-veiculo");
  try {
    const resp = await AutoVibeAPI.get("/garagem");
    const ativos = (Array.isArray(resp) ? resp : []).filter((v) => v.status === "ATIVO");
    if (!ativos.length) {
      sel.innerHTML = `<option value="">Nenhum veículo ativo</option>`;
      el("tabela").innerHTML = `<tr><td colspan="5">Cadastre um veículo ativo na garagem para acompanhar o plano de manutenção.</td></tr>`;
      return;
    }
    const idUrl = Number(parametro("id"));
    veiculoIdAtual = ativos.some((v) => v.id === idUrl) ? idUrl : ativos[0].id;
    sel.innerHTML = ativos.map((v) =>
      `<option value="${v.id}" ${v.id === veiculoIdAtual ? "selected" : ""}>${v.marcaNome || v.marca} ${v.modeloNome || v.modelo} · ${v.placa}</option>`
    ).join("");
    sel.addEventListener("change", () => {
      veiculoIdAtual = Number(sel.value);
      carregarManutencoes();
    });
  } catch (e) {
    el("tabela").innerHTML = `<tr><td colspan="5">${e.message || "Erro ao carregar veículos."}</td></tr>`;
  }
}

async function carregarManutencoes() {
  if (!veiculoIdAtual) return;
  try {
    painelAtual = await AutoVibeAPI.get(`/garagem/${veiculoIdAtual}/manutencoes`);
    desenhar();
  } catch (e) {
    el("tabela").innerHTML = `<tr><td colspan="5">${e.message || "Erro ao consultar revisões do veículo."}</td></tr>`;
  }
}

function desenhar() {
  if (!painelAtual) return;
  const itens = Array.isArray(painelAtual.itensPlano) ? painelAtual.itensPlano : [];
  const historico = Array.isArray(painelAtual.historicoRealizadas) ? painelAtual.historicoRealizadas : [];
  const kmAtual = Number(painelAtual.quilometragemAtual || 0);

  const qtdEmDia = itens.filter((i) => i.status === "EM_DIA").length;
  const qtdProxima = itens.filter((i) => i.status === "PROXIMA").length;
  const qtdAtrasada = itens.filter((i) => i.status === "ATRASADA").length;

  el("kpis").innerHTML = `
    <div class="kpi ok"><span class="rot">Em dia</span><span class="val">${qtdEmDia}</span></div>
    <div class="kpi aviso"><span class="rot">Próximas</span><span class="val">${qtdProxima}</span></div>
    <div class="kpi perigo"><span class="rot">Atrasadas</span><span class="val">${qtdAtrasada}</span></div>
    <div class="kpi escuro"><span class="rot">Quilometragem atual</span><span class="val">${km(kmAtual)}</span></div>`;

  el("r-item").innerHTML = itens.length
    ? itens.map((i) => `<option value="${i.planoManutencaoId}">${i.item}</option>`).join("")
    : `<option value="">Sem itens de plano para este modelo</option>`;

  if (!itens.length) {
    el("tabela").innerHTML = `<tr><td colspan="5">${painelAtual.mensagem || "Este modelo ainda não possui itens no plano de manutenção."}</td></tr>`;
  } else {
    el("tabela").innerHTML = itens.map((i) => {
      const badge = mapearBadgeStatus(i);
      const ultimaStr = i.ultimaRevisaoData
        ? `${dataBR(i.ultimaRevisaoData)}<br><span class="sub-linha">${km(i.ultimaRevisaoKm || 0)}</span>`
        : "—";
      const proxPartes = [];
      if (i.proximaRevisaoKm) proxPartes.push(km(i.proximaRevisaoKm));
      if (i.proximaRevisaoData) proxPartes.push(dataBR(i.proximaRevisaoData));
      const proxStr = proxPartes.length ? proxPartes.join("<br><span class=\"sub-linha\">ou ") + (proxPartes.length > 1 ? "</span>" : "") : "—";

      return `<tr>
        <td><b style="font-weight:500">${i.item}</b><br><span class="sub-linha">${regraFormatada(i)}</span></td>
        <td>${ultimaStr}</td>
        <td>${proxStr}</td>
        <td>${BADGE(badge.tipo, badge.texto)}</td>
        <td class="acao"><a class="link-acao" href="#registrar" data-item="${i.planoManutencaoId}">Registrar</a></td>
      </tr>`;
    }).join("");
  }

  el("historico").innerHTML = historico.length
    ? historico.map((h) => `<div class="hist-linha"><span>${h.itemPlano}</span><span>${dataBR(h.data)}</span><span>${km(h.km)}</span></div>`).join("")
    : `<p class="nota-pagina">Nenhuma revisão registrada.</p>`;

  el("r-km").value = kmAtual;
  el("r-data").value = hojeISO();
}

const btnIrRegistrar = el("ir-registrar");
if (btnIrRegistrar) {
  btnIrRegistrar.addEventListener("click", (e) => {
    e.preventDefault();
    const secao = el("registrar");
    if (secao) {
      secao.scrollIntoView({ behavior: "smooth", block: "center" });
    }
    const campoItem = el("r-item");
    if (campoItem) campoItem.focus();
  });
}

el("tabela").addEventListener("click", (e) => {
  const a = e.target.closest("[data-item]");
  if (a) {
    e.preventDefault();
    el("r-item").value = a.dataset.item;
    const secao = el("registrar");
    if (secao) secao.scrollIntoView({ behavior: "smooth", block: "center" });
    const campoKm = el("r-km");
    if (campoKm) campoKm.focus();
  }
});

let salvandoRevisao = false;

el("form-revisao").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!veiculoIdAtual || salvandoRevisao) return;

  const a = el("alerta");
  if (a) { a.textContent = ""; a.classList.remove("visivel", "alerta-sucesso"); }

  const planoId = Number(el("r-item").value);
  const data = el("r-data").value;
  const k = el("r-km").value;
  const kmNum = Number(k);

  erro("data", !data ? "Informe a data." : data > hojeISO() ? "A data não pode ser futura." : "");
  erro("km", k === "" ? "Informe a quilometragem." : kmNum < 0 ? "Não pode ser negativa." : "");
  if (!planoId || !data || data > hojeISO() || k === "" || kmNum < 0) return;

  const historico = (painelAtual && Array.isArray(painelAtual.historicoRealizadas))
    ? painelAtual.historicoRealizadas
    : [];
  const jaRegistrada = historico.some(
    (h) => Number(h.planoManutencaoId) === planoId && String(h.data) === data && Number(h.km) === kmNum
  );
  if (jaRegistrada) {
    if (a) {
      a.textContent = "Já existe uma revisão registrada para este item na mesma data e quilometragem.";
      a.classList.add("visivel");
    }
    return;
  }

  const btn = el("form-revisao").querySelector('button[type="submit"]');
  const txtOriginal = btn ? btn.textContent : "Salvar revisão";
  salvandoRevisao = true;
  if (btn) { btn.disabled = true; btn.textContent = "Salvando..."; }

  try {
    await AutoVibeAPI.post(`/garagem/${veiculoIdAtual}/manutencoes`, {
      planoManutencaoId: planoId,
      data,
      km: kmNum,
      observacao: null
    });
    await carregarManutencoes();
    if (a) {
      a.textContent = "Revisão registrada com sucesso.";
      a.classList.add("visivel", "alerta-sucesso");
    }
  } catch (err) {
    if (a) {
      a.textContent = err.message || "Não foi possível salvar a revisão.";
      a.classList.add("visivel");
    }
  } finally {
    salvandoRevisao = false;
    if (btn) { btn.disabled = false; btn.textContent = txtOriginal; }
  }
});

document.addEventListener("DOMContentLoaded", async () => {
  await carregarVeiculosNoSeletor();
  await carregarManutencoes();
});
