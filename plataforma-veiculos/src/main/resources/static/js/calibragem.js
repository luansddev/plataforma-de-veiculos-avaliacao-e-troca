/* AutoVibe | Calibragem dos pneus (lembrete após 15 dias) */
const LIMITE = parametros().calibragemDias;
let id = montarSeletorVeiculo((n) => { id = n; desenhar(); });
const veic = () => garagem().find((x) => x.id === id);
function historico() {
  const s = lerArmazenado(CHAVE_CALIBRAGENS, {});
  if (s[id]) return s[id];
  return id === 1 ? ["2026-10-25", "2026-10-02", "2026-09-08"] : [];
}
function desenhar() {
  const v = veic(); el("nome-veiculo").textContent = `${v.marca} ${v.modelo} · ${v.placa}`;
  const dias = v.ultimaCalibragem ? diasDesde(v.ultimaCalibragem) : null, a = el("aviso");
  const atrasada = dias === null || dias >= LIMITE;
  a.className = "aviso-calibrar" + (atrasada ? "" : " ok");
  a.innerHTML = dias === null ? `<div class="linha1"><span>Sem registro</span></div><p>Registre a primeira calibragem para ativar o lembrete.</p>`
    : `<div class="linha1"><span>${atrasada ? "Hora de calibrar" : "Pneus em dia"}</span></div><div class="dias">${dias} dias</div><p>desde a última calibragem · lembrete após ${LIMITE} dias</p>`;
  const h = historico();
  el("historico").innerHTML = h.length ? h.map((d) => `<div class="hist-linha"><span>${dataBR(d)}</span></div>`).join("") : `<p class="nota-pagina">Nenhuma calibragem registrada.</p>`;
  el("c-data").value = hojeISO();
}
el("form-calibragem").addEventListener("submit", (e) => {
  e.preventDefault();
  const d = el("c-data").value, c = document.querySelector('[data-campo="data"]');
  const m = !d ? "Informe a data." : d > hojeISO() ? "A data não pode ser futura." : "";
  c.classList.toggle("erro", !!m); c.querySelector(".msg-erro").textContent = m; if (m) return;
  const h = [d, ...historico()].sort().reverse();
  const s = lerArmazenado(CHAVE_CALIBRAGENS, {}); s[id] = h; gravarArmazenado(CHAVE_CALIBRAGENS, s);
  const g = garagem(), x = g.find((q) => q.id === id); x.ultimaCalibragem = h[0]; salvarGaragem(g);
  desenhar();
});
desenhar();
