/* AutoVibe | Propostas e avaliações (análise do gestor) */
const toast = (m) => { const t = el("toast"); t.textContent = m; t.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => (t.hidden = true), 4000); };
const erroEm = (id, msg) => { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; };
let abaAtual = "propostas", propAtual = null, avAtual = null;
function trocarAba(a) {
  abaAtual = a; document.querySelectorAll("#abas-principal .aba").forEach((b) => b.setAttribute("aria-selected", String(b.dataset.aba === a)));
  el("painel-propostas").hidden = a !== "propostas"; el("painel-avaliacoes").hidden = a !== "avaliacoes";
}
function desenharPropostas() {
  const f = el("f-situacao").value;
  const lista = propostas().slice().sort((x, y) => y.id - x.id).filter((p) => { const s = situacaoProposta(p); return !f || s === f; });
  el("contagem").textContent = `${lista.length} ${lista.length === 1 ? "proposta" : "propostas"}`; el("vazio").hidden = lista.length > 0;
  const tb = el("tabela"); tb.innerHTML = "";
  lista.forEach((p) => {
    const c = CATALOGO.find((x) => x.id === p.carroId), a = avaliacoes().find((x) => x.id === p.avaliacaoId), s = situacaoProposta(p), [t, x] = ROTULO_PROPOSTA[s], tr = document.createElement("tr");
    tr.innerHTML = `<td><b style="font-weight:500"></b></td><td></td><td></td><td>${difGestor(diferencaDaProposta(p))}</td><td>${BADGE(t, x)}</td><td class="sub-linha">${haTempo(p.criada)}</td><td class="acao"><button class="link-acao" type="button">${s === "PENDENTE" ? "Analisar" : "Ver"}</button></td>`;
    tr.children[0].firstChild.textContent = p.usuario;
    tr.children[1].textContent = a ? `${a.descricao.split(" · ")[0]} · ${brl(valorFinal(a))}` : ""; tr.children[2].textContent = c ? `${c.modelo} · ${brl(c.preco)}` : "Removido";
    if (a) comMiniFoto(tr.children[1], "gar", a.veiculoId, a.descricao.split(" · ")[0]);
    if (c) comMiniFoto(tr.children[2], "cat", c.id, `${c.marca} ${c.modelo}`);
    tr.querySelector("td.acao button").onclick = () => abrirProposta(p.id); tb.appendChild(tr);
  });
}
function abrirProposta(id) {
  propAtual = propostas().find((p) => p.id === id); const p = propAtual, c = CATALOGO.find((x) => x.id === p.carroId), a = avaliacoes().find((x) => x.id === p.avaliacaoId), s = situacaoProposta(p), d = diferencaDaProposta(p);
  el("det-prop").innerHTML = `<div class="linha"><span>Usuário</span><b>${p.usuario}</b></div><div class="linha"><span>Veículo avaliado</span><b>${a ? a.descricao : ""}</b></div><div class="linha"><span>Valor avaliado${a && a.ajuste ? " (com ajuste)" : ""}</span><b>${a ? brl(valorFinal(a)) : ""}</b></div><div class="linha"><span>Veículo desejado</span><b>${c ? `${c.marca} ${c.modelo}` : "Removido"}</b></div><div class="linha"><span>Preço</span><b>${c ? brl(c.preco) : ""}</b></div><div class="linha"><span>${d >= 0 ? "Usuário paga" : "Usuário recebe"}</span><b>${brl(Math.abs(d))}</b></div><div class="linha"><span>Situação do carro</span><b>${c ? rotuloStatusCat[c.status][1] : ""}</b></div><div class="linha"><span>Validade da avaliação</span><b>${a ? (avaliacaoValida(a) ? "até " + dataBR(validadeAvaliacao(a)) : "Expirada") : ""}</b></div>${p.motivo ? `<div class="linha"><span>Motivo da recusa</span><b>${p.motivo}</b></div>` : ""}`;
  const pend = s === "PENDENTE"; el("aceitar").hidden = !pend; el("recusar").hidden = !pend; el("area-motivo").hidden = true; el("motivo").value = ""; erroEm("motivo", "");
  el("recusar").textContent = "Recusar"; el("alerta-dlg-prop").classList.remove("visivel"); el("dlg-prop").showModal();
}
el("fechar-prop").onclick = () => el("dlg-prop").close();
el("recusar").onclick = () => {
  if (!propAtual || situacaoProposta(propAtual) !== "PENDENTE") return;
  if (el("area-motivo").hidden) { el("area-motivo").hidden = false; el("recusar").textContent = "Confirmar recusa"; el("motivo").focus(); return; }
  const m = el("motivo").value.trim(); erroEm("motivo", m.length >= 5 ? "" : "Informe o motivo da recusa."); if (m.length < 5) return;
  const r = recusarProposta(propAtual.id, m); el("dlg-prop").close(); toast(r.ok ? "Proposta recusada. O usuário verá o motivo." : r.erro); desenharPropostas();
};
el("form-dlg-prop").addEventListener("submit", (e) => {
  e.preventDefault(); if (!propAtual || situacaoProposta(propAtual) !== "PENDENTE") return;
  const r = aceitarProposta(propAtual.id); el("dlg-prop").close();
  toast(r.ok ? `Proposta aceita. O carro ficou reservado por ${parametros().reservaHoras} horas.` : r.erro); desenharPropostas();
});
function desenharAvaliacoes() {
  const tb = el("tabela-av"); tb.innerHTML = "";
  avaliacoes().slice().sort((x, y) => y.id - x.id).forEach((a) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td><b style="font-weight:500"></b></td><td></td><td>${a.classe ? BADGE("neutro", NOME_CLASSE[a.classe]) : "—"}</td><td><b style="font-weight:600">${brl(valorFinal(a))}</b></td><td>${a.ajuste ? `${a.ajuste.pct > 0 ? "+" : ""}${String(a.ajuste.pct).replace(".", ",")}%` : '<span class="sub-linha">Nenhum</span>'}</td><td>${avaliacaoValida(a) ? BADGE("ok", "Até " + dataBR(validadeAvaliacao(a)).slice(0, 5)) : BADGE("neutro", "Expirada")}</td><td class="acao"><button class="link-acao" type="button">Ajustar valor</button></td>`;
    tr.children[0].firstChild.textContent = a.usuario; tr.children[1].textContent = a.descricao; comMiniFoto(tr.children[1], "gar", a.veiculoId, a.descricao.split(" · ")[0]); tr.querySelector("td.acao button").onclick = () => abrirAjuste(a.id); tb.appendChild(tr);
  });
}
function abrirAjuste(id) {
  avAtual = avaliacoes().find((a) => a.id === id); const a = avAtual, P = parametros();
  if (!avaliacaoValida(a)) return toast("Esta avaliação expirou. O valor não pode mais ser ajustado.");
  if (propostas().some((p) => p.avaliacaoId === a.id && situacaoProposta(p) === "ACEITA")) return toast("Há uma proposta aceita para esta avaliação. O valor não pode mais ser ajustado.");
  el("det-aj").innerHTML = `<div class="linha"><span>Usuário</span><b>${a.usuario}</b></div><div class="linha"><span>Veículo</span><b>${a.descricao}</b></div><div class="linha"><span>Valor calculado</span><b>${brl(a.valor)}</b></div>`;
  el("pct").value = a.ajuste ? a.ajuste.pct : 0; el("just").value = a.ajuste ? a.ajuste.justificativa : ""; erroEm("pct", ""); erroEm("just", ""); el("alerta-dlg-aj").classList.remove("visivel");
  el("pct").min = -P.ajusteMax; el("pct").max = P.ajusteMax; el("dlg-aj").showModal();
}
el("fechar-aj").onclick = () => el("dlg-aj").close();
el("form-dlg-aj").addEventListener("submit", (e) => {
  e.preventDefault(); const P = parametros(), pct = Number(el("pct").value), j = el("just").value.trim();
  erroEm("pct", Math.abs(pct) > P.ajusteMax ? `O ajuste máximo é de ${P.ajusteMax}%.` : ""); erroEm("just", pct !== 0 && j.length < 10 ? "Descreva a justificativa (mín. 10 caracteres)." : "");
  if (Math.abs(pct) > P.ajusteMax || (pct !== 0 && j.length < 10)) return;
  const l = avaliacoes(), a = l.find((x) => x.id === avAtual.id); a.ajuste = pct === 0 ? null : { pct, justificativa: j }; salvarAvaliacoes(l);
  el("dlg-aj").close(); toast(pct === 0 ? "Ajuste removido." : "Ajuste registrado."); desenharAvaliacoes(); desenharPropostas();
});
document.getElementById("abas-principal").addEventListener("click", (e) => { const b = e.target.closest(".aba"); if (b) trocarAba(b.dataset.aba); });
el("f-situacao").addEventListener("change", desenharPropostas);
desenharPropostas(); desenharAvaliacoes();
const abrirId = Number(parametro("p")); if (abrirId && propostas().some((p) => p.id === abrirId)) abrirProposta(abrirId);
