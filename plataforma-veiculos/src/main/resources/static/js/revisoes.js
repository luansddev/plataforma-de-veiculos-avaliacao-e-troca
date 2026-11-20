/* AutoVibe | Revisões e manutenção */
let id = montarSeletorVeiculo((n) => { id = n; desenhar(); });
const veic = () => garagem().find((x) => x.id === id);
function dados() {
  const base = extrasDoVeiculo(id).revisoes, salvo = lerArmazenado(CHAVE_REVISOES, {})[id];
  return salvo || { ultimos: { ...base.ultimos }, historico: [...base.historico] };
}
el("r-item").innerHTML = PLANO_MANUTENCAO.map((i) => `<option value="${i.id}">${i.nome}</option>`).join("");
function desenhar() {
  const v = veic(), d = dados();
  const st = PLANO_MANUTENCAO.map((i) => ({ i, s: statusRevisao(i, d.ultimos[i.id], v.km), u: d.ultimos[i.id] }));
  const n = (o) => st.filter((x) => x.s.ordem === o).length;
  el("kpis").innerHTML = `<div class="kpi ok"><span class="rot">Em dia</span><span class="val">${n("emdia")}</span></div><div class="kpi aviso"><span class="rot">Próximas</span><span class="val">${n("proxima")}</span></div><div class="kpi perigo"><span class="rot">Atrasadas</span><span class="val">${n("atrasada")}</span></div><div class="kpi escuro"><span class="rot">Quilometragem atual</span><span class="val">${km(v.km)}</span></div>`;
  el("tabela").innerHTML = st.map(({ i, s, u }) => `<tr><td><b style="font-weight:500">${i.nome}</b><br><span class="sub-linha">${i.regra}</span></td><td>${u ? `${dataBR(u.data)}<br><span class="sub-linha">${km(u.km)}</span>` : "—"}</td><td>${s.proxima ? km(s.proxima) : "—"}</td><td>${BADGE(s.tipo, s.texto)}</td><td class="acao"><a class="link-acao" href="#registrar" data-item="${i.id}">Registrar</a></td></tr>`).join("");
  el("historico").innerHTML = d.historico.length ? d.historico.map((h) => `<div class="hist-linha"><span>${h.nome}</span><span>${dataBR(h.data)}</span><span>${km(h.km)}</span></div>`).join("") : `<p class="nota-pagina">Nenhuma revisão registrada.</p>`;
  el("r-km").value = v.km; el("r-data").value = hojeISO();
}
el("tabela").addEventListener("click", (e) => { const a = e.target.closest("[data-item]"); if (a) el("r-item").value = a.dataset.item; });
function erro(c, m) { const x = document.querySelector(`[data-campo="${c}"]`); x.classList.toggle("erro", !!m); x.querySelector(".msg-erro").textContent = m || ""; }
el("form-revisao").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = el("r-data").value, k = el("r-km").value, v = veic();
  erro("data", !data ? "Informe a data." : data > hojeISO() ? "A data não pode ser futura." : "");
  erro("km", k === "" ? "Informe a quilometragem." : Number(k) < 0 ? "Não pode ser negativa." : "");
  if (!data || data > hojeISO() || k === "" || Number(k) < 0) return;
  const item = PLANO_MANUTENCAO.find((i) => i.id === el("r-item").value), d = dados();
  d.ultimos[item.id] = { km: Number(k), data };
  d.historico = [{ nome: item.nome, data, km: Number(k) }, ...d.historico];
  const s = lerArmazenado(CHAVE_REVISOES, {}); s[id] = d; gravarArmazenado(CHAVE_REVISOES, s);
  if (Number(k) > v.km) { const g = garagem(); g.find((x) => x.id === id).km = Number(k); salvarGaragem(g); }
  desenhar();
  const a = el("alerta"); a.textContent = "Revisão registrada."; a.classList.add("visivel", "alerta-sucesso");
});
desenhar();
