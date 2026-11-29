/* AutoVibe | Propostas e avaliações (visão global e decisão do gestor) integrado com:
   - GET /propostas e GET /avaliacoes
   - PATCH /avaliacoes/:id/ajuste (justificativa obrigatória e limite ±10% - RN23)
   - PATCH /propostas/:id/aceitar (reserva 72h - RN29)
   - PATCH /propostas/:id/recusar
   - PATCH /propostas/:id/concluir (conclusão atômica - RN31) */

let abaAtual = "propostas";
let listaPropostas = [];
let listaAvaliacoes = [];
let propAtual = null;
let avAtual = null;

const ROTULO_STATUS = {
  PENDENTE: ["aviso", "Pendente"],
  ACEITA: ["ok", "Aceita (Reservada)"],
  CONCLUIDA: ["ok", "Concluída"],
  RECUSADA: ["perigo", "Recusada"],
  CANCELADA: ["neutro", "Cancelada"],
  EXPIRADA: ["neutro", "Reserva expirada"]
};

const toast = (m, erro = false) => {
  const t = el("toast");
  if (!t) return;
  t.textContent = m;
  t.className = erro ? "alerta-form visivel toast" : "alerta-sucesso toast";
  t.hidden = false;
  clearTimeout(toast.t);
  toast.t = setTimeout(() => (t.hidden = true), 4200);
};

const erroEm = (id, msg) => {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
};

function formatarDiferencaGestor(p) {
  const d = Number(p.diferenca || 0);
  if (p.resultadoFinanceiro === "TROCA_DIRETA" || d === 0) {
    return `<span class="sub-linha">Troca direta</span> <b>R$ 0</b>`;
  }
  if (p.resultadoFinanceiro === "USUARIO_RECEBE" || d < 0) {
    return `<span class="sub-linha">Recebe</span> <b class="recebe">${brl(Math.abs(d))}</b>`;
  }
  return `<span class="sub-linha">Paga</span> <b>${brl(Math.abs(d))}</b>`;
}

function trocarAba(a) {
  abaAtual = a;
  document.querySelectorAll("#abas-principal .aba").forEach((b) =>
    b.setAttribute("aria-selected", String(b.dataset.aba === a))
  );
  el("painel-propostas").hidden = a !== "propostas";
  el("painel-avaliacoes").hidden = a !== "avaliacoes";
}

async function carregarTudo() {
  try {
    const [propResp, avResp] = await Promise.all([
      AutoVibeAPI.get("/propostas"),
      AutoVibeAPI.get("/avaliacoes")
    ]);
    listaPropostas = (Array.isArray(propResp) ? propResp : []).sort((a, b) => b.id - a.id);
    listaAvaliacoes = (Array.isArray(avResp) ? avResp : []).sort((a, b) => b.id - a.id);
    desenharPropostas();
    desenharAvaliacoes();
  } catch (e) {
    toast(e.message || "Erro ao carregar propostas e avaliações.", true);
  }
}

function desenharPropostas() {
  const f = el("f-situacao").value;
  const lista = listaPropostas.filter((p) => !f || p.status === f);
  el("contagem").textContent = `${lista.length} ${lista.length === 1 ? "proposta" : "propostas"}`;
  el("vazio").hidden = lista.length > 0;

  const tb = el("tabela");
  tb.replaceChildren();

  lista.forEach((p) => {
    const s = p.status;
    const [t, x] = ROTULO_STATUS[s] || ["neutro", s];
    const nomeCat = `${p.marcaVeiculoCatalogo || ""} ${p.modeloVeiculoCatalogo || ""}`.trim();
    const modeloUsu = `${p.marcaVeiculoUsuario || ""} ${p.modeloVeiculoUsuario || ""}`.trim();
    const nomeUsuCarro = `${modeloUsu ? `${modeloUsu} · ` : ""}Placa ${p.placaVeiculoUsuario || ""} · ${brl(p.valorAvaliado)}`;
    const rotuloAcao = s === "PENDENTE" ? "Analisar" : s === "ACEITA" ? "Concluir / Ver" : "Ver";

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><b style="font-weight:500"></b></td>
      <td></td>
      <td></td>
      <td>${formatarDiferencaGestor(p)}</td>
      <td>${BADGE(t, x)}</td>
      <td class="sub-linha">${p.criadoEm ? haTempo(p.criadoEm) : "—"}</td>
      <td class="acao"><button class="link-acao" type="button">${rotuloAcao}</button></td>`;

    tr.children[0].firstChild.textContent = p.proprietarioNome || "Usuário";
    tr.children[1].textContent = nomeUsuCarro;
    tr.children[2].textContent = `${nomeCat} · ${brl(p.precoCatalogo)}`;

    if (p.veiculoUsuarioId) comMiniFoto(tr.children[1], "gar", p.veiculoUsuarioId, modeloUsu || p.placaVeiculoUsuario);
    if (p.veiculoCatalogoId) comMiniFoto(tr.children[2], "cat", p.veiculoCatalogoId, nomeCat, p.fotoUrlVeiculoCatalogo);

    tr.querySelector("td.acao button").onclick = () => abrirProposta(p.id);
    tb.appendChild(tr);
  });
}

function abrirProposta(id) {
  propAtual = listaPropostas.find((p) => p.id === id);
  if (!propAtual) return;
  const p = propAtual;
  const s = p.status;
  const d = Number(p.diferenca || 0);
  const nomeCat = `${p.marcaVeiculoCatalogo || ""} ${p.modeloVeiculoCatalogo || ""}`.trim();
  const statusCatInfo = rotuloStatusCat[p.statusVeiculoCatalogo] || ["neutro", p.statusVeiculoCatalogo || ""];

  el("det-prop").innerHTML = `
    <div class="linha"><span>Proposta</span><b>#${p.id} (${ROTULO_STATUS[s] ? ROTULO_STATUS[s][1] : s})</b></div>
    <div class="linha"><span>Usuário</span><b>${p.proprietarioNome || "Usuário"}</b></div>
    <div class="linha"><span>Veículo do usuário</span><b>Placa ${p.placaVeiculoUsuario || ""} (${p.statusVeiculoUsuario || "ATIVO"})</b></div>
    <div class="linha"><span>Valor avaliado</span><b>${brl(p.valorAvaliado)}</b></div>
    <div class="linha"><span>Veículo desejado no catálogo</span><b>${nomeCat} · Placa ${p.placaVeiculoCatalogo || ""}</b></div>
    <div class="linha"><span>Preço no catálogo</span><b>${brl(p.precoCatalogo)}</b></div>
    <div class="linha"><span>${d > 0 ? "Usuário paga" : d < 0 ? "Usuário recebe" : "Troca direta"}</span><b>${brl(Math.abs(d))}</b></div>
    <div class="linha"><span>Situação do carro no catálogo</span><b>${statusCatInfo[1]}</b></div>
    ${p.reservadoAte ? `<div class="linha"><span>Reservado até (72h - RN29)</span><b>${dataBR(p.reservadoAte)} (${Math.max(0, horasAte(p.reservadoAte))} h restantes)</b></div>` : ""}
    ${p.decididoPor ? `<div class="linha"><span>Decidido por</span><b>${p.decididoPor}</b></div>` : ""}`;

  const pend = s === "PENDENTE";
  const aceita = s === "ACEITA";

  el("aceitar").hidden = !pend;
  el("recusar").hidden = !pend;
  if (el("concluir")) el("concluir").hidden = !aceita;
  el("area-motivo").hidden = true;
  el("motivo").value = "";
  erroEm("motivo", "");
  el("alerta-dlg-prop").classList.remove("visivel");
  el("dlg-prop").showModal();
}

el("fechar-prop").onclick = () => el("dlg-prop").close();

el("recusar").onclick = async () => {
  if (!propAtual || propAtual.status !== "PENDENTE") return;
  try {
    await AutoVibeAPI.patch(`/propostas/${propAtual.id}/recusar`);
    el("dlg-prop").close();
    toast("Proposta recusada.");
    await carregarTudo();
  } catch (err) {
    const a = el("alerta-dlg-prop");
    a.textContent = err.message || "Não foi possível recusar a proposta.";
    a.classList.add("visivel");
  }
};

el("form-dlg-prop").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!propAtual || propAtual.status !== "PENDENTE") return;
  try {
    await AutoVibeAPI.patch(`/propostas/${propAtual.id}/aceitar`);
    el("dlg-prop").close();
    toast("Proposta aceita! O veículo do catálogo ficou reservado por 72 horas (RN29).");
    await carregarTudo();
  } catch (err) {
    const a = el("alerta-dlg-prop");
    a.textContent = err.message || "Não foi possível aceitar a proposta.";
    a.classList.add("visivel");
  }
});

if (el("concluir")) {
  el("concluir").onclick = async () => {
    if (!propAtual || propAtual.status !== "ACEITA") return;
    if (!confirm("Concluir a troca atomicamente (RN31)? O carro do catálogo passará para VENDIDO e o do usuário para TROCADO.")) return;
    try {
      await AutoVibeAPI.patch(`/propostas/${propAtual.id}/concluir`);
      el("dlg-prop").close();
      toast("Troca concluída com sucesso (RN31)!");
      await carregarTudo();
    } catch (err) {
      const a = el("alerta-dlg-prop");
      a.textContent = err.message || "Não foi possível concluir a troca.";
      a.classList.add("visivel");
    }
  };
}

function desenharAvaliacoes() {
  const tb = el("tabela-av");
  tb.replaceChildren();

  listaAvaliacoes.forEach((a) => {
    const valida = a.status === "VALIDA";
    const calc = Number(a.valorCalculado || 0);
    const fin = Number(a.valorFinal || calc);
    const temAjuste = Boolean(a.ajusteJustificativa);
    const pct = calc > 0 ? (((fin - calc) / calc) * 100) : 0;
    const descVeic = `${a.marcaNome || ""} ${a.modeloNome || ""} · ${a.anoModelo}`;

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><b style="font-weight:500"></b></td>
      <td></td>
      <td>${a.classeEstado ? BADGE("neutro", NOME_CLASSE[a.classeEstado] || a.classeEstado) : "—"}</td>
      <td><b style="font-weight:600">${brl(fin)}</b></td>
      <td>${temAjuste ? `${pct >= 0 ? "+" : ""}${pct.toFixed(1).replace(".", ",")}%` : '<span class="sub-linha">Nenhum</span>'}</td>
      <td>${valida ? BADGE("ok", "Até " + dataBR(a.validaAte).slice(0, 5)) : BADGE("neutro", "Expirada")}</td>
      <td class="acao"><button class="link-acao" type="button">Ajustar valor</button></td>`;

    tr.children[0].firstChild.textContent = a.proprietarioNome || "Usuário";
    tr.children[1].textContent = descVeic;
    if (a.veiculoUsuarioId) comMiniFoto(tr.children[1], "gar", a.veiculoUsuarioId, descVeic);
    tr.querySelector("td.acao button").onclick = () => abrirAjuste(a.id);
    tb.appendChild(tr);
  });
}

function abrirAjuste(id) {
  avAtual = listaAvaliacoes.find((a) => a.id === id);
  if (!avAtual) return;
  const a = avAtual;
  if (a.status !== "VALIDA") {
    toast("Esta avaliação expirou. O valor não pode mais ser ajustado.", true);
    return;
  }

  const calc = Number(a.valorCalculado || 0);
  const fin = Number(a.valorFinal || calc);
  const pctAtual = calc > 0 ? Number((((fin - calc) / calc) * 100).toFixed(1)) : 0;

  el("det-aj").innerHTML = `
    <div class="linha"><span>Usuário</span><b>${a.proprietarioNome || "Usuário"}</b></div>
    <div class="linha"><span>Veículo</span><b>${a.marcaNome} ${a.modeloNome} · ${a.anoModelo} (${a.placa})</b></div>
    <div class="linha"><span>Valor calculado original</span><b>${brl(calc)}</b></div>
    <div class="linha"><span>Intervalo permitido (±10% - RN23)</span><b>${brl(calc * 0.90)} a ${brl(calc * 1.10)}</b></div>`;

  el("pct").value = pctAtual;
  el("just").value = a.ajusteJustificativa || "";
  erroEm("pct", "");
  erroEm("just", "");
  el("alerta-dlg-aj").classList.remove("visivel");
  el("pct").min = -10;
  el("pct").max = 10;
  el("dlg-aj").showModal();
}

el("fechar-aj").onclick = () => el("dlg-aj").close();

el("form-dlg-aj").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!avAtual) return;

  const pct = Number(el("pct").value);
  const j = el("just").value.trim();

  erroEm("pct", Math.abs(pct) > 10 ? "O ajuste máximo permitido é de ±10% (RN23)." : "");
  erroEm("just", j.length < 3 ? "A justificativa é obrigatória para registrar o ajuste (RN23)." : "");
  if (Math.abs(pct) > 10 || j.length < 3) return;

  const calc = Number(avAtual.valorCalculado || 0);
  const novoValorFinal = Number((calc * (1 + pct / 100)).toFixed(2));

  try {
    await AutoVibeAPI.patch(`/avaliacoes/${avAtual.id}/ajuste`, {
      valorFinal: novoValorFinal,
      justificativa: j
    });
    el("dlg-aj").close();
    toast("Ajuste de avaliação registrado com sucesso (RN23).");
    await carregarTudo();
  } catch (err) {
    const a = el("alerta-dlg-aj");
    a.textContent = err.message || "Erro ao ajustar valor da avaliação.";
    a.classList.add("visivel");
  }
});

document.getElementById("abas-principal").addEventListener("click", (e) => {
  const b = e.target.closest(".aba");
  if (b) trocarAba(b.dataset.aba);
});
el("f-situacao").addEventListener("change", desenharPropostas);

document.addEventListener("DOMContentLoaded", async () => {
  await carregarTudo();
  const abrirId = Number(parametro("p"));
  if (abrirId && listaPropostas.some((p) => p.id === abrirId)) {
    abrirProposta(abrirId);
  }
});
